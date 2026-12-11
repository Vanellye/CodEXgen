"""Golden-vector conformance for the canonical OG/0 byte fixture."""
import json
import unittest
from pathlib import Path

from language.og.reference.og_codec import PROFILE, decode, encode


GOLDEN_PAYLOADS = {
    "": "empty",
    "00": "ba-ba-ba-ba",
    "01": "ba-ba-ba-be",
    "000001": "ba-ba-ba-ba, ba-ba-ba-ba, ba-ba-ba-be",
    "7fff80ff": (
        "be-ba-ba-bi, bi-ba-be-ba, be-ba-ba-bo, bi-ba-be-ba"
    ),
}


class OgGoldenFixtureTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        fixture_path = (
            Path(__file__).resolve().parents[1]
            / "fixtures"
            / "byte-vectors.json"
        )
        cls.fixture = json.loads(fixture_path.read_text(encoding="utf-8"))

    def test_fixture_declares_expected_profile(self):
        self.assertEqual(self.fixture["profile"], PROFILE)

    def test_every_fixture_vector_matches_canonical_document(self):
        vectors = self.fixture["vectors"]
        self.assertEqual({item["hex"] for item in vectors}, set(GOLDEN_PAYLOADS))

        for vector in vectors:
            with self.subTest(hex=vector["hex"]):
                raw = bytes.fromhex(vector["hex"])
                self.assertEqual(vector["bytes"], len(raw))

                expected = "\n".join(
                    (
                        "OG/0",
                        "kind:BYTES",
                        f"length:{len(raw)}",
                        f"payload:{GOLDEN_PAYLOADS[vector['hex']]}",
                        f"codec:{PROFILE}",
                    )
                )
                self.assertEqual(encode(raw), expected)
                self.assertEqual(decode(expected), raw)
                self.assertEqual(decode(encode(raw)), raw)


if __name__ == "__main__":
    unittest.main()
