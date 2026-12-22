# Positive Ascension fixture corpus

These fixtures define the experimental profile `zero-droppage-positive-ascension/1`.
They do not change OG/0, Ɣơ/2, the unresolved Ɣơ/1 authority record, or any historical
fixture. The corpus is a specification-level conformance target, not proof that a
native .og interpreter exists.

Files:
- `zero-droppage-positive-ascension-v1.json` — base domain and preservation vectors.
- `zero-droppage-positive-ascension-v1-edge-vectors.json` — exact IEEE subnormal
  boundary, stable-tie, unresolved, and audit-accounting vectors.
- `../zero-droppage-positive-ascension-v1-ir.og` — declarative typed IR contract.
  It is not executable source until a reviewed .og grammar and interpreter exist.

Important distinctions:

- The original source lexeme and bytes remain immutable, including literal zero.
- The `0` in the ten-boundary negative lane is a polarity sentinel, not a rewrite
  of source data to numeric zero.
- `DIG_DEEPER` requests exact, scale-aware reevaluation below the actual IEEE-754
  minimum positive subnormal: (2^{-149}) for binary32 and (2^{-1074}) for binary64.
  The significand precision (24/53 bits) is not the subnormal exponent.
- Numeric comparison is exact rational arithmetic; IEEE-754 conversion is forbidden
  in the evaluator path. Capacity limits produce retained unresolved records.
- Original stream order follows strictly increasing event indices and is never mutated.
- The derived positive projection is sorted by exact numeric value ascending; ties retain source order.
- `11` requires independently identified divergence evidence. It is rejected
  without that evidence.
- Values outside the declared domain are retained or rejected explicitly; they
  are never silently coerced.

The edge corpus contains exact decimal lexemes for both minimum-subnormal equality
boundaries, plus below/above cases. The 1076-character binary64 boundary lexeme is
intentional: it encodes (2^{-1074}) exactly as a finite decimal, avoiding a host-float
round trip.

The repository's existing Python unittest framework validates the original profile
and fixture contract only. It does not execute this IR. Native .og execution,
edge-vector runtime conformance, and production behavior remain unimplemented and
must be independently verified before promotion.
