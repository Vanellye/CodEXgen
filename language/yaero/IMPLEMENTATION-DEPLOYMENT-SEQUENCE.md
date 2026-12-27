# Ŷæṛö implementation and deployment sequence

**Current phase:** Phase 2 typed IR and Phase 3 reversible core foundations implemented on an isolated feature branch; independent CI and mathematical verification remain pending.  
**Release state:** Not deployable. Parser coverage is partial; typed validation and a narrowly scoped reversible optimizer are experimental; no runtime, simulator, or hardware backend is claimed.

## Phase 0 — preserve and baseline

- Keep Ɣơ/1, Ɣơ/2, OG/0, existing codec fixtures, and predecessor quantum modules unchanged.
- Record source hashes and run predecessor tests before and after every migration.
- Work only on isolated branches and derived artifacts.

**Exit:** source hashes unchanged and predecessor test suite passes.

## Phase 1 — parser and source provenance (in progress)

- Implement a non-evaluating Ŷæṛö tokenizer and recursive-descent parser.
- Preserve UTF-8 byte spans and reject malformed tokens deterministically.
- Parse scopes, typed bindings, expressions, tensor/superposition/inverse operators, gate application, assertions, returns, and explicit measurement effects.
- Run Node's built-in test runner in GitHub Actions.

**Exit:** CI passes; positive and negative grammar fixtures pass; byte-span tests pass; legacy Ɣơ parser and codec tests remain green.

## Phase 2 — typed IR and semantic validation (foundation implemented)

- Define versioned JSON schema and canonical serialization.
- Add distinct types for classical values, unknown/missing values, amplitudes, probabilities, quantum states, registers, and measured outcomes.
- Add register dimension/order/basis/precision metadata.
- Add symbol resolution, arity checks, effect checking, and bounded resource declarations.
- Preserve unknown constructs as opaque diagnostic nodes.

**Exit:** schema validation, deterministic serialization, type-negative fixtures, provenance-completeness tests, and independent review pass. Initial implementation exists; CI and independent review are still required.

## Phase 3 — reversible operations and optimizer (foundation implemented)

- Model unitary gates and explicit adjoint/inverse contracts.
- Verify inverse laws and cancellation on bounded finite state spaces.
- Treat measurement, I/O, randomness, and other effects as optimization barriers.
- Prove commutation before reordering; preserve phase and register order under the selected semantics.

**Exit:** exhaustive small-register tests and independent differential checks pass; optimizer cannot cross effect barriers. Initial adjacent self-inverse cancellation exists; arbitrary inverse proofs and commutation are not implemented.

## Phase 4 — independent simulator and reference

- Implement or bind a bounded state-vector reference separately from the parser.
- Compare gate sequences, tensor products, normalization, and seeded sampling against independent fixtures.
- Record backend, seed, shots, resource use, and limitations.
- Keep physical quantum hardware optional and separately evidenced.

**Exit:** reproducible differential suite passes; no unsupported quantum-advantage claim.

## Phase 5 — compatibility and migration

- Add Ɣơ/2 and OG/0 import adapters without rewriting original bytes.
- Verify cross-version fixtures and round-trip preservation.
- Produce candidate migrations in separate branches; no automatic source replacement.

**Exit:** compatibility corpus passes and every conversion carries source hashes and provenance.

## Phase 6 — release candidate

- Independent review of grammar, IR schema, parser, type checker, optimizer, and simulator.
- Full CI matrix, security review, dependency/license review, deterministic build, SBOM, and release artifact checksums.
- Publish a versioned pre-release only after all gates are green.

**Exit:** signed release candidate and reproducible verification evidence.

## Phase 7 — controlled deployment

- Deploy only the parser/IR services that have passed their own gates.
- Keep execution and hardware adapters disabled by default.
- Use staged rollout, health checks, rollback plan, and immutable release provenance.

**Exit:** operational health and rollback checks pass; production enablement requires explicit release approval.

## Non-negotiable hold points

No merge to protected branches, no mutation of canonical predecessor records, no production execution, no hardware claims, and no deployment while any required gate is failing or unverified.
