#!/usr/bin/env python3
"""Lineage export + standalone bundle verifier for SQEIB (Stage 3).

Exports one endpoint's full auditable history — emitted, accepted,
and rejected events with reasons, Ɣơ/.og payloads intact — as a
portable JSON bundle, and verifies a bundle offline from the
bundle alone: bundle integrity hash, accepted hash-chain from
GENESIS, packet hashes, supersession links, head agreement,
event counts, and packet signatures.

HONEST LABELS:
- Signatures are HMAC-SHA256 symmetric authentication (identity.py).
  Verifying them requires the shared secret, so bundle signature
  verification needs a keyring file held by the verifier. A bundle
  with signed packets verified WITHOUT a keyring fails closed —
  signatures are never silently skipped. Legacy-unsigned packets
  (pre-Stage-3 history) are counted and reported, not hidden.
- The bundle contains NO secret material: identities appear as
  name/alg/key_id/fingerprint only.
- A bundle proves internal consistency of the exported history.
  It does not prove the exporter didn't omit events before export
  (that needs replication/consensus — future stages), and the
  correlation tags inside packets remain simulation checks, not
  authentication.

CLI:
  python3 -m sqeib.export export --db endpoint-B.db \
      --endpoint endpoint-B --out bundle.json
  python3 -m sqeib.export verify bundle.json [--keyring keyring.json]
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
from pathlib import Path

from .bridge import GENESIS, packet_hash, _canonical
from .identity import Keyring
from .store import LineageStore

FORMAT = "sqeib-lineage-bundle/1"


def _bundle_hash(bundle: dict) -> str:
    body = {k: v for k, v in bundle.items() if k != "bundle_hash"}
    return hashlib.sha256(_canonical(body).encode("utf-8")).hexdigest()


def export_bundle(store: LineageStore,
                  keyring: Keyring | None = None) -> dict:
    """Full-history bundle from an endpoint's append-only store."""
    events = store.events()
    accepted = [e["packet"] for e in events if e["kind"] == "accepted"]
    bundle = {
        "format": FORMAT,
        "endpoint": store.endpoint,
        "head": accepted[-1]["hash"] if accepted else GENESIS,
        "counts": {
            "emitted": sum(1 for e in events if e["kind"] == "emitted"),
            "accepted": len(accepted),
            "rejected": sum(1 for e in events if e["kind"] == "rejected"),
        },
        # Public meta only — fingerprints, never secrets.
        "identities": keyring.public_meta() if keyring else [],
        "events": events,
    }
    bundle["bundle_hash"] = _bundle_hash(bundle)
    return bundle


def verify_bundle(bundle: dict,
                  keyring: Keyring | None = None) -> tuple[bool, list[str]]:
    """Offline verification from the bundle alone. Never raises.

    Returns (ok, report_lines). Fails closed: any inconsistency,
    tampering, or unverifiable signature is a failure with a reason.
    """
    report: list[str] = []
    if not isinstance(bundle, dict) or bundle.get("format") != FORMAT:
        return False, ["FAIL format: not a sqeib-lineage-bundle/1"]
    if bundle.get("bundle_hash") != _bundle_hash(bundle):
        return False, ["FAIL bundle_hash: bundle contents were altered "
                       "after export"]
    events = bundle.get("events")
    if not isinstance(events, list):
        return False, ["FAIL events: not a list"]

    counts = {"emitted": 0, "accepted": 0, "rejected": 0}
    expected_head = GENESIS
    signed = legacy = 0
    for i, event in enumerate(events):
        if not isinstance(event, dict) or event.get("kind") not in counts \
                or not isinstance(event.get("packet"), dict):
            return False, report + [f"FAIL event {i}: malformed"]
        kind, packet = event["kind"], event["packet"]
        counts[kind] += 1
        if kind == "rejected" and not event.get("reason"):
            return False, report + [f"FAIL event {i}: rejection without reason"]
        if kind != "accepted":
            continue
        if packet.get("hash") != packet_hash(packet):
            return False, report + [
                f"FAIL event {i}: accepted packet hash does not recompute"]
        if packet.get("supersedes") != expected_head:
            return False, report + [
                f"FAIL event {i}: lineage break, supersedes "
                f"{packet.get('supersedes')!r} != {expected_head!r}"]
        expected_head = packet["hash"]
        if "sig" in packet:
            signed += 1
            if keyring is None:
                return False, report + [
                    "FAIL signatures: bundle has signed packets but no "
                    "keyring supplied — refusing to skip verification "
                    "(HMAC verification needs the shared secret)"]
            ok, reason = keyring.verify(packet)
            if not ok:
                # Revoked-since-acceptance is flagged history, not
                # bundle failure; anything else is tampering/forgery.
                if "revoked" in reason:
                    report.append(
                        f"note event {i}: signed by since-revoked key "
                        f"{packet['sig'].get('key_id')} (history stands)")
                else:
                    return False, report + [
                        f"FAIL event {i}: signature {reason}"]
        else:
            legacy += 1

    if bundle.get("head") != expected_head:
        return False, report + [
            f"FAIL head: bundle head {bundle.get('head')!r} != "
            f"chain head {expected_head!r}"]
    if bundle.get("counts") != counts:
        return False, report + [
            f"FAIL counts: bundle {bundle.get('counts')} != actual {counts}"]
    report.append(
        f"OK bundle verified: endpoint={bundle.get('endpoint')} "
        f"accepted={counts['accepted']} (signed={signed}, "
        f"legacy_unsigned={legacy}) rejected={counts['rejected']} "
        f"emitted={counts['emitted']} head={expected_head[:16]}")
    return True, report


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(prog="sqeib.export")
    sub = ap.add_subparsers(dest="cmd", required=True)
    ex = sub.add_parser("export")
    ex.add_argument("--db", required=True)
    ex.add_argument("--endpoint", required=True)
    ex.add_argument("--out", required=True)
    vf = sub.add_parser("verify")
    vf.add_argument("bundle")
    vf.add_argument("--keyring")
    args = ap.parse_args(argv)

    if args.cmd == "export":
        store = LineageStore(args.db, args.endpoint)
        bundle = export_bundle(store)
        store.close()
        Path(args.out).write_text(
            json.dumps(bundle, ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8")
        print(f"exported {args.endpoint}: {bundle['counts']} "
              f"head={bundle['head'][:16]} -> {args.out}")
        return 0
    bundle = json.loads(Path(args.bundle).read_text(encoding="utf-8"))
    keyring = Keyring.load(args.keyring) if args.keyring else None
    ok, report = verify_bundle(bundle, keyring)
    for line in report:
        print(line)
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
