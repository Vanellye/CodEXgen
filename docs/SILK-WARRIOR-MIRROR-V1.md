# SILK Warrior-Mirror v1

Status: first local language/keyboard integration proposal on an isolated feature branch.

## Purpose

SILK is a small, data-only symbolic language layer for ORCHID. It provides stable symbolic IDs, portable tokens, Unicode fallback compositions, and four semantic silhouette axes. The mirror is provenance-preserving: source records are referenced by ID and never rewritten by rendering.

## Mirror path

`OLPIRT origin → BOF foundation → GHOST narrative translation → $ilk provenance mirror → AshShow/V presentation`

Ash remains the structured knowledge foundation. VaN Knowledge HQ/Lumi is a destination integration target; external destination handoff is not claimed by this local implementation.

## Token grammar

- Token form: `$ilk{SILK-AXIS-001}`
- Language ID: `SILK-WARRIOR-MIRROR`
- Version: `1.0.0`
- Tokens resolve only through stable IDs in `SilkMirrorCodec`.
- Unknown tokens and source characters are preserved unchanged.
- Rendered glyphs are ordinary Unicode strings, not newly assigned Unicode code points.

## Four-axis silhouette model

Each silhouette stores four named semantic coordinates (`x`, `y`, `z`, `w`). They are a compact design vocabulary for representing shape, depth, motion, and phase. The emoji-like outputs are Unicode compositions and may render differently across fonts/devices; they are not official standardized emoji.

| ID | Name | Glyph composition | Four axes |
|---|---|---|---|
| SILK-AXIS-001 | Tetraform | ◈⃝🜂 | width / height / depth / phase |
| SILK-AXIS-002 | Hyperloop | ⟲⃞⋈ | origin / orbit / exchange / cycle |
| SILK-AXIS-003 | Prismatic | ◇⃤🜁 | facet / angle / depth / spectrum |
| SILK-AXIS-004 | Origin Cube | ⬡⃞⊙ | left / up / inward / origin |
| SILK-AXIS-005 | Phase Shell | ⦿⃟⧖ | surface / interior / rotation / time |
| SILK-AXIS-006 | Vortex Axis | ⟳⃞↗ | axis-x / axis-y / axis-z / phase-w |
| SILK-AXIS-007 | Weave Four | ⟲⋈⟲⃟ | strand-a / strand-b / cross-link / successor |
| SILK-WARRIOR-001 | Silk Warrior | ⚔⃟◇ | stance / guard / advance / resolve |

## Keyboard integration

The ORCHID IME exposes a SILK panel. Selecting a silhouette inserts its Unicode composition; the codec also provides a portable token for language-oriented workflows. Existing ORCHID symbol records, private symbols, and Samsung Keyboard fallback are unchanged.

## Provenance and safety

- Stable IDs and source lineage are retained.
- Rendering is a deterministic lookup, not executable package content.
- No network sync or external mirror write is performed by the keyboard.
- AshShow/V, Ash, and Lumi handoffs remain explicit integration targets; this local branch does not claim remote publication or synchronization.
- Existing ORCHID records are not edited by this feature.
