"""SQEIB Stage 3 tests: identity, HMAC-SHA256 packet signing,
rotation/revocation, legacy-unsigned handling, lineage export +
standalone bundle verification, signature fuzz.

Crypto honesty: HMAC-SHA256 symmetric authentication (no
cryptography/nacl in this environment; Ed25519 not stdlib).
Deterministic where it matters; keys are random per run and never
leave temp dirs.
"""
import copy
import json
import os
import random
import stat
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from sqeib import (Bridge, Identity, IdentityError, Keyring,
                   export_bundle, generate_identity, packet_hash,
                   verify_bundle)
from sqeib.bridge import tag_hash
from sqeib.store import DurableBridge

ROOT = Path(__file__).resolve().parents[1]


def signed_bridge():
    return Bridge(identity_a=generate_identity("endpoint-A"),
                  identity_b=generate_identity("endpoint-B"))


@unittest.skip("Gate C quarantine: historical SQEIB identity/transmission operations remain preserved but inactive")
class IdentityTests(unittest.TestCase):
    def test_key_file_0600_roundtrip_and_perms_refusal(self):
        d = tempfile.mkdtemp(prefix="sqeib-id-")
        ident = generate_identity("endpoint-A")
        path = Path(d) / "endpoint-A.key"
        ident.save(path)
        self.assertEqual(stat.S_IMODE(path.stat().st_mode), 0o600)
        loaded = Identity.load(path)
        self.assertEqual(loaded.key_id, ident.key_id)
        self.assertEqual(loaded.fingerprint, ident.fingerprint)
        # Secret never in repr or public meta.
        self.assertNotIn(ident.secret.hex(), repr(ident))
        self.assertNotIn(ident.secret.hex(),
                         json.dumps(ident.public_meta()))
        os.chmod(path, 0o644)
        with self.assertRaises(IdentityError):
            Identity.load(path)


@unittest.skip("Gate C quarantine: historical SQEIB identity/transmission operations remain preserved but inactive")
class SigningTests(unittest.TestCase):
    def test_signed_roundtrip_all_four_checks(self):
        bridge = signed_bridge()
        packet, accepted, reason = bridge.transmit(b"signed state")
        self.assertTrue(accepted, reason)
        self.assertEqual(packet["sig"]["alg"], "hmac-sha256")
        self.assertEqual(packet["sig"]["key_id"],
                         bridge.a.identity.key_id)
        audit = bridge.b.verify_signatures()
        self.assertEqual(audit["signed_ok"], 1)
        self.assertEqual(audit["legacy_unsigned"], 0)

    def test_unsigned_packet_rejected_by_signing_endpoint(self):
        signed = signed_bridge()
        _, accepted, _ = signed.transmit(b"one")
        self.assertTrue(accepted)
        # Legacy-style unsigned packet superseding the same head,
        # built by an unsigned endpoint sharing pair source + head.
        from sqeib.bridge import Endpoint
        legacy = Endpoint("endpoint-A", "A", signed.a.source)
        legacy.head = signed.b.head
        legacy._emit_seq = 99
        packet = legacy.emit(b"unsigned downgrade attempt")
        accepted, reason = signed.b.receive(packet)
        self.assertFalse(accepted)
        self.assertIn("unsigned-reject", reason)
        self.assertEqual(signed.b.received_count,
                         len(signed.b.accepted) + len(signed.b.rejections))

    def test_wrong_key_forgery_rejected(self):
        bridge = signed_bridge()
        _, accepted, _ = bridge.transmit(b"one")
        self.assertTrue(accepted)
        attacker = generate_identity("endpoint-A")  # same name, own secret
        from sqeib.bridge import Endpoint
        evil = Endpoint("endpoint-A", "A", bridge.a.source,
                        identity=attacker)
        evil.head = bridge.b.head
        evil._emit_seq = 50
        packet = evil.emit(b"forged state")
        accepted, reason = bridge.b.receive(packet)
        self.assertFalse(accepted)
        self.assertIn("signature-unknown-key", reason)

    def test_transplanted_signature_rejected(self):
        bridge = signed_bridge()
        p1, accepted, _ = bridge.transmit(b"one")
        self.assertTrue(accepted)
        p2 = bridge.a.emit(b"two")
        p2["sig"] = copy.deepcopy(p1["sig"])  # transplant
        p2["hash"] = packet_hash(p2)          # attacker rehashes
        accepted, reason = bridge.b.receive(p2)
        self.assertFalse(accepted)
        self.assertIn("signature-mismatch", reason)

    def test_rotation_and_revoked_key_rejection(self):
        bridge = signed_bridge()
        old = bridge.a.identity
        _, accepted, _ = bridge.transmit(b"one")
        self.assertTrue(accepted)
        # Rotate A: new secret; B's keyring learns it, old verify-only.
        new = old.rotate()
        bridge.a.identity = new
        bridge.b.keyring.add_identity(new)
        bridge.a.keyring.add_identity(new)
        _, accepted, reason = bridge.transmit(b"two")
        self.assertTrue(accepted, reason)
        # Revoke the old key: a packet signed with it now rejects
        # even though the MAC itself is valid.
        bridge.b.keyring.revoke(old.key_id)
        from sqeib.bridge import Endpoint
        stale = Endpoint("endpoint-A", "A", bridge.a.source, identity=old)
        stale.head = bridge.b.head
        stale._emit_seq = 77
        accepted, reason = bridge.b.receive(stale.emit(b"stale-key state"))
        self.assertFalse(accepted)
        self.assertIn("signature-revoked", reason)
        # History stands: the pre-revocation packet remains, flagged.
        audit = bridge.b.verify_signatures()
        self.assertEqual(audit["revoked_key"], 1)
        self.assertEqual(audit["signed_ok"], 1)
        self.assertTrue(bridge.b.verify_lineage())


@unittest.skip("Gate C quarantine: historical SQEIB identity/transmission operations remain preserved but inactive")
class LegacyStoreTests(unittest.TestCase):
    def test_legacy_unsigned_history_then_signed_supersession(self):
        d = tempfile.mkdtemp(prefix="sqeib-legacy-")
        bridge = DurableBridge(d)  # Stage 2: unsigned
        bridge.transmit(b"legacy one")
        bridge.transmit(b"legacy two")
        bridge.close()

        # Reopen as Stage 3 signing endpoints over the same stores.
        id_a, id_b = (generate_identity("endpoint-A"),
                      generate_identity("endpoint-B"))
        reopened = DurableBridge(d, identity_a=id_a, identity_b=id_b)
        audit = reopened.b.signature_audit
        self.assertEqual(audit["legacy_unsigned"], 2)
        self.assertEqual(audit["bad_mac"], 0)
        # Signed packet supersedes the legacy head; chain unbroken.
        packet, accepted, reason = reopened.transmit(b"signed three")
        self.assertTrue(accepted, reason)
        self.assertIn("sig", packet)
        self.assertTrue(reopened.b.verify_lineage())
        reopened.close()

        # And it all survives another reopen with signature audit.
        again = DurableBridge(d, identity_a=id_a, identity_b=id_b)
        self.assertEqual(again.b.signature_audit["legacy_unsigned"], 2)
        self.assertEqual(again.b.signature_audit["signed_ok"], 1)
        again.close()


@unittest.skip("Gate C quarantine: historical SQEIB identity/transmission operations remain preserved but inactive")
class ExportTests(unittest.TestCase):
    def _signed_durable(self):
        d = tempfile.mkdtemp(prefix="sqeib-export-")
        id_a, id_b = (generate_identity("endpoint-A"),
                      generate_identity("endpoint-B"))
        bridge = DurableBridge(d, identity_a=id_a, identity_b=id_b)
        bridge.transmit(b"one")
        bad = bridge.a.emit(b"two")
        bad["payload_og"] = bad["payload_og"][:-1] + "x"
        bridge.b.receive(bad)  # rejected + logged
        bridge.transmit(b"two")
        return d, bridge, id_a, id_b

    def test_export_verify_roundtrip_no_secrets(self):
        d, bridge, id_a, id_b = self._signed_durable()
        bundle = export_bundle(bridge.b.store, bridge.b.keyring)
        text = json.dumps(bundle, ensure_ascii=False)
        self.assertNotIn(id_a.secret.hex(), text)
        self.assertNotIn(id_b.secret.hex(), text)
        ok, report = verify_bundle(bundle, bridge.b.keyring)
        self.assertTrue(ok, report)
        # Signed bundle without keyring fails closed, never skips.
        ok, report = verify_bundle(bundle, None)
        self.assertFalse(ok)
        self.assertIn("no keyring", report[-1])
        bridge.close()

    def test_tampered_bundle_fails(self):
        d, bridge, id_a, id_b = self._signed_durable()
        bundle = export_bundle(bridge.b.store, bridge.b.keyring)
        ring = bridge.b.keyring
        # 1. Flip an accepted payload.
        t = copy.deepcopy(bundle)
        for e in t["events"]:
            if e["kind"] == "accepted":
                e["packet"]["payload_og"] += "x"
                break
        self.assertFalse(verify_bundle(t, ring)[0])
        # 2. Drop the rejection event (history editing).
        t = copy.deepcopy(bundle)
        t["events"] = [e for e in t["events"] if e["kind"] != "rejected"]
        self.assertFalse(verify_bundle(t, ring)[0])
        # 3. Rewrite a rejection reason.
        t = copy.deepcopy(bundle)
        for e in t["events"]:
            if e["kind"] == "rejected":
                e["reason"] = "nothing to see here"
        self.assertFalse(verify_bundle(t, ring)[0])
        # 4. Sophisticated: tamper + recompute bundle_hash + packet
        #    hash — signature check must still catch it.
        from sqeib.export import _bundle_hash
        t = copy.deepcopy(bundle)
        for e in t["events"]:
            if e["kind"] == "accepted":
                e["packet"]["payload_og"] = e["packet"]["payload_og"][:-1] + "a"
                e["packet"]["hash"] = packet_hash(e["packet"])
                break
        t["bundle_hash"] = _bundle_hash(t)
        ok, report = verify_bundle(t, ring)
        self.assertFalse(ok)
        bridge.close()

    def test_standalone_verifier_cli(self):
        d, bridge, id_a, id_b = self._signed_durable()
        bundle = export_bundle(bridge.b.store, bridge.b.keyring)
        bundle_path = Path(d) / "bundle.json"
        bundle_path.write_text(json.dumps(bundle, ensure_ascii=False),
                               encoding="utf-8")
        ring_path = Path(d) / "keyring.json"
        bridge.b.keyring.save(ring_path)
        self.assertEqual(stat.S_IMODE(ring_path.stat().st_mode), 0o600)
        bridge.close()
        env = dict(os.environ, PYTHONPATH=str(ROOT))
        ok_run = subprocess.run(
            [sys.executable, "-m", "sqeib.export", "verify",
             str(bundle_path), "--keyring", str(ring_path)],
            capture_output=True, text=True, timeout=60, env=env, cwd=ROOT)
        self.assertEqual(ok_run.returncode, 0, ok_run.stdout + ok_run.stderr)
        self.assertIn("OK bundle verified", ok_run.stdout)
        no_key = subprocess.run(
            [sys.executable, "-m", "sqeib.export", "verify",
             str(bundle_path)],
            capture_output=True, text=True, timeout=60, env=env, cwd=ROOT)
        self.assertEqual(no_key.returncode, 1)
        self.assertIn("FAIL signatures", no_key.stdout)


def _sig_mutations(packet, other_sig, rng):
    cases = []

    def add(name, mutate, rehash=False):
        p = copy.deepcopy(packet)
        mutate(p)
        if rehash:
            if isinstance(p.get("correlation"), dict):
                p["correlation"]["tag_hash"] = tag_hash(p["correlation"])
            p["hash"] = packet_hash(p)
        if p != packet:
            cases.append((name + ("+rehash" if rehash else ""), p))

    def flip(s):
        i = rng.randrange(len(s))
        return s[:i] + rng.choice("0123456789abcdef".replace(s[i], "0")) + s[i + 1:]

    for rehash in (False, True):
        add("mac-flip", lambda p: p["sig"].update(mac=flip(p["sig"]["mac"])), rehash)
        add("key-id-flip",
            lambda p: p["sig"].update(key_id=flip(p["sig"]["key_id"])), rehash)
        add("alg-change", lambda p: p["sig"].update(alg="ed25519"), rehash)
        add("alg-none", lambda p: p["sig"].update(alg="none"), rehash)
        add("sig-strip", lambda p: p.pop("sig"), rehash)
        add("sig-transplant", lambda p: p.update(sig=copy.deepcopy(other_sig)), rehash)
        add("sig-empty", lambda p: p.update(sig={}), rehash)
        add("sig-string", lambda p: p.update(sig="signed, trust me"), rehash)
        add("mac-empty", lambda p: p["sig"].update(mac=""), rehash)
        add("payload-swap-signed",
            lambda p: p.update(payload_og=p["payload_og"] + "a"), rehash)
        add("from-swap", lambda p: p.update(**{"from": "endpoint-B"}), rehash)
    return cases


@unittest.skip("Gate C quarantine: historical SQEIB identity/transmission operations remain preserved but inactive")
class SignatureFuzzTests(unittest.TestCase):
    def test_signature_mutations_never_accepted(self):
        rng = random.Random(20261212)
        bridge = signed_bridge()
        p1, accepted, _ = bridge.transmit(b"genesis-state")
        self.assertTrue(accepted)
        total = 0
        rounds = 20
        for r in range(rounds):
            template = bridge.a.emit(
                bytes(rng.randrange(256) for _ in range(rng.randrange(2, 10))))
            for name, mutated in _sig_mutations(template, p1["sig"], rng):
                accepted, reason = bridge.b.receive(mutated)
                total += 1
                self.assertFalse(
                    accepted, f"sig mutation {name} round {r} ACCEPTED")
            accepted, reason = bridge.b.receive(template)
            self.assertTrue(accepted, reason)
            bridge.a.accepted.append(template)
            bridge.a.head = template["hash"]
        self.assertEqual(bridge.b.received_count,
                         len(bridge.b.accepted) + len(bridge.b.rejections))
        self.assertTrue(bridge.b.verify_lineage())
        audit = bridge.b.verify_signatures()
        self.assertEqual(audit["bad_mac"], 0)
        print(f"\nsig-fuzz: {total} signature-mutated packets over "
              f"{rounds} rounds, 0 accepted, zero-droppage holds")


if __name__ == "__main__":
    unittest.main()
