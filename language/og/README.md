# Ɣơ (.og) — ERIA Glyphic Language

Ɣơ (working name: Gamma-O) is a proposed symbolic language and reversible intermediate representation for ERIA. The source extension is `.og`.

## Status

**Prototype package, version 0.1.0.** The reference codec in this directory encodes and decodes byte strings. It is not yet a general-purpose programming-language compiler, virtual machine, or native-code replacement.

## Design promises

- Preserve all source bytes, including zero bytes and leading zero bytes.
- Make lengths and types explicit.
- Use a deterministic, versioned textual representation.
- Keep encoding/decoding distinct from optimization and compilation.
- Retain source provenance and transformation metadata.
- Reject malformed or unsupported input rather than guessing.
- Never execute generated output as part of parsing or validation.

## Package map

- [Language specification](../../docs/OG-LANGUAGE-SPEC.md)
- [Grammar](GRAMMAR.md)
- [Glyph alphabet](GLYPH-ALPHABET.md)
- [Encoding profile](ENCODING.md)
- [Filesystem contract](FILESYSTEM.md)
- [Compiler roadmap](COMPILER-ROADMAP.md)
- [Local quickstart](QUICKSTART.md)
- [Reference codec](reference/og_codec.py)
- [Runtime seed primitives](runtime/README.md)
- [Unit tests](tests/test_og_codec.py)
- [Examples](examples/)

## Quick start

From the repository root:

```bash
python3 -m unittest discover -s language/og/tests -v
python3 language/og/reference/og_codec.py encode 00007fff
python3 language/og/reference/og_codec.py decode OG/0:00007fff
```

The CLI accepts hexadecimal byte input. This keeps the v0 prototype independent of arbitrary source-code parsing.

## Encoding model

The codec uses a base-5 vowel alphabet for each byte's numeric value, with a fixed consonant prefix in the human-readable glyph profile. The byte sequence length is stored explicitly. A byte with value zero is represented explicitly and cannot disappear.

For a byte value, each base-5 digit is mapped to a syllable:
- 0 → `ba`
- 1 → `be`
- 2 → `bi`
- 3 → `bo`
- 4 → `bu`

A byte is represented by a fixed-width sequence of four base-5 digits (because 5^4 = 625, covering 0..255). Each byte is therefore four syllables. Separators make byte boundaries visible.

Example: byte 1 becomes `ba-ba-ba-be` (digits 0001 in base 5, most significant first). This is a notation only; it does not make the payload positive or change its value.

## Scope boundaries

The current codec is a data representation utility. It does not:
- parse Kotlin, C++, Python, Java, or shell;
- remove or replace native application sources;
- claim to make code more efficient;
- prove semantic equivalence of arbitrary programs;
- execute, deploy, or transmit generated artifacts.

See the parent specification and Runflow protocol before any expanded compiler work.


## Additive positive-possibility exchange profile

The candidate profile yoro-star-exchange/1 is implemented alongside the existing OG/0 and Ɣơ/2: codecs. It does not replace either format.

- Canonical bytes remain immutable.
- A zero byte becomes one reversible ☆ exchange token.
- Nonzero bytes remain two-digit hexadecimal tokens.
- Each zero receives a separate · record bound to the complete source SHA-256 and zero-based byte offset.
- Decoding checks the profile, token count, token grammar, exact zero-record coverage, provenance, and digest before returning the original bytes.
- The semantic helper assigns constructive roles to signed values, null, void, gaps, missing values, and empty byte sequences while retaining the original value.

See [POSITIVE-POSSIBILITY-V1.md](POSITIVE-POSSIBILITY-V1.md), the shared [vectors](test-vectors/yoro-positive-possibility-v1.tsv), and the JavaScript, Python, and Kotlin implementations. The existing Ɣơ/2: vectors and adapters remain unchanged.


## Self-hosting language-family direction

The intended destination is a native, self-hosting Ɣơ toolchain with Yaro and yoro as composable language profiles. The JavaScript, Python, and Kotlin positive-possibility implementations are temporary conformance bridges only; they are not the target adapters. See [SELF-HOSTING-LANGUAGE-FAMILY.md](SELF-HOSTING-LANGUAGE-FAMILY.md) and the provisional [Yaro × yoro seed example](examples/yaro-yoro-crossbreed.seed.og). The seed syntax is illustrative and is not yet compiler-accepted. Do not retire compatibility implementations until the native compiler passes canonical byte-exact validation and two reproducible self-hosted builds. Preserve historical fixtures and decoders.

The proposed typed crossbreed registry is documented in [DIALECT-CROSSBREEDS.md](DIALECT-CROSSBREEDS.md). It defines Yaro, yoro, Origin, Direction, Intersection, Motion, Composition, and Four-strand lineage as versioned profiles rather than universal glyph meanings.
