# ERIA Transient Matrix Control Module

**Module:** `eria.transient_matrix`  
**Study:** `ERIA-DNA-TRANSIENT-001`  
**Branch:** `feature/eria-dna-transient-matrix`  
**Status:** Kotlin stream, paired-asymmetry, lossless-ingress, and SHA-256-framed append-only file journal code committed. 22 JUnit test methods are present. DIG.tool inspection and Gradle/Android CI are being run against the latest commits; target-device power-loss validation remains outstanding. Official RCSB coordinates and wwPDB validation reports for three reference entries were retrieved, checksum-verified, and retained as workflow artifacts. Latest full verification: workflow run `46813826118` on commit `9c7766954df28db05a15a37864d5bc389cd8a9c7` — all three jobs passed.

## Purpose and boundary

A provenance-preserving, read-only software pipeline for time-indexing, segmenting, comparing, and auditing transient molecular-research observations and model-derived features. "Matrix breaking" means partitioning analytical matrices into bounded, inspectable blocks. It does not mean breaking, modifying, stimulating, or exposing biological material.

The proposed innovative biological question is a **hypothesis only**: whether reproducible time-dependent signatures in an authorized molecular measurement stream are associated with independently observed structural-state changes. The software computes temporal descriptors; it does not induce, validate, or claim a biological effect.

## Time-indexed stream contract

Each point carries:
- strictly ascending `eventIndex` (authoritative acquisition/order key);
- source timestamp in nanoseconds (retained as metadata; clock regressions are flagged, never silently reordered);
- finite numeric value and explicit unit;
- evidence class, source reference, and SHA-256 provenance digest.

The Kotlin analyzer:
1. rejects empty streams, non-finite values, missing provenance, invalid SHA-256 values, non-ascending event indices, and mixed units;
2. preserves event order even when source clocks regress;
3. segments the stream into declared fixed-size windows;
4. emits mean, minimum, maximum, net change, and endpoint slope where elapsed time is valid;
5. retains source digests and labels output as derived, with an explicit non-causality interpretation.

The paired-stream extension now computes signed asymmetry `L - R` and normalized asymmetry `(L - R) / (abs(L) + abs(R) + epsilon)`. Pairing requires matching ascending event indices, matching units, valid source digests, and timestamps within a predeclared tolerance. `epsilon` and timestamp tolerance are explicit analysis parameters. Symmetric and mirrored-stream fixtures are controls; asymmetry remains a descriptive property, not a biological effect. Future change-point detection, lagged cross-correlation, and uncertainty propagation must be preregistered and benchmarked against shuffled-order, mirrored/symmetric, duplicate-input, missingness, and unit-mismatch controls.

## Data flow

`CAPTURE → VALIDATE → ORDER → SEGMENT → DERIVE → AUDIT → REVIEW`

- CAPTURE: retain immutable source bytes or reference, accession, retrieval time, source version, and digest.
- VALIDATE: check schema, units, timestamps, finite values, required provenance, and evidence class.
- ORDER: event index is authoritative; timestamps are descriptive and clock anomalies are surfaced.
- SEGMENT: fixed-size windows are explicit and reproducible.
- DERIVE: calculate transparent descriptive features only.
- AUDIT: record transformation/version, parameters, input/output digests, exclusions, and software version.
- REVIEW: pending until independent review and validation.

## Evidence classes

`measured`, `derived`, `simulated`, `literature`, `hypothesis`. Never promote simulated or hypothesis results to measured. A numerical transient or asymmetry is a property of the data, not evidence of molecular coupling, causation, or biological influence.

## Safe operating boundary

Read-only ingestion of appropriately authorized external data and in-silico/literature analysis only. No biological exposure instructions, stimulation hardware controls, interventions, genome editing, or automated biological actuation are supported. Simulations do not validate biological effects.

## Verification status

- [x] Existing control contract and three public structural reference records fetched from the feature branch.
- [x] Kotlin time-series core and paired-stream asymmetry analyzer added to the isolated feature branch; thirteen JUnit test methods now cover both analyzers.
- [x] Kotlin/Android Gradle unit-test job passed in workflow runs `46813803361` and `46813826118`, including the paired-asymmetry test suite.
- [x] Edge cases include partial final windows, timestamp regressions, signed-Long timestamp-span overflow, evidence separation, empty streams, mixed units, duplicate event indices, invalid digests, and non-finite values.
- [x] GitHub Actions workflow added for the real Gradle unit-test task and official RCSB mmCIF download/checksum artifact.
- [x] Repository Gradle/JUnit task passed in workflow run `46813230312` on commit `24399887888c16fc808295113d31c9be6b285b9c`.
- [x] Official RCSB coordinate files for 1ZF0, 339D, and 1ZNA downloaded successfully; all three SHA-256 checksums independently re-verified after artifact download.
- [x] All three files passed mmCIF parsing with Biopython; atom-site records were found (570, 178, and 242 respectively).
- [x] Retrieval artifact `eria-dna-reference-coordinates` retained in GitHub Actions run `46813650841`; artifact ID `15570974977`, expires 2027-01-01.
- [x] Official wwPDB validation report sets retrieved for all three entries: summary PDF, full PDF, validation mmCIF, XML, and two map-coefficient mmCIF files per accession.
- [x] All downloaded report files passed gzip integrity checks; all 25 files listed in the report SHA256SUMS manifest independently verified after artifact download.
- [x] Validation mmCIF reports parsed successfully; report dates: 1ZF0 (2026-03-08), 339D (2026-03-05), 1ZNA (2026-03-08).
- [x] Validation report artifact `eria-wwpdb-validation-reports` retained in workflow run `46813650841`; artifact ID `15571098909`, expires 2027-01-01.
- [x] Preliminary structural-quality review recorded: clashscore / bond RMSZ — 1ZF0 6.29 / 0.28; 339D 7.78 / 0.47; 1ZNA 56.00 / 0.99. 1ZNA also reports one centric diffraction outlier; treat it as a quality caveat, not a clean reference.
- [x] Paired-stream asymmetry analyzer added with signed and normalized differences, strict event alignment, unit checks, source digests, and declared timestamp tolerance; symmetric/mirrored fixtures added.
- [x] Latest full workflow run `46813826118` passed all three jobs: Kotlin/Android unit tests, RCSB coordinate retrieval, and wwPDB validation-report retrieval. The paired-asymmetry code/test commit `59f0f01b9f7b54df6d23f156d050559a44581cfe` was also tested successfully in run `46813803361`.
- [x] Lossless ingress contract and six regression tests added; gap/backpressure, failed-write retry, idempotent replay, conflicting duplicate protection, cursor restore, and provenance validation are covered by fake-journal tests.
- [x] SHA-256-framed append-only file journal added with `FileChannel.force(true)`, strict sequence checks, idempotent replay, checksum verification, and fail-closed truncated/corrupt-tail handling.
- [x] Three file-journal regression tests added for restart/replay, gap and duplicate protection, and truncated-tail detection.
- [x] DIG.tool static inspection script and dedicated workflow job added; inspection step passed in run `46815317836`; updated inspection includes file-journal integrity checks.
- [ ] Latest Gradle/JUnit and DIG.tool workflow run completes successfully for all 22 test methods.
- [ ] Validate on target Android hardware under process kill, power loss, disk-full, and storage error conditions before making a production zero-droppage claim.
- [ ] Independent scientific review of construct comparability and any future biological association claim.
- [ ] Add a reproducible structural-reference comparison layer only after construct metadata, chain mapping, missing-residue coverage, and validation outliers are reviewed; do not pool unlike A-, B-, and Z-DNA constructs as if they were interchangeable.

## Literature basis

DNA molecular-dynamics trajectories provide time-resolved structural information, but enhanced sampling is needed for some slow conformational transitions; see the 2024 review, DOI `10.1002/wcms.1712`. Time-resolved IR methods cover broad timescales and require careful synchronization and sample-context reporting. These support time-aware analysis, not an inference that a software-generated stream changes biology.


## Latest verified CI artifacts

Workflow run `46813826118` completed successfully on `feature/eria-dna-transient-matrix` at commit `9c7766954df28db05a15a37864d5bc389cd8a9c7`.

- Coordinate artifact: `eria-dna-reference-coordinates`, artifact ID `15572750339`, GitHub SHA-256 digest `d85bf608d4cc5e77b07a5859c17f75811603fd6c5ff23b58207952ddc579db97`, expires 2027-01-01. [Download from workflow run](https://github.com/Vanellye/CodEXgen/actions/runs/46813826118/artifacts/15572750339).
- Validation artifact: `eria-wwpdb-validation-reports`, artifact ID `15572029492`, GitHub SHA-256 digest `31eabe1dcbd7c071ff20756b3d77324fb7ba84b7d3f43bcd476a52877ed60fa0`, expires 2027-01-01. [Download from workflow run](https://github.com/Vanellye/CodEXgen/actions/runs/46813826118/artifacts/15572029492).
- These are immutable workflow outputs; artifact digests are the values reported by GitHub Actions. Earlier report artifact `15571098909` was independently downloaded and its manifest checksums verified.


## Zero-droppage ingress and DIG.tool gate

The new `LosslessTransientIngress` is a synchronous sequencing gate over a `TransientAppendOnlyJournal` storage interface. It applies backpressure when an event index is missing, rejects regressions, accepts an identical retry idempotently, rejects conflicting duplicates, validates provenance and finite values, and advances its cursor only after `appendAndSync` returns successfully.

**Important implementation boundary:** this is a journal contract and ingress gate, not yet a concrete durable storage adapter. Production zero-droppage cannot be claimed until an append-only journal implementation is added and tested against actual storage durability, crash/restart recovery, partial writes, concurrent producers, disk-full behavior, and power-loss conditions. The current fake journal validates the interface semantics only. No event should be acknowledged upstream merely because it entered an in-memory queue.

DIG.tool is used as an inspection/verification workflow, not device execution. Its static gate checks the append-only journal boundary, contiguous sequencing, retry/idempotency tests, cursor recovery, and provenance guards. A DIG static pass is not a substitute for Gradle/JUnit or storage-adapter tests.



**Storage note:** `FileChannel.force(true)` is a best-effort durable-file boundary governed by the underlying Android filesystem and hardware. This implementation does not yet fsync the parent directory after first-time journal creation, and it deliberately refuses to auto-repair a partial tail. Those behaviors must be exercised and resolved on the target device before production deployment.
