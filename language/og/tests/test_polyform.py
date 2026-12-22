import unittest
from dataclasses import replace

from language.og.runtime.polyform import (
    PolyformError, flip_bits, intertwine, permute, restore, reverse,
)


class PolyformTests(unittest.TestCase):
    KEY = b"yoro-test-key-material-at-least-32-bytes"

    def test_permutation_and_anagram_restore_exact_source(self):
        source = b"YORO-EXCHANGE"
        order = tuple(reversed(range(len(source))))
        self.assertEqual(restore(permute(source, order)), source)

    def test_reverse_is_reversible(self):
        source = bytes(range(256))
        self.assertEqual(restore(reverse(source)), source)

    def test_bit_flip_is_an_involution(self):
        source = b"\x00\x01\x7f\xff"
        form = flip_bits(source)
        self.assertEqual(restore(form), source)
        self.assertEqual(bytes(byte ^ 0xff for byte in form.payload), source)

    def test_intertwined_strands_restore_independently(self):
        strands = (b"alpha", b"beta", b"gamma")
        forms = intertwine(strands)
        self.assertEqual(tuple(restore(form) for form in forms), strands)

    def test_invalid_permutation_rejected(self):
        with self.assertRaises(PolyformError):
            permute(b"abc", (0, 0, 2))

    def test_tampering_detected_by_source_digest(self):
        form = reverse(b"integrity")
        altered = replace(form, payload=b"xxxxxxxxx")
        with self.assertRaises(PolyformError):
            restore(altered)

    def test_hmac_detects_tampering(self):
        form = reverse(b"authenticated", key=self.KEY)
        self.assertEqual(restore(form, key=self.KEY), b"authenticated")
        altered = replace(form, payload=b"X" + form.payload[1:])
        with self.assertRaises(PolyformError):
            restore(altered, key=self.KEY)

    def test_authenticated_form_requires_key(self):
        form = reverse(b"private", key=self.KEY)
        with self.assertRaises(PolyformError):
            restore(form)

    def test_wrong_key_rejected(self):
        form = reverse(b"private", key=self.KEY)
        with self.assertRaises(PolyformError):
            restore(form, key=b"wrong-key-material-is-also-32-bytes!!")


if __name__ == "__main__":
    unittest.main()
