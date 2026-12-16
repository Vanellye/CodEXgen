#!/usr/bin/env python3
"""Offline inventory and policy gate for tracked shebang files.

Never executes inspected files and never makes network requests.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path

REMOTE_EXEC = [
    re.compile(rb"curl\b[^\n|]*\|\s*(?:sudo\s+)?(?:sh|bash)\b", re.I),
    re.compile(rb"wget\b[^\n|]*\|\s*(?:sudo\s+)?(?:sh|bash)\b", re.I),
    re.compile(rb"(?:source|\.)\s+<\(\s*(?:curl|wget)\b", re.I),
    re.compile(rb"(?:curl|wget)\b[^\n;]*;\s*(?:chmod\b[^\n;]*;\s*)?(?:sh|bash)\b", re.I),
]
NETWORK_REVIEW = [
    re.compile(rb"\b(?:curl|wget|nc|ncat|socat|ssh|scp|rsync)\b", re.I),
    re.compile(rb"\b(?:requests|urllib|httpx|aiohttp|socket)\b", re.I),
    re.compile(rb"\b(?:fetch|XMLHttpRequest)\s*\(", re.I),
]
ALLOWLIST = {
    # Reviewed read-only source scanner: it scans local files and performs no network calls.
    'tools/aeaa-scan.sh',
}
FROZEN_NETWORK_PATHS = {
    'startup.sh',
    'language/og/bridge/demo/endpoint_node.py',
    'language/og/bridge/demo/two_process_demo.py',
    'language/og/bridge/sqeib/store.py',
}
SELF_PATH = 'tools/shebang_quarantine.py'

def tracked_files(root: Path) -> list[Path]:
    raw = subprocess.run(
        ["git", "-C", str(root), "ls-files", "-z"],
        check=True, stdout=subprocess.PIPE
    ).stdout
    return [root / item.decode("utf-8", "surrogateescape")
            for item in raw.split(b"\0") if item]

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", default=".")
    parser.add_argument("--output", default="artifacts/shebang-inventory.json")
    parser.add_argument("--enforce", action="store_true")
    args = parser.parse_args()
    root = Path(args.root).resolve()
    records = []
    violations = []
    for path in tracked_files(root):
        try:
            data = path.read_bytes()
        except (OSError, IsADirectoryError):
            continue
        first = data.splitlines()[0] if data else b""
        if not first.startswith(b"#!"):
            continue
        rel = path.relative_to(root).as_posix()
        remote_exec = [] if rel == SELF_PATH else [p.pattern.decode("ascii") for p in REMOTE_EXEC if p.search(data)]
        network = [] if rel == SELF_PATH else [p.pattern.decode("ascii") for p in NETWORK_REVIEW if p.search(data)]
        status = "QUARANTINED_SOURCE_GUARD" if rel in FROZEN_NETWORK_PATHS else (
            "QUARANTINE_REVIEW" if remote_exec else (
                "OWNER_REVIEW_REQUIRED" if network and rel not in ALLOWLIST else "INVENTORIED"
            )
        )
        record = {
            "path": rel,
            "sha256": hashlib.sha256(data).hexdigest(),
            "bytes": len(data),
            "shebang": first.decode("utf-8", "replace"),
            "network_indicators": network,
            "remote_execution_indicators": remote_exec,
            "status": status,
        }
        records.append(record)
        if rel not in FROZEN_NETWORK_PATHS and (remote_exec or (network and rel not in ALLOWLIST)):
            violations.append(rel)
    report = {
        "schema": "shebang-inventory.v1",
        "mode": "OFFLINE_READ_ONLY_NO_EXECUTION",
        "tracked_shebang_count": len(records),
        "violation_count": len(violations),
        "records": sorted(records, key=lambda item: item["path"]),
    }
    output = root / args.output
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({
        "inventory": str(output.relative_to(root)),
        "tracked_shebang_count": len(records),
        "violation_count": len(violations),
        "violations": sorted(violations),
    }, indent=2))
    return 1 if args.enforce and violations else 0

if __name__ == "__main__":
    raise SystemExit(main())
