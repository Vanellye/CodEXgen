# Ɣơ / .og Source-Recovery Inventory

**Recovery status:** PARTIAL — existing OG/0 and Ɣơ/2 sources are identified; original Ɣơ/1 source and immutable fixtures are NOT YET LOCATED. No candidate encoding is promoted to Ɣơ/1.

## Preservation rules

1. Keep OG/0, Ɣơ/1, and Ɣơ/2 as distinct profile identities.
2. Do not rename an existing codec or fixture set to make it appear to be Ɣơ/1.
3. Do not select the 16-vowel × 16-consonant mapping or the 11-bit primitive without an original source record and matching fixtures.
4. Preserve every recovered source byte-for-byte, record its Git blob SHA, and add tests without rewriting historical fixtures.
5. No cryptographic speech/encoding evolution until Ɣơ/1 provenance and compatibility are resolved.

## Recovered OG/0 source

Located in the CodEXgen history and the `feature/og-glyphic-language-spec` / `feature/og0-golden-fixture-conformance` lineage.

| File | Git blob SHA |
|---|---|
| `language/og/README.md` | `761f4fa6e48e2c07481144adf20d20c20f684f09` |
| `language/og/ENCODING.md` | `797b0bd8e73203902319ef3e87417a62a532871e` |
| `language/og/GLYPH-ALPHABET.md` | `05ca439d3cd913140f38213823605084ebf2e4a3` |
| `language/og/fixtures/byte-vectors.json` | `8783605409ce607fc464a998c8dfb04fbc3d2d12` |
| `language/og/reference/og_codec.py` | `49888a51bc9dbe761db292127f3c0d8d5adc0415` |
| `language/og/tests/test_og_codec.py` | `be20a7e961bdeb1e2c3188c1265a7803adfc9332` |

The recovered OG/0 profile is named `og-base5-syllables/0.1`: four base-5 digits per byte, using `ba`, `be`, `bi`, `bo`, `bu`; the document envelope is `OG/0`. It explicitly preserves zero bytes and leading zeros. This is OG/0 evidence, not Ɣơ/1 evidence.

## Recovered Ɣơ/2 source

Located in `feature/yoro-adapters-grammar-parser`.

| File | Git blob SHA |
|---|---|
| `language/og/javascript/yoro-star-codec.mjs` | `d7cbcabc98716d1eb41c0f1513972743302f34cd` |
| `language/og/python/yoro_star_codec.py` | `4c9f0fd067a5398d2c9fbb8148f317290bd79c62` |
| `language/og/kotlin/YoroStarCodec.kt` | `1b62d0eac7225b2fd5984f8400295971a0d136bb` |
| `language/og/test-vectors/yoro-star-v2.tsv` | `c2ff069640e0b1f202efd3de3565f24e23a4caf6` |

The recovered Ɣơ/2 codec uses the prefix `Ɣơ/2:`, eight `☆` / `k` symbols per byte, and dot-separated byte groups. Its existing vectors include empty input, zero, one, byte boundaries, mixed bytes, and an ERIA UTF-8 sample. Keep this profile independent of OG/0.

## Historical archive candidates

The following binary files are present in CodEXgen commit `13ee45d58449041e85e84535533850480efff6cb`:

- `ERIA-OG-Adapters-Ashhsa-Kit.zip` — Git blob SHA `b99ae1275a05b84f7efd8e41cfe53549b029aefe`.
- `ERIA-Genesis-Language-Polyglot-SQLite-Sandbox.zip` — Git blob SHA `8409cc1ae3bc5ab56b4b0f29359ab8d4ef5528ab`.

These are provenance leads, not proof of Ɣơ/1 recovery. Their full archive contents, internal source hashes, and any historical Ɣơ/1 fixtures must be extracted and audited before use. A separate `GAMMA-Language-Genesis.zip` archive is also present in commit `4412dc714bf35296a9e751e2b8c30e0cd6cadede`, blob SHA `cbe3249f055f25401e0dc2a1a33013f33374d224`; it is a separate Gamma language package and must not be assumed to be Ɣơ/1.

## Ɣơ/1 recovery acceptance gate

Do not call Ɣơ/1 recovered until all of the following are satisfied:

- Original source location, commit/ref, and history are identified.
- Original specification and mapping are recovered without reconstruction from memory.
- Original golden fixtures are recovered with their exact bytes and hashes.
- The fixture set identifies the format version and covers boundary, empty, zero, and round-trip cases.
- A clean clone contains the source and fixtures with matching hashes.
- Independent implementations reproduce the historical fixtures without modifying them.
- Any differences from OG/0 or Ɣơ/2 are documented as explicit migration boundaries.

Until then, label Ɣơ/1 **unrecovered / unresolved**. Do not generate replacement fixtures and present them as historical originals.
