import tempfile
import unittest
import sys
from unittest.mock import patch
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from demo.endpoint_node import main as endpoint_node_main

from sqeib import Bridge
from sqeib.quarantine import GATE_C_QUARANTINE, GateCQuarantined
from sqeib.store import DurableBridge

class GateCQuarantineTests(unittest.TestCase):
    def test_policy_is_frozen_and_blocks_bridge_operations(self):
        self.assertTrue(GATE_C_QUARANTINE["frozen"])
        self.assertIn("peer-sync-handshake", GATE_C_QUARANTINE["blocked_surfaces"])
        with self.assertRaises(GateCQuarantined):
            Bridge().transmit(b"must-not-send")

    def test_endpoint_cli_stops_before_creating_database_directory(self):
        with tempfile.TemporaryDirectory() as tmp:
            target = Path(tmp) / "endpoint-must-not-be-created"
            with patch.object(sys, "argv", ["endpoint_node.py", "server", "--db-dir", str(target)]):
                with self.assertRaises(GateCQuarantined):
                    endpoint_node_main()
            self.assertFalse(target.exists())

    def test_durable_bridge_stops_before_database_creation(self):
        with tempfile.TemporaryDirectory() as tmp:
            target = Path(tmp) / "must-not-be-created"
            with self.assertRaises(GateCQuarantined):
                DurableBridge(target)
            self.assertFalse(target.exists())

if __name__ == "__main__":
    unittest.main()
