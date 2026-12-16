# Shebang Quarantine Scanner v2

**Branch:** audit/shebang-quarantine-review-20261215  
**Status:** TESTS PASSED; INVENTORY ENFORCEMENT HELD FOR MANUAL REVIEW  
**Execution policy:** scanned scripts are never executed.

## Changes in v2

- Strict JSON schema and deny-by-default state; unknown/missing keys fail closed.
- JSON policy is the only source of approvals; no hardcoded allowlist or frozen-path exemption.
- Any detected network or remote-execution indicator remains visible in the report.
- An approval must bind the exact path and SHA-256 and include purpose, endpoint, data class, scope, reviewer, expiry, and policy version.
- Report records repository URL, branch, commit, UTC timestamp, policy digest, scanner version, file hashes, and findings.
- Symlinks and read errors are explicit quarantine findings.
- CI enforcement fails when an unapproved indicator is found.

## CI result

Workflow: `Shebang Quarantine v2 Review`  
Run: [49730477854](https://github.com/Vanellye/CodEXgen/actions/runs/49730477854)

- Scanner compilation: passed.
- v2 unit tests: passed.
- Enforced repository inventory: failed closed because the tracked repository contains network/remote-execution indicators without exact digest-bound approvals.
- Evidence artifact: `shebang-network-inventory-v2`, ID `16967094877`, SHA-256 `21b56e20b55973a29530bbccd7979d73dda6b2e18b99a53743a8acb58567e5db`.

This is a **review hold, not a clean bill of health**. The intended next step is to inspect each reported path and decide whether to quarantine, refactor, or issue a narrow time-limited approval. Do not add broad path exceptions merely to make CI green.

## Important limitation

Pattern matching is a triage mechanism, not semantic proof. It can miss indirect network behavior and can produce false positives. Passing this scan does not prove a script is harmless, does not inspect untracked device files, and does not block network traffic at the operating-system level.

The scanner deliberately does not treat a source-guarded path as automatically safe. The scanner's own source is identified separately because its rule literals necessarily contain the patterns it searches for; that source still requires independent review.

## Next validation

1. Inspect each reported path manually at the exact branch and commit.
2. Keep the current v1 artifact and v2 failure artifact as separate historical evidence.
3. Add tests for symlink and unreadable tracked paths, expired approvals, and exact digest mismatch.
4. Run the v2 inventory separately against Genesis38 refs and a user-operated Termux snapshot.
5. Do not claim system-wide network blocking until an OS-level control is separately installed and verified.
