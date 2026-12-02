package com.vanellye.eria.research

data class BamCramQcEvidence(
    val sampleId: String,
    val format: String,
    val alignmentSha256: String,
    val indexSha256: String,
    val referenceSequenceSha256: String,
    val validatorName: String,
    val validatorVersion: String,
    val validatorExecutableSha256: String,
    val validatorArguments: List<String>,
    val validationLogSha256: String,
    val totalRecords: Long,
    val mappedRecords: Long,
    val unmappedRecords: Long,
    val duplicateRecords: Long,
    val secondaryRecords: Long,
    val supplementaryRecords: Long,
    val meanMappingQuality: Double,
    val meanDepth: Double,
    val breadthAtOneX: Double,
    val coordinateSorted: Boolean,
    val indexReadable: Boolean,
    val referenceValidated: Boolean,
    val exitCode: Int,
    val authorized: Boolean,
    val authorizationEvidenceReference: String
)

class BamCramQcValidationException(message: String) : IllegalArgumentException(message)

/**
 * Validates a report produced by an external, pinned BAM/CRAM validator.
 * It does not decode binary alignment files or authenticate the report producer.
 */
object BamCramQcEvidenceValidator {
    private val digest = Regex("^[0-9a-fA-F]{64}$")

    fun validate(e: BamCramQcEvidence, expectedSampleId: String, expectedReferenceSha256: String): BamCramQcEvidence {
        fun requireDigest(value: String, field: String) {
            if (!digest.matches(value)) fail("$field must be a SHA-256 digest.")
        }
        if (e.sampleId.isBlank() || e.sampleId != expectedSampleId) fail("Sample identity must match the admitted sample.")
        if (e.format.uppercase() !in setOf("BAM", "CRAM")) fail("Format must be BAM or CRAM.")
        requireDigest(e.alignmentSha256, "alignmentSha256")
        requireDigest(e.indexSha256, "indexSha256")
        requireDigest(e.referenceSequenceSha256, "referenceSequenceSha256")
        requireDigest(expectedReferenceSha256, "expectedReferenceSha256")
        if (!e.referenceSequenceSha256.equals(expectedReferenceSha256, ignoreCase = true))
            fail("Alignment QC reference digest differs from pinned reference.")
        if (e.validatorName.isBlank() || e.validatorVersion.isBlank()) fail("Validator identity/version is required.")
        requireDigest(e.validatorExecutableSha256, "validatorExecutableSha256")
        requireDigest(e.validationLogSha256, "validationLogSha256")
        if (e.validatorArguments.isEmpty() || e.validatorArguments.any { it.isBlank() })
            fail("Exact non-empty validator argv is required.")
        if (e.totalRecords <= 0L || e.mappedRecords < 0L || e.unmappedRecords < 0L ||
            e.mappedRecords > e.totalRecords || e.unmappedRecords > e.totalRecords ||
            e.mappedRecords + e.unmappedRecords != e.totalRecords) fail("Mapped/unmapped counts must partition positive total records.")
        if (e.duplicateRecords < 0L || e.secondaryRecords < 0L || e.supplementaryRecords < 0L)
            fail("Alignment flag counts cannot be negative.")
        if (!e.meanMappingQuality.isFinite() || e.meanMappingQuality !in 0.0..255.0)
            fail("Mean mapping quality must be finite and within 0..255.")
        if (!e.meanDepth.isFinite() || e.meanDepth < 0.0) fail("Mean depth must be finite and non-negative.")
        if (!e.breadthAtOneX.isFinite() || e.breadthAtOneX !in 0.0..1.0)
            fail("Breadth at 1x must be a fraction from 0 to 1.")
        if (!e.coordinateSorted || !e.indexReadable) fail("Coordinate sort and readable index are required.")
        if (e.format.equals("CRAM", true) && !e.referenceValidated)
            fail("CRAM validation requires decoding against the exact pinned reference.")
        if (e.exitCode != 0) fail("External validator must exit successfully.")
        if (!e.authorized || e.authorizationEvidenceReference.isBlank()) fail("Explicit authorization evidence is required.")
        return e
    }

    private fun fail(message: String): Nothing = throw BamCramQcValidationException(message)
}
