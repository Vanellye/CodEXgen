"""Additional profile-level conformance tests for Ɣơ/2 reversible stars."""
import unittest

from language.og.reference.star_reversible import (
    PREFIX,
    decode_bytes,
    decode_text,
    encode_bytes,
    encode_text,
)


class StarProfileConformanceTests(unittest.TestCase):
    def test_known_byte_has_exact_msb_first_encoding(self):
        self.assertEqual(encode_bytes(bytes.fromhex("41")), "Ɣơ/2:☆k☆☆☆☆☆k")

    def test_byte_groups_are_separated_and_preserved(self):
        source = bytes.fromhex("4100")
        expected = "Ɣơ/2:☆k☆☆☆☆☆k.☆☆☆☆☆☆☆☆"
        self.assertEqual(encode_bytes(source), expected)
        self.assertEqual(decode_bytes(expected), source)

    def test_empty_payload_is_prefix_only(self):
        self.assertEqual(encode_bytes(b""), PREFIX)
        self.assertEqual(decode_bytes(PREFIX), b"")

    def test_rejects_leading_trailing_and_repeated_group_separators(self):
        valid_group = "☆k☆☆☆☆☆k"
        for payload in (
            "." + valid_group,
            valid_group + ".",
            valid_group + ".." + valid_group,
        ):
            with self.subTest(payload=payload):
                with self.assertRaises(ValueError):
                    decode_bytes(PREFIX + payload)

    def test_rejects_unknown_symbols(self):
        with self.assertRaises(ValueError):
            decode_bytes(PREFIX + "☆k☆☆☆☆☆x")

    def test_rejects_missing_byte_separator(self):
        two_groups_without_separator = "☆k☆☆☆☆☆k" * 2
        with self.assertRaises(ValueError):
            decode_bytes(PREFIX + two_groups_without_separator)

    def test_utf8_text_helpers_round_trip(self):
        source = "Yoro Ɣơ — 星"
        self.assertEqual(decode_text(encode_text(source)), source)

    def test_invalid_utf8_is_not_silently_repaired(self):
        invalid_utf8 = encode_bytes(b"\xff")
        with self.assertRaises(UnicodeDecodeError):
            decode_text(invalid_utf8)


if __name__ == "__main__":
    unittest.main()
