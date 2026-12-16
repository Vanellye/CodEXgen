import json, subprocess, sys, tempfile, unittest
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
SCRIPT=ROOT/"tools"/"shebang_quarantine_v2.py"
POLICY=ROOT/"security"/"shebang-network-policy.v2.json"

class ShebangV2Tests(unittest.TestCase):
    def fixture(self, td):
        root=Path(td); (root/"security").mkdir(); (root/"tools").mkdir()
        (root/"security"/"policy.json").write_text(POLICY.read_text())
        subprocess.run(["git","init","-q",str(root)],check=True)
        subprocess.run(["git","-C",str(root),"config","user.email","test@example.invalid"],check=True)
        subprocess.run(["git","-C",str(root),"config","user.name","Test"],check=True)
        return root

    def test_policy_is_deny_by_default(self):
        policy=json.loads(POLICY.read_text())
        self.assertEqual(policy["state"],"NETWORK_EXECUTION_DENIED_BY_DEFAULT")
        self.assertEqual(policy["allowances"],[])

    def test_policy_drift_fails_closed(self):
        with tempfile.TemporaryDirectory() as td:
            root=self.fixture(td)
            bad={"schema":"shebang-policy.v2","policy_id":"bad","version":2,"state":"ALLOW_ALL","allowances":[]}
            (root/"security"/"policy.json").write_text(json.dumps(bad))
            p=subprocess.run([sys.executable,str(SCRIPT),"--root",str(root),"--policy","security/policy.json","--enforce"],capture_output=True,text=True)
            self.assertEqual(p.returncode,2)
            self.assertIn("FAIL-CLOSED",p.stderr)

    def test_network_indicator_fails_enforcement_and_is_recorded(self):
        with tempfile.TemporaryDirectory() as td:
            root=self.fixture(td)
            (root/"tools"/"net.sh").write_text("#!/bin/sh\ncurl https://example.invalid/x\n")
            subprocess.run(["git","-C",str(root),"add","."],check=True)
            subprocess.run(["git","-C",str(root),"commit","-qm","fixture"],check=True)
            p=subprocess.run([sys.executable,str(SCRIPT),"--root",str(root),"--policy","security/policy.json","--output","report.json","--enforce"],capture_output=True,text=True)
            self.assertEqual(p.returncode,1)
            report=json.loads((root/"report.json").read_text())
            rec=next(x for x in report["records"] if x["path"]=="tools/net.sh")
            self.assertIn("shell-network-client",rec["network_indicators"])
            self.assertEqual(report["schema"],"shebang-inventory.v2")
            self.assertTrue(report["commit"])

    def test_benign_shebang_is_inventoried_not_auto_approved(self):
        with tempfile.TemporaryDirectory() as td:
            root=self.fixture(td)
            (root/"tools"/"hello.sh").write_text("#!/bin/sh\necho safe\n")
            subprocess.run(["git","-C",str(root),"add","."],check=True)
            subprocess.run(["git","-C",str(root),"commit","-qm","fixture"],check=True)
            p=subprocess.run([sys.executable,str(SCRIPT),"--root",str(root),"--policy","security/policy.json","--output","report.json","--enforce"],capture_output=True,text=True)
            self.assertEqual(p.returncode,0)
            report=json.loads((root/"report.json").read_text())
            self.assertEqual(report["records"][0]["status"],"INVENTORIED_UNREVIEWED")

if __name__=="__main__": unittest.main()
