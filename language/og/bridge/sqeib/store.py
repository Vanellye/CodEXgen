#!/usr/bin/env python3
"""Durable append-only lineage store for SQEIB (Stage 2).

SQLite (stdlib), one database file per endpoint. Every bridge event
is an appended row — emitted, accepted, rejected — and nothing is
ever updated or deleted: BEFORE UPDATE / BEFORE DELETE triggers
RAISE(ABORT) on the events table, and this module exposes no
update/delete path at all. WAL journal + synchronous=FULL so a
committed event survives SIGKILL / power loss ordering as far as
SQLite can promise.

On load the lineage is replayed and re-verified end to end: every
accepted packet's hash recomputes, every `supersedes` names the
prior accepted head (GENESIS first), and the derived head is the
last accepted hash. A store that fails verification raises
StoreCorrupt — it is never silently repaired or truncated
(zero-droppage applies to history too).

Emission is persisted *before* the packet is sent, so the emit
sequence number can never be reused after a crash (pair seq reuse
would collide packet ids). If a crash lands after the receiver
accepted but before the sender recorded the outcome, recovery
reconciles by appending the receiver's accepted packets the sender
is missing — append-only, never rewriting either history.

HONEST LABELS: durability here is local-disk SQLite durability, not
replication or consensus. The entangled pair remains exact
statevector simulation (see quantum.py); the classical channel
carries the payload; the correlation tag is not authentication.
"""
from __future__ import annotations

import json
import sqlite3
from pathlib import Path

from .bridge import GENESIS, Endpoint, packet_hash, _canonical
from .identity import Identity, Keyring
from .quantum import EntangledPairSource
from .quarantine import assert_bridge_not_quarantined

_SCHEMA = """
CREATE TABLE IF NOT EXISTS events (
    rowid_ INTEGER PRIMARY KEY AUTOINCREMENT,
    endpoint TEXT NOT NULL,
    kind TEXT NOT NULL CHECK (kind IN ('emitted','accepted','rejected')),
    packet_hash TEXT NOT NULL,
    packet_json TEXT NOT NULL,
    reason TEXT
);
CREATE TRIGGER IF NOT EXISTS events_no_update
BEFORE UPDATE ON events
BEGIN SELECT RAISE(ABORT, 'append-only: UPDATE forbidden'); END;
CREATE TRIGGER IF NOT EXISTS events_no_delete
BEFORE DELETE ON events
BEGIN SELECT RAISE(ABORT, 'append-only: DELETE forbidden'); END;
"""


class StoreCorrupt(Exception):
    """On-disk lineage failed replay verification."""


class LineageStore:
    """Append-only event log for one endpoint."""

    def __init__(self, path: str | Path, endpoint: str):
        assert_bridge_not_quarantined("SQEIB lineage-store construction")
        self.path = str(path)
        self.endpoint = endpoint
        self._db = sqlite3.connect(self.path)
        self._db.execute("PRAGMA journal_mode=WAL")
        self._db.execute("PRAGMA synchronous=FULL")
        self._db.executescript(_SCHEMA)
        self._db.commit()

    def append(self, kind: str, packet: dict, reason: str | None = None) -> None:
        assert_bridge_not_quarantined("SQEIB lineage-store append")
        if kind not in ("emitted", "accepted", "rejected"):
            raise ValueError(f"unknown event kind {kind!r}")
        self._db.execute(
            "INSERT INTO events (endpoint, kind, packet_hash, packet_json, reason)"
            " VALUES (?, ?, ?, ?, ?)",
            (self.endpoint, kind, packet.get("hash", ""),
             _canonical(packet), reason),
        )
        self._db.commit()  # durable before the caller proceeds

    def events(self) -> list[dict]:
        rows = self._db.execute(
            "SELECT kind, packet_json, reason FROM events"
            " WHERE endpoint = ? ORDER BY rowid_",
            (self.endpoint,),
        ).fetchall()
        return [{"kind": k, "packet": json.loads(p), "reason": r}
                for k, p, r in rows]

    def close(self) -> None:
        self._db.close()


class DurableEndpoint(Endpoint):
    """Endpoint whose lineage/rejections/emit-seq survive process death.

    Construction replays the store and verifies the chain; a corrupt
    store raises StoreCorrupt instead of resuming on bad state.
    """

    def __init__(self, name: str, side: str, source: EntangledPairSource,
                 store: LineageStore, identity: Identity | None = None,
                 keyring: Keyring | None = None,
                 require_signed: bool = False):
        assert_bridge_not_quarantined("SQEIB durable endpoint construction")
        super().__init__(name=name, side=side, source=source,
                         identity=identity, keyring=keyring,
                         require_signed=require_signed)
        self.store = store
        self._replay()

    def _replay(self) -> None:
        expected = GENESIS
        emitted = 0
        for event in self.store.events():
            packet, kind = event["packet"], event["kind"]
            if kind == "emitted":
                emitted += 1
            elif kind == "accepted":
                if packet.get("hash") != packet_hash(packet):
                    raise StoreCorrupt(
                        f"accepted packet {packet.get('id')} hash does not recompute")
                if packet.get("supersedes") != expected:
                    raise StoreCorrupt(
                        f"lineage break: packet supersedes "
                        f"{packet.get('supersedes')!r}, expected {expected!r}")
                self.accepted.append(packet)
                expected = packet["hash"]
                self.received_count += 1
            elif kind == "rejected":
                self.rejections.append(
                    {"packet": packet, "reason": event["reason"]})
                self.received_count += 1
        self.head = expected
        # Stage 3 replay audit: a signed accepted packet whose MAC
        # fails against a KNOWN key means on-disk tampering —
        # StoreCorrupt. Legacy-unsigned (pre-Stage-3), unknown-key,
        # and since-revoked packets are history: flagged via
        # verify_signatures(), never rewritten or dropped.
        audit = self.verify_signatures()
        if audit["bad_mac"]:
            raise StoreCorrupt(
                f"{audit['bad_mac']} accepted packet(s) fail signature "
                f"verification against known keys on load")
        self.signature_audit = audit
        # Emit seq continues past every durably recorded emission, so
        # a crash can never cause pair-seq (and packet-id) reuse.
        self._emit_seq = emitted
        if not self.verify_lineage():
            raise StoreCorrupt("lineage verification failed on load")

    def emit(self, payload: bytes) -> dict:
        assert_bridge_not_quarantined("SQEIB durable packet emission")
        packet = super().emit(payload)
        self.store.append("emitted", packet)  # durable before sending
        return packet

    def receive(self, packet: dict) -> tuple[bool, str]:
        assert_bridge_not_quarantined("SQEIB durable packet receipt")
        self.received_count += 1
        ok, reason = self._verify(packet)
        if ok:
            self.store.append("accepted", packet)
            self.accepted.append(packet)
            self.head = packet["hash"]
        else:
            self.store.append("rejected", packet, reason)
            self.rejections.append({"packet": packet, "reason": reason})
        return ok, reason

    def record_outcome(self, packet: dict, accepted: bool, reason: str) -> None:
        """Sender-side record of a transmitted packet's fate.

        Counts toward received_count so the zero-droppage invariant
        received == accepted + rejected holds on both endpoints,
        live and after replay.
        """
        assert_bridge_not_quarantined("SQEIB durable transmission outcome")
        if accepted:
            if packet["hash"] == self.head:
                return  # already recorded (e.g. after reconcile)
            if packet.get("supersedes") != self.head:
                raise StoreCorrupt("outcome packet does not supersede head")
            self.store.append("accepted", packet)
            self.accepted.append(packet)
            self.head = packet["hash"]
            self.received_count += 1
        else:
            self.store.append("rejected", packet, reason)
            self.received_count += 1
            self.rejections.append({"packet": packet, "reason": reason})

    def reconcile_from(self, peer: "DurableEndpoint") -> int:
        """Append peer-accepted packets this endpoint is missing.

        Covers crash-after-peer-accept-before-sender-record. Returns
        the number of packets adopted. Append-only on both sides.
        """
        assert_bridge_not_quarantined("SQEIB peer-lineage reconciliation")
        adopted = 0
        mine = {p["hash"] for p in self.accepted}
        for packet in peer.accepted:
            if packet["hash"] in mine:
                continue
            if packet.get("supersedes") != self.head:
                raise StoreCorrupt(
                    "reconcile: peer packet does not supersede local head")
            self.store.append("accepted", packet)
            self.accepted.append(packet)
            self.head = packet["hash"]
            self.received_count += 1
            adopted += 1
        return adopted


class DurableBridge:
    """Two durable endpoints + in-memory classical channel (Stage 2).

    For the cross-process variant see demo/endpoint_node.py, where
    the classical channel is a localhost socket.
    """

    def __init__(self, db_dir: str | Path, pair_id: str = "sqeib-pair-0001",
                 seed: int = 20261212, tamper=None,
                 identity_a: Identity | None = None,
                 identity_b: Identity | None = None):
        assert_bridge_not_quarantined("SQEIB DurableBridge construction")
        from .bridge import ClassicalChannel
        db_dir = Path(db_dir)
        db_dir.mkdir(parents=True, exist_ok=True)
        source = EntangledPairSource(pair_id=pair_id, seed=seed)

        def ring():
            if identity_a is None and identity_b is None:
                return None
            r = Keyring()
            for ident in (identity_a, identity_b):
                if ident is not None:
                    r.add_identity(ident)
            return r

        self.a = DurableEndpoint(
            "endpoint-A", "A", source,
            LineageStore(db_dir / "endpoint-A.db", "endpoint-A"),
            identity=identity_a, keyring=ring())
        self.b = DurableEndpoint(
            "endpoint-B", "B", source,
            LineageStore(db_dir / "endpoint-B.db", "endpoint-B"),
            identity=identity_b, keyring=ring())
        # Recovery: adopt anything B accepted that A never recorded.
        self.reconciled = self.a.reconcile_from(self.b)
        self.channel = ClassicalChannel(tamper=tamper)

    def transmit(self, payload: bytes) -> tuple[dict, bool, str]:
        assert_bridge_not_quarantined("SQEIB durable bridge transmission")
        packet = self.a.emit(payload)          # persisted pre-send
        wire = self.channel.send(packet)
        accepted, reason = self.b.receive(wire)  # persisted on B
        self.a.record_outcome(wire, accepted, reason)
        return wire, accepted, reason

    def close(self) -> None:
        self.a.store.close()
        self.b.store.close()
