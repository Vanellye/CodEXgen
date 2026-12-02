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

## Phase 2 implemented: streaming FASTA reference QC

`FastaQc` reads multiline FASTA records without retaining sequence strings. It validates non-empty headers and records, requires sequence data to follow a header, checks IUPAC DNA symbols, and reports record count, total/minimum/maximum lengths, N50, A/C/G/T and ambiguous-base counts, and canonical-base GC fraction. It retains per-record lengths for N50 but not full sequence content. The parser does not infer organism, accession, assembly, chromosome identity, or annotation.

The FASTA tests cover multiline records, base composition, N50, IUPAC ambiguity, no-canonical-base GC handling, empty input, sequence-before-header, empty headers/records, and invalid symbols. DIG.tool statically checks this intake boundary; Gradle tests remain the executable verification gate.

## Phase 3 implemented: GenBank accession and annotation intake

`GenBankQc` reads GenBank flat-file records incrementally. It requires LOCUS, ACCESSION, VERSION, FEATURES, ORIGIN, and an explicit `//` record terminator. It validates IUPAC DNA symbols in ORIGIN, computes a normalized-sequence SHA-256 digest and aggregate base counts, and keeps each record's accession/version separate. It rejects missing identity fields, missing sections, empty sequence records, malformed ORIGIN symbols, and unterminated records.

The parser reports the sequence digest, not a digest of the original file bytes. The caller must independently preserve and hash the exact original source bytes and retain source provenance. The parser does not infer organism, taxon, assembly, chromosome identity, annotation release, or biological function from record text. Gradle tests cover record identity, digest/base composition, multiple records, missing fields/sections, invalid sequence symbols, empty input, and missing terminators.

## Updated sequence of work

1. **FASTA/FASTQ/GenBank intake QC:** parsers implemented; latest CI must pass before merge.
2. **Immutable reference manifest:** pin declared taxon, accession.version, assembly, sequence digest, annotation release, original-file digest, and provenance; no organism inference.
3. **Read-to-reference alignment:** only after a specific dataset and reference are declared; use a pinned aligner and record exact versions/parameters.
4. **BAM/CRAM QC:** validate sort/index, mapping, coverage/depth, duplicates, clipping, and unmapped fractions. CRAM decoding must identify its exact reference.
5. **VCF validation and exploratory evolutionary/telomere summaries:** only with compatible sample/reference metadata and independent review.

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
- [x] Streaming multiline FASTA QC parser added.
- [x] Streaming GenBank accession/annotation intake parser added.
- [x] Unit tests added for FASTQ, FASTA, and GenBank parser contracts.
- [ ] Latest CI verification of the corrected FASTQ test and new GenBank parser/tests.
- [ ] Immutable reference manifest implementation.
- [ ] Actual FASTQ/FASTA/GenBank/BAM/CRAM/VCF dataset intake.
- [ ] Reference selection for a specific dataset.
- [ ] Alignment and downstream QC/variant stages.

The three existing RCSB DNA structures (1ZF0, 339D, 1ZNA) remain structural research references, not substitutes for a sequencing reference genome or a sequencing dataset. Their structural classes and wwPDB validation caveats must remain explicit; do not pool them as interchangeable sequences.

The FASTA, FASTQ, and GenBank parsers are QC components, not an end-to-end sequencer, aligner, variant caller, or biological interpretation engine.
