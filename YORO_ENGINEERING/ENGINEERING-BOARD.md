# Ɣơ parallel engineering board

Baseline: DRIVE SLOW. Workstreams may proceed in parallel only when they preserve canonical foundations and do not bypass one another's verification gates.

| Lane | Workstream | Current evidence | Next bounded target | Gate before promotion |
|---|---|---|---|---|
| A | Deterministic runtime event engine | Lifecycle seed exists; no event queue yet | Stable event schema, monotonic tick + sequence ordering, bounded queue, cancellation, deterministic replay | Property tests for ordering, capacity, duplicate IDs, cancellation, replay |
| B | Typed IR and semantic checks | Planned; no canonical typed IR promoted | Draft versioned AST/IR and type rules in an isolated profile | Canonical serialization, invalid-type tests, differential and semantic-equivalence evidence |
| C | Checkpoint and recovery | Design requirements documented; persistence not implemented | Content-addressed checkpoint schema with version and digest | Corruption, rollback, crash-recovery and compatibility tests |
| D | Trust and crypto agility | QBR/0.1 interfaces and test doubles exist | Canonical signed-manifest design and vetted-library adapter selection | Known-answer tests, key/revocation/replay checks, independent review |
| E | Three Wolves defensive security | Architecture documented; integrated agents not implemented | Static-analysis report schema and evidence-preservation contract | No untrusted execution, independent cross-check, quarantine and restore tests |
| F | Reproducible builds | CI exists; byte-identical independent build proof pending | Pin toolchain/dependencies and compare two clean builds | Matching artifact digests, provenance, SBOM and rollback record |
| G | Evolution Monitor APK | UI, snapshot generator, tests and workflows added; build pending | Pass Android tests, assemble APK, verify embedded snapshot and upload artifact | Completed CI success and artifact hash |
| H | Creative works pipeline | Folder system established | Add per-work manifests linking book/epic, art, music, version and rights | Provenance and rights review; preserve originals |

## Execution rules

- Keep each lane in an isolated branch or independently versioned profile.
- Do not change OG/0 fixtures to accommodate new runtime or creative work.
- A source file existing is not a passing test; a passing test is not a release.
- Record the exact commit and test run for every accepted change.
- Stop a lane when provenance, compatibility, authorization, or integrity is unclear.
- Merge and deploy only after the relevant gates pass and the rollback path is verified.

## Immediate order

1. Resolve the Android dependency-rate-limit failure and obtain the first verified monitor APK.
2. Build Lane A as a pure deterministic model before introducing threads or OS scheduling.
3. Develop Lane B alongside A, but do not bind runtime execution to the IR until both schemas are stable.
4. Design Lane C around explicit versioned state and testable recovery.
5. Advance D, E, and F with independent evidence; no simulated provider or single build can satisfy a production gate.
6. Link H creative artifacts to the same version/provenance discipline without merging art, music, or narrative canon into language authority.
