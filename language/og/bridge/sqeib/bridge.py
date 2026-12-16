#!/usr/bin/env python3
"""Supersede Quantumly Entangled Information Bridge (SQEIB).

Innovated 2026-12-12 at Tucker's direction, on the inertia of Gate C
(Genesis38 verify 19/19; CodEXgen Ɣơ/.og suite 35/35 after the codec
was ruled canonical and the stale test fixed).

Design, in one paragraph: two bridge endpoints share a simulated
entangled pair source. Endpoint A emits an information packet that
*supersedes* the current accepted state — it never deletes or edits
it — with the payload encoded in the canonical Ɣơ/.og codec, a
hash-chained provenance link (SHA-256) to the state it supersedes,
and a correlation tag drawn from measuring A's half of a fresh Bell
pair. The packet travels over an ordinary classical channel. Endpoint
B accepts it only if all three verify: (1) the hash chain (packet
hash recomputes and `supersedes` names B's current head), (2) the
codec round-trip (payload decodes and re-encodes byte-identically,
so non-canonical forms are rejected), and (3) the correlation tag
(B's half of the same pair, measured at the same angle, matches).
Rejected packets are logged with their reason, never silently
dropped — zero-droppage. The accepted lineage plus the rejection
log together are the full auditable history.

HONEST LABELS:
- The "entanglement" is exact statevector simulation on classical
  hardware (see quantum.py). It is entanglement-inspired correlation
  for information bridging, NOT physical entanglement and NOT
  faster-than-light communication. The classical channel carries the
  actual payload.
- The correlation tag is an integrity/correlation check inside this
  simulation. It is not a cryptographic authentication scheme and
  must not be presented as one. Stage 3 adds packet signing
  (identity.py): HMAC-SHA256 symmetric authentication — real
  authentication, but the verifier holds the same secret as the
  signer, so it is NOT public-key signatures and gives no
  non-repudiation. Transport security (track G) is still future.
- The Ɣơ/.og codec is vendored verbatim from CodEXgen
  `language/og/reference/og_codec.py` (profile og-base5-syllables/0.1),
  ruled canonical by Tucker 2026-12-12. Do not fork its format here;
  if the codec changes upstream, re-vendor and re-run the tests.
"""
from __future__ import annotations

import hashlib
import json
import math
from dataclasses import dataclass, field

from . import og_codec
from .identity import Identity, Keyring
from .quantum import EntangledPairSource
from .quarantine import assert_bridge_not_quarantined

GENESIS = "GENESIS"
# Agreed measurement angle for packet correlation tags. Any fixed
# angle works for |Phi+> same-angle correlation; pi/4 keeps it off
# the computational basis so the tag exercises the rotated basis.
TAG_ANGLE = math.pi / 4


def _sha256_hex(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def _canonical(obj) -> str:
    return json.dumps(obj, sort_keys=True, separators=(",", ":"), ensure_ascii=False)


def packet_hash(packet: dict) -> str:
    """SHA-256 over every packet field except the hash itself."""
    body = {k: v for k, v in packet.items() if k != "hash"}
    return _sha256_hex(_canonical(body))


def tag_hash(tag: dict) -> str:
    body = {k: v for k, v in tag.items() if k != "tag_hash"}
    return _sha256_hex(_canonical(body))


@dataclass
class Endpoint:
    """One bridge endpoint: accepted lineage + zero-droppage log."""

    name: str
    side: str  # "A" or "B" — which half of each pair this endpoint holds
    source: EntangledPairSource
    # Stage 3 signing. identity=None keeps Stage 1/2 unsigned
    # behaviour exactly (legacy). With an identity, emit() signs and
    # receive() requires + verifies signatures (all four checks:
    # hash chain, signature, codec, correlation).
    identity: Identity | None = None
    keyring: Keyring | None = None
    require_signed: bool = False
    head: str = GENESIS
    accepted: list = field(default_factory=list)   # packets, in acceptance order
    rejections: list = field(default_factory=list)  # {packet, reason}, never dropped
    received_count: int = 0
    _emit_seq: int = 0

    def emit(self, payload: bytes) -> dict:
        """Build a packet superseding this endpoint's current head.

        The sender's head advances only when the receiver accepts
        (see Bridge.transmit), so a rejected packet never becomes
        state; the next emission supersedes the same head again,
        while the rejection stays in the log forever.
        """
        assert_bridge_not_quarantined("SQEIB packet emission")
        seq = self._emit_seq
        self._emit_seq += 1
        outcome = self.source.measure(self.side, seq, TAG_ANGLE)
        packet_id = _sha256_hex(f"{self.name}:{seq}:{self.head}")[:16]
        payload_og = og_codec.encode(payload)
        tag = {
            "pair_id": self.source.pair_id,
            "seq": seq,
            "angle": TAG_ANGLE,
            "outcome": outcome,
            # Bind the tag to this packet's content: a copied tag
            # cannot be transplanted onto a swapped payload or a
            # different supersession link (Stage 2 fuzz hardening).
            "bind": _sha256_hex(_canonical({
                "id": packet_id, "supersedes": self.head,
                "payload_og": payload_og})),
        }
        tag["tag_hash"] = tag_hash(tag)
        packet = {
            "id": packet_id,
            "from": self.name,
            "supersedes": self.head,
            "payload_og": payload_og,
            "correlation": tag,
        }
        if self.identity is not None:
            # MAC over {id, from, supersedes, payload_og, bind};
            # the packet hash then covers the sig field too.
            packet["sig"] = self.identity.sign(packet)
        packet["hash"] = packet_hash(packet)
        return packet

    def receive(self, packet: dict) -> tuple[bool, str]:
        """Verify hash chain + codec round-trip + correlation tag.

        Returns (accepted, reason). Every received packet is recorded:
        accepted into the lineage, or rejected into the log with its
        reason. Nothing is silently dropped (zero-droppage).
        """
        assert_bridge_not_quarantined("SQEIB packet receipt")
        self.received_count += 1
        ok, reason = self._verify(packet)
        if ok:
            self.accepted.append(packet)
            self.head = packet["hash"]
        else:
            self.rejections.append({"packet": packet, "reason": reason})
        return ok, reason

    def _verify(self, packet: dict) -> tuple[bool, str]:
        # 0. Strict schema: exact field set and types. Malformed
        #    packets reject with a reason, never raise (fuzz-hardened
        #    Stage 2; extra/missing fields reject even with a
        #    recomputed hash).
        if not isinstance(packet, dict):
            return False, "schema-reject: packet is not an object"
        base_fields = {"id", "from", "supersedes", "payload_og",
                       "correlation", "hash"}
        if set(packet) not in (base_fields, base_fields | {"sig"}):
            return False, f"schema-reject: field set {sorted(packet)}"
        # Stage 3 backward-compat decision (documented in SPEC):
        # pre-Stage-3 unsigned packets already in a store remain in
        # lineage as legacy-unsigned history, but a signing endpoint
        # rejects unsigned NEW packets. No silent downgrade.
        if "sig" not in packet and (self.require_signed
                                    or self.identity is not None):
            return False, "unsigned-reject: signing endpoint requires sig"
        if not all(isinstance(packet[k], str)
                   for k in ("id", "from", "supersedes", "payload_og", "hash")):
            return False, "schema-reject: id/from/supersedes/payload_og/hash must be strings"
        tag = packet["correlation"]
        if not isinstance(tag, dict) or set(tag) != {
                "pair_id", "seq", "angle", "outcome", "bind", "tag_hash"}:
            return False, "schema-reject: correlation tag field set"
        if not all(isinstance(tag[k], str)
                   for k in ("pair_id", "bind", "tag_hash")):
            return False, "schema-reject: pair_id/bind/tag_hash must be strings"
        if not isinstance(tag["seq"], int) or isinstance(tag["seq"], bool) or tag["seq"] < 0:
            return False, "schema-reject: seq must be a non-negative int"
        if not isinstance(tag["angle"], (int, float)) or isinstance(tag["angle"], bool):
            return False, "schema-reject: angle must be a number"
        if tag["outcome"] not in (1, -1) or isinstance(tag["outcome"], bool):
            return False, "schema-reject: outcome must be +1 or -1"
        # 1. Hash chain: packet integrity + supersession link.
        if packet.get("hash") != packet_hash(packet):
            return False, "hash-mismatch: packet hash does not recompute"
        if packet.get("supersedes") != self.head:
            return False, (
                f"supersedes-mismatch: packet supersedes "
                f"{packet.get('supersedes')!r}, current head is {self.head!r}"
            )
        # 1b. Signature (Stage 3): HMAC-SHA256 symmetric auth.
        #     Transplanted sigs fail here — the MAC covers id/from/
        #     supersedes/payload/bind of THIS packet. Wrong key,
        #     unknown key, and revoked key all reject + log.
        if "sig" in packet:
            if self.keyring is None:
                return False, "signature-unverifiable: no keyring"
            ok, reason = self.keyring.verify(packet)
            if not ok:
                return False, reason
        # 2. Codec round-trip: must decode, and re-encode identically
        #    (rejects non-canonical spacing/forms the decoder might
        #    otherwise tolerate).
        try:
            payload = og_codec.decode(packet.get("payload_og", ""))
        except Exception as exc:  # OgCodecError / TypeError
            return False, f"codec-reject: {exc}"
        if og_codec.encode(payload) != packet["payload_og"]:
            return False, "codec-noncanonical: payload does not re-encode identically"
        # 3. Correlation tag: this endpoint's half of the same pair,
        #    measured at the same angle, must match the tagged outcome.
        tag = packet["correlation"]
        if tag["angle"] != TAG_ANGLE:
            return False, "correlation-angle-reject: not the agreed angle"
        expected_id = _sha256_hex(
            f"{packet['from']}:{tag['seq']}:{packet['supersedes']}")[:16]
        if packet["id"] != expected_id:
            return False, "id-mismatch: id does not derive from from/seq/supersedes"
        expected_bind = _sha256_hex(_canonical({
            "id": packet["id"], "supersedes": packet["supersedes"],
            "payload_og": packet["payload_og"]}))
        if tag["bind"] != expected_bind:
            return False, "correlation-bind-mismatch: tag not bound to this packet"
        if tag.get("tag_hash") != tag_hash(tag):
            return False, "correlation-tag-hash-mismatch"
        if tag.get("pair_id") != self.source.pair_id:
            return False, "correlation-pair-mismatch: unknown pair_id"
        mine = self.source.measure(self.side, tag.get("seq"), tag.get("angle"))
        if mine != tag.get("outcome"):
            return False, "correlation-mismatch: pair outcomes disagree"
        return True, "accepted"

    def verify_signatures(self) -> dict:
        """Audit accepted lineage signatures against the keyring.

        Returns counts: signed_ok, legacy_unsigned (pre-Stage-3
        history), unknown_key, revoked_key, bad_mac. History is
        flagged, never rewritten — a revoked key's old packets stay
        in the lineage and show up here.
        """
        counts = {"signed_ok": 0, "legacy_unsigned": 0,
                  "unknown_key": 0, "revoked_key": 0, "bad_mac": 0}
        for packet in self.accepted:
            if "sig" not in packet:
                counts["legacy_unsigned"] += 1
            elif self.keyring is None:
                counts["unknown_key"] += 1
            else:
                ok, reason = self.keyring.verify(packet)
                if ok:
                    counts["signed_ok"] += 1
                elif "revoked" in reason:
                    counts["revoked_key"] += 1
                elif "unknown-key" in reason:
                    counts["unknown_key"] += 1
                else:
                    counts["bad_mac"] += 1
        return counts

    def lineage(self) -> list:
        """Accepted packets from genesis to head, oldest first."""
        return list(self.accepted)

    def verify_lineage(self) -> bool:
        """Re-walk the accepted chain: every link supersedes the prior."""
        expected = GENESIS
        for packet in self.accepted:
            if packet["supersedes"] != expected:
                return False
            if packet["hash"] != packet_hash(packet):
                return False
            expected = packet["hash"]
        return expected == self.head


class ClassicalChannel:
    """The ordinary classical channel that carries actual payloads.

    In-memory list transport. `tamper` is a test hook: a callable
    applied to each packet in flight, modelling a hostile or faulty
    channel. The bridge must reject, log, and never drop.
    """

    def __init__(self, tamper=None):
        self.tamper = tamper
        self.in_flight: list = []

    def send(self, packet: dict) -> dict:
        assert_bridge_not_quarantined("SQEIB classical-channel send")
        wire = json.loads(_canonical(packet))  # serialize/deserialize round-trip
        if self.tamper is not None:
            wire = self.tamper(wire)
        self.in_flight.append(wire)
        return wire


class Bridge:
    """Two endpoints + classical channel + shared simulated pair source."""

    def __init__(self, pair_id: str = "sqeib-pair-0001", seed: int = 20261212,
                 tamper=None, identity_a: Identity | None = None,
                 identity_b: Identity | None = None):
        assert_bridge_not_quarantined("SQEIB Bridge construction")
        source = EntangledPairSource(pair_id=pair_id, seed=seed)
        # Symmetric keyrings: each endpoint holds both secrets so it
        # can verify the peer (and audit its own lineage). Labelled
        # limit of HMAC — see identity.py.
        def ring():
            if identity_a is None and identity_b is None:
                return None
            r = Keyring()
            for ident in (identity_a, identity_b):
                if ident is not None:
                    r.add_identity(ident)
            return r
        self.a = Endpoint("endpoint-A", "A", source,
                          identity=identity_a, keyring=ring())
        self.b = Endpoint("endpoint-B", "B", source,
                          identity=identity_b, keyring=ring())
        self.channel = ClassicalChannel(tamper=tamper)

    def transmit(self, payload: bytes) -> tuple[dict, bool, str]:
        """A emits a superseding packet; B verifies; heads advance on accept."""
        assert_bridge_not_quarantined("SQEIB Bridge transmission")
        packet = self.a.emit(payload)
        wire = self.channel.send(packet)
        accepted, reason = self.b.receive(wire)
        if accepted:
            self.a.accepted.append(wire)
            self.a.head = wire["hash"]
        else:
            self.a.rejections.append({"packet": wire, "reason": reason})
        return wire, accepted, reason
