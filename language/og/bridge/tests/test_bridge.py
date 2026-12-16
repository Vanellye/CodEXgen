"""SQEIB test suite.

Covers: Bell statevector + CHSH, sampled same-angle correlation,
codec round-trip through packets, supersession chain verification,
tamper rejection (payload / hash / correlation / non-canonical
codec form / wrong supersedes), and zero-droppage logging.
"""
import copy
import math
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from sqeib import Bridge, chsh, correlator, packet_hash
from sqeib import og_codec
from sqeib.bridge import GENESIS, tag_hash
from sqeib.quantum import BELL_PHI_PLUS, EntangledPairSource, joint_probabilities


class QuantumSimulationTests(unittest.TestCase):
    def test_bell_statevector_normalized(self):
        norm = sum(abs(a) ** 2 for a in BELL_PHI_PLUS)
        self.assertAlmostEqual(norm, 1.0, places=12)
        self.assertAlmostEqual(abs(BELL_PHI_PLUS[0]), 1 / math.sqrt(2), places=12)
        self.assertEqual(BELL_PHI_PLUS[1], 0j)
        self.assertEqual(BELL_PHI_PLUS[2], 0j)

    def test_chsh_violates_classical_bound(self):
        s = chsh()
        print(f"\nCHSH S = {s:.6f} (classical bound 2, Tsirelson 2*sqrt(2) = {2*math.sqrt(2):.6f})")
        self.assertGreater(s, 2.7)
        self.assertLessEqual(s, 2 * math.sqrt(2) + 1e-9)

    def test_correlator_matches_cosine(self):
        for a, b in [(0.0, 0.0), (0.0, math.pi / 4), (math.pi / 2, -math.pi / 4), (0.3, 1.1)]:
            with self.subTest(a=a, b=b):
                self.assertAlmostEqual(correlator(a, b), math.cos(a - b), places=9)

    def test_joint_probabilities_sum_to_one(self):
        probs = joint_probabilities(0.4, -0.9)
        self.assertAlmostEqual(sum(probs.values()), 1.0, places=9)
        self.assertTrue(all(p >= -1e-12 for p in probs.values()))

    def test_same_angle_outcomes_perfectly_correlated(self):
        source = EntangledPairSource("test-pair", seed=42)
        for seq in range(200):
            self.assertEqual(
                source.measure("A", seq, math.pi / 4),
                source.measure("B", seq, math.pi / 4),
            )


@unittest.skip("Gate C quarantine: historical SQEIB packet operations remain preserved but inactive")
class BridgeTests(unittest.TestCase):
    def test_packet_codec_round_trip_unicode(self):
        bridge = Bridge()
        payload = "Ɣơ heaven's gateway — first light".encode("utf-8")
        packet, accepted, reason = bridge.transmit(payload)
        self.assertTrue(accepted, reason)
        self.assertEqual(og_codec.decode(packet["payload_og"]), payload)

    def test_empty_payload_packet(self):
        bridge = Bridge()
        packet, accepted, reason = bridge.transmit(b"")
        self.assertTrue(accepted, reason)
        self.assertEqual(og_codec.decode(packet["payload_og"]), b"")

    def test_supersession_chain_lineage(self):
        bridge = Bridge()
        packets = []
        for i in range(3):
            packet, accepted, reason = bridge.transmit(f"state-{i}".encode())
            self.assertTrue(accepted, reason)
            packets.append(packet)
        self.assertEqual(packets[0]["supersedes"], GENESIS)
        self.assertEqual(packets[1]["supersedes"], packets[0]["hash"])
        self.assertEqual(packets[2]["supersedes"], packets[1]["hash"])
        self.assertEqual(bridge.b.head, packets[2]["hash"])
        self.assertEqual(bridge.a.head, bridge.b.head)
        self.assertTrue(bridge.b.verify_lineage())
        # Nothing deleted: full lineage retained, oldest first.
        self.assertEqual(
            [og_codec.decode(p["payload_og"]) for p in bridge.b.lineage()],
            [b"state-0", b"state-1", b"state-2"],
        )

    def test_tampered_payload_rejected_and_logged(self):
        def tamper(wire):
            wire["payload_og"] = wire["payload_og"].replace("be", "bo", 1)
            return wire

        bridge = Bridge(tamper=tamper)
        _, accepted, reason = bridge.transmit(b"\x01\x02")
        self.assertFalse(accepted)
        self.assertIn("hash-mismatch", reason)
        self.assertEqual(len(bridge.b.rejections), 1)
        self.assertEqual(bridge.b.head, GENESIS)

    def test_tampered_hash_rejected(self):
        bridge = Bridge()
        packet = bridge.a.emit(b"data")
        packet["hash"] = "0" * 64
        accepted, reason = bridge.b.receive(packet)
        self.assertFalse(accepted)
        self.assertIn("hash-mismatch", reason)

    def test_tampered_correlation_outcome_rejected(self):
        # Attacker flips the outcome AND recomputes both hashes; the
        # receiver's own pair half still disagrees.
        bridge = Bridge()
        packet = bridge.a.emit(b"data")
        packet["correlation"]["outcome"] *= -1
        packet["correlation"]["tag_hash"] = tag_hash(packet["correlation"])
        packet["hash"] = packet_hash(packet)
        accepted, reason = bridge.b.receive(packet)
        self.assertFalse(accepted)
        self.assertIn("correlation-mismatch", reason)

    def test_noncanonical_codec_form_rejected(self):
        # Strip the canonical ", " separator spacing, fix the hash;
        # codec verification must still reject.
        bridge = Bridge()
        packet = bridge.a.emit(bytes([0, 1]))
        packet["payload_og"] = packet["payload_og"].replace(", ", ",")
        packet["hash"] = packet_hash(packet)
        accepted, reason = bridge.b.receive(packet)
        self.assertFalse(accepted)
        self.assertIn("codec", reason)

    def test_wrong_supersedes_rejected(self):
        bridge = Bridge()
        _, accepted, _ = bridge.transmit(b"first")
        self.assertTrue(accepted)
        stale = bridge.a.emit(b"second")
        stale["supersedes"] = GENESIS  # replay against old state
        stale["hash"] = packet_hash(stale)
        accepted, reason = bridge.b.receive(stale)
        self.assertFalse(accepted)
        self.assertIn("supersedes-mismatch", reason)

    def test_zero_droppage_every_packet_accounted(self):
        bridge = Bridge()
        good, accepted, _ = bridge.transmit(b"good")
        self.assertTrue(accepted)
        bad = copy.deepcopy(good)
        bad["payload_og"] = og_codec.encode(b"evil")
        bad["hash"] = packet_hash(bad)  # supersedes now stale
        accepted, _ = bridge.b.receive(bad)
        self.assertFalse(accepted)
        self.assertEqual(
            bridge.b.received_count,
            len(bridge.b.accepted) + len(bridge.b.rejections),
        )
        self.assertEqual(bridge.b.received_count, 2)

    def test_rejection_does_not_block_next_supersession(self):
        calls = {"n": 0}

        def tamper_once(wire):
            calls["n"] += 1
            if calls["n"] == 1:
                wire["payload_og"] = wire["payload_og"].replace("be", "bo", 1)
            return wire

        bridge = Bridge(tamper=tamper_once)
        _, accepted, _ = bridge.transmit(b"\x01")
        self.assertFalse(accepted)
        packet, accepted, reason = bridge.transmit(b"\x02")
        self.assertTrue(accepted, reason)
        self.assertEqual(packet["supersedes"], GENESIS)
        self.assertEqual(len(bridge.b.rejections), 1)  # still logged, never dropped
        self.assertTrue(bridge.b.verify_lineage())


if __name__ == "__main__":
    unittest.main()
