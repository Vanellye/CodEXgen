"""Offline, fail-closed inventory for tracked shebang files. Never executes inspected files."""
from __future__ import annotations
import argparse
import datetime as dt
import hashlib
import json
import os
import re
import subprocess
from pathlib import Path

VERSION = "2.0.1"
POLICY_KEYS = {"schema", "policy_id", "default_decision", "approvals"}
APPROVAL_KEYS = {"path", "sha256", "purpose", "endpoints", "data_classification", "scope", "reviewer", "expires_at", "policy_id"}
REMOTE_EXEC = [
    re.compile(rb"\bcurl\b[^\n|]*\|\s*(?:sudo\s+)?(?:sh|bash)\b", re.I),
    re.compile(rb"\bwget\b[^\n|]*\|\s*(?:sudo\s+)?(?:sh|bash)\b", re.I),
    re.compile(rb"(?:source|\.)\s+<\(\s*(?:curl|wget)\b", re.I),
    re.compile(rb"\b(?:eval|exec)\s*\$\(", re.I),
    re.compile(rb"\b(?:sh|bash)\s+-c\s+['\"]?\s*\$\(\s*(?:curl|wget)\b", re.I),
]
NETWORK = [
    re.compile(rb"\b(?:curl|wget|nc|ncat|socat|ssh|scp|rsync)\b", re.I),
    re.compile(rb"\b(?:requests|urllib|httpx|aiohttp|socket)\b", re.I),
    re.compile(rb"\b(?:fetch|XMLHttpRequest)\s*\(", re.I),
    re.compile(rb"\b(?:okhttp|java\.net\.(?:Socket|URL)|HttpURLConnection)\b", re.I),
]

class PolicyError(ValueError):
    pass

def parse_time(value):
    if not isinstance(value, str):
        raise PolicyError("timestamp must be a string")
    try:
        parsed = dt.datetime.fromisoformat(value.replace("Z", "+00:00"))
    except ValueError as exc:
        raise PolicyError("invalid timestamp") from exc
    if parsed.tzinfo is None:
        raise PolicyError("timestamp must include timezone")
    return parsed.astimezone(dt.timezone.utc)

def load_policy(path):
    raw = Path(path).read_bytes()
    try:
        policy = json.loads(raw)
    except (UnicodeDecodeError, json.JSONDecodeError) as exc:
        raise PolicyError("policy is not valid UTF-8 JSON") from exc
    if not isinstance(policy, dict) or set(policy) != POLICY_KEYS:
        raise PolicyError("policy keys do not match schema")
    if policy["schema"] != "shebang-network-policy.v2":
        raise PolicyError("unknown policy schema")
    if not isinstance(policy["policy_id"], str) or not policy["policy_id"].strip():
        raise PolicyError("policy_id is required")
    if policy["default_decision"] != "DENY":
        raise PolicyError("default_decision must be DENY")
    if not isinstance(policy["approvals"], list):
        raise PolicyError("approvals must be a list")
    for item in policy["approvals"]:
        if not isinstance(item, dict) or set(item) != APPROVAL_KEYS:
            raise PolicyError("approval keys do not match schema")
        if item["policy_id"] != policy["policy_id"]:
            raise PolicyError("approval policy_id mismatch")
        if not re.fullmatch(r"[0-9a-f]{64}", str(item["sha256"])):
            raise PolicyError("approval sha256 invalid")
        if not all(isinstance(item[k], str) and item[k].strip() for k in ("path", "purpose", "data_classification", "scope", "reviewer")):
            raise PolicyError("approval metadata missing")
        if not isinstance(item["endpoints"], list) or not all(isinstance(x, str) and x for x in item["endpoints"]):
            raise PolicyError("approval endpoints invalid")
        if item["scope"] != "read_only":
            raise PolicyError("only read_only network approvals are accepted")
        parse_time(item["expires_at"])
    return policy, hashlib.sha256(raw).hexdigest()

def approval_for(policy, path, digest, now):
    matches = []
    for item in policy["approvals"]:
        if item["path"] == path and item["sha256"] == digest:
            try:
                if parse_time(item["expires_at"]) > now:
                    matches.append(item)
            except PolicyError:
                continue
    return matches[0] if len(matches) == 1 else None

def scan_content(path, data, policy, now):
    first = data.splitlines()[0] if data else b""
    if not first.startswith(b"#!"):
        return None
    digest = hashlib.sha256(data).hexdigest()
    remote = [p.pattern.decode("ascii") for p in REMOTE_EXEC if p.search(data)]
    network = [p.pattern.decode("ascii") for p in NETWORK if p.search(data)]
    approval = approval_for(policy, path, digest, now) if network and not remote else None
    decision = "QUARANTINED" if remote else (
        "APPROVED_BOUNDED_EXCEPTION" if network and approval else (
            "OWNER_REVIEW_REQUIRED" if network else "INVENTORIED_UNREVIEWED"
        )
    )
    return {"path": path, "sha256": digest, "bytes": len(data),
            "shebang": first.decode("utf-8", "replace"),
            "network_indicators": network, "remote_execution_indicators": remote,
            "approval": ({"reviewer": approval["reviewer"], "purpose": approval["purpose"], "expires_at": approval["expires_at"]} if approval else None),
            "decision": decision}

def git_value(root, *args):
    try:
        return subprocess.run(["git", "-C", str(root), *args], check=True,
                              stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, text=True).stdout.strip()
    except (OSError, subprocess.CalledProcessError):
        return None

def tracked_paths(root):
    raw = subprocess.run(["git", "-C", str(root), "ls-files", "-z"], check=True, stdout=subprocess.PIPE).stdout
    return [x.decode("utf-8", "surrogateescape") for x in raw.split(b"\0") if x]

def build_report(root, policy, policy_digest, now):
    records, violations = [], []
    for rel in tracked_paths(root):
        path = root / rel
        if path.is_symlink():
            target = str(path.readlink()).encode("utf-8", "surrogateescape")
            record = {"path": rel, "sha256": hashlib.sha256(target).hexdigest(), "bytes": len(target),
                      "shebang": None, "network_indicators": [], "remote_execution_indicators": [],
                      "decision": "SYMLINK_REVIEW_REQUIRED"}
        else:
            try:
                record = scan_content(rel, path.read_bytes(), policy, now)
            except OSError:
                continue
        if record is None:
            continue
        records.append(record)
        if record["decision"] in {"QUARANTINED", "OWNER_REVIEW_REQUIRED", "SYMLINK_REVIEW_REQUIRED"}:
            violations.append(rel)
    branch = os.environ.get("GITHUB_HEAD_REF") or os.environ.get("GITHUB_REF_NAME") or git_value(root, "branch", "--show-current") or "DETACHED"
    return {"schema": "shebang-inventory.v2", "scanner_version": VERSION,
            "mode": "OFFLINE_READ_ONLY_NO_EXECUTION", "repository": root.name,
            "branch": branch, "commit": git_value(root, "rev-parse", "HEAD"),
            "scan_timestamp_utc": now.isoformat().replace("+00:00", "Z"),
            "policy_id": policy["policy_id"], "policy_sha256": policy_digest,
            "tracked_shebang_count": len(records), "violation_count": len(violations),
            "violations": sorted(violations), "records": sorted(records, key=lambda x: x["path"])}

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", default=".")
    parser.add_argument("--policy", default="security/shebang-network-policy.v2.json")
    parser.add_argument("--output", default="artifacts/shebang-inventory-v2.json")
    parser.add_argument("--enforce", action="store_true")
    args = parser.parse_args()
    root = Path(args.root).resolve()
    try:
        policy, policy_digest = load_policy(root / args.policy)
        report = build_report(root, policy, policy_digest, dt.datetime.now(dt.timezone.utc))
        output = root / args.output
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print(json.dumps({"inventory": str(output.relative_to(root)),
                          "tracked_shebang_count": report["tracked_shebang_count"],
                          "violation_count": report["violation_count"],
                          "violations": report["violations"]}, indent=2))
        return 1 if args.enforce and report["violation_count"] else 0
    except Exception as exc:
        print("FAIL-CLOSED: " + str(exc))
        return 2

if __name__ == "__main__":
    raise SystemExit(main())
