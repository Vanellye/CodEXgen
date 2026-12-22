# Ɣơ (.og) — ERIA Glyphic Language

Ɣơ is the native symbolic language and reversible representation family for ERIA. Native source files use the `.og` extension.

## Current status

The native compiler, interpreter and test runner are not yet complete. The active migration target is the separately versioned `yoro-native-source/0.1` profile. The first codec source seed is in [native/codec-core.seed.og](native/codec-core.seed.og); it is design source and is not yet accepted by an executable compiler.

The existing OG/0 byte envelope and all historical profile fixtures remain unchanged. OG/0 is a data representation, not the full programming-language grammar.

## Native development path

- [Native syntax contract](NATIVE-SYNTAX-0.1.md)
- [Native migration matrix](../../docs/NATIVE-MIGRATION-MATRIX.md)
- [Native source workspace](native/README.md)
- [Compiler roadmap](COMPILER-ROADMAP.md)
- [Canonical OG/0 grammar](GRAMMAR.md)
- [Glyph alphabet](GLYPH-ALPHABET.md)
- [Encoding profile](ENCODING.md)
- [Runtime seed design](runtime/README.md)
- [Canonical examples](examples/)

## Preservation and migration

The destination is one native Ɣơ toolchain for source parsing, typed IR, runtime, codecs, tests, package management and build provenance.

Existing implementations in other languages remain only as temporary bootstrap or differential-conformance references while the native implementation is incomplete. They are not the intended permanent language surface. They must not be deleted or renamed until native behavior is byte-exact, independently reviewed, reproducibly self-hosted twice, and explicitly approved for retirement.

## Encoding model

OG/0 uses a base-five syllable alphabet for each byte:
- 0 → `ba`
- 1 → `be`
- 2 → `bi`
- 3 → `bo`
- 4 → `bu`

Each byte has exactly four base-five digits, most-significant first. Byte boundaries and leading zeroes are preserved. The envelope declares length and codec profile.

## Profile isolation

The native source profile does not redefine OG/0, Ɣơ/2, nibble-pair profiles, Yaro, yoro, Yoro-star-exchange or QBR. Every profile retains its own version, grammar, fixtures and compatibility rules.
