# Ŷæṛö Typed IR and Reversible Core — Phase 2/3 draft

**Status:** experimental implementation; semantic validation is partial and execution is not provided.

## Typed IR contract

The JavaScript reference pipeline parses source without evaluating it, then emits versioned IR with:
- SHA-256 source digest and UTF-8 byte length;
- exact source spans on lowered nodes;
- explicit IR and grammar versions;
- finite configured qubit limits;
- typed bindings and distinct classical/quantum categories;
- explicit measurement nodes with irreversible effect labels;
- canonical JSON serialization and an IR digest.

Initial types include Qubit, Register[n], State[T], Density[T], ClassicalBit, Amplitude, Probability, Unknown, Missing, Zero, One and Boolean. The implementation currently validates a subset of these types. Unsupported constructs must remain diagnostics/opaque nodes, not be guessed into executable semantics.

## Reversible transformation objective

The first optimizer rule is intentionally narrow: cancel adjacent identical gates only when the gate is in the verified self-inverse registry and both target expressions are semantically identical. It does not reorder operations, infer commutation, cross measurement/effect barriers, or remove global phase.

This is a structural transformation pass, not a proof of physical quantum behavior. The gate registry is a provisional contract requiring independent mathematical fixture review before release.

## Validation and provenance

- Diagnostics have stable codes and source spans.
- Resource limits are explicit and bounded.
- Canonical serialization sorts object keys before hashing.
- Source and IR digests permit independent artifact comparison.
- Parser, IR and optimizer tests are separate suites.

## Explicit limitations

No quantum simulator, hardware adapter, arbitrary unitary verifier, amplitude arithmetic, density-matrix engine, stochastic measurement sampler, or compiler backend is implemented in this milestone. The code does not claim quantum advantage or execute user programs.
