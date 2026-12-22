# Ɣơ Cross-Integration Contract 0.1

**Status:** Draft, mandatory project integration profile when adopted.  
**Canonical source:** Ɣơ Everchange draft 0.1.  
**Applies to:** Kotlin, Java, JavaScript, Python, C/C++, shell, Android, Termux, browser, gateway, plugin, and service adapters that read, write, encode, decode, translate, or exchange Ɣơ records.

This document establishes one interface contract. It does not itself install code into every consumer or grant access to a host, device, network, repository, or account.

## 1. Canonical profile separation

Adapters MUST identify the exact profile in every serialized or exchanged record. At minimum:

- `og-base5-syllables/0.1` — OG/0 base-five envelope.
- `og-nibble-pairs/0.2` — nibble-pair profile.
- `yoro-star-v2` / `Ɣơ/2:` — bit-glyph profile.
- `yoro-star-exchange/1` — exchange-view representation.
- `pantheon-positive-possibility/1` — semantic metadata layer.
- `zero-droppage-positive-ascension/1` — experimental, provenance-preserving numeric interpretation layer; not a byte codec and not a replacement for any historical profile.

These profiles are not interchangeable. A consumer MUST reject an unknown profile, unsupported version, malformed prefix, invalid symbol, truncated record, or ambiguous encoding. It MUST NOT guess a fallback profile.

## 2. Byte and lineage invariants

Every adapter MUST:

1. Preserve original source bytes exactly.
2. Keep source bytes separate from normalized text, display strings, semantic annotations, and transformed output.
3. Record source digest, profile ID, profile version, adapter version, and byte offsets for derived records.
4. Keep `ov` original intent and source lineage immutable.
5. Make transformations reversible or explicitly mark them as lossy and require approval.
6. Pass shared cross-language vectors before release.
7. Never silently rewrite canonical fixtures, existing releases, or historical records.

Unicode normalization may be used for comparison only under an explicit profile. Never normalize the canonical byte stream in place. Preserve original code points and document confusable handling.

## 3. Ethical Interlock — required before tool activation

Every plugin, API, gateway, runtime tool, adapter with side effects, or deployment integration MUST follow:

`NOTICE → CONSENT → SCOPE → VERIFY → AUTHORIZE → ACT → AUDIT`

The notice must disclose purpose, permissions, data collected, retention, owner authorization, risks, limits, and rollback/recovery. Missing notice, consent, exact scope, verified identity, valid authorization, or audit readiness is a hard HOLD.

A record saying that a user approved something is not by itself cryptographic proof of identity or consent. High-impact operations require a trusted authorization mechanism, explicit expiry, replay protection, and separate approval from execution.

## 4. Runtime behavior

- Decoded language content is data, never executable instructions by default.
- No adapter may self-authorize its own proposed action.
- Read-only is the default for external systems.
- Network, filesystem, Git, credential, wallet, deployment, device, or process changes require separately authorized capabilities.
- Unknown or malformed inputs fail closed.
- Unverified anomalies are reviewed, not treated as proof of compromise.
- Confirmed tampering may quarantine only the affected enrolled integration; unrelated services remain available.
- Recovery requires preserved evidence, verified source, a tested rollback, and separate human approval.

## 5. Shared adapter conformance

Each implementation should expose equivalent operations:

- `identify_profile(record)`
- `decode(record, profile)`
- `encode(source_bytes, profile)`
- `validate_round_trip(source_bytes, profile)`
- `inspect_provenance(record)`
- `prepare_action_notice(action, scope)`
- `authorize_action(approval, exact_scope)`

Names may differ by language, but semantics and test vectors must match. Adapter implementations must not add execution side effects to codec functions.

## 6. Required conformance tests

Every language/runtime adapter MUST test:

- all canonical fixtures unchanged;
- round-trip identity for every profile it claims to support;
- empty input, zero bytes, all 256 single-byte values, and boundary-length payloads;
- invalid glyphs, invalid profile IDs, unknown versions, truncated records, and malformed lengths;
- digest mismatch and source mutation rejection;
- profile confusion rejection (OG/0 is not Ɣơ/2);
- no decoded-code execution;
- notice, consent, exact-scope, identity, authorization, expiry, and audit gates;
- quarantine limited to the affected integration;
- recovery blocked until separate approval and rollback verification.

A language adapter is not "conformant" merely because it compiles or parses a document.

## 7. Termux and Android requirements

Termux is a host environment, not a separate trust authority. The same profile IDs, fixtures, fail-closed rules, and ethical interlock apply to commands and scripts running under Termux. Scripts must:

- use explicit repository/workspace roots;
- avoid implicit current-directory assumptions;
- quote paths and arguments;
- default to read-only/dry-run;
- never store tokens or passwords in source files or shell history;
- never expose a gateway admin interface to the public internet as a shortcut;
- report missing tools and skipped tests clearly;
- never claim a local check passed unless it actually ran.

Android/JVM, Kotlin, native C/C++, and shell bridges must agree on the same fixtures and reject unsupported profiles. JNI or native integration must have ABI tests and an explicit permission boundary.

## 8. Integration manifest

Each consumer must publish an `integration/gho/manifest.json` (or equivalent) containing:
- contract version;
- supported profile IDs and versions;
- adapter name/version and source revision;
- runtime/language;
- fixture corpus digest;
- tests actually executed and results;
- read/write capability declaration;
- ethical notice and authorization status;
- deployment status and limitations.

Use `unknown` where evidence is absent. Never infer live deployment from repository presence.

## 9. Migration sequence

1. Inventory consumers and their data paths.
2. Pin canonical fixtures and calculate their digests.
3. Add the manifest and profile validation to each consumer.
4. Run the same conformance corpus in each language/runtime.
5. Add ethical interlock before any side-effecting capability.
6. Run isolated integration tests and independent review.
7. Publish per-consumer status; migrate by opt-in, one consumer at a time.
8. Retain old decoders and rollback path until parity is proven.

No mass replacement, mass rewrite, automatic deployment, or live network change is authorized by this document.

## 10. Status vocabulary

- `NOT_INVENTORIED`
- `DISCOVERED`
- `CONTRACT_ADDED`
- `ADAPTER_UPDATED`
- `FIXTURES_VERIFIED`
- `ETHICAL_GATE_VERIFIED`
- `INTEGRATION_TESTED`
- `DEPLOYED_WITH_OWNER_APPROVAL`

Only claim the highest state supported by evidence.
