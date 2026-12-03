import unittest
from validate_registry import validate


class EvidenceRegistryTests(unittest.TestCase):
    def test_registry_and_hardware_boundary(self):
        report = validate()
        self.assertEqual(report["result"], "PASS")
        self.assertEqual(report["tracks"], 4)
        self.assertEqual(report["pathways"], 5)
        self.assertEqual(report["elements"], 6)

    def test_all_external_actuation_commands_are_prohibited(self):
        report = validate()
        self.assertEqual(report["hardware_commands_prohibited"], 5)


if __name__ == "__main__":
    unittest.main()
