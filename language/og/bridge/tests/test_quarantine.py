from __future__ import annotations
import sys
import tempfile
import unittest
from pathlib import Path

BRIDGE_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(BRIDGE_ROOT))
from sqeib.quarantine import GATE_C_QUARANTINE, GateCQuarantined
from sqeib.bridge import Bridge, Endpoint, ClassicalChannel
from sqeib.quantum import EntangledPairSource
from sqeib.store import DurableBridge, DurableEndpoint, LineageStore
from demo.endpoint_node import run_client, run_server

class GateCQuarantineTests(unittest.TestCase):
    def test_quarantine_is_frozen(self):
        self.assertTrue(GATE_C_QUARANTINE["frozen"])
        self.assertEqual(GATE_C_QUARANTINE["mode"], "DENY_ALL_NETWORK_HANDSHAKES")
        self.assertIn("peer-sync-handshake", GATE_C_QUARANTINE["blocked_surfaces"])

    def test_server_fails_before_creating_database_or_socket(self):
        with tempfile.TemporaryDirectory() as tmp:
            target = Path(tmp) / "should-not-exist"
            with self.assertRaises(GateCQuarantined):
                run_server(target)
            self.assertFalse(target.exists())

    def test_client_fails_before_creating_database_or_connecting(self):
        with tempfile.TemporaryDirectory() as tmp:
            target = Path(tmp) / "should-not-exist"
            with self.assertRaises(GateCQuarantined):
                run_client(target, 1)
            self.assertFalse(target.exists())

    def test_direct_bridge_construction_is_blocked(self):
        with self.assertRaises(GateCQuarantined):
            Bridge()

    def test_direct_bridge_transmission_is_blocked(self):
        bridge = Bridge.__new__(Bridge)
        with self.assertRaises(GateCQuarantined):
            bridge.transmit(b"must-not-transmit")

    def test_endpoint_packet_emission_and_receipt_are_blocked(self):
        endpoint = Endpoint("endpoint-A", "A", EntangledPairSource("quarantine-test", seed=1))
        with self.assertRaises(GateCQuarantined):
            endpoint.emit(b"must-not-emit")
        with self.assertRaises(GateCQuarantined):
            endpoint.receive({})

    def test_classical_channel_send_is_blocked(self):
        with self.assertRaises(GateCQuarantined):
            ClassicalChannel().send({"test": True})

    def test_lineage_store_blocks_before_database_creation(self):
        with tempfile.TemporaryDirectory() as tmp:
            target = Path(tmp) / "must-not-create.db"
            with self.assertRaises(GateCQuarantined):
                LineageStore(target, "endpoint-A")
            self.assertFalse(target.exists())

    def test_durable_endpoint_blocks_before_store_use(self):
        with self.assertRaises(GateCQuarantined):
            DurableEndpoint("endpoint-A", "A", EntangledPairSource("quarantine-test", seed=1), object())

    def test_durable_bridge_blocks_before_directory_creation(self):
        with tempfile.TemporaryDirectory() as tmp:
            target = Path(tmp) / "must-not-create"
            with self.assertRaises(GateCQuarantined):
                DurableBridge(target)
            self.assertFalse(target.exists())

if __name__ == "__main__":
    unittest.main()
