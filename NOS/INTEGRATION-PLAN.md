# NOS Integration Plan

Status: phased plan; this document does not claim that unimplemented bridges are active.

## Direction model

- **Upstream:** source devices, repositories, providers, and contributors sending data or code into a trusted workspace.
- **Downstream:** build systems, apps, devices, deployments, and consumers receiving verified artifacts.
- **Bidirectional:** both directions use separate identities, scopes, keys, and policy decisions. Trust is not inherited from the opposite direction.

## Phase 0 — Baseline and inventory

1. Enumerate repository bridges, workflows, local services, device integrations, external providers, and credentials by owner and scope.
2. Identify direct paths that bypass current bridge controls.
3. Record protocol, direction, data classes, permissions, dependencies, and current verification.
4. Mark unknown or unowned paths as read-only/disabled until reviewed.
5. Capture a known-good baseline before modifications.

## Phase 1 — Shared contract

1. Adopt the NOS envelope and adapter contract.
2. Add stable IDs, protocol versions, explicit capability declarations, and structured gate decisions.
3. Add signature, replay, expiry, audience, and scope checks.
4. Add privacy-minimized audit events.
5. Add policy tests for ALLOW, HOLD, QUARANTINE, and DENY.

## Phase 2 — Legacy bridge adaptation

1. Wrap one bridge at a time.
2. Disable legacy bypass credentials and routes after parity tests.
3. Run in read-only/shadow mode first.
4. Compare policy decisions and latency without mutating production.
5. Enable writes only after explicit owner approval and rollback testing.

## Phase 3 — Reset and repair

1. Add pre-reset checkpoint and manifest verification.
2. Stage restoration separately.
3. Run static analysis and isolated tests.
4. Require independent review and signed release authorization.
5. Roll back automatically only to a previously verified checkpoint.

## Phase 4 — Device integration

1. Android: use Android Keystore, app signing, verified boot signals where available, scoped storage, and OS permission boundaries.
2. Termux: bind local services to loopback by default, require authenticated requests, rotate tokens, validate origin and request scope, and avoid exposing debug ports.
3. Never assume a phone is secure merely because the repository is signed.
4. Verify backups and recovery artifacts before restore.

## Phase 5 — New bridges

New adapters are built from the contract, not copied from legacy implementations. Require threat model, data-flow map, capability list, owner, test plan, and rollback plan before connection.

## Phase 6 — Stream intelligence

1. Inventory authorized code, build, network, application, device, audio, scientific, and simulation streams.
2. Define modality-specific QUIET, PRE_QUIET, POST_QUIET, and LOUD thresholds; never reuse thresholds across unlike modalities.
3. Preserve raw observations and distinguish them from normalized, filtered, simulated, and interpreted outputs.
4. Add stream IDs, sequence/offset tracking, clock quality, bounded queues, backpressure, replay defense, and resumable checkpoints.
5. Hold unknown-origin or malformed inputs for provenance review; do not infer hidden or extraordinary causes.
6. Connect ERIA audio and approved scientific datasets as separate, consented adapters.

## Phase 7 — Continuous evolution

Convert safe findings into regression tests and hardening proposals. Experiments remain sandboxed. Promote only reproducible, reviewed, consented changes.

## Completion criteria

A bridge is NOS-compliant only when its implementation, configuration, tests, permissions, bypass-path review, and operational evidence all pass. A registry entry or placeholder alone is not compliance.
