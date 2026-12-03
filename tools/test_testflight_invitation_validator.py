#!/usr/bin/env python3
"""Executable regression tests for validate_testflight_invitation.py.

All fixtures are synthetic and non-routable. These tests never create,
send, or redeem TestFlight invitations.
"""
from __future__ import annotations

import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

VALID = {
    "state": "TESTFLIGHT_AVAILABLE_EXTERNAL",
    "app_id": "APPLE_APP_ID_FIXTURE",
    "bundle_id": "com.vanellye.eria.ios",
    "build_id": "APPLE_BUILD_ID_FIXTURE",
    "source_url": "https://appstoreconnect.apple.com/apps/APPLE_APP_ID_FIXTURE/testflight",
    "public_link": "https://testflight.apple.com/join/APPLE_LINK_FIXTURE",
}


class InvitationValidatorTests(unittest.TestCase):
    def run_validator(self, record: dict) -> tuple[subprocess.CompletedProcess[str], dict]:
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "record.json"
            path.write_text(json.dumps(record), encoding="utf-8")
            result = subprocess.run(
                [sys.executable, str(Path(__file__).with_name("validate_testflight_invitation.py")),
                 "--record", str(path)],
                text=True, capture_output=True, check=False,
            )
            try:
                payload = json.loads(result.stdout)
            except json.JSONDecodeError as exc:
                self.fail(f"validator did not emit JSON: {exc}; stderr={result.stderr}")
            return result, payload

    def test_available_external_record_exposes_supplied_apple_link(self) -> None:
        result, payload = self.run_validator(VALID)
        self.assertEqual(result.returncode, 0)
        self.assertTrue(payload["issued_by_apple"])
        self.assertEqual(payload["public_link"], VALID["public_link"])

    def test_processing_record_does_not_expose_link(self) -> None:
        record = {**VALID, "state": "BUILD_PROCESSING"}
        result, payload = self.run_validator(record)
        self.assertEqual(result.returncode, 1)
        self.assertFalse(payload["issued_by_apple"])
        self.assertIsNone(payload["public_link"])

    def test_invitation_sent_is_not_equivalent_to_available(self) -> None:
        record = {**VALID, "state": "INVITATION_SENT"}
        result, payload = self.run_validator(record)
        self.assertEqual(result.returncode, 1)
        self.assertFalse(payload["issued_by_apple"])

    def test_wrong_bundle_is_blocked(self) -> None:
        result, payload = self.run_validator({**VALID, "bundle_id": "com.example.wrong"})
        self.assertEqual(result.returncode, 1)
        self.assertIn("Bundle identifier does not match the ERIA app.", payload["issues"])

    def test_untrusted_provenance_is_blocked(self) -> None:
        result, payload = self.run_validator({**VALID, "source_url": "https://example.invalid/testflight"})
        self.assertEqual(result.returncode, 1)
        self.assertIsNone(payload["public_link"])

    def test_malformed_public_link_is_blocked(self) -> None:
        result, payload = self.run_validator({**VALID, "public_link": "https://example.invalid/join/fake"})
        self.assertEqual(result.returncode, 1)
        self.assertFalse(payload["public_link_validation"]["valid_shape"])

    def test_unknown_state_is_blocked(self) -> None:
        result, payload = self.run_validator({**VALID, "state": "PUBLISHED_BY_MAGIC"})
        self.assertEqual(result.returncode, 1)
        self.assertIn("Unknown lifecycle state.", payload["issues"])

    def test_missing_apple_build_id_is_blocked(self) -> None:
        record = dict(VALID)
        record.pop("build_id")
        result, payload = self.run_validator(record)
        self.assertEqual(result.returncode, 1)
        self.assertIn("Missing Apple build resource ID.", payload["issues"])


if __name__ == "__main__":
    unittest.main(verbosity=2)
