# Ɣơ / .og profile authority gate

Status: **BLOCKED FOR NEW Ɣơ/1 IMPLEMENTATION — source-of-truth conflict**

This note prevents a new codec from silently changing an existing wire format.

## What the inspected repository proves

On the inspected feature/yoro-adapters-grammar-parser baseline, the repository contains:

- language/og/javascript/yoro-star-codec.mjs
- language/og/python/yoro_star_codec.py
- language/og/kotlin/YoroStarCodec.kt
- language/og/test-vectors/yoro-star-v2.tsv
- language/og/fixtures/byte-vectors.json

The three adapters implement **Ɣơ/2**, not Ɣơ/1: UTF-8 input bytes are represented as eight ☆ / k bits per byte, separated by periods; the header is Ɣơ/2:. The eight checked-in TSV vectors include empty input, zero, one, 0x7f, 0x80, 0xff, mixed bytes, and UTF-8 text. The fixture is the compatibility authority for that profile.

The repository also contains a distinct **OG/0** base-5 syllable envelope (og-base5-syllables/0.1) and a distinct nibble-pair profile. Neither is automatically Ɣơ/1. A file extension .og does not, by itself, identify which codec/profile applies.

## Conflict that must remain visible

Earlier design notes described a proposed Ɣơ/1 profile with a 16-vowel × 16-consonant nibble mapping and a Ɣơ/1: header. Other notes described an 11-bit primitive. The currently inspected repository baseline instead proves the existing Ɣơ/2 bit-glyph profile and the separate OG/0 base-5 envelope.

These definitions cannot be merged by guesswork. No implementation may relabel Ɣơ/2 or OG/0 as Ɣơ/1, regenerate golden vectors from a guessed mapping, normalize Unicode, or silently change .og file interpretation.

## Required authority resolution

Before implementing or changing Ɣơ/1 .og encoding, the project must have one provenance-backed authority record containing:

1. The exact version string and header.
2. The exact byte-to-symbol mapping, including order and reserved values.
3. The exact framing, escaping, empty-file, and malformed-input rules.
4. The canonical .og file envelope and profile identifier.
5. Immutable golden fixtures with source provenance and SHA-256 digests.
6. Cross-language round-trip tests for JavaScript, Python, and Kotlin.
7. A compatibility statement defining which prior profile remains unchanged.

If an authoritative original source or fixture cannot be recovered, record the profile as unresolved. Do not manufacture compatibility vectors.

## Enforceable contract requirements

The eventual .og validator must reject unsupported or missing profile identifiers; malformed headers, invalid symbols, incomplete tokens, invalid UTF-8, and malformed framing; unknown metadata keys; and files beyond explicit size limits. It must preserve original bytes exactly, distinguish parse errors from unsupported-version errors, report profile/version, byte length, digest, and validation result, never execute decoded content, and never silently migrate a file during read.

## Gate sequence

- OG-AUTH-1: recover and review authoritative v0.1 source and fixture.
- OG-CONTRACT-2: publish versioned JSON Schema and runtime validator.
- OG-VECTORS-3: check in immutable golden vectors and negative fixtures.
- OG-PARITY-4: run identical vectors through JS, Kotlin, and Python.
- OG-MIGRATE-5: add explicit, opt-in migration tooling only after compatibility tests pass.

No gate is considered passed merely because a new encoder can decode its own output.
