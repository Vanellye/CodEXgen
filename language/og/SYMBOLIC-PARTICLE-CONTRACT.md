# Ɣơ / OG Symbolic Particle Contract v0.1

Status: additive design contract; existing codec profiles remain authoritative.
Branch: feature/yoro-og-contract-authority-20261212

## Definition

A symbolic particle is a typed information unit used by the OLPIRT symbolic layer. It is a data-model concept, not a claim about a physical particle.

The symbolic layer separates:
1. payload bytes,
2. codec profile,
3. framing and metadata,
4. integrity and provenance,
5. optional cryptographic protection.

## Immutable profile boundaries

- OG/0 remains its existing base-5 syllable envelope and byte mapping.
- Ɣơ/2 remains its existing eight-symbol-per-byte profile using `☆` and `k`, with prefix `Ɣơ/2:`.
- Ɣơ/1 remains unresolved. Do not promote the nibble-pair candidate, the 11-bit candidate, or any reconstruction without authentic source and golden fixtures.
- No implementation may auto-detect a profile from glyph appearance alone.
- No change to historical fixtures is permitted as part of this contract.

## Proposed unit envelope

A transport-level symbolic unit may carry:

```json
{
  "unit_id": "stable opaque identifier",
  "profile_id": "OG/0 | Ɣơ/2 | unresolved Ɣơ/1",
  "payload_kind": "bytes | utf8-text",
  "byte_length": 0,
  "encoded_payload": "",
  "integrity": {
    "algorithm": "sha-256",
    "digest": ""
  },
  "provenance": {
    "source_ref": "",
    "created_at": "",
    "producer_version": ""
  }
}
```

This is a proposed transport envelope, not a change to the codec wire format. Identifiers and timestamps must be validated by the implementation. Empty placeholder values above are schema examples only.

## Processing rules

- Convert text to bytes using an explicitly named character encoding (UTF-8 where selected).
- Invoke only the codec named by `profile_id`.
- Verify decoded byte length and integrity digest before accepting a unit.
- Reject unknown profile IDs, malformed envelopes, invalid byte sequences, and mismatched lengths.
- Keep binary payloads binary; do not silently normalize, trim, case-fold, or rewrite encoded glyph sequences.
- Integrity digests detect changes; they do not encrypt data or authenticate the sender.
- If confidentiality/authentication is required, wrap the unit in a separate authenticated-encryption envelope. Keep key material out of source code, logs, fixtures, and chat.

## Compatibility gates

- Existing OG/0 vectors pass unchanged.
- Existing Ɣơ/2 vectors pass unchanged in JavaScript, Python, and Kotlin adapters.
- Cross-adapter fixtures prove identical bytes and canonical framing.
- Corruption, truncation, wrong-profile, invalid UTF-8, and metadata-tampering tests are rejected.
- Ɣơ/1 compatibility remains blocked until original source and historical golden fixtures are recovered and hashed.
- A round-trip test is not historical compatibility proof unless its expected vectors are independently sourced.

## Relationship to the OLPIRT particle field

A renderer may display symbolic units as nodes, glyphs, or connected clusters. The renderer MUST preserve the source profile ID and provenance in accessible details. Rendering is presentation only and never changes payload bytes.

## References

- Unicode Consortium UTF-8 FAQ: https://www.unicode.org/faq/utf_bom.html
- IETF RFC 3629: https://www.rfc-editor.org/rfc/rfc3629
