#!/usr/bin/env python3
"""Policy-driven, offline, read-only shebang inventory. Never executes inspected files."""
from __future__ import annotations
import argparse, datetime as dt, hashlib, json, os, re, subprocess, sys
from pathlib import Path

VERSION = "2.0.1"
NETWORK = [
    ("shell-network-client", re.compile(rb"\b(?:curl|wget|nc|ncat|socat|ssh|scp|rsync)\b", re.I)),
    ("python-http-or-socket", re.compile(rb"\b(?:requests|urllib|httpx|aiohttp|socket)\b", re.I)),
    ("javascript-fetch-or-xhr", re.compile(rb"\b(?:fetch|XMLHttpRequest)\s*\(", re.I)),
    ("common-network-library", re.compile(rb"\b(?:okhttp|java\.net\.(?:Socket|URL)|HttpURLConnection)\b", re.I)),
]
REMOTE = [
    ("pipe-network-response-to-shell", re.compile(rb"(?:curl|wget)\b[^\n|]*\|\s*(?:sudo\s+)?(?:sh|bash)\b", re.I)),
    ("process-substitution-network-source", re.compile(rb"(?:source|\.)\s+<\(\s*(?:curl|wget)\b", re.I)),
    ("download-then-execute", re.compile(rb"(?:curl|wget)\b[^\n;]*;\s*(?:chmod\b[^\n;]*;\s*)?(?:sh|bash)\b", re.I)),
]
POLICY_KEYS = {"schema","policy_id","version","state","allowances"}
APPROVAL_KEYS = {"path","sha256","purpose","endpoint","data_class","scope","reviewer","expires_utc","policy_version"}

def git(root: Path, *args: str, required: bool = True) -> str:
    p=subprocess.run(["git","-C",str(root),*args],stdout=subprocess.PIPE,stderr=subprocess.PIPE,text=True)
    if required and p.returncode: raise RuntimeError(p.stderr.strip() or "git command failed")
    return p.stdout.strip() if p.returncode == 0 else ""

def load_policy(path: Path):
    raw=path.read_bytes(); policy=json.loads(raw)
    if not isinstance(policy,dict) or set(policy)!=POLICY_KEYS: raise ValueError("policy keys do not exactly match v2 schema")
    if policy["schema"]!="shebang-policy.v2" or policy["version"]!=2: raise ValueError("unsupported policy schema/version")
    if policy["state"]!="NETWORK_EXECUTION_DENIED_BY_DEFAULT": raise ValueError("policy must remain deny-by-default")
    if not isinstance(policy["allowances"],list): raise ValueError("allowances must be an array")
    for a in policy["allowances"]:
        if not isinstance(a,dict) or set(a)!=APPROVAL_KEYS: raise ValueError("approval fields do not exactly match required schema")
        if any(not isinstance(a[k],str) or not a[k].strip() for k in APPROVAL_KEYS): raise ValueError("approval field is missing")
        if not re.fullmatch(r"[0-9a-f]{64}",a["sha256"]): raise ValueError("approval SHA-256 is malformed")
        if a["scope"] not in {"READ_ONLY","WRITE_BOUNDED"} or a["policy_version"]!="2": raise ValueError("approval scope or policy version is invalid")
        expiry=dt.datetime.fromisoformat(a["expires_utc"].replace("Z","+00:00"))
        if expiry.tzinfo is None: raise ValueError("approval expiry must include timezone")
    return policy,hashlib.sha256(raw).hexdigest()

def scan(root: Path, policy_path: Path, output: Path) -> dict:
    now=dt.datetime.now(dt.timezone.utc); policy,policy_sha=load_policy(policy_path)
    commit=git(root,"rev-parse","HEAD")
    branch=os.environ.get("GITHUB_REF_NAME") or git(root,"branch","--show-current") or "DETACHED"
    paths=[p for p in git(root,"ls-files","-z").split("\0") if p]
    records=[]; violations=[]
    for rel in paths:
        p=root/rel
        if p.is_symlink():
            records.append({"path":rel,"status":"QUARANTINED_SYMLINK","error":"tracked path is a symlink"}); violations.append(rel); continue
        try: data=p.read_bytes()
        except OSError as e:
            records.append({"path":rel,"status":"READ_ERROR","error":type(e).__name__}); violations.append(rel); continue
        first=data.splitlines()[0] if data else b""
        if not first.startswith(b"#!"): continue
        digest=hashlib.sha256(data).hexdigest()
        # The scanner's own regex literals would self-match; its source is separately reviewed and hashed.
        self_source=rel=="tools/shebang_quarantine_v2.py"
        net=[] if self_source else [name for name,rx in NETWORK if rx.search(data)]
        remote=[] if self_source else [name for name,rx in REMOTE if rx.search(data)]
        approval=next((a for a in policy["allowances"] if a["path"]==rel and a["sha256"]==digest),None)
        approved=False
        if approval:
            expiry=dt.datetime.fromisoformat(approval["expires_utc"].replace("Z","+00:00")); approved=expiry>now
        status="SCANNER_SELF_SOURCE_REVIEW" if self_source else ("APPROVED_BOUNDED_EXCEPTION" if approved else "QUARANTINED" if remote else "OWNER_REVIEW_REQUIRED" if net else "INVENTORIED_UNREVIEWED")
        if (net or remote) and not approved: violations.append(rel)
        records.append({"path":rel,"sha256":digest,"bytes":len(data),"shebang":first.decode("utf-8","replace"),
            "network_indicators":net,"remote_execution_indicators":remote,"approval_bound_to_digest":bool(approval),"status":status})
    origin=git(root,"config","--get","remote.origin.url",required=False) or None
    report={"schema":"shebang-inventory.v2","scanner_version":VERSION,"mode":"OFFLINE_READ_ONLY_NO_EXECUTION",
        "repository":origin,"branch":branch,"commit":commit,"scan_timestamp_utc":now.isoformat().replace("+00:00","Z"),
        "policy_id":policy["policy_id"],"policy_sha256":policy_sha,"tracked_file_count":len(paths),
        "tracked_shebang_count":len(records),"violation_count":len(set(violations)),"violations":sorted(set(violations)),
        "records":sorted(records,key=lambda x:x["path"])}
    output.parent.mkdir(parents=True,exist_ok=True); output.write_text(json.dumps(report,indent=2)+"\n",encoding="utf-8")
    return report

def main():
    ap=argparse.ArgumentParser(); ap.add_argument("--root",default="."); ap.add_argument("--policy",default="security/shebang-network-policy.v2.json")
    ap.add_argument("--output",default="artifacts/shebang-inventory-v2.json"); ap.add_argument("--enforce",action="store_true"); args=ap.parse_args()
    root=Path(args.root).resolve()
    try:
        report=scan(root,root/args.policy,root/args.output)
        print(json.dumps({k:report[k] for k in ("schema","branch","commit","tracked_shebang_count","violation_count","violations","policy_sha256")},indent=2))
        return 1 if args.enforce and report["violation_count"] else 0
    except Exception as e:
        print("FAIL-CLOSED: "+str(e),file=sys.stderr); return 2
if __name__=="__main__": raise SystemExit(main())
