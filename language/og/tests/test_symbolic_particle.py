import hashlib
import unittest

from language.og.python.symbolic_particle import decode_envelope, SymbolicParticleError
from language.og.reference.og_codec import encode as encode_og0
from language.og.python.yoro_star_codec import encode_bytes as encode_yoro2


def envelope(raw: bytes, profile: str = "Ɣơ/2", kind: str = "bytes"):
    if profile == "OG/0":
        encoded, version = encode_og0(raw), "0.1"
    else:
        encoded, version = encode_yoro2(raw), "2"
    return {
        "track": "symbolic-data",
        "unit_id": "unit:test-001",
        "format_id": profile,
        "format_version": version,
        "payload_kind": kind,
        "byte_length": len(raw),
        "encoded_payload": encoded,
        "integrity_digest": "sha256:" + hashlib.sha256(raw).hexdigest(),
        "provenance": {
            "source": "fixture:test",
            "created_at": "2026-12-12T00:00:00Z",
            "adapter": "python-test",
        },
    }


class SymbolicParticleTests(unittest.TestCase):
    def test_yoro2_round_trip_and_digest(self):
        raw = bytes.fromhex("00017fff80ff")
        self.assertEqual(decode_envelope(envelope(raw)), raw)

    def test_og0_round_trip_and_digest(self):
        raw = bytes.fromhex("0000000100007fff")
        self.assertEqual(decode_envelope(envelope(raw, "OG/0")), raw)

    def test_utf8_payload_is_checked(self):
        raw = "Ɣơ particle".encode("utf-8")
        self.assertEqual(decode_envelope(envelope(raw, kind="utf-8")), raw)
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(envelope(b"\xff", kind="utf-8"))

    def test_unknown_fields_rejected(self):
        value = envelope(b"\x00")
        value["extra"] = True
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(value)

    def test_wrong_track_rejected(self):
        value = envelope(b"\x00")
        value["track"] = "science-reference"
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(value)

    def test_unresolved_gamma_one_rejected(self):
        value = envelope(b"\x00")
        value["format_id"] = "Ɣơ/1"
        value["format_version"] = "1"
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(value)

    def test_wrong_profile_version_rejected(self):
        value = envelope(b"\x00")
        value["format_version"] = "1"
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(value)

    def test_length_mismatch_rejected(self):
        value = envelope(b"\x00")
        value["byte_length"] = 2
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(value)

    def test_digest_mismatch_rejected(self):
        value = envelope(b"\x00")
        value["integrity_digest"] = "sha256:" + "0" * 64
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(value)

    def test_missing_provenance_rejected(self):
        value = envelope(b"\x00")
        value["provenance"].pop("source")
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(value)

    def test_created_at_requires_timezone(self):
        value = envelope(bytes([0]))
        value["provenance"]["created_at"] = "2026-12-12T00:00:00"
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(value)

    def test_bool_is_not_accepted_as_byte_length(self):
        value = envelope(b"\x00")
        value["byte_length"] = True
        with self.assertRaises(SymbolicParticleError):
            decode_envelope(value)


if __name__ == "__main__":
    unittest.main()
