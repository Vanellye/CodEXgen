# GHOST–OLPIRT–SILK Mirror Bridge

Status: local contract and adapter boundary defined; external destination handoff remains pending.

## Flow

1. **OLPIRT** — immutable origin identity and source attribution.
2. **BOF** — foundation/normalization boundary; preserve original source text.
3. **GHOST** — narrative translation layer. It may add a derived description but cannot replace the source payload.
4. **$ilk mirror** — assigns stable SILK IDs, language tokens, and four-axis silhouette metadata.
5. **AshShow/V** — presentation destination.
6. **Ash** — structured knowledge destination.
7. **Lumi / VaN Knowledge HQ** — additional knowledge-hub target, not activated by this local adapter.

## Integrity rules

- Every mirrored record carries its source ID and origin.
- Derived text and glyphs are marked as derived; source text is preserved separately.
- Updates append a new version with a parent reference; they do not overwrite the source.
- Unknown glyphs and unknown fields are retained by the transport layer where possible.
- Destination writes require a separately configured, user-authorized connector and receipt.
- No credentials, API keys, or destination URLs are embedded in this repository.

## Gallery publication

- Provisional public gallery: https://silk-warrior-mirror.vercel.app
- Registry: 64 generated symbols across eight families and eight temporal trail phases.
- Each record includes a language token, `emoji_4d` artwork, Unicode and ASCII fallbacks, four-axis metadata, vector paths, and deterministic provenance hashes.
- All entries remain provisional and human-review-required; publication of the gallery does not approve the symbols for language standardization.

## Current boundary

This branch implements the local SILK codec, the ORCHID keyboard insertion surface, and a versioned transfer schema. It does **not** claim that AshShow/V, Ash, or Lumi have received data. The destination registry intentionally marks each handoff pending until a real connector and receipt are available.
