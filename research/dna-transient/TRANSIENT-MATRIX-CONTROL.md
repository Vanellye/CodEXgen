# ERIA Transient Matrix Control Module

**Module:** `eria.transient_matrix`  
**Study:** `ERIA-DNA-TRANSIENT-001`  
**Branch:** `feature/eria-dna-transient-matrix`  
**Status:** Design specification; runtime implementation and tests pending.

## Purpose

Provide a provenance-preserving, read-only software pipeline for ordering, segmenting, comparing, and auditing transient molecular-research observations and model-derived features. "Matrix breaking" means partitioning an analytical data matrix into bounded, inspectable blocks. It does not mean breaking, modifying, stimulating, or exposing biological material.

## Evidence boundary

- Input DNA structures are reference records from RCSB PDB, not live biological samples.
- Every input and output is classified as `measured`, `derived`, `simulated`, `literature`, or `hypothesis`.
- A structural model does not establish a universal DNA resonance frequency.
- No external energy source, biological exposure, genome editing, or intervention is controlled by this module.
- Imported files are untrusted data. The module is read-only and must never execute source content from a dataset.

## Data flow

`CAPTURE → VALIDATE → ORDER → SEGMENT → COMPARE → AUDIT → REVIEW`

1. **CAPTURE:** retain source bytes or immutable source reference, accession, retrieval time, source version, and digest.
2. **VALIDATE:** check schema, units, timestamps, finite numeric values, required provenance, and evidence class. Reject malformed records; do not silently repair them.
3. **ORDER:** use source sequence/order plus monotonic event index. Wall-clock timestamps are metadata and must not silently reorder tied or clock-skewed events.
4. **SEGMENT:** partition a matrix into bounded windows using pre-registered window size and/or a declared change-point rule. Store exact row ranges and parent digest.
5. **COMPARE:** compare declared left/right or paired channels only when they share compatible units, sampling definitions, and calibration. Report raw values and derived deltas together.
6. **AUDIT:** append transformation name/version, parameters, input/output digests, exclusions, and software version.
7. **REVIEW:** keep outputs in pending status until independent review and validation are complete.

## Transient state machine

| State | Entry condition | Permitted action |
|---|---|---|
| RECEIVED | Input package arrived | Preserve original and compute digest |
| VALIDATED | Schema/provenance checks pass | Read-only analysis |
| QUARANTINED | Invalid, incomplete, or conflicting input | Preserve and report; no analysis |
| SEGMENTED | Declared partition rule applied | Emit derived block references |
| COMPARED | Compatible inputs compared | Emit derived metrics with uncertainty |
| REVIEW_REQUIRED | Analysis complete | Independent inspection |
| RELEASED | Reviewer approval recorded | Export reviewed package |
| EXPIRED | Ephemeral session ends | Report unpersisted artifacts; never claim archival |

Transitions are append-only events. No state can authorize biological exposure or intervention.

## Asymmetry and transient metrics

For paired channels (L_i) and (R_i), only after unit and acquisition compatibility checks:

- Raw difference: `delta_i = L_i - R_i`.
- Optional normalized difference: `a_i = (L_i - R_i) / (abs(L_i) + abs(R_i) + epsilon)`.
- `epsilon`, thresholds, window length, and missing-data policy must be declared before analysis and recorded. No default threshold may be interpreted as a biological boundary.
- Retain both channels, the derived value, units, uncertainty, and source row IDs.
- Report missingness, outliers, clock gaps, calibration status, and sensitivity to the declared parameters.
- A numerical asymmetry is a data property; it does not by itself establish molecular coupling, causation, or biological influence.

## Required controls

1. **Reference control:** compare against an independently sourced structure or dataset of the same declared observable.
2. **Negative computational control:** shuffled event order or a null/reference matrix, with the shuffle seed and method recorded.
3. **Symmetry control:** a declared equal-channel or mirrored synthetic fixture to verify that the asymmetry calculation returns the expected null result.
4. **Pipeline control:** duplicate the same input and verify deterministic output digests for deterministic operations.
5. **Missingness control:** remove a known subset of rows and verify that the module reports missingness rather than imputing silently.
6. **Unit-mismatch control:** provide incompatible units and verify rejection/quarantine.
7. **Provenance control:** alter one byte in a fixture and verify digest mismatch detection.

These are software/data controls. They do not involve exposing organisms, cells, or samples to energy or other agents.

## Uncertainty and evidence

- Keep measurement uncertainty distinct from numerical precision and model uncertainty.
- For derived quantities, document propagation method and assumptions.
- For simulated features, retain model, software version, parameters, convergence status, and reference comparison.
- For literature structures, retain PDB accession/revision, experimental method, resolution, validation report, construct sequence, and crystal context.
- Preserve failed, null, and contradictory results.
- Never promote `hypothesis` or `simulated` to `measured` without a separately sourced measurement record.

## Acceptance criteria

- Original inputs remain unchanged and are content-addressed.
- Every derived block resolves to a source digest and exact row range.
- Input order and tie handling are deterministic.
- Unit mismatch and missing provenance fail closed.
- Symmetry fixture produces the declared null result within a pre-registered tolerance.
- Repeat runs reproduce digests when the operation is deterministic.
- Transient mode clearly reports volatile, non-persisted output.
- No network fetch, write, actuation, exposure, or biological modification occurs inside the analysis module.
- Tests cover valid, invalid, null, asymmetric, shuffled, duplicated, and missing-data cases.

## Current limitations

This commit registers public reference structures and defines the control contract. It does **not** download coordinate files, verify their local checksums, compute molecular dynamics, infer a resonance frequency, or validate a biological effect. Those remain separate, evidence-bearing steps.
