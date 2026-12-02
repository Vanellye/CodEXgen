#!/usr/bin/env python3
"""Validate an Apple-issued ERIA TestFlight invitation evidence record.

This tool never generates invitation codes or public links. It validates
provenance and format and only exposes an invitation when the record claims
an Apple-read-back available state.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
from datetime import datetime, timezone
from pathlib import Path
from urllib.parse import urlparse

BUNDLE_ID = "com.vanellye.eria.ios"
ALLOWED_STATES = {
    "BUILD_UPLOADED", "BUILD_PROCESSING", "BUILD_READY",
    "BETA_REVIEW_PENDING", "BETA_REVIEW_APPROVED", "GROUP_ASSIGNED",
    "INVITATION_CREATED", "INVITATION_SENT", "PUBLIC_LINK_ACTIVE",
    "TESTFLIGHT_AVAILABLE_EXTERNAL", "TESTFLIGHT_AVAILABLE_INTERNAL", "BLOCKED",
}


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def validate_public_link(value: str) -> tuple[bool, str]:
    parsed = urlparse(value)
    valid = (
        parsed.scheme == "https"
        and parsed.hostname == "testflight.apple.com"
        and parsed.path.startswith("/join/")
        and len(parsed.path.split("/")) >= 3
    )
    if valid:
        return True, "Recognized Apple TestFlight public-link shape; active status still requires App Store Connect readback."
    return False, "Not a recognized Apple TestFlight public-link shape."


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--record", required=True, type=Path)
    parser.add_argument("--output", type=Path)
    parser.add_argument("--verify-ipa", type=Path)
    args = parser.parse_args()

    try:
        record = json.loads(args.record.read_text(encoding="utf-8"))
    except Exception as exc:
        print(json.dumps({"status": "BLOCKED", "reason": f"Invalid evidence JSON: {exc}"}, indent=2))
        return 2

    state = record.get("state", "BLOCKED")
    issues: list[str] = []
    if state not in ALLOWED_STATES:
        issues.append("Unknown lifecycle state.")
    if not record.get("app_id"):
        issues.append("Missing App Store Connect app ID.")
    if not record.get("build_id"):
        issues.append("Missing Apple build resource ID.")
    if record.get("bundle_id") != BUNDLE_ID:
        issues.append("Bundle identifier does not match the ERIA app.")
    source_url = record.get("source_url", "")
    if "appstoreconnect.apple.com" not in source_url:
        issues.append("Missing App Store Connect provenance URL.")

    public_link = record.get("public_link")
    link_validation = None
    if public_link:
        valid, explanation = validate_public_link(public_link)
        link_validation = {"valid_shape": valid, "note": explanation}
        if not valid:
            issues.append(explanation)

    ipa_record = None
    if args.verify_ipa:
        if not args.verify_ipa.is_file():
            issues.append("IPA file does not exist.")
        else:
            ipa_record = {
                "filename": args.verify_ipa.name,
                "size_bytes": args.verify_ipa.stat().st_size,
                "sha256": sha256(args.verify_ipa),
            }

    external_ready = state == "TESTFLIGHT_AVAILABLE_EXTERNAL" and bool(public_link)
    internal_ready = state == "TESTFLIGHT_AVAILABLE_INTERNAL" and bool(record.get("invitation_email"))
    ready = (external_ready or internal_ready) and not issues

    evidence = {
        "schema": "eria.testflight.invitation-evidence.v1",
        "status": state if not issues else "BLOCKED",
        "observed_at": record.get("observed_at") or datetime.now(timezone.utc).isoformat(),
        "app_id": record.get("app_id"),
        "bundle_id": record.get("bundle_id"),
        "build_id": record.get("build_id"),
        "source_url": source_url,
        "public_link": public_link if ready and external_ready else None,
        "invitation_email": record.get("invitation_email") if ready and internal_ready else None,
        "public_link_validation": link_validation,
        "ipa": ipa_record,
        "issues": issues,
        "issued_by_apple": bool(ready),
        "note": "No invitation token was generated. Only an Apple-issued invitation or link with independent App Store Connect readback is eligible for handoff.",
    }
    rendered = json.dumps(evidence, indent=2)
    if args.output:
        args.output.write_text(rendered + "\n", encoding="utf-8")
    print(rendered)
    return 0 if ready else 1


if __name__ == "__main__":
    sys.exit(main())
