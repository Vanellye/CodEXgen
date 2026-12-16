# Shebang Quarantine — Scanner Review Gaps

**Status:** READ-ONLY REVIEW / NO SCRIPT EXECUTION  
**Scope inspected:** CodEXgen `main` scanner, JSON policy, and CI workflow.  
**Purpose:** Record correctness gaps before extending the scanner to other repositories or devices.

## Verified baseline

- `tools/shebang_quarantine.py` reads Git-tracked files, identifies shebangs, computes SHA-256, records size and interpreter line, and searches for a limited set of network and remote-execution indicators.
- It does not execute scanned files or make network requests.
- `.github/workflows/shebang-network-quarantine.yml` runs compilation and `--enforce`, then uploads `artifacts/shebang-inventory.json`.
- The recorded run `49728948275` completed successfully with 20 tracked shebang files and zero violations under the scanner's current classifications.
- The result is a heuristic source inventory, not proof of harmlessness or an Android firewall.

## Gaps observed in the current implementation

1. **Policy drift:** `security/shebang-network-policy.json` declares an empty `allowlist`, while the Python scanner hardcodes `tools/aeaa-scan.sh` as an allowlisted path.
2. **Guarded-path suppression:** `FROZEN_NETWORK_PATHS` assigns `QUARANTINED_SOURCE_GUARD` and suppresses the violation count. This is a classification, not proof that the source guard is correct or that the script cannot run through another entry point.
3. **Missing evidence metadata:** inventory records do not currently include the required Git commit, branch, UTC scan timestamp, or reviewer decision.
4. **Limited detection:** regular expressions identify selected patterns only. They do not establish complete network capability analysis and can miss aliases, wrappers, interpreters, native binaries, indirect imports, or obfuscated execution.
5. **Tracked-files-only scope:** untracked files, ignored files, Termux home directories, Android app-private paths, installed packages, running processes, and hosted deployments are outside the scan.
6. **CI boundary:** the workflow is a repository CI control. It does not block Android networking, terminate running processes, or disable a remote deployment.
7. **Evidence completeness:** the current report is useful as a baseline but should not be treated as a full provenance ledger or per-file review sign-off.

## Required v2 behavior

- Load the JSON policy as the single source of truth; fail closed on missing, malformed, or unknown policy fields.
- Replace path-only exceptions with explicit approvals bound to exact path, SHA-256, purpose, endpoint, data class, read/write scope, reviewer, expiry, and policy version.
- Keep detected network indicators visible even when a path has a source guard. Report separate fields for indicator detection, guard evidence, review state, and enforcement decision.
- Add repository, branch/ref, commit SHA, scan timestamp UTC, scanner version, and policy digest to the report.
- Add deterministic tests for positive indicators, benign false positives, policy drift, stale digest, expired approval, missing metadata, symlinks, binary files, and untracked-file scope.
- Preserve the existing artifact format as a versioned historical record; introduce a new schema version rather than silently rewriting old evidence.
- Require separate inventory runs for every selected repository/ref and a separate operator-run Termux filesystem inventory.
- Never execute the scripts under inspection. Any enforcement action must be a separately reviewed and reversible control.

## Recommended evidence statuses

- `INVENTORIED_UNREVIEWED`
- `INDICATOR_DETECTED`
- `GUARD_PRESENT_UNVERIFIED`
- `OWNER_REVIEW_REQUIRED`
- `APPROVED_BOUNDED_EXCEPTION`
- `QUARANTINED`
- `VERIFIED_BLOCKED`

A passing scanner run is not equivalent to `VERIFIED_BLOCKED`. That status requires a separate test of the actual enforcement boundary.

## Next validation sequence

1. Implement v2 on a review branch, not directly on `main`.
2. Add tests proving policy and scanner cannot silently diverge.
3. Run v1 and v2 against the same pinned commit and compare results without deleting the v1 artifact.
4. Inspect each flagged source manually and record exact evidence.
5. Inventory Genesis38 branches separately.
6. Run a read-only Termux inventory with the owner present; preserve the output and hash.
7. Do not claim system-wide network blocking until an OS-level control is separately installed and verified.

**Current decision:** keep network execution denied by default. Preserve the current scanner, policy, CI run, and artifacts. No script has been executed by this review.
