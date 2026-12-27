# Ŷæṛö quantum-computing research boundary

Ŷæṛö treats quantum computing as an optional mathematical representation and experimental execution layer, not as an automatic replacement for classical execution. The additive grammar profile is specified in [REVERSIBLE-QUANTUM-GRAMMAR.md](REVERSIBLE-QUANTUM-GRAMMAR.md).

## Inherited computational qualities

The Ɣơ/Yoro lineage establishes source-preserving symbolic transformations and a typed quantum-oriented intermediate representation. Ŷæṛö carries those goals forward through:

- **Reversibility:** operations expose valid inverse/adjoint contracts where mathematically possible.
- **Composition:** typed operations compose through explicit interfaces; tensor products preserve register dimensions and operand order.
- **Superposition:** amplitudes and state vectors remain distinct from classical uncertainty and sampled outcomes.
- **Transformation fidelity:** optimizations preserve declared mathematical semantics and retain provenance.
- **Measurement boundaries:** measurement is an explicit irreversible effect and cannot be silently reordered or cancelled.
- **Interchangeability:** backend-independent IR can target a bounded simulator, a classical reference implementation, or an available quantum backend without changing source meaning.
- **Reproducibility:** all experiments record inputs, versions, seeds, backend, shots/iterations, resource use, and result quality.

## Near-term scope

- Preserve source code and immutable snapshots.
- Derive AST, typed IR, dependency graphs, control-flow graphs, and data-flow summaries.
- Represent qubits, registers, state vectors, density operators, gates, tensor products, inverse operations, and measurement effects as typed IR nodes.
- Validate small reversible circuits against independent classical state-vector references.
- Export well-defined problem instances to isolated quantum-inspired or quantum-computing experiments.
- Keep classical baseline algorithms beside every experimental method.
- Record input hashes, algorithm versions, seeds, device/backend, shots or iterations, wall-clock time, memory, and output quality.

## Semantic safeguards

- A quantum state is not an unknown classical value.
- A probability is not an amplitude; measurement outcomes are not the unmeasured state.
- Register order, basis, endianness, precision, and normalization are explicit.
- Inverse-pair cancellation is permitted only after type, operand, control, ordering, and effect checks.
- Optimizers must not move operations across measurement or other effect barriers.
- Global phase is preserved unless a named semantic profile explicitly permits quotienting it out.
- Every finite simulation has explicit qubit and resource limits.

## Claims policy

No quantum speedup, advantage, or semantic equivalence is asserted without measured, reproducible benchmarks and a proof appropriate to the claim. A quantum-inspired heuristic is labelled as such and compared against a strong classical baseline. Grammar or parser conformance alone does not demonstrate quantum hardware support.

## Isolation and safety

Experiments run on copies of derived data. They cannot write to source repositories, trigger deployments, or access credentials. Result artifacts include provenance and explicit limitations. Hardware availability and problem suitability are evaluated case by case; no quantum hardware is assumed.

## First experiments

1. Exhaustively validate inverse and cancellation laws on small finite registers.
2. Validate tensor composition, register ordering, and normalization.
3. Test measurement barriers and effect-order preservation.
4. Compare a deterministic classical state-vector reference, bounded simulator, quantum-inspired heuristic, and any available quantum backend on identical problem instances.
5. Publish negative results and resource costs as well as improvements.
