# Ɣơ Language Family — Storage and Continuity Index

Status: recovery workspace; no new alphabet or codec profile is canonical by this index.

This file is the entry point for locating, validating, and updating language-family work. Keep it short and update it whenever a profile, source record, fixture set, or recovery state changes.

## Authority and storage layout

| Location | Purpose | Change policy |
|---|---|---|
| `language/og/` | OG/0 and Ɣơ byte-codec specifications and implementations | Versioned; do not rewrite historical profile semantics |
| `language/og/fixtures/` | Byte-exact fixtures | Immutable once provenance is verified; additions require source and digest |
| `language/og/profiles/` | Separately versioned codec profiles | Additive only; never silently replace another profile |
| `language/og/recovery/` | Historical recovery evidence, candidate records, hashes, and unresolved questions | Append/update with provenance; never invent missing values |
| `language/og/proposals/` | New grammar, alphabet, crossbreed, and compiler proposals | Explicitly provisional until reviewed |
| `language/og/archive/` | Read-only compatibility copies of retired adapters and legacy records | Preserve; do not delete during migration |
| `language/og/tests/` | Conformance and regression tests | Tests must identify the profile/version they validate |

## Profile register

| Profile | Known status | Authority |
|---|---|---|
| OG/0 / `og-base5-syllables/0.1` | Historical byte-envelope prototype | `language/og/GLYPH-ALPHABET.md`, `ENCODING.md`, `GRAMMAR.md` |
| Ɣơ/1 | Unresolved historical 16×16 ordering and 11-bit primitive | Recovery ledger; do not implement as canonical |
| Ɣơ/2 | Separate star-based profile | Existing profile-specific specification and fixtures |
| `og-nibble-pairs/0.2` | Separate experimental two-glyph profile | Keep distinct from Ɣơ/1 absent lineage proof |
| `yoro-star-exchange/1` | Experimental additive exchange profile | `POSITIVE-POSSIBILITY-V1.md` and its test vectors |
| Yaro × yoro | Experimental language-family composition | `SELF-HOSTING-LANGUAGE-FAMILY.md`; seed syntax is illustrative |

## Where to start

1. Read [the recovery ledger](og/recovery/RECOVERY-LEDGER.md) for current status and next actions.
2. Read [the source manifest](og/recovery/SOURCE-MANIFEST.json) for exact source refs, timestamps, and blob hashes.
3. Read [the profile authority](og/PROFILE-AUTHORITY.md) before changing an existing encoding.
4. Run the relevant profile-specific tests and preserve the results with the exact commit and tool versions.

## Update discipline

Every new recovery item must record: source repository, branch or commit, path, blob SHA, source timestamp (with timezone), retrieval timestamp, evidence class, and whether the bytes were independently inspected. Candidate mappings must never be placed in a canonical alphabet file. Changes to a frozen profile require a new profile ID and fixtures. No adapter retirement, release, merge, or production deployment is implied by this workspace.
