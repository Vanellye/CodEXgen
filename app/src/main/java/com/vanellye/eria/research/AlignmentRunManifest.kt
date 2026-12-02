package com.vanellye.eria.research

/**
 * Reproducibility record for a single read-to-reference alignment invocation.
 *
 * This is a declaration/validation contract only. It does not execute an aligner,
 * download reference data, or certify that a declared tool produced an output.
 */
data class AlignmentRunManifest(
    val sampleId: String,
    val inputReadSha256: List<String>,
    val inputReadSourceReferences: List<String>,
    val reference: DnaReferenceManifest,
    val alignerName: String,
    val alignerVersion: String,
    val commandArguments: List<String>,
    val outputFormat: String,
    val outputSha256: String,
    val executionLogSha256: String,
    val runEnvironment: String,
    val executedAtUtc: String,
    val authorized: Boolean,
    val authorizationEvidenceReference: String
)

class AlignmentManifestValidationException(message: String) : IllegalArgumentException(message)

object AlignmentRunManifestValidator {
    private val sha256Pattern = Regex("^[0-9a-fA-F]{64}$")
    private val timestampPattern = Regex("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z$")

    fun validate(manifest: AlignmentRunManifest): AlignmentRunManifest {
        requireText(manifest.sampleId, "sampleId")
        requireText(manifest.alignerName, "alignerName")
        requireText(manifest.alignerVersion, "alignerVersion")
        requireText(manifest.runEnvironment, "runEnvironment")
        requireText(manifest.authorizationEvidenceReference, "authorizationEvidenceReference")

        if (manifest.inputReadSha256.isEmpty() || manifest.inputReadSha256.size !in 1..2) {
            throw AlignmentManifestValidationException("Provide one single-end or two paired-end input read digests.")
        }
        if (manifest.inputReadSourceReferences.size != manifest.inputReadSha256.size ||
            manifest.inputReadSourceReferences.any { it.isBlank() }) {
            throw AlignmentManifestValidationException("Each read digest must have one non-empty source reference.")
        }
        manifest.inputReadSha256.forEachIndexed { index, digest ->
            requireDigest(digest, "inputReadSha256[$index]")
        }
        if (manifest.commandArguments.isEmpty() || manifest.commandArguments.any { it.isBlank() }) {
            throw AlignmentManifestValidationException("Record the exact non-empty aligner argument vector.")
        }
        val format = manifest.outputFormat.uppercase()
        if (format !in setOf("SAM", "BAM", "CRAM")) {
            throw AlignmentManifestValidationException("outputFormat must be SAM, BAM, or CRAM.")
        }
        requireDigest(manifest.outputSha256, "outputSha256")
        requireDigest(manifest.executionLogSha256, "executionLogSha256")
        if (!isValidUtcTimestamp(manifest.executedAtUtc)) {
            throw AlignmentManifestValidationException("executedAtUtc must be a valid UTC ISO-8601 timestamp ending in Z.")
        }
        if (!manifest.authorized) {
            throw AlignmentManifestValidationException("Alignment requires an explicit authorization record.")
        }
        if (manifest.reference.sequenceSha256.isBlank()) {
            throw AlignmentManifestValidationException("Alignment requires a pinned reference sequence digest.")
        }
        try {
            ReferenceManifestValidator.validate(manifest.reference)
        } catch (error: ReferenceManifestValidationException) {
            throw AlignmentManifestValidationException("Invalid reference manifest: ${error.message}")
        }
        return manifest
    }

    private fun requireDigest(value: String, field: String) {
        if (!sha256Pattern.matches(value)) {
            throw AlignmentManifestValidationException("$field must be a 64-character hexadecimal SHA-256 digest.")
        }
    }

    private fun isValidUtcTimestamp(value: String): Boolean {
        if (!timestampPattern.matches(value)) return false
        val year = value.substring(0, 4).toInt()
        val month = value.substring(5, 7).toInt()
        val day = value.substring(8, 10).toInt()
        val hour = value.substring(11, 13).toInt()
        val minute = value.substring(14, 16).toInt()
        val second = value.substring(17, 19).toInt()
        if (month !in 1..12 || hour !in 0..23 || minute !in 0..59 || second !in 0..59) return false
        val leapYear = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
        val daysInMonth = when (month) {
            2 -> if (leapYear) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return day in 1..daysInMonth
    }

    private fun requireText(value: String, field: String) {
        if (value.isBlank()) throw AlignmentManifestValidationException("$field must be explicitly supplied.")
    }
}
