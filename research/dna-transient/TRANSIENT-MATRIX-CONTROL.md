# ERIA Transient Matrix Control Module

**Module:** `eria.transient_matrix`  
**Study:** `ERIA-DNA-TRANSIENT-001`  
**Branch:** `feature/eria-dna-transient-matrix`  
**Status:** Kotlin core and CI workflow committed; repository Gradle/JUnit test task has passed on the preceding code commit; three official RCSB coordinate files and all three public wwPDB validation-report sets have been downloaded, checksummed, parsed, and retained as workflow artifacts. A Gradle/JUnit workflow run has passed; the newest branch-head rerun is still in progress.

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
- [x] Kotlin source compiled with `kotlinc`; eight repository test methods executed successfully in an isolated local harness using JUnit-compatible assertion stubs.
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
- [ ] Latest branch-head Gradle/JUnit workflow completion after the paired-asymmetry addition (previous run `46813315250` passed).
- [ ] Independent scientific review of construct comparability and any future biological association claim.

## Literature basis

DNA molecular-dynamics trajectories provide time-resolved structural information, but enhanced sampling is needed for some slow conformational transitions; see the 2024 review, DOI `10.1002/wcms.1712`. Time-resolved IR methods cover broad timescales and require careful synchronization and sample-context reporting. These support time-aware analysis, not an inference that a software-generated stream changes biology.
