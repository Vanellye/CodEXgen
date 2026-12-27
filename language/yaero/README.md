# Ŷæṛö (formerly Ɣơ / Yoro)

Ŷæṛö is the canonical name for the symbolic language and its source-preserving analysis toolchain. Earlier Ɣơ and Yoro profiles remain historical format identifiers and compatibility aliases; they are not silently rewritten.

## Design commitments

1. **Preserve source:** C, C++, C+, C+++ (where that label refers to project-specific dialects or code) and JavaScript inputs remain immutable originals.
2. **Derive, don't overwrite:** parsers produce provenance-linked syntax trees and a typed intermediate representation (IR) in separate output locations.
3. **Atomic semantics:** an atom is the smallest typed, immutable semantic unit in the IR. An atomic transformation is a validated all-or-nothing change to a derived artifact, never an in-place rewrite of source.
4. **Cross-platform parity:** Kotlin/JVM, JavaScript, and Python adapters consume identical byte vectors and canonical IR fixtures.
5. **Evidence before claims:** no semantic equivalence, speedup, or quantum advantage is claimed without differential tests and measured benchmarks.
6. **Reversible semantics:** reversible operations declare and verify their inverse; measurement and other irreversible effects are explicit, ordered barriers.
7. **Quantum/classical separation:** superposition, amplitudes, classical uncertainty, probabilities, and measured outcomes are distinct typed concepts.
8. **Backend neutrality:** grammar semantics do not imply hardware availability; simulators and quantum devices are separately selected and evidenced.

The word *atomic* describes software semantics and transaction boundaries. It does not claim matter-scale computation or atomic-scale hardware.

## Current status

The Ɣơ/2 reversible byte profile and experimental JavaScript parser are the compatibility foundation. Ŷæṛö adds the source-analysis, IR, reversible grammar, and migration architecture without replacing historical formats.

The reversible and quantum-aware grammar is an additive draft profile. A first non-evaluating JavaScript parser now covers a subset of the grammar, emits source-spanned AST nodes, and has an initial Node test suite. A first typed IR and semantic-validation pass now emits canonical, source-digested IR, validates a bounded subset of register/state/gate/effect types, and applies a narrow adjacent self-inverse cancellation rule. Full grammar coverage, independent mathematical verification, simulator, and hardware adapters remain pending. See [Typed IR and reversible core](TYPED-IR-REVERSIBLE-CORE.md). See [Implementation and deployment sequence](IMPLEMENTATION-DEPLOYMENT-SEQUENCE.md) for release gates.

See [Atomic IR](ATOMIC-IR.md), [Reversible and quantum-aware grammar](REVERSIBLE-QUANTUM-GRAMMAR.md), [Legacy migration](LEGACY-MIGRATION.md), and [Quantum analysis](QUANTUM-ANALYSIS.md).
