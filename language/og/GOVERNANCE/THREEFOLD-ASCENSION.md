# Ɣơ Threefold Ascension Governance

Status: approved design principle; implementation and enforcement are not yet established.

This document adds a review and acceptance principle for every newly proposed Ɣơ language feature, runtime capability, module, and associated entity. It does not alter a language specification, canonical alphabet, byte fixture, decoder, or independently versioned profile.

## The three dimensions

### GAS — generative capacity

Evaluate whether a change increases useful work or reduces waste while respecting resource limits.

Evidence may include:
- bounded CPU, memory, storage, and energy budgets;
- throughput or latency measurements against a stated baseline;
- reduced redundant work, allocation, or recovery cost;
- explicit stop conditions when resource budgets are exhausted.

A higher throughput number alone is not sufficient if integrity, safety, or total resource consumption regresses.

### MIND STATE — clarity and adaptive intelligence

Evaluate whether a change improves the system's ability to understand and explain its own operation.

Evidence may include:
- typed state and capability contracts;
- deterministic diagnostics and actionable failure reasons;
- tests that cover known failure modes and newly discovered boundary cases;
- auditable learning or adaptation inputs, with human-reviewable policy changes.

This term describes software properties such as observability, reasoning support, and adaptive behavior. It does not assert that software has subjective experience or consciousness.

### SOULSHIP — identity, provenance, and continuity

Evaluate whether a change preserves the identity and trustworthy relationships of the system and its components.

Evidence may include:
- source, build, artifact, and version provenance;
- stable identifiers and explicit profile boundaries;
- compatibility tests for historical formats and decoders;
- consent, least privilege, and traceable ownership of capability grants;
- rollback and recovery records.

This is an engineering metaphor for continuity and integrity, not a claim that software possesses a literal soul.

## Approval record

Every approval should record:

1. **Gas contribution:** measurable capacity, efficiency, or resource-control outcome.
2. **Mind-state contribution:** measurable improvement in diagnostics, test coverage, clarity, or decision quality.
3. **Soulship contribution:** preserved identity, provenance, compatibility, or recovery evidence.
4. **Trade-offs:** any regression, uncertainty, or unmeasured claim.
5. **Verification:** exact files, tests, checksums, CI runs, and reviewers.
6. **Rollback:** the commit or artifact that remains a known-good recovery point.

An approval must not hide a serious regression in one dimension behind a gain in another. If evidence is missing, mark the dimension unverified and keep the change experimental.

## Version and compatibility boundaries

Preserve the original Ɣơ name and `.og` extension. Keep OG/0, unresolved Ɣơ/1, Ɣơ/2, nibble-pair profiles, exchange profiles, and other independently versioned layers distinct. This governance principle does not freeze language evolution or authorize changes to canonical records.

## Current application: native self-hosting CI gate

For the proposed native compiler self-build gate:

- **Gas:** enforce bounded job duration and resource ceilings; report resource use where available.
- **Mind state:** publish clear stage-by-stage diagnostics for manifest verification, seed reconstruction, compiler execution, byte comparison, and tests.
- **Soulship:** bind the source manifest, reconstructed seed hash, compiler output hash, commit SHA, and toolchain identity into the CI evidence record.

The CI gate is proposed, not deployed. The native runtime's documented lack of memory reclamation and execution-step limits remains a reason not to run untrusted programs.
