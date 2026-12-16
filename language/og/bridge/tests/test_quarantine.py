import tempfile
import unittest
from pathlib import Path

from sqeib import Bridge
from sqeib.quarantine import GATE_C_QUARANTINE, GateCQuarantined
from sqeib.store import DurableBridge

class GateCQuarantineTests(unittest.TestCase):
    def test_policy_is_frozen_and_blocks_bridge_operations(self):
        self.assertTrue(GATE_C_QUARANTINE["frozen"])
        self.assertIn("peer-sync-handshake", GATE_C_QUARANTINE["blocked_surfaces"])
        with self.assertRaises(GateCQuarantined):
            Bridge().transmit(b"must-not-send")

    def test_durable_bridge_stops_before_database_creation(self):
        with tempfile.TemporaryDirectory() as tmp:
            target = Path(tmp) / "must-not-be-created"
            with self.assertRaises(GateCQuarantined):
                DurableBridge(target)
            self.assertFalse(target.exists())

if __name__ == "__main__":
    unittest.main()
