#!/usr/bin/env python3
"""One SQEIB endpoint as its own process (Stage 2 demo node).

Modes:
  server  endpoint-B: listens on a localhost socket, receives
          line-delimited JSON packets, verifies + persists each,
          replies {"accepted": bool, "reason": str, "head": str}.
          A {"sync": true} request returns B's accepted lineage so
          A can reconcile after a crash.
  client  endpoint-A: connects, syncs/reconciles, then transmits
          superseding packets (one deliberately tampered, to show
          rejection logging), recording every outcome durably.

HONEST LABELS: the entangled pair is exact statevector simulation;
both processes construct the pair source from the same pair_id+seed,
which replicates the joint outcomes — that shared-seed replication
is the simulation centralisation, stated plainly. The localhost
socket is the classical channel and carries the actual payload.
Correlation tag != authentication. Stage 3: packets are signed
(HMAC-SHA256 symmetric auth, identity.py) with per-endpoint key
files in the db dir (0600, generated once, never committed); each
node's keyring holds both secrets — the symmetric limit, labelled.
"""
from __future__ import annotations

import argparse
import json
import socket
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from sqeib import og_codec
from sqeib.bridge import _canonical
from sqeib.identity import Identity, Keyring, generate_identity
from sqeib.quantum import EntangledPairSource
from sqeib.store import DurableEndpoint, LineageStore
from sqeib.quarantine import assert_bridge_not_quarantined

PAIR_ID = "sqeib-pair-0001"
SEED = 20261212


def load_or_generate(name: str, db_dir: Path) -> Identity:
    assert_bridge_not_quarantined("SQEIB identity load-or-create adapter")
    key_path = db_dir / f"{name}.key"
    if key_path.exists():
        return Identity.load(key_path)
    ident = generate_identity(name)
    ident.save(key_path)  # 0600; local only, never committed
    return ident


def make_endpoint(name: str, side: str, db_dir: Path) -> DurableEndpoint:
    assert_bridge_not_quarantined("SQEIB endpoint construction adapter")
    source = EntangledPairSource(pair_id=PAIR_ID, seed=SEED)
    identities = {n: load_or_generate(n, db_dir)
                  for n in ("endpoint-A", "endpoint-B")}
    ring = Keyring()
    for ident in identities.values():
        ring.add_identity(ident)
    return DurableEndpoint(name, side, source,
                           LineageStore(db_dir / f"{name}.db", name),
                           identity=identities[name], keyring=ring)


def send_line(sock: socket.socket, obj: dict) -> None:
    sock.sendall((_canonical(obj) + "\n").encode("utf-8"))


def read_line(buf) -> dict | None:
    line = buf.readline()
    if not line:
        return None
    return json.loads(line.decode("utf-8"))


def run_server(db_dir: Path) -> int:
    assert_bridge_not_quarantined("SQEIB TCP server handshake")
    b = make_endpoint("endpoint-B", "B", db_dir)
    srv = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    srv.bind(("127.0.0.1", 0))
    srv.listen(1)
    print(f"PORT {srv.getsockname()[1]}", flush=True)
    conn, _ = srv.accept()
    buf = conn.makefile("rb")
    while True:
        msg = read_line(buf)
        if msg is None:
            break
        if msg.get("sync"):
            send_line(conn, {"lineage": b.accepted, "head": b.head})
            continue
        if msg.get("done"):
            send_line(conn, {
                "head": b.head,
                "accepted": len(b.accepted),
                "rejected": len(b.rejections),
                "received": b.received_count,
                "lineage_ok": b.verify_lineage(),
                "payloads": [og_codec.decode(p["payload_og"]).decode("utf-8")
                             for p in b.lineage()],
            })
            break
        accepted, reason = b.receive(msg)
        print(f"B received id={msg.get('id')} accepted={accepted} "
              f"reason={reason} head={b.head[:16]}", flush=True)
        send_line(conn, {"accepted": accepted, "reason": reason,
                         "head": b.head})
    conn.close()
    srv.close()
    b.store.close()
    return 0


def run_client(db_dir: Path, port: int) -> int:
    assert_bridge_not_quarantined("SQEIB TCP client handshake")
    a = make_endpoint("endpoint-A", "A", db_dir)
    sock = socket.create_connection(("127.0.0.1", port))
    buf = sock.makefile("rb")

    # Recovery sync: adopt anything B accepted that A never recorded.
    send_line(sock, {"sync": True})
    sync = read_line(buf)
    adopted = 0
    for packet in sync["lineage"]:
        if packet["hash"] not in {p["hash"] for p in a.accepted}:
            a.record_outcome(packet, True, "reconciled-from-peer")
            adopted += 1
    print(f"A synced: adopted={adopted} head={a.head[:16]}", flush=True)

    payloads = [
        "first light over the bridge",
        "Ɣơ canonical payload — superseding, never erasing",
        "third state: lineage durable on both ends",
    ]
    for i, text in enumerate(payloads):
        packet = a.emit(text.encode("utf-8"))  # persisted pre-send
        wire = json.loads(_canonical(packet))
        if i == 1:
            # Deliberate in-flight tamper, then re-send clean: the
            # rejection must be logged on B, never dropped, and the
            # clean packet still supersedes the same head.
            bad = json.loads(_canonical(packet))
            bad["payload_og"] = og_codec.encode(b"evil payload")
            send_line(sock, bad)
            reply = read_line(buf)
            print(f"A sent TAMPERED packet: accepted={reply['accepted']} "
                  f"reason={reply['reason']}", flush=True)
            a.record_outcome(bad, reply["accepted"], reply["reason"])
            packet = a.emit(text.encode("utf-8"))
            wire = json.loads(_canonical(packet))
        send_line(sock, wire)
        reply = read_line(buf)
        print(f"A sent id={wire['id']} payload={text!r} "
              f"accepted={reply['accepted']} head={reply['head'][:16]}",
              flush=True)
        a.record_outcome(wire, reply["accepted"], reply["reason"])

    send_line(sock, {"done": True})
    summary = read_line(buf)
    print(f"B summary: {json.dumps(summary, ensure_ascii=False)}", flush=True)
    print(f"A summary: head={a.head[:16]} accepted={len(a.accepted)} "
          f"rejected={len(a.rejections)} lineage_ok={a.verify_lineage()}",
          flush=True)
    ok = (summary["lineage_ok"] and a.verify_lineage()
          and summary["head"] == a.head
          and summary["received"] == summary["accepted"] + summary["rejected"]
          and summary["rejected"] >= 1 and summary["accepted"] >= 3)
    print("DEMO-OK" if ok else "DEMO-FAIL", flush=True)
    sock.close()
    a.store.close()
    return 0 if ok else 1


def main() -> int:
    assert_bridge_not_quarantined("SQEIB endpoint startup")
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["server", "client"])
    ap.add_argument("--db-dir", required=True)
    ap.add_argument("--port", type=int, default=0)
    args = ap.parse_args()
    db_dir = Path(args.db_dir)
    db_dir.mkdir(parents=True, exist_ok=True)
    if args.mode == "server":
        return run_server(db_dir)
    return run_client(db_dir, args.port)


if __name__ == "__main__":
    raise SystemExit(main())
