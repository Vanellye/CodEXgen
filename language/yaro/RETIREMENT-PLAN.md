# Native-language transition and adapter retirement

Target: YARO/1 native language. This plan is deliberately staged.

## Desired end state
YARO source and the YARO-native runtime/compiler become the maintained implementation surface. JavaScript, Kotlin/JVM, and Python adapters cease to be maintained runtime adapters after the native implementation demonstrates full compatibility.

## Why adapter removal is gated
The current YARO/1 bootstrap parses declarative language declarations and emits a manifest. It does not yet implement the full OG/0, Ɣơ/2, nibble-pair, or positive-possibility codecs. Removing the existing adapters before those capabilities exist would remove working functionality and break the current conformance suite.

## Required gates
1. Freeze the existing adapter behavior and all shared golden fixtures as immutable compatibility references.
2. Implement YARO-native byte, glyph, nibble-pair, OG/0, Ɣơ/2, and positive-possibility primitives.
3. Run the exact same canonical fixtures through the YARO-native runtime and require byte-for-byte parity.
4. Add malformed-input, tamper, overflow, empty-input, and property/fuzz tests.
5. Port grammar parsing and compiler conformance; verify deterministic output on clean independent runners.
6. Establish a self-hosting roadmap: the Rust bootstrap must be replaceable by a YARO compiler only after the YARO compiler can compile and test its own source reproducibly.
7. Only then remove the legacy adapters from the active language package in a reviewed PR. Preserve their source in version history and retain read-only compatibility fixtures.
8. Release with a rollback point and no silent production cutover.

## Living-language evolution
A YARO program may propose new traits, crossbreeds, grammar productions, or optimizations. A proposal is data, not executable authority. It requires schema validation, compatibility tests, independent review, and a signed release decision. The compiler, validator, permission boundary, and release authority are immutable to the running program.

## Current status
The native declarative bootstrap and Yaro/crossbreed examples are a first implementation stage. No legacy adapters have been deleted, and no production runtime has been switched.
