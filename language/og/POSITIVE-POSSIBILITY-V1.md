# Yoro positive-possibility exchange profile

Status: additive candidate, implemented alongside existing codecs. It does not replace or rewrite Ɣơ/2:, OG/0, or nibble-pair profiles.

## Representation

Profile identifier: yoro-star-exchange/1.

- The canonical source remains an immutable byte sequence.
- A zero byte is shown as one reversible ☆ exchange token.
- A nonzero byte remains an explicit two-digit uppercase hexadecimal token.
- Each zero byte also receives a separate · positive-possibility record containing the SHA-256 digest of the complete source and its zero-based byte offset.
- The exchange object carries profile, source digest, byte length, ordered tokens, and ordered possibility records.
- Decoding validates every token, record, offset, length, and source digest before returning bytes. It rejects malformed, missing, extra, reordered, or forged records.
- Empty input has no tokens and the SHA-256 digest of the empty byte sequence.

The · record is metadata, not a replacement byte. It cannot be decoded as a byte on its own. The ☆ token stands for exactly one zero byte, not for a bit and not for a missing value.

## Positive semantic layer

Typed interpretation is non-destructive:
- signed value below zero → boundary-signal (the original signed value remains present);
- signed zero → origin-reference;
- positive signed value → forward-magnitude;
- null → explicit-absence;
- void → intentional-no-return;
- gap with declared nonnegative capacity → reserved-capacity;
- missing → unresolved-input;
- empty byte sequence → preserved-empty-content;
- nonempty byte sequence → preserved-content.

These labels add a constructive interpretation. They do not erase negative numbers, literal zero bits, null, void, gaps, or missing data.

## Compatibility

The existing Ɣơ/2: bit-glyph encoder/decoder, OG/0 base-five envelope, nibble-pair profile, and original vector fixtures remain untouched. The JavaScript, Python, and Kotlin implementations of this profile consume the same language-neutral TSV vectors. Old readers remain available.

## Validation

Run the JavaScript test, Python unit test, and Kotlin conformance runner in CI. The shared corpus covers empty input, zero, one, leading zeros, and mixed boundary bytes; each implementation also checks all 256 single-byte values. Tampered provenance, digest mismatch, malformed tokens, and noncanonical zero spellings are rejected.

## Promotion gates

Do not make this the default codec or remove legacy adapters until full repository-wide inventory, byte-exact parity, independent review, and an explicitly authorized staged cutover with rollback are complete.
