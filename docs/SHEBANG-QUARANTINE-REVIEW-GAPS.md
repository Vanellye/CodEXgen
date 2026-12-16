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


## v2 implementation and CI evidence — 2026-12-16

An isolated v2 implementation is now present on `audit/shebang-quarantine-review-20261215`; v1 files and the v1 CI artifact remain unchanged.

- Added `tools/shebang_quarantine_v2.py`, `security/shebang-network-policy.v2.json`, deterministic tests under `security/shebang-v2-tests/`, and `.github/workflows/shebang-quarantine-v2.yml`.
- The v2 scanner reads Git-tracked paths only, does not execute inspected scripts, hashes file bytes and policy bytes, records branch/commit/time metadata, fails closed on malformed/unknown policy fields, and does not treat a source guard as proof of blocked execution.
- Network indicators require an exact path+SHA-256 approval with purpose, endpoint list, data classification, read-only scope, reviewer, expiry and policy ID. Remote-code execution indicators remain quarantined and cannot be approved through this exception.
- Unit tests and Python compilation passed in GitHub Actions run `49732161403`.
- The enforcement inventory step **failed closed** because the scan reported unresolved findings. The workflow uploaded artifact `shebang-network-inventory-v2`, artifact ID `16969151077`, size 2,110 bytes, SHA-256 `86dd18e37730eac4921fb08d04e19f6160960268f71e69136996fda3b865e84a`. The exact finding list is preserved in that artifact; no finding is being silently allowlisted.
- This is a review hold, not a passing security gate. The artifact has not been represented as proof of harmlessness or OS-level network blocking.

## Branch-scope qualification

GitHub branch enumeration returned 191 CodEXgen branches across two pages. The code-search queries performed for Gate C, SQEIB, handshake and automation-core were against the repository's default-branch index; they are leads, not a full content scan of all 191 refs. The default-branch tree contains SQEIB bridge/store/demo files, the Gate C quarantine record, and the shebang v1 scanner. The branch `feature/yoro-og-contract-authority-20261212` is a previously identified handshake-related quarantine ref.

**Remaining:** a complete per-ref content inventory of all 191 branches, plus a separate Termux/device filesystem and process inventory. No claim of global script quarantine or handset network blocking is made.


## Adjacent repository discovered outside CodEXgen

The Vercel-linked Vortex preview points to `Vanellye/olpirt-stride-next`, commit `96d1aec6fc21022ffcd34afee6d55d5f3bda9a93`, branch `feature/vortex-ethics-gateway-contracts-20261212`. Its tree contains `gateway-go/dig.sh` (blob `29b4b4e356035ba4cf1f8bfdd34e24143def7249`), a Termux shebang script that builds and starts the local CANIS gateway and sends HTTP requests to `127.0.0.1:8080`. It was not executed. It is outside the CodEXgen scanner's tracked-file scope and should be inventoried separately before any execution approval.

The same commit's `gateway-go/compose.yaml` publishes host port 8080 on loopback only; the Go server listens on `:8080` inside the container. The deployment guide describes a possible reverse-proxy setup, but no live host or active reverse-proxy route was verified. The related Vercel deployment is a READY preview with target `null`, and the Vercel project reported `live: false` with zero project routing rules. This is an adjacent CANIS gateway, not confirmed Gate C. No repository code or deployment was modified or stopped.


### Adjacent gateway smoke-test quarantine PR

The previously identified `olpirt-stride-next/gateway-go/dig.sh` is now replaced with a fail-closed stub on a separate audit branch, with original source preserved in Git history. Draft PR: [olpirt-stride-next #15](https://github.com/Vanellye/olpirt-stride-next/pull/15). The CI workflow checks shell syntax without executing the script and rejects launch/network commands. At the last check, CI was still running and the PR was unmerged. This is a separate CANIS gateway control, not Gate C.


## Targeted CodEXgen branch-tree inventory — 2026-12-16

Recursive tree-path scans completed without truncation on 24 targeted refs selected from the 191-branch enumeration. These are path inventories, not content-level safety reviews.

- `feature/yoro-og-contract-authority-20261212` contains the Gate C quarantine record, SQEIB bridge/store/quantum modules, and endpoint/two-process handshake demo scripts. It remains a key source-level quarantine ref.
- `feature/nos-symbiotic-bridge-foundation` contains `pantheon/src/control_gate.cpp` and Pantheon gateway files. This is a separate Pantheon control gate; it is not assumed to be Gate C.
- `feature/eria-multicurrency-pons-transfer-gate`, `integration/eria-pantheon-python-bridge`, and `security/eria-rekor-provenance` contain Termux audit/inventory scripts and `tools/eria_conversation_server.py`.
- `feature/gho-cross-integration-gate-20261215` contains `startup.sh` and `tools/termux/verify-gho-integration.sh`.
- Several Yoro/OG and security branches share the same tracked Python and shell utility set, including `tools/aeaa-scan.sh`, `pantheon/run-contract-tests.sh`, and Python utilities. They are not covered by the 20-file v1 main-branch CI result.

The v2 workflow now adds a branch matrix for 11 selected refs (main plus ten gate/bridge/security-related branches) and a manual `workflow_dispatch` input for any branch ref. Each target ref is checked out separately; the scanner code and policy are loaded from the review branch. The inventory remains offline and does not execute inspected scripts. This does not yet cover all 191 refs.

## CI follow-up and current PR state

- Draft review PR: [CodEXgen #142](https://github.com/Vanellye/CodEXgen/pull/142).
- The v2 compile and unit-test steps passed in run `49732272697`; the inventory enforcement step failed closed on unresolved findings and uploaded evidence.
- A duplicate review workflow initially used the wrong test directory. Its path has been corrected to `security/shebang-v2-tests/`; the corrected workflow's compile and unit-test steps passed, while its inventory enforcement step failed closed on unresolved findings.
- The v1 inventory workflow continues to pass under its older heuristic and exception model; it does not override v2 findings.
- The separate adjacent CANIS script quarantine is in [olpirt-stride-next PR #15](https://github.com/Vanellye/olpirt-stride-next/pull/15). Its shell-syntax and inert-stub checks passed in runs `49732651623` and `49732637863`. The PR remains draft and unmerged.

**Remaining:** complete the branch matrix, manually review each reported file, inventory all remaining CodEXgen refs, and run a separate owner-present Termux/device scan. No global script block or OS-level firewall is claimed.


### Gate C direct-core bypass found and isolated

A separate review of `feature/yoro-og-contract-authority-20261212` found that the demo server/client guards did not prevent direct construction/use of the SQEIB core classes or identity-generation helpers. A dedicated audit PR, [CodEXgen #143](https://github.com/Vanellye/CodEXgen/pull/143), adds those guards, blocks the two-process launcher before child spawn, and skips historical operational tests without deleting them. CI run `49733504041` passed compilation and the direct-construction/no-side-effect tests. The PR remains draft and unmerged; until it is reviewed and merged, the base feature branch retains the identified bypass.


### Selected-ref v2 CI result — latest run

GitHub Actions run `49733642898` completed the v2 matrix for 11 selected refs. Scanner compilation and unit tests passed. The enforcement result was:
- **2 refs passed under the current heuristic:** `feature/nos-symbiotic-bridge-foundation` and `eria/otto-external-action-gates`.
- **9 refs failed closed with unresolved indicators:** `main`, `feature/yoro-og-contract-authority-20261212`, `feature/eria-multicurrency-pons-transfer-gate`, `feature/gho-cross-integration-gate-20261215`, `feature/ic-opposition-yoro-adapters`, `feature/yoro-adapters-grammar-parser`, `feature/og-glyphic-language-spec`, `governance/eria-human-approval-gate`, and `security/red-write-only-ethical-tools`.
- Twelve evidence artifacts were uploaded and are retained by GitHub Actions. The run page contains the artifact list and per-ref inventory JSON.

The two zero-finding results mean only that this scanner's current patterns found no unapproved indicators in those checked refs; they do not prove those scripts are harmless. The nine failing results are review holds, not proof of malicious activity. No files were executed.

The corrected duplicate review workflow's unit-test step also passed; its enforcement step failed on the same unresolved-inventory condition. PR #142 remains draft and unmerged.

### Direct-core quarantine PR status

Draft [CodEXgen PR #143](https://github.com/Vanellye/CodEXgen/pull/143) adds direct SQEIB core guards. Latest observed quarantine workflow run `49733610510` passed. The PR is mergeable but remains draft/unmerged; its base branch remains unmodified until an owner/reviewer decision.
