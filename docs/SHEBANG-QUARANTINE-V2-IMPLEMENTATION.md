# Shebang Quarantine Scanner v2

**Branch:** audit/shebang-quarantine-review-20261215  
**Status:** implementation candidate; not yet CI-verified  
**Execution policy:** scanned scripts are never executed.

## Changes in v2

- Strict JSON schema and deny-by-default state; unknown/missing keys fail closed.
- JSON policy is the only source of approvals; no hardcoded allowlist or frozen-path exemption.
- Any detected network or remote-execution indicator remains visible in the report.
- An approval must bind the exact path and SHA-256 and include purpose, endpoint, data class, scope, reviewer, expiry, and policy version.
- Report records repository URL, branch, commit, UTC timestamp, policy digest, scanner version, file hashes, and findings.
- Symlinks and read errors are explicit quarantine findings.
- CI enforcement fails when an unapproved indicator is found.

## Important limitation

Pattern matching is a triage mechanism, not semantic proof. It can miss indirect network behavior and can produce false positives. Passing this scan does not prove a script is harmless, does not inspect untracked device files, and does not block network traffic at the operating-system level.

## Validation state

The initial implementation is staged for review. The test suite and workflow must be corrected and run before this branch is described as passing. The historical v1 artifact remains untouched.
