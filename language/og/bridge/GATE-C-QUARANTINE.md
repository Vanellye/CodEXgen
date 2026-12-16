# Gate C Quarantine Order — 2026-12-16

**Authority:** GATE-C-QUARANTINE-2026-12-16  
**State:** QUARANTINED / FROZEN / DENY ALL NETWORK OPERATIONS  
**Release state:** NOT AUTHORIZED

## Scope

This order supersedes every earlier operational approval, rollout statement, stage completion claim, or implementation status for Gate C and all dependent surfaces. It applies to:

- Genesis38 Gate C contract/runtime automation core.
- Job registration, event ingress, scheduler dispatch, execution drain, and every HTTP route.
- All gateway ingress/egress routes and peer or service handshakes.
- SQEIB TCP endpoint server/client, peer-sync, packet exchange and handshakes in CodEXgen.
- Particle P1–P6 runtime integration, catalogue publication routes, render-to-runtime adapters, and cross-track adapters.
- Browser, Android, web, Termux, cloud, and future adapters that depend on Gate C.
- Every new implementation, fork, route, alias, or replacement that claims Gate C authority.

## Immediate enforcement

1. Genesis38 automation-core imports the immutable gate-c-quarantine.mjs policy and throws GATE_C_QUARANTINED before token handling, ledger locking, scheduler creation, or HTTP listener startup.
2. The HTTP listener therefore never starts; health, jobs, events, drain, and all other routes are unavailable.
3. CodEXgen SQEIB demo server and client both throw GateCQuarantined before database directory creation, socket binding, or peer connection.
4. No runtime environment variable, bearer token, request header, API call, handshake, workflow, or remote peer can override this freeze.
5. Existing local data and lineage stores are not deleted, rewritten, rotated, compacted, replayed, or purged as part of quarantine.

## Historical preservation

- Past commits, branches, source files, test fixtures, packet records, lineage stores, keys, and audit records remain preserved.
- Historical tests may be retained as evidence of earlier behavior; they are not authorization to operate.
- Conflicting historical statuses remain visible. This order is the controlling operational status from its effective date forward.
- No history is retroactively relabelled as malicious or invalid merely because the gate is frozen.

## Future implementation rules

- No new Gate C implementation or dependent route may be started, deployed, merged, enabled, or granted credentials.
- New work may only be a read-only inventory, evidence preservation, independent threat review, or a replacement-gate design that does not activate Gate C.
- A replacement must be designed from a clean contract, brick by brick: immutable source provenance, versioned interfaces, least-privilege identity, human approval, bounded execution, independent audit, replay protection, backup/restore, and rollback.
- No old Gate C route, handshake, key, token, or approval may be inherited by the replacement.
- Reopening any surface requires a new explicit owner decision, a separately reviewed change, tests proving every deny path, and a new authority record. This order itself cannot be overridden at runtime.

## Evidence and limits

This is source-level enforcement in the named repositories and branches, not proof that every remote deployment or device process has stopped. The connected repository inventory is not an exhaustive inventory of every external fork, private clone, running server, or device. Any deployed copy must be separately located and stopped by its operator. No external services were contacted or remotely shut down by this commit.

## Construction metaphor

The replacement gate is a new structure, not a continuation of old authority. Every brick must have provenance, a test, an owner, a defined purpose, and a rollback path. The preserved history is the foundation record; it is not an executable permission.


## Direct-core bypass review — 2026-12-16

A follow-up source review found that the demo server/client guards did not cover direct `Bridge`, `Endpoint`, `ClassicalChannel`, `LineageStore`, `DurableEndpoint`, `DurableBridge`, identity-generation, or two-process-launcher entry points in the older SQEIB feature branch.

A dedicated audit branch, `audit/gate-c-sqeib-core-guards-20261216`, adds guards before those operations and marks historical packet/durable/signing test suites skipped while preserving them in Git history. New tests assert that denied calls do not create a database, key file, directory, socket, or child process.

- Draft review PR: [CodEXgen #143](https://github.com/Vanellye/CodEXgen/pull/143).
- CI run `49733504041`: source compilation and direct-construction/no-side-effect quarantine tests passed.
- The PR is not merged. The base branch `feature/yoro-og-contract-authority-20261212` remains unmodified until review and merge. This is not a global shutdown of clones, forks, or running processes.


Latest CI verification for the direct-core quarantine branch: run `49733610510` completed successfully. PR #143 remains draft and unmerged; the fix is not yet present on the base feature branch.
