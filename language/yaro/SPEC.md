# YARO Native Language — candidate baseline

Version: YARO/1. Status: experimental language specification and Rust bootstrap compiler.

## Design

YARO is a declarative, typed language for expressing symbols, companions, semantic traits, crossbreeds, invariants, and evolution proposals. It is not a JavaScript, Kotlin, or Python wrapper. Its source files use the .yaro extension.

Yaro (companion identifier YARO-0001) is the seed example. Its traits are memory with provenance, constructive interpretation, and permission boundaries. Crossbreeds compose declared traits without merging away parent identity.

## Initial grammar

- language YARO/version
- companion IDENTIFIER
- trait IDENTIFIER means "description"
- crossbreed IDENTIFIER = PARENT + PARENT [ + PARENT ... ]
- invariant IDENTIFIER = "testable statement"
- evolution propose IDENTIFIER = "candidate change"

Unknown statements, duplicate declarations, unknown crossbreed parents, and programs without exactly one language declaration are rejected.

## Evolution model

A running program cannot rewrite its own trusted compiler, validator, permission system, or release authority. It can generate a proposal containing a new trait, crossbreed, grammar extension, or optimization. A proposal advances through:

1. draft source and rationale;
2. parser/type validation;
3. conformance tests and property tests;
4. compatibility comparison against prior language versions;
5. independent review and signed approval;
6. immutable release artifact and rollback reference.

A failed, incomplete, or unavailable test is not a pass. The runtime does not execute shell commands or arbitrary host code from YARO source.

## Crossbreed examples

- YaroGlyph = memory + glyph
- EtherResonance = resonance + glyph
- CanisGuardian = guardian + observer
- LivingKernel = YaroGlyph + EtherResonance + CanisGuardian

These are compositions of traits, not claims that the language has human-like consciousness or autonomous intent.

## Compatibility

The YARO/1 bootstrap currently validates the declarative language and emits a deterministic manifest. It does not yet compile arbitrary programs, execute applications, or replace the existing byte codecs. Legacy JavaScript, Kotlin, Python, OG/0, Ɣơ/2, and OGX profile implementations remain compatibility references until equivalent YARO-native codecs pass byte-exact conformance.

## Next compiler stages

1. Implement a typed AST and canonical serialization.
2. Implement native YARO byte and symbol primitives.
3. Recover the authoritative 16×16 nibble-pair table and 11-bit fixtures.
4. Port the OG/0, Ɣơ/2, and OGX conformance corpus into YARO-native tests.
5. Add a module system, imports, deterministic builds, and a package manifest.
6. Prove cross-version reproducibility before retiring legacy adapters.
