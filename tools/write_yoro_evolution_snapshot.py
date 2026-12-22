#!/usr/bin/env python3
"""Write a bounded, build-time evidence snapshot for the Ɣơ Android monitor."""
from __future__ import annotations

import json
import os
import subprocess
from datetime import datetime, timezone
from pathlib import Path


def git(*args: str) -> str:
    try:
        return subprocess.check_output(["git", *args], text=True, stderr=subprocess.DEVNULL).strip()
    except (OSError, subprocess.CalledProcessError):
        return "unavailable"


def main() -> None:
    steps = [
        {
            "title": "OG/0 codec integrity",
            "status": "source-present",
            "detail": "Strict codec and regression tests are present; see CI for the current result.",
        },
        {
            "title": "Deterministic runtime seed",
            "status": "experimental",
            "detail": "12-hour hard/soft phase, finite accounting, scoped capabilities, lifecycle guards.",
        },
        {
            "title": "Polyform exchange",
            "status": "experimental",
            "detail": "Reversible byte transforms; byte identity only, not general semantic equivalence.",
        },
        {
            "title": "QBR/0.1 trust research",
            "status": "research-only",
            "detail": "Provider contracts and test doubles; no physical quantum or hardware adapter.",
        },
        {
            "title": "Android evolution monitor",
            "status": "building",
            "detail": "Packages this build-time evidence snapshot; no background network collection.",
        },
        {
            "title": "Typed IR and deterministic event engine",
            "status": "planned",
            "detail": "Next isolated implementation lanes; not yet promoted to implemented status.",
        },
        {
            "title": "Reproducible builds and recovery",
            "status": "gate-pending",
            "detail": "Independent byte-identical builds and verified rollback remain release gates.",
        },
    ]
    log = git("log", "-8", "--pretty=format:%h %s")
    recent = [line for line in log.splitlines() if line][:8]
    payload = {
        "schema": "yoro-evolution-snapshot/0.1",
        "branch": os.getenv("GITHUB_HEAD_REF") or os.getenv("GITHUB_REF_NAME", "local"),
        "commit": os.getenv("GITHUB_SHA") or git("rev-parse", "HEAD"),
        "workflow_run": os.getenv("GITHUB_RUN_ID", "local"),
        "captured_at": datetime.now(timezone.utc).replace(microsecond=0).isoformat(),
        "overall_status": "BUILDING — build-time snapshot",
        "steps": steps,
        "recent_changes": recent,
        "limitations": [
            "Snapshot is captured during APK build; it is not a live service.",
            "Statuses describe source/evidence categories and do not replace CI results.",
            "No canonical language profile is modified by this report."
        ],
    }
    destination = Path("app/src/main/assets/evolution-status.json")
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
