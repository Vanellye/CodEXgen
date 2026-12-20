# Ɣơ Living Language: self-hosting and crossbreed architecture

Status: experimental architecture proposal on an isolated branch. This is not yet a compiler, VM, or production language baseline.

## Objective
Evolve Ɣơ from a reversible byte representation into a self-hosting programming language. Yaro and yoro are the first named language profiles in a family of composable dialects. A dialect contributes explicit grammar, type rules, and verified transformations to the shared core; it does not silently rewrite another dialect or original data.
The target is one native Ɣơ toolchain. JavaScript, Kotlin, and Python are not intended permanent adapters.

## Non-negotiable invariants
1. Byte identity: source bytes, zero bits, empty sequences, leading zeroes, negative integers, null, void, gaps, and missing values remain distinguishable.
2. Reversibility: every lossless encoding has a deterministic decoder and digest-checked conformance corpus.
3. Provenance: every transformation records input digest, profile, version, and transformation identity.
4. No semantic laundering: a positive interpretation may add a role but cannot change the original value.
5. Determinism: same source, profile, and toolchain version produce the same output.
6. Capability safety: parsing and compilation never execute source code; effects require explicit capabilities.
7. Dialect isolation: crossbreeds compose declared capabilities and cannot silently override the core or canonical alphabets.
8. Compatibility: OG/0, Ɣơ/2:, nibble-pair records, the 16×16 mapping, and 11-bit fixtures remain immutable until independently recovered and verified.

## Language family
- Ɣơ Core: canonical types, byte model, grammar envelope, module identity, effects, provenance, and deterministic execution contract.
- Yaro: declarative profile for intent, names, semantic roles, and human-readable construction. Annotations never alter payload bytes.
- yoro: compact operational profile for reversible sequences, transformations, and bounded execution.
- Yaro × yoro: first crossbreed, joining Yaro intent declarations to yoro byte-exact operations through typed contracts.
- Further crossbreeds: independently versioned profiles such as geometry, signal/flow, and memory/provenance. Each passes core conformance before composition.
These are profiles in one language family, not separate runtimes.

## Proposed source form (provisional, not canonical)
The following seed syntax is illustrative source text only; no compiler accepts it yet and it does not replace the authoritative Ɣơ/1 alphabet.

    language Ɣơ/seed-1
    profile Yaro {
      intent = preserve-and-ascend
      semantics = annotations
    }
    profile yoro {
      operations = [read, map, verify, emit]
      effects = none
    }
    module YaroYoroExample {
      fn preserve_origin(input: Bytes) -> Verified<Bytes> {
        let origin = yoro.read(input)
        let meaning = Yaro.role(origin, origin-reference)
        return yoro.verify(origin, meaning)
      }
    }

## Bootstrap without permanent foreign adapters
A language cannot compile itself before any implementation of its grammar and execution rules exists. Use a deliberately small bootstrap seed, then remove it from the active toolchain once the Ɣơ compiler can reproduce and verify itself.

### Stage 0 — Freeze the contract
- Recover and hash authoritative alphabet, byte fixtures, nibble-pair table, and 11-bit primitive from canonical records.
- Publish a language-neutral conformance corpus; never synthesize missing canonical values.
- Specify grammar, type system, module format, error model, and effect/capability boundary.

### Stage 1 — Minimal seed engine
- Implement only a bounded parser, typed intermediate representation, verifier, and deterministic bytecode interpreter.
- Keep the seed engine small, auditable, and explicitly temporary. It is a bootstrap, not a permanent JavaScript/Kotlin/Python adapter.
- The seed may use a systems language already present in the repository; it must not become a second language standard.

### Stage 2 — Native Ɣơ compiler
- Write compiler, formatter, test runner, package loader, and codec adapters in Ɣơ source.
- Compile the Ɣơ compiler with the seed engine.
- Recompile the same compiler with the compiler it produced.
- Compare normalized compiler outputs and all canonical fixture hashes.

### Stage 3 — Self-hosting proof
- Require two consecutive self-hosted builds with byte-identical outputs.
- Run full canonical corpus and malformed-input suite.
- Verify deterministic builds, provenance, reproducibility, and rollback artifacts.
- Publish a signed build manifest and source-to-artifact map.

### Stage 4 — Retire foreign adapters
- Move JavaScript, Kotlin, and Python adapters out of the active runtime path only after Stages 0–3 pass.
- Preserve last-known source and test evidence in a read-only compatibility archive so old records remain independently decodable.
- Make native Ɣơ the sole maintained adapter/toolchain.
- Do not delete canonical fixtures or old format decoders required to read historical data.

### Stage 5 — Living dialect evolution
- A dialect proposal enters a sandbox with a versioned grammar and conformance vectors.
- Crossbreed only through explicit typed interfaces.
- Mutation creates a new profile version; it never rewrites a frozen profile.
- Promote only after deterministic tests, compatibility checks, provenance review, and human-approved release.

## Conformance gates
- All 256 single-byte values and every canonical multi-byte fixture round-trip byte-for-byte.
- Empty input, zero, leading zeroes, maximum byte, malformed tokens, and truncated records are tested.
- Null, void, missing, gap, and numeric zero remain distinct typed states.
- Negative values retain exact signed representation when given a positive semantic role.
- Tampered digests, offsets, metadata, profile IDs, and provenance are rejected.
- Crossbreed composition is deterministic and rejects undeclared effects.
- Compiler compiles its own source twice and reproduces the same artifact.
- No adapter retirement occurs while any gate fails or canonical fixtures remain unrecovered.

## Current boundary
The existing yoro-star-exchange/1 implementation is an experimental exchange profile. Its current JavaScript, Python, and Kotlin implementations are temporary validation implementations, not the destination architecture. This branch adds the self-hosting plan; it does not yet implement a working Ɣơ compiler or authorize deletion from the canonical branch.