# Ɣơ dialect crossbreeds — proposal registry

Status: new proposals derived from the draft Origin, Direction & Motion symbol registry. Nothing in this file freezes phonology or changes byte-level profiles.

## Composition rule
Every crossbreed is a typed profile with its own version, grammar, evidence labels, and conformance vectors. Glyphs are interpreted only within the declared profile. A crossbreed cannot redefine a canonical byte token or erase source provenance.

## First family

| Profile | Source concept | Typed responsibility |
|---|---|---|
| Yaro | Original intent and evolved expression | Attach intent, semantic roles, and review status without rewriting payloads. |
| yoro | Reversible byte and sequence operations | Read, transform, validate, and emit byte-exact values under bounded rules. |
| Origin | Dot and star delegation | Link a represented value to immutable source identity, digest, length, and offset. |
| Direction | Ẅ and ° | Describe typed transitions, direction constraints, and boundaries between named domains. |
| Intersection | u.v. | Join two or more declared lineages only when their types and provenance contracts are compatible. |
| Motion | ☆ MOTION ☆ | Record ordered creation, transformation, reception, validation, and return events. |
| Composition | &&& | Compose independently versioned profiles while preserving parent identities and transformation order. |
| Four-strand lineage | 4 | Bind origin/source, native symbol or code location, documentation, and validation evidence. |

## Required semantic distinctions
- ov is the original narrative or initial intent and remains immutable.
- uv is an evolved positive expression and requires semantic review; it does not overwrite ov.
- A dot can be a byte-group separator in one codec and an origin locator in the Origin profile. The profile ID disambiguates it.
- A star can be a bit-zero symbol, an exchange-view zero reference, or a named event marker in another profile. These are not interchangeable.
- Zero, null, absent, empty, and missing are distinct typed states.
- A transition marker is not a physical unit or claim of extra physical dimensions.

## Crossbreed candidates

### Yaro × yoro — intent-preserving transformation
Yaro supplies the declared intent and semantic review annotations; yoro supplies deterministic byte operations. The output carries the original bytes, input digest, operation identity, and a separately stored semantic annotation.

### Origin × Direction — provenance-guided transition
An origin record names the source digest and offset. A direction record names source and destination domains, allowed rule, constraints, and permissions. The transition is rejected if either endpoint or rule is undeclared.

### Intersection × Motion — lineage-aware event flow
u.v. composes compatible lineages. ☆ MOTION ☆ records each event in order, including parent IDs and validation outcome. A failed validation cannot be rewritten as a successful return.

### Yaro × Origin × Composition — intent-preserving lineage braid
Yaro's ov/uv distinction is attached to the four-strand reference graph. &&& composes profiles without flattening their ancestry. The 4-strand record links origin, source location, documentation, and test evidence.

## Evolution protocol
1. Propose a dialect with a unique profile ID and explicit version.
2. Define its grammar, types, allowed effects, and prohibited implicit behavior.
3. Add golden vectors and negative tests for ambiguous or malformed inputs.
4. Test each parent profile independently, then test the crossbreed.
5. Record source provenance and a deterministic build manifest.
6. Promote only after review; future changes create a new profile version rather than mutating a frozen one.

## Safety boundary
Parsing and verification are non-executing. Filesystem, network, process, location, and financial effects require explicit capabilities and separate authorization. The language does not claim literal quantum behavior, physical energy transfer, or supernatural authority from symbolic metaphors.