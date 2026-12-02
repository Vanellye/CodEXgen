# ERIA DNA Sequencing QC — Phase 1

**Study family:** ERIA evolutionary gene-data engineering  
**Repository:** `Vanellye/CodEXgen`  
**Working branch:** `feature/eria-dna-transient-matrix`  
**Mode:** observational, read-only bioinformatics

## Purpose

Establish a reproducible intake and quality-control gate for authorized existing sequencing datasets. This phase does not create or modify biological material, alter sequences, or make clinical claims. No real sequencing dataset has been ingested by this workflow yet.

## Input formats and source controls

Planned inputs:
- FASTQ for raw reads;
- FASTA and GenBank for reference sequences and annotated records;
- BAM/CRAM for aligned reads;
- VCF for called variants.

For every supplied dataset, retain the original bytes or a durable source reference, SHA-256 digest, file size, acquisition/source, retrieval time, declared sample/library identifiers, instrument and library metadata when supplied, and consent/authorization status. Do not infer missing metadata. Preserve the original files unchanged.

A reference must be explicitly pinned by organism/taxon, accession, assembly/version, sequence digest, and annotation release. The user's previously selected organism profile is “Other”; therefore no human reference or assembly is presumed. Telomere and aging are research interests, not a reason to infer species, diagnosis, or phenotype.

## Phase 1 implemented: streaming FASTQ QC

`FastqQc` is a read-only, streaming parser for the strict four-line FASTQ subset with Phred+33 quality encoding. It:
- processes records incrementally and retains aggregate counts only;
- checks headers, separators, non-empty sequences, sequence/quality length equality, IUPAC DNA symbols, and Phred+33 character range;
- reports read count, total bases, A/C/G/T counts, ambiguous-base count, canonical-base GC fraction, and mean/minimum/maximum Phred score;
- rejects empty, truncated, malformed, or invalid records rather than silently skipping them.

The parser does not support wrapped/multiline FASTQ records or alternate quality encodings. These must be identified and normalized by a separately documented, lossless adapter before intake; never guess an encoding. The caller must preserve and hash the original input bytes independently. Aggregate QC output is derived evidence and must retain a link to that source digest.

## Next sequencing stages (not yet implemented)

1. **Intake manifest:** immutable sample/library metadata, file digests, reference accession/version, tool versions, and authorization record.
2. **Read QC expansion:** adapter/contaminant screening only against declared, versioned screening references; report exclusions and parameters.
3. **Alignment:** use a pinned, validated reference and versioned aligner configuration; retain command line, logs, mapping statistics, and output digests.
4. **BAM/CRAM QC:** verify sort/index integrity, coverage distribution, depth, mapping quality, duplicate rate, clipping, and unmapped fraction. CRAM decoding must identify its exact reference.
5. **Variant review:** validate VCF schema/reference compatibility, genotype missingness, depth/quality filters, annotation release, and provenance. No variant is interpreted without its sample and reference context.
6. **Research interpretation:** evolutionary and telomere-related summaries only where the chosen organism, assay, coverage, and annotation make the analysis valid. Distinguish observed sequence evidence from literature, derived metrics, and hypotheses.

## Release gates

- No dataset processing until input provenance and authorization are recorded.
- No alignment until organism, reference accession/build, and reference digest are fixed.
- No cross-sample comparison until sample identity, assay/library compatibility, and batch effects are reviewed.
- No silent record drops, implicit file conversion, guessed quality encoding, or automatic reference substitution.
- Report all exclusions, warnings, missingness, and uncertainty.
- Reproducibility requires exact tool versions, parameters, commands, logs, and input/output SHA-256 digests.
- Independent review is required before promoting findings beyond exploratory analysis.

## Current status

- [x] Streaming strict four-line FASTQ/Phred+33 QC parser added.
- [x] Unit tests added for counts, GC calculation, quality summaries, IUPAC ambiguity, truncation, malformed records, invalid bases, and invalid quality characters.
- [ ] Latest CI execution of the new FASTQ tests.
- [ ] Actual FASTQ/FASTA/GenBank/BAM/CRAM/VCF dataset intake.
- [ ] Reference selection for the specific dataset.
- [ ] Alignment and downstream QC/variant stages.

The three existing RCSB DNA structures (1ZF0, 339D, 1ZNA) remain structural research references, not substitutes for a sequencing reference genome or a sequencing dataset. Their structural classes and wwPDB validation caveats must remain explicit; do not pool them as interchangeable sequences.

## Phase 2 implemented: streaming FASTA reference QC

`FastaQc` reads multiline FASTA records without retaining sequence strings. It validates non-empty headers and records, requires sequence data to follow a header, checks IUPAC DNA symbols, and reports record count, total/minimum/maximum lengths, N50, A/C/G/T and ambiguous-base counts, and canonical-base GC fraction. It retains per-record lengths for N50 but not full sequence content. The parser does not infer organism, accession, assembly, chromosome identity, or annotation.

The FASTA tests cover multiline records, base composition, N50, IUPAC ambiguity, no-canonical-base GC handling, empty input, sequence-before-header, empty headers/records, and invalid symbols. DIG.tool statically checks this intake boundary; Gradle tests remain the executable verification gate.

## Updated sequence of work

1. **FASTA/FASTQ QC:** implemented for strict four-line Phred+33 FASTQ and multiline IUPAC DNA FASTA.
2. **GenBank accession and annotation intake:** next; parse LOCUS/ACCESSION/VERSION/FEATURES/ORIGIN with explicit record boundaries, preserving source bytes and rejecting malformed records.
3. **Reference manifest:** pin taxon, accession.version, assembly, sequence digest, annotation release, and provenance; do not infer organism.
4. **Read-to-reference alignment:** only after a specific dataset and reference are declared; use a pinned aligner and record exact versions/parameters.
5. **BAM/CRAM QC:** validate sort/index, mapping, coverage/depth, duplicates, clipping, and unmapped fractions.
6. **VCF validation and exploratory evolutionary/telomere summaries:** only with compatible sample/reference metadata and independent review.

The FASTA and FASTQ parsers are QC components, not an end-to-end sequencer, aligner, variant caller, or biological interpretation engine.
