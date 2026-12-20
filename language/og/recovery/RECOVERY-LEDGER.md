# Ɣơ Historical Recovery Ledger

Status: **IN PROGRESS**  
Authority: evidence register only. This document does not declare the historical Ɣơ/1 alphabet recovered.

## Recovery objective

Recover the original ordered inventory of 16 vowels × 16 consonants, the exact 256 pair mapping, the separate 11-bit primitive, and original byte/golden fixtures. Preserve every distinct historical version. Do not infer the table from the later five-vowel codec, ORCHID concepts, keyboard labels, or modern profile implementations.

## Confirmed evidence

### E-001 — earliest committed base-5 syllable map

- Repository: `Vanellye/CodEXgen`
- Commit: `bb17526501c272517a8128ac0114d4dbf734708e`
- Commit timestamp: `2026-11-19T19:36:34Z`
- Path: `language/og/GLYPH-ALPHABET.md`
- Blob SHA: `05ca439d3cd913140f38213823605084ebf2e4a3`
- Profile: `og-base5-syllables/0.1`
- Confirmed ordering: digit 0–4 maps to ba, be, bi, bo, bu.
- Confirmed construction: fixed consonant onset b; vowel distinguishes base-5 digit.
- Confirmed byte form: four base-5 digits, most-significant first, including leading zero digits.
- Evidence class: committed source text inspected.
- Limitation: this is a five-vowel byte-serialization profile, not the requested 16×16 historical phoneme table.

### E-002 — original byte-vector fixture addition

- Repository: `Vanellye/CodEXgen`
- Commit: `4630453956106ede36d5cf28ae6df0a825344cc7`
- Commit timestamp: `2026-11-19T19:36:52Z`
- Path: `language/og/fixtures/byte-vectors.json`
- Current observed blob SHA on recovery branch: `8783605409ce607fc464a998c8dfb04fbc3d2d12`
- Evidence class: committed fixture text inspected.
- Contents: empty input, zero byte, one byte, leading zero bytes, and boundary byte values.
- Limitation: these fixtures validate the base-5 byte codec, not the 16×16 table or 11-bit primitive.

### E-003 — initial grammar history

- Initial grammar commit: `fc292e4e15afbab419d0d3973375affe1ef8d07d`
- Follow-up grammar correction: `92fa2c083d002851a23849a8c589f2be0c682b3e`
- Path: `language/og/GRAMMAR.md`
- Evidence class: commit history identified; current grammar text inspected.
- Limitation: OG/0 byte-envelope grammar is not evidence of Ɣơ/1's historical alphabet.

### E-004 — self-hosting continuity proposal

- Branch: `feature/yoro-self-hosting-language-family-20261220`
- Commit: `0dec370a2d7477cc5d8d21a431783f849d9de4e9`
- Path: `language/og/SELF-HOSTING-LANGUAGE-FAMILY.md`
- Evidence class: branch source inspected.
- Confirms that the 16×16 mapping and 11-bit fixtures remain recovery gates; the proposal explicitly prohibits synthesizing missing canonical values.

## Unresolved recovery targets

| ID | Target | Current status | Required evidence |
|---|---|---|---|
| U-001 | Ordered 16-vowel inventory | Not recovered | Original source, keyboard data, or signed/dated fixture |
| U-002 | Ordered 16-consonant inventory | Not recovered | Original source, keyboard data, or signed/dated fixture |
| U-003 | All 256 pair assignments | Not recovered | Complete mapping with row/column order and byte fixtures |
| U-004 | 11-bit primitive | Not recovered | Exact bit layout, endianness, framing, and golden vectors |
| U-005 | Original keyboard order | Not recovered | Historical keyboard source and version metadata |
| U-006 | Genesis/ERIA archive contents | Archives located; contents not yet extracted and inspected | Extracted file inventory, hashes, and source provenance |
| U-007 | SQLite language records | Not recovered | Database schema, rows, timestamps, and binary values |

## Search and continuity plan

1. Inspect historical archive candidates:
   - `ERIA-Genesis-Language-Polyglot-SQLite-Sandbox.zip`
   - `GAMMA-Language-Genesis.zip`
2. Search all relevant repositories, branches, tags, and historical commit trees for alphabet arrays, keyboard layouts, phoneme registries, byte fixtures, and SQLite assets.
3. Inspect each archive member independently. Record archive SHA-256, member path, member SHA-256, file timestamps, and extraction method.
4. For SQLite, preserve the original database file; record schema and row-level evidence before exporting normalized copies.
5. Compare competing inventories without merging them. A candidate must have provenance and exact ordering.
6. Once a full candidate is found, build a separate verification harness that checks all 256 pair assignments and the 11-bit vectors.
7. Promote only after independent review, deterministic tests, and explicit approval.

## Change control

- Never overwrite historical source bytes.
- Never retrofit a candidate table into OG/0 or Ɣơ/2.
- Keep Ɣơ/1 unresolved until the exact ordering and fixtures are authenticated.
- New ideas belong under `language/og/proposals/` with a new profile identifier.
- Maintain old decoders and fixtures while the native compiler evolves.
- No merge, release, or production deployment is authorized by this recovery ledger.
