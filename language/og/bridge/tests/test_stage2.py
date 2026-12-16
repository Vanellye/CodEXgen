"""SQEIB Stage 2 tests: durable append-only lineage, kill-restart
recovery, fuzz/property packet mutations, two-process socket demo.

Deterministic seeds throughout. Fuzz mutation count is printed.
"""
import copy
import random
import signal
import sqlite3
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from sqeib import Bridge, og_codec, packet_hash
from sqeib.bridge import GENESIS, tag_hash
from sqeib.store import DurableBridge, LineageStore, StoreCorrupt

ROOT = Path(__file__).resolve().parents[1]


@unittest.skip("Gate C quarantine: historical SQEIB durable/network operations remain preserved but inactive")
class DurableStoreTests(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp(prefix="sqeib-test-")

    def test_lineage_and_rejections_survive_reopen(self):
        bridge = DurableBridge(self.dir)
        bridge.transmit(b"one")
        bad = bridge.a.emit(b"two")
        bad["payload_og"] = og_codec.encode(b"evil")
        accepted, _ = bridge.b.receive(bad)
        self.assertFalse(accepted)
        bridge.transmit(b"two")
        head = bridge.b.head
        bridge.close()

        reopened = DurableBridge(self.dir)
        self.assertEqual(reopened.b.head, head)
        self.assertEqual(reopened.a.head, head)
        self.assertEqual(
            [og_codec.decode(p["payload_og"]) for p in reopened.b.lineage()],
            [b"one", b"two"])
        self.assertEqual(len(reopened.b.rejections), 1)
        self.assertTrue(reopened.b.verify_lineage())
        self.assertEqual(reopened.b.received_count,
                         len(reopened.b.accepted) + len(reopened.b.rejections))
        # Emit seq survived: next packet id/seq cannot collide.
        packet, accepted, reason = reopened.transmit(b"three")
        self.assertTrue(accepted, reason)
        reopened.close()

    def test_append_only_triggers_block_update_and_delete(self):
        bridge = DurableBridge(self.dir)
        bridge.transmit(b"one")
        bridge.close()
        db = sqlite3.connect(str(Path(self.dir) / "endpoint-B.db"))
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("UPDATE events SET reason='x'")
        with self.assertRaises(sqlite3.IntegrityError):
            db.execute("DELETE FROM events")
        db.close()

    def test_corrupt_on_disk_lineage_raises_not_repairs(self):
        bridge = DurableBridge(self.dir)
        bridge.transmit(b"one")
        bridge.transmit(b"two")
        bridge.close()
        # Attacker with raw file access drops the guard and rewrites
        # history; load must detect it, never silently repair.
        db = sqlite3.connect(str(Path(self.dir) / "endpoint-B.db"))
        db.execute("DROP TRIGGER events_no_update")
        db.execute("UPDATE events SET packet_json = replace(packet_json,"
                   " 'endpoint-A', 'endpoint-X') WHERE kind='accepted'")
        db.commit()
        db.close()
        with self.assertRaises(StoreCorrupt):
            DurableBridge(self.dir)

    def test_reconcile_after_crash_between_accept_and_record(self):
        bridge = DurableBridge(self.dir)
        packet = bridge.a.emit(b"one")
        accepted, _ = bridge.b.receive(packet)  # B accepts...
        self.assertTrue(accepted)
        bridge.close()  # ...A "crashes" before recording outcome
        reopened = DurableBridge(self.dir)
        self.assertEqual(reopened.reconciled, 1)
        self.assertEqual(reopened.a.head, reopened.b.head)
        packet, accepted, reason = reopened.transmit(b"two")
        self.assertTrue(accepted, reason)
        self.assertEqual(packet["supersedes"], reopened.b.accepted[0]["hash"])
        reopened.close()


@unittest.skip("Gate C quarantine: historical SQEIB durable/network operations remain preserved but inactive")
class KillRestartTests(unittest.TestCase):
    def test_sigkill_mid_sequence_zero_loss(self):
        db_dir = tempfile.mkdtemp(prefix="sqeib-kill-")
        total = 12
        worker = [sys.executable, str(ROOT / "tests" / "kill_worker.py"),
                  db_dir, str(total)]
        proc = subprocess.Popen(worker, stdout=subprocess.PIPE,
                                stderr=subprocess.STDOUT, text=True)
        seen = 0
        for line in proc.stdout:
            if line.startswith("TX "):
                seen += 1
                if seen >= 5:
                    break
        proc.send_signal(signal.SIGKILL)
        proc.wait(timeout=10)
        proc.stdout.close()
        self.assertEqual(proc.returncode, -signal.SIGKILL)

        # Restart: must resume from the true durable head and finish.
        result = subprocess.run(worker, capture_output=True, text=True,
                                timeout=60)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn(f"DONE accepted={total}", result.stdout)

        bridge = DurableBridge(db_dir)
        self.assertEqual(
            [og_codec.decode(p["payload_og"]) for p in bridge.b.lineage()],
            [f"state-{i}".encode() for i in range(total)])
        self.assertTrue(bridge.b.verify_lineage())
        self.assertEqual(bridge.a.head, bridge.b.head)
        self.assertEqual(bridge.b.received_count,
                         len(bridge.b.accepted) + len(bridge.b.rejections))
        bridge.close()
        print(f"\nkill-restart: SIGKILL after >=5 TX, resumed, "
              f"{total}/{total} packets, zero loss")


def _mutations(packet: dict, rng: random.Random):
    """Yield (name, mutated_packet) — every one must be rejected.

    Half the mutations also recompute tag/packet hashes (attacker
    who knows the format); acceptance must still be impossible.
    """
    def flip_hex(s):
        i = rng.randrange(len(s))
        return s[:i] + rng.choice("0123456789abcdef".replace(s[i], "0")) + s[i+1:]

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

    for rehash in (False, True):
        add("payload-other-valid-og",
            lambda p: p.update(payload_og=og_codec.encode(
                bytes(rng.randrange(256) for _ in range(rng.randrange(1, 8))))), rehash)
        add("payload-char-flip",
            lambda p: p.update(payload_og=p["payload_og"][:-1] + "x"
                               if p["payload_og"] else "x"), rehash)
        add("payload-noncanonical-spacing",
            lambda p: p.update(payload_og=p["payload_og"].replace(", ", ",")), rehash)
        add("payload-empty", lambda p: p.update(payload_og=""), rehash)
        add("supersedes-genesis", lambda p: p.update(supersedes=GENESIS), rehash)
        add("supersedes-random",
            lambda p: p.update(supersedes=flip_hex(p["supersedes"])
                               if len(p["supersedes"]) == 64 else "f" * 64), rehash)
        add("id-change", lambda p: p.update(id=flip_hex(p["id"])), rehash)
        add("from-change", lambda p: p.update(**{"from": "endpoint-X"}), rehash)
        add("outcome-flip",
            lambda p: p["correlation"].update(
                outcome=-p["correlation"]["outcome"]), rehash)
        add("seq-change",
            lambda p: p["correlation"].update(
                seq=p["correlation"]["seq"] + rng.randrange(1, 50)), rehash)
        add("angle-change",
            lambda p: p["correlation"].update(
                angle=p["correlation"]["angle"] + 0.37), rehash)
        add("pair-id-change",
            lambda p: p["correlation"].update(pair_id="other-pair"), rehash)
        add("extra-field", lambda p: p.update(extra="field"), rehash)
        add("missing-field", lambda p: p.pop("id"), rehash)
        add("missing-correlation", lambda p: p.pop("correlation"), rehash)
        add("outcome-string",
            lambda p: p["correlation"].update(outcome="1"), rehash)
        add("seq-string",
            lambda p: p["correlation"].update(seq="0"), rehash)
        add("seq-negative",
            lambda p: p["correlation"].update(seq=-1), rehash)
        add("angle-string",
            lambda p: p["correlation"].update(angle="pi/4"), rehash)
        add("payload-int", lambda p: p.update(payload_og=123), rehash)
        add("correlation-list", lambda p: p.update(correlation=[1, 2]), rehash)
    add("hash-flip", lambda p: p.update(hash=flip_hex(p["hash"])))
    add("tag-hash-flip",
        lambda p: p["correlation"].update(
            tag_hash=flip_hex(p["correlation"]["tag_hash"])))
    return cases


@unittest.skip("Gate C quarantine: historical SQEIB durable/network operations remain preserved but inactive")
class FuzzMutationTests(unittest.TestCase):
    def test_random_mutations_never_accepted_zero_droppage(self):
        rng = random.Random(20261212)
        bridge = Bridge()
        _, accepted, _ = bridge.transmit(b"genesis-state")
        self.assertTrue(accepted)
        total = 0
        rounds = 30
        for r in range(rounds):
            template = bridge.a.emit(
                bytes(rng.randrange(256) for _ in range(rng.randrange(2, 10))))
            for name, mutated in _mutations(template, rng):
                accepted, reason = bridge.b.receive(mutated)
                total += 1
                self.assertFalse(
                    accepted,
                    f"mutation {name} round {r} ACCEPTED: {mutated}")
            # The genuine packet still supersedes cleanly after fuzz.
            accepted, reason = bridge.b.receive(template)
            self.assertTrue(accepted, reason)
            bridge.a.accepted.append(template)
            bridge.a.head = template["hash"]
        self.assertEqual(bridge.b.received_count,
                         len(bridge.b.accepted) + len(bridge.b.rejections))
        self.assertEqual(len(bridge.b.rejections), total)
        self.assertTrue(bridge.b.verify_lineage())
        print(f"\nfuzz: {total} mutated packets over {rounds} rounds, "
              f"0 accepted, {total} rejected+logged, zero-droppage holds")


@unittest.skip("Gate C quarantine: historical SQEIB durable/network operations remain preserved but inactive")
class SocketDemoTests(unittest.TestCase):
    def test_two_process_socket_demo(self):
        db_dir = tempfile.mkdtemp(prefix="sqeib-demo-")
        result = subprocess.run(
            [sys.executable, str(ROOT / "demo" / "two_process_demo.py"), db_dir],
            capture_output=True, text=True, timeout=90)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("DEMO-OK", result.stdout)
        self.assertIn("TAMPERED", result.stdout)
        # Durable: rerunning against the same stores also succeeds
        # and extends the same lineage.
        again = subprocess.run(
            [sys.executable, str(ROOT / "demo" / "two_process_demo.py"), db_dir],
            capture_output=True, text=True, timeout=90)
        self.assertEqual(again.returncode, 0, again.stdout + again.stderr)
        self.assertIn("DEMO-OK", again.stdout)


if __name__ == "__main__":
    unittest.main()
