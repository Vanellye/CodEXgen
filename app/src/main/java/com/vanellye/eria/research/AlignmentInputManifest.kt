package com.vanellye.eria.research

/**
 * Explicit, read-only declaration of the reads admitted to one alignment run.
 *
 * This contract binds each immutable source file to its byte digest, source reference,
 * size, layout role, and independently computed FASTQ QC summary. It does not open
 * files, calculate digests, infer metadata, or execute an aligner.
 */
data class AlignmentReadInput(
    val role: String,
    val sourceReference: String,
    val sourceSha256: String,
    val sourceSizeBytes: Long,
    val qc: FastqQcSummary
)

data class AlignmentInputManifest(
    val sampleId: String,
    val libraryId: String,
    val layout: String,
    val qualityEncoding: String,
    val reads: List<AlignmentReadInput>,
    val instrument: String? = null,
    val platform: String? = null
)

class AlignmentInputValidationException(message: String) : IllegalArgumentException(message)

object AlignmentInputManifestValidator {
    private val sha256Pattern = Regex("^[0-9a-fA-F]{64}$")

    fun validate(manifest: AlignmentInputManifest): AlignmentInputManifest {
        requireText(manifest.sampleId, "sampleId")
        requireText(manifest.libraryId, "libraryId")
        if (manifest.qualityEncoding != "Phred+33") {
            throw AlignmentInputValidationException("qualityEncoding must be explicitly Phred+33; alternate encodings are unsupported.")
        }
        val expectedRoles = when (manifest.layout) {
            "SINGLE_END" -> listOf("SINGLE")
            "PAIRED_END" -> listOf("R1", "R2")
            else -> throw AlignmentInputValidationException("layout must be SINGLE_END or PAIRED_END.")
        }
        if (manifest.reads.map { it.role } != expectedRoles) {
            throw AlignmentInputValidationException("Read roles must be exactly $expectedRoles in declared order; mates cannot be silently swapped or omitted.")
        }
        manifest.reads.forEachIndexed { index, read ->
            requireText(read.sourceReference, "reads[$index].sourceReference")
            if (!sha256Pattern.matches(read.sourceSha256)) {
                throw AlignmentInputValidationException("reads[$index].sourceSha256 must be a 64-character hexadecimal SHA-256 digest.")
            }
            if (read.sourceSizeBytes <= 0L) {
                throw AlignmentInputValidationException("reads[$index].sourceSizeBytes must be positive.")
            }
            validateQc(read.qc, index)
        }
        return manifest
    }

    private fun validateQc(qc: FastqQcSummary, index: Int) {
        if (qc.records <= 0L || qc.bases <= 0L || qc.canonicalBases < 0L || qc.ambiguousBases < 0L) {
            throw AlignmentInputValidationException("reads[$index].qc must describe non-empty FASTQ input with non-negative counts.")
        }
        if (qc.canonicalBases + qc.ambiguousBases != qc.bases ||
            qc.a + qc.c + qc.g + qc.t != qc.canonicalBases ||
            listOf(qc.a, qc.c, qc.g, qc.t).any { it < 0L }) {
            throw AlignmentInputValidationException("reads[$index].qc base counts are internally inconsistent.")
        }
        val expectedGc = if (qc.canonicalBases == 0L) null
        else (qc.g + qc.c).toDouble() / qc.canonicalBases.toDouble()
        if (qc.gcFractionCanonical != expectedGc) {
            throw AlignmentInputValidationException("reads[$index].qc canonical GC fraction does not match its base counts.")
        }
        if (!qc.meanPhred.isFinite() || qc.minimumPhred !in 0..93 ||
            qc.maximumPhred !in 0..93 || qc.minimumPhred > qc.maximumPhred ||
            qc.meanPhred < qc.minimumPhred.toDouble() || qc.meanPhred > qc.maximumPhred.toDouble()) {
            throw AlignmentInputValidationException("reads[$index].qc Phred summary is invalid.")
        }
    }

    private fun requireText(value: String, field: String) {
        if (value.isBlank()) throw AlignmentInputValidationException("$field must be explicitly supplied.")
    }
}
