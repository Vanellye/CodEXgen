from __future__ import annotations
import sys
import tempfile
import unittest
from pathlib import Path

BRIDGE_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(BRIDGE_ROOT))
from sqeib.quarantine import GATE_C_QUARANTINE, GateCQuarantined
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

if __name__ == "__main__":
    unittest.main()
