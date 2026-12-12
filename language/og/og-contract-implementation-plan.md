# .og Contract and Conformance Implementation Plan

This is a staged engineering plan, not a claim that the unresolved Ɣơ/1 profile has been implemented.

## Phase 1 — Freeze profile authority

Use PROFILE-AUTHORITY.md as the gate. Collect the original source, mapping, framing rules, and golden fixtures. Preserve the existing Ɣơ/2 and OG/0 implementations as separate profiles.

## Phase 2 — Versioned parser contract

After authority is resolved, implement a parser result with explicit fields: profile, version, valid, byteLength, sha256, errors[], and warnings[]. The parser must be deterministic, bounded, side-effect free, and non-executing. Schema and runtime validator versions must be pinned together.

## Phase 3 — Golden conformance corpus

Maintain separate positive and negative fixtures. Include every byte value, empty input, multibyte UTF-8, leading/trailing zero bytes, maximum-size boundaries, malformed headers, unknown symbols, incomplete symbol pairs, and invalid framing. Every fixture carries an expected parse result and digest.

## Phase 4 — Cross-language parity

Run the same fixture corpus against JavaScript, Kotlin, and Python. Compare encoded bytes and decoded bytes, not just strings produced by each adapter independently. Add deterministic randomized round-trips and mutation tests.

## Phase 5 — Durable registry and evolution

Store profile definitions as immutable versioned records with profile ID and semver; source commit and fixture digests; compatibility classification; approval record; and deprecation/supersession metadata. New versions are additive. Existing versions are never rewritten in place.

## Release gate

No .og production writer, migration command, or website upload workflow may emit a Ɣơ/1 payload until Phases 1–4 pass and the compatibility owner signs the authority record.
