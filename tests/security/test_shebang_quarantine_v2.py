import hashlib, importlib.util, json, subprocess, sys, tempfile, unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "tools" / "shebang_quarantine_v2.py"
SPEC = importlib.util.spec_from_file_location("shebang_v2", SCRIPT)
MOD = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MOD)

class ShebangV2Tests(unittest.TestCase):
    def test_policy_is_deny_by_default_and_has_no_allowances(self):
        policy, digest = MOD.load_policy(ROOT / "security" / "shebang-network-policy.v2.json")
        self.assertEqual(policy["state"], "NETWORK_EXECUTION_DENIED_BY_DEFAULT")
        self.assertEqual(policy["allowances"], [])
        self.assertEqual(len(digest), 64)

    def test_policy_drift_fails_closed(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/"bad.json"
            p.write_text(json.dumps({"schema":"shebang-policy.v2","version":2,"state":"ALLOW_ALL","allowances":[]}))
            with self.assertRaises(ValueError): MOD.load_policy(p)

    def test_approval_must_bind_exact_digest_and_required_fields(self):
        with tempfile.TemporaryDirectory() as td:
            p=Path(td)/"policy.json"
            item={"path":"x.sh","sha256":"a"*64,"purpose":"reviewed purpose","endpoint":"none",
                  "data_class":"public","scope":"READ_ONLY","reviewer":"independent reviewer",
                  "expires_utc":"2099-01-01T00:00:00Z","policy_version":"2"}
            p.write_text(json.dumps({"schema":"shebang-policy.v2","policy_id":"test","version":2,
                "state":"NETWORK_EXECUTION_DENIED_BY_DEFAULT","allowances":[item]}))
            policy,_=MOD.load_policy(p)
            self.assertEqual(policy["allowances"][0]["sha256"],"a"*64)
            item.pop("reviewer")
            p.write_text(json.dumps({"schema":"shebang-policy.v2","policy_id":"test","version":2,
                "state":"NETWORK_EXECUTION_DENIED_BY_DEFAULT","allowances":[item]}))
            with self.assertRaises(ValueError): MOD.load_policy(p)

    def test_scanner_reports_network_indicator_and_fails_enforce(self):
        with tempfile.TemporaryDirectory() as td:
            root=Path(td)
            subprocess.run(["git","init","-q",str(root)],check=True)
            subprocess.run(["git","-C",str(root),"config","user.email","test@example.invalid"],check=True)
            subprocess.run(["git","-C",str(root),"config","user.name","Test"],check=True)
            (root/"security").mkdir()
            (root/"tools").mkdir()
            (root/"security"/"policy.json").write_text((ROOT/"security"/"shebang-network-policy.v2.json").read_text())
            (root/"tools"/"net.sh").write_text("#!/bin/sh\ncurl https://example.invalid/x\n")
            subprocess.run(["git","-C",str(root),"add","."],check=True)
            subprocess.run(["git","-C",str(root),"commit","-qm","fixture"],check=True)
            rc=MOD.main_for_test(root)
            self.assertEqual(rc,1)

if __name__ == "__main__":
    unittest.main()
