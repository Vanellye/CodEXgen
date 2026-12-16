# NOS Repair, Quarantine, and Restoration Lifecycle

## Purpose

Recover malformed or broken code without overwriting evidence, trusting unverified copies, or promoting a repair merely because it compiles.

## States

`DISCOVERED → CHECKPOINTED → TRIAGED → QUARANTINED (if required) → REPAIR_PROPOSED → TESTED → REVIEWED → APPROVED → RELEASED`

Any failed test or missing provenance returns the candidate to HOLD/QUARANTINE. The original remains immutable.

## Intake

- Record source, owner, repository/ref, digest, timestamp, transfer request ID, and acquisition authorization.
- Preserve the original artifact read-only.
- Scan in an isolated, resource-limited environment with no production secrets, unrestricted network, or write access to trusted sources.
- Treat all comments, embedded prompts, scripts, build hooks, and metadata as untrusted input.

## Diagnosis and repair

- Classify syntax, schema, dependency, build, test, integrity, and policy failures separately.
- Compare with the last verified revision and trusted upstream sources.
- Generate a patch proposal in a separate worktree or branch.
- Explain every changed file and preserve line-level provenance.
- Never execute untrusted code to discover whether it is malicious on a production device.
- Do not infer intent from names, unusual formatting, or disagreement with a preferred design.

## Quarantine

Quarantine means isolated storage and restricted execution, not destruction. Record the evidence and reason code. Restrict access to authorized reviewers. Do not automatically decrypt encrypted content; decryption requires a valid key, owner authorization, and documented purpose. Do not expose secrets while inspecting.

## Strengthening-serum promotion

A quarantined artifact may yield a defensive test, sanitizer rule, regression fixture, dependency pin, or hardening patch. It is never copied directly into production. Derived material must be minimized, reviewed for secrets and exploitability, and independently tested. Publish only safe defensive indicators and sanitized fixtures.

## Release gate

Require:
- verified source and artifact digests;
- signed build provenance;
- passing unit, integration, security, and compatibility tests;
- dependency and license review;
- reviewer approval independent of the author;
- rollback checkpoint and documented recovery procedure.

## Rollback

Rollback to the last verified release if health checks fail. Preserve the failed release and diagnostic evidence in quarantine. Never delete the only known-good checkpoint.
