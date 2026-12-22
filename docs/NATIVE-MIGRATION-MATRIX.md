# Ɣơ Native-Only Toolchain Migration

Status: active migration plan; no foreign adapter has yet been retired.
Target profile: `yoro-native-source/0.1` (proposed, not compiler-accepted).
Baseline: `feature/yoro-evolution-observer-20261222` at `e996dab6bdb6f7b88b159942bfd2b7f7bdab12b5`.

## Objective

Make native `.og` source the maintained implementation language for the Ɣơ toolchain, compiler, runtime, codecs, conformance tests, package tooling, and project utilities. Foreign-language implementations become temporary bootstrap/conformance references, then read-only compatibility archives after native parity and reproducible self-hosting are proven.

This is a staged migration, not a global text replacement. Renaming a `.py` file to `.og` does not translate semantics or make it executable.

## Repository inventory (current branch snapshot)

Python-related files include:
- Reference OG/0 codec and tests under `language/og/reference/` and `language/og/tests/`.
- Runtime lifecycle, polyform and QBR prototypes under `language/og/runtime/`.
- Positive-possibility compatibility implementation under `language/og/python/`.
- General utilities under `python/`.
- A generated user-profile module.
- Defensive storage/policy tools and tests under `security/red-write-only/`.
- One explicitly quarantined fictional historical artifact under `hypotheticals/`.

The project also has JavaScript parser/adapter code and Kotlin positive-possibility conformance code. A truly native-only toolchain must account for all of these, not only files ending in `.py`.

## Non-negotiable preservation rules

1. OG/0, Ɣơ/2, nibble-pair, Yoro/Yaro and all other independently versioned profiles remain distinct.
2. Preserve every canonical byte fixture and historical source artifact byte-for-byte until a reviewed archive migration.
3. No blind rename, deletion, search-and-replace, or invented semantics.
4. The native compiler must parse, type-check and execute only declared constructs; unknown syntax fails closed.
5. Native and bootstrap implementations must pass the same language-neutral vectors and adversarial tests.
6. Each migration is isolated, reversible, and recorded with source and artifact hashes.
7. Retire an adapter only after native parity, independent review, two byte-identical self-hosted builds, and an explicit release decision.

## Migration lanes

### N0 — Native language contract
Define lexical rules, grammar, type system, module format, error model, integer/byte semantics, standard library, effects and capability boundaries for `yoro-native-source/0.1`. Keep it separate from OG/0 byte-envelope grammar and experimental Ɣơ/2 AST grammar.

### N1 — Bootstrap compiler
Implement a small deterministic lexer, parser, typed IR, verifier and interpreter. It is a temporary bootstrap implementation, not the permanent runtime. It must have no ambient filesystem, network, process, credential or clock authority.

### N2 — Codec parity
Port the OG/0 encoder/decoder and positive-possibility exchange semantics to native `.og`. Run every existing vector, all 256 byte values, randomized multi-byte inputs, malformed envelopes, overflow, length and resource-limit tests.

### N3 — Runtime and security
Port lifecycle, deterministic scheduling, resource accounting, typed capabilities, polyform and QBR interfaces. Real hardware/entropy claims require real provider implementations and independent evidence; test doubles remain test doubles.

### N4 — Native test and package system
Implement test discovery, deterministic test execution, package manifests, dependency locking, build graph and artifact provenance in native `.og`. Preserve external CI orchestration until a native runner can execute the exact gates.

### N5 — Utilities and defensive tooling
Port general utilities and authorized defensive inspection tools one module at a time. Retain least privilege, static-only handling of untrusted inputs, evidence preservation and human approval gates.

### N6 — Self-host and retire
Compile the compiler with the bootstrap, then rebuild it with itself twice. Require byte-identical artifacts, complete conformance, independent review, signed provenance and a verified rollback archive. Only then remove foreign implementations from active paths; retain immutable compatibility records where needed.

## Acceptance gates per module

- Explicit source module and target native profile.
- Complete behavior inventory and typed input/output contract.
- Parser and type-checker acceptance.
- Native unit, property, malformed-input and resource-boundary tests.
- Differential parity against canonical fixtures and independent reference behavior.
- Deterministic build and source-to-artifact provenance.
- Security review and rollback.
- Human approval before retiring the predecessor.

## Current implementation status

- Native migration plan: committed in this branch.
- Native syntax profile: draft contract added in `NATIVE-SYNTAX-0.1.md`.
- OG/0 codec native source: first seed added; it is not yet accepted by a compiler.
- Native parser, type checker, interpreter and test runner: not implemented.
- Foreign adapters: intentionally preserved; no deletion or retirement has occurred.
- APK build: separate workflow; this migration branch still needs CI evidence.

## Immediate next targets

1. Validate this syntax proposal against the canonical alphabet and parser design.
2. Implement the native lexer/parser and typed IR for the declared subset.
3. Add native source fixtures and malformed syntax tests.
4. Implement codec operations in the native interpreter.
5. Establish byte-exact parity before migrating runtime and tools.
