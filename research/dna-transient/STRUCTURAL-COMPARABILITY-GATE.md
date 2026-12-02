# ERIA DNA Structural Comparability Gate

**Study:** ERIA-DNA-TRANSIENT-001  
**Branch:** feature/eria-dna-transient-matrix  
**Status:** preregistered analysis gate; no cross-entry structural comparison has been run.

## Purpose

Prevent unlike crystallographic constructs from being pooled or treated as interchangeable. This gate must pass before any residue-level, atom-level, or conformational comparison is interpreted. The current A-, B-, and Z-DNA entries are literature-sourced reference models, not a matched experimental series.

## Current reference inventory

| PDB | Conformation | Sequence | Chains | Resolution | Validation caveat |
|---|---|---|---|---:|---|
| 1ZF0 | B-DNA | CCGTTAACGG | A, B | 1.50 Å | Clashscore 6.29; bond RMSZ 0.28 |
| 339D | A-DNA | GCGCGCGC | A | 2.20 Å | One acentric diffraction outlier |
| 1ZNA | Z-DNA | CGCG | A, B | 1.50 Å | Clashscore 56.00; bond RMSZ 0.99; one centric diffraction outlier |

The sequences, lengths, chain counts, resolution, and crystal constructs differ. 1ZNA carries a substantial validation-quality caveat and must not be treated as a clean baseline.

## Mandatory gates

1. **Provenance:** verify accession, source URL, retrieval timestamp, coordinate SHA-256, report SHA-256, and parser/version record.
2. **Construct identity:** record polymer sequence, chain IDs, residue numbering, chemical modifications, ligands, ions, and crystallization context for each entry.
3. **Coverage:** quantify missing residues and atoms, alternate conformations, occupancy, model count, and unresolved regions. Do not impute absent coordinates.
4. **Alignment:** define an explicit sequence/residue mapping before any coordinate superposition. Report unmapped residues and the exact atom-selection rule.
5. **Validation:** review clash, geometry, diffraction, and RSRZ outliers in the context of each structure. A quality score is a caveat, not a biological phenotype.
6. **Comparability decision:** classify each proposed pair as comparable, conditionally comparable, or not comparable, with a written reason. Different sequence/constructs require a justified matched-region comparison; otherwise keep entries descriptive and separate.
7. **Reproducibility:** record software/version, parameters, selections, exclusions, alignment mapping, and output digests. Preserve source coordinate files unchanged.
8. **Interpretation:** distinguish crystallographic model differences from solution-state dynamics, measured biological response, molecular coupling, and causation. None follows from coordinate comparison alone.

## Analysis permitted before the gate passes

- Provenance and metadata inventory.
- Per-entry validation-summary reporting.
- Sequence/chain/coverage extraction.
- Descriptive, per-entry structural summaries that retain construct identity.

## Analysis blocked pending gate review

- Pooled A/B/Z-DNA statistics.
- Direct cross-entry RMSD or geometry ranking without residue/atom mapping.
- Claims that a structural difference is caused by a transient signal, frequency, or biological intervention.
- Claims of DNA resonance, molecular coupling, or biological effect from these crystallographic records.

## Acceptance record

For each proposed pair, complete:

- Entry pair and scientific question:
- Construct/sequence mapping:
- Common residue and atom coverage:
- Missing-coordinate and alternate-location handling:
- Validation caveats reviewed:
- Alignment method and parameters:
- Comparability decision and rationale:
- Reviewer and review date:
- Output artifact and SHA-256:

**Default decision:** not comparable until documented evidence supports a narrower, explicitly mapped comparison.
