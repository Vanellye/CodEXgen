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
- VCF for called variants;\n- SAM text for readable alignment records. BAM/CRAM remain binary formats requiring a separately pinned decoder.

For every supplied dataset, retain the original bytes or a durable source reference, SHA-256 digest, file size, acquisition/source, retrieval time, declared sample/library identifiers, instrument and library metadata when supplied, and consent/authorization status. Do not infer missing metadata. Preserve original files unchanged.

A reference must be explicitly pinned by organism/taxon, accession.version, assembly/version, sequence digest, and annotation release. No organism, taxon, assembly, or reference is presumed. Telomere and aging are research interests, not a reason to infer species, diagnosis, or phenotype.

## Phase 1: streaming FASTQ QC

`FastqQc` is a read-only streaming parser for strict four-line FASTQ with Phred+33 quality encoding. It checks headers, separators, non-empty sequences, sequence/quality length equality, IUPAC DNA symbols, and quality-character range. It reports read/base counts, canonical-base GC fraction, and mean/minimum/maximum Phred score. It rejects empty, truncated, malformed, or invalid records rather than silently skipping them.

Wrapped/multiline FASTQ and alternate quality encodings are not supported. Never guess an encoding. The caller must preserve and hash original bytes independently and link derived QC output to that digest.

## Phase 2: streaming FASTA QC

`FastaQc` reads multiline FASTA without retaining sequence strings. It validates non-empty headers/records and IUPAC DNA symbols, then reports record count, total/minimum/maximum lengths, N50, base counts, ambiguous-base count, and canonical-base GC fraction. It does not infer organism, accession, assembly, chromosome identity, or annotation.

## Phase 3: GenBank accession and annotation intake

`GenBankQc` reads GenBank flat-file records incrementally. It requires LOCUS, ACCESSION, VERSION, FEATURES, ORIGIN, and an explicit `//` terminator. It validates IUPAC DNA symbols in ORIGIN and computes a normalized-sequence SHA-256 digest and base counts for each record. It rejects missing identity fields/sections, empty sequence records, malformed ORIGIN symbols, and unterminated records.

The sequence digest is not the digest of original file bytes. The caller must independently preserve and hash the exact source bytes and retain source provenance. The parser does not infer taxon, assembly, chromosome identity, annotation release, or biological function.

## Phase 4: explicit reference manifest validation

`DnaReferenceManifest` and `ReferenceManifestValidator` require taxon ID/label, accession.version, assembly, sequence digest, annotation release, source reference, original-source digest and size, UTC retrieval timestamp, and authorization evidence. The validator rejects missing metadata, unversioned accessions, malformed digests, negative file sizes, invalid UTC calendar timestamps, and absent authorization. It supplies no defaults and does not choose an organism or reference.

This is a validated declaration, not proof that the external accession, sequence digest, assembly, or authorization evidence is authentic. Those must be independently verified against the source before use.

## Phase 5: alignment run provenance contract

`AlignmentRunManifest` and `AlignmentRunManifestValidator` define the evidence required to describe a reproducible alignment invocation: sample identifier, one single-end or two paired-end input read digests and source references, validated pinned reference manifest, aligner name/version, exact argument vector, output format (SAM/BAM/CRAM), output digest, execution-log digest, run environment, UTC execution timestamp, and authorization evidence.

The validator rejects missing read/source pairs, malformed digests, missing tool/version/arguments, unsupported output formats, invalid timestamps, and missing authorization. The contract is declarative only: it does not invoke an aligner, verify that a declared binary produced an output, validate alignment semantics, or certify container/runtime identity. The recorded command arguments are an argument vector, not a shell string; execution adapters must avoid shell interpolation and preserve exact logs and tool/container digests.

No alignment has been run. Do not proceed until a real authorized read dataset and independently verified reference manifest are supplied.

## Phase 6: explicit alignment input gate

`AlignmentInputManifest` and `AlignmentInputManifestValidator` bind each read to its declared role, immutable source reference, original-byte SHA-256, positive source size, and FASTQ QC summary. The manifest requires explicit sample/library identifiers, explicit single-end or paired-end layout, and explicit Phred+33 encoding. Paired-end inputs must be supplied in R1/R2 order; missing, swapped, or duplicated mate roles are rejected rather than auto-corrected. QC evidence is checked for internally consistent base counts, canonical GC fraction, and finite bounded Phred statistics. Instrument/platform labels are retained only when supplied.

This remains a declaration/validation gate: it does not read files, calculate source digests, prove source authenticity, or infer sample identity. The caller must hash the exact original bytes and ensure the QC summary was produced from those same bytes before admission.

## Phase 7: pinned alignment execution evidence gate

`PinnedAlignmentTool` requires an explicit aligner name/version, executable SHA-256, runtime-image SHA-256, and source reference. `AlignmentExecutionEvidence` binds a completed run to the admitted sample, input-manifest digest, exact reference-sequence digest, argv vector, output format, output digest, stdout/stderr/combined-log digests, exit status, UTC start/finish times, and authorization evidence. The validator rejects sample/reference mismatches, invalid input/reference declarations, unpinned tool/runtime digests, missing artifact digests, unsupported formats, nonzero exit status, invalid/reversed timestamps, and missing authorization.

This is an evidence-validation boundary, not a process launcher. It does not calculate any digest, execute a tool, prove that the declared executable/runtime produced the artifacts, or validate SAM/BAM/CRAM contents. A production runner must invoke a fixed, independently verified executable without shell interpolation and durably preserve all evidence.

## Next sequencing stages

1. **Alignment execution adapter:** select a pinned aligner/version only after dataset/reference declaration; run with explicit argv, retain stdout/stderr, exit status, tool/container digest, and input/output digests.
2. **BAM/CRAM QC:** validate format, sort/index integrity, mapping statistics, coverage/depth, mapping quality, duplicates, clipping, and unmapped fractions. CRAM decoding must use the exact pinned reference.
3. **VCF validation:** validate schema, sample/reference compatibility, contig names/lengths, genotype missingness, depth/quality filters, annotation release, and provenance.
4. **Exploratory interpretation:** evolutionary and telomere-related summaries only where organism, assay, coverage, and annotation support them; independent review before conclusions.

## Release gates

- No dataset processing until input provenance and authorization are recorded.
- No alignment until taxon, accession.version, assembly, and reference digest are fixed and independently checked.
- No cross-sample comparison until sample identity, assay/library compatibility, and batch effects are reviewed.
- No silent record drops, implicit file conversion, guessed quality encoding, or automatic reference substitution.
- Report all exclusions, warnings, missingness, and uncertainty.
- Reproducibility requires exact tool versions, arguments, environment/container identity, logs, and input/output SHA-256 digests.
- Independent review is required before promoting findings beyond exploratory analysis.

## Current status

- [x] Streaming strict four-line FASTQ/Phred+33 QC parser and tests.
- [x] Streaming multiline FASTA QC parser and tests.
- [x] GenBank accession/annotation intake parser and tests.
- [x] Explicit reference manifest validator and tests.
- [x] Alignment run provenance contract and tests added; CI passed on commit d048d73.
- [x] Alignment input layout/provenance/QC gate and tests added; CI passed on commit 4be2be9.
- [x] Pinned alignment execution evidence gate and tests added; latest CI pending.
- [ ] Alignment process runner and pinned tool selection.
- [ ] Actual authorized FASTQ/FASTA/GenBank/BAM/CRAM/VCF dataset intake.
- [ ] Independently verified reference selection for a specific dataset.
- [ ] Alignment execution and BAM/CRAM binary decoding/index/coverage validation.\n- [ ] Independent VCF allele/reference normalization, depth/quality filters, annotation and caller-provenance validation.

The three existing RCSB DNA structures (1ZF0, 339D, 1ZNA) remain structural research references, not substitutes for a sequencing reference genome or sequencing dataset. Their structural classes and wwPDB validation caveats must remain explicit; do not pool them as interchangeable sequences.

These parsers and manifest validators are QC/provenance components, not an end-to-end sequencer, aligner, variant caller, or biological interpretation engine.
