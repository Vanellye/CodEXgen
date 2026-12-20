import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "python"))
from yoro_positive_possibility import encode_exchange, decode_exchange, interpret_semantic_state, validate_exchange_vectors

class PositivePossibilityTests(unittest.TestCase):
    def test_shared_vectors(self):
        self.assertEqual(validate_exchange_vectors(ROOT / "test-vectors" / "yoro-positive-possibility-v1.tsv"), 5)

    def test_all_bytes_and_immutability(self):
        source = bytes(range(256))
        before = source[:]
        self.assertEqual(decode_exchange(encode_exchange(source)), source)
        self.assertEqual(source, before)

    def test_provenance_tampering_rejected(self):
        from dataclasses import replace
        exchange = encode_exchange(bytes([0, 1]))
        record = replace(exchange.possibilities[0], byte_offset=1)
        forged = replace(exchange, possibilities=(record,))
        with self.assertRaises(ValueError):
            decode_exchange(forged)

    def test_positive_semantics_preserve_raw_values(self):
        self.assertEqual(interpret_semantic_state({"kind": "signed", "value": -7})["raw_value"], -7)
        self.assertEqual(interpret_semantic_state({"kind": "signed", "value": -7})["positive_role"], "boundary-signal")
        self.assertEqual(interpret_semantic_state({"kind": "signed", "value": 0})["positive_role"], "origin-reference")
        self.assertEqual(interpret_semantic_state({"kind": "null"})["positive_role"], "explicit-absence")
        self.assertEqual(interpret_semantic_state({"kind": "void"})["positive_role"], "intentional-no-return")
        self.assertEqual(interpret_semantic_state({"kind": "gap", "capacity": 3})["positive_role"], "reserved-capacity")
        self.assertEqual(interpret_semantic_state({"kind": "missing"})["positive_role"], "unresolved-input")
        self.assertEqual(interpret_semantic_state({"kind": "bytes", "value": b""})["positive_role"], "preserved-empty-content")

if __name__ == "__main__":
    unittest.main()
