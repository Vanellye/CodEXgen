package com.vanellye.eria.research

/**
 * Identity pin for an aligner executable and its execution runtime.
 * Digests must be calculated from the exact executable/image bytes by the caller.
 */
data class PinnedAlignmentTool(
    val name: String,
    val version: String,
    val executableSha256: String,
    val runtimeImageSha256: String,
    val sourceReference: String
)

/**
 * Durable evidence expected from an alignment runner after a completed invocation.
 * A successful record is accepted only when exitCode is zero and every artifact/log
 * has a SHA-256 digest. This type does not launch a process or verify those bytes.
 */
data class AlignmentExecutionEvidence(
    val sampleId: String,
    val inputManifestSha256: String,
    val referenceSequenceSha256: String,
    val commandArguments: List<String>,
    val outputFormat: String,
    val outputSha256: String,
    val stdoutSha256: String,
    val stderrSha256: String,
    val combinedLogSha256: String,
    val exitCode: Int,
    val startedAtUtc: String,
    val finishedAtUtc: String,
    val authorized: Boolean,
    val authorizationEvidenceReference: String
)

class AlignmentExecutionValidationException(message: String) : IllegalArgumentException(message)

object AlignmentExecutionEvidenceValidator {
    private val sha256Pattern = Regex("^[0-9a-fA-F]{64}$")
    private val timestampPattern = Regex("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z$")

    fun validate(
        input: AlignmentInputManifest,
        reference: DnaReferenceManifest,
        tool: PinnedAlignmentTool,
        evidence: AlignmentExecutionEvidence
    ): AlignmentExecutionEvidence {
        try {
            AlignmentInputManifestValidator.validate(input)
            ReferenceManifestValidator.validate(reference)
        } catch (error: IllegalArgumentException) {
            throw AlignmentExecutionValidationException("Input/reference admission failed: ${error.message}")
        }
        requireText(tool.name, "tool.name")
        requireText(tool.version, "tool.version")
        requireText(tool.sourceReference, "tool.sourceReference")
        requireDigest(tool.executableSha256, "tool.executableSha256")
        requireDigest(tool.runtimeImageSha256, "tool.runtimeImageSha256")

        if (evidence.sampleId != input.sampleId) {
            throw AlignmentExecutionValidationException("Execution sampleId must match the admitted input manifest.")
        }
        requireDigest(evidence.inputManifestSha256, "inputManifestSha256")
        requireDigest(evidence.referenceSequenceSha256, "referenceSequenceSha256")
        if (!evidence.referenceSequenceSha256.equals(reference.sequenceSha256, ignoreCase = true)) {
            throw AlignmentExecutionValidationException("Execution reference digest must match the admitted reference manifest.")
        }
        if (evidence.commandArguments.isEmpty() || evidence.commandArguments.any { it.isBlank() }) {
            throw AlignmentExecutionValidationException("Exact non-empty argv must be recorded; shell command strings are not accepted.")
        }
        if (evidence.outputFormat.uppercase() !in setOf("SAM", "BAM", "CRAM")) {
            throw AlignmentExecutionValidationException("outputFormat must be SAM, BAM, or CRAM.")
        }
        requireDigest(evidence.outputSha256, "outputSha256")
        requireDigest(evidence.stdoutSha256, "stdoutSha256")
        requireDigest(evidence.stderrSha256, "stderrSha256")
        requireDigest(evidence.combinedLogSha256, "combinedLogSha256")
        if (evidence.exitCode != 0) {
            throw AlignmentExecutionValidationException("Only a zero-exit alignment invocation can be accepted as successful evidence.")
        }
        if (!isValidUtcTimestamp(evidence.startedAtUtc) || !isValidUtcTimestamp(evidence.finishedAtUtc) ||
            evidence.finishedAtUtc < evidence.startedAtUtc) {
            throw AlignmentExecutionValidationException("Execution timestamps must be valid UTC seconds and finish no earlier than start.")
        }
        if (!evidence.authorized || evidence.authorizationEvidenceReference.isBlank()) {
            throw AlignmentExecutionValidationException("Execution requires explicit authorization evidence.")
        }
        return evidence
    }

    private fun requireDigest(value: String, field: String) {
        if (!sha256Pattern.matches(value)) {
            throw AlignmentExecutionValidationException("$field must be a 64-character hexadecimal SHA-256 digest.")
        }
    }

    private fun requireText(value: String, field: String) {
        if (value.isBlank()) throw AlignmentExecutionValidationException("$field must be explicitly supplied.")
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
}
