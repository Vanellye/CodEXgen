package com.vanellye.eria.research

/**
 * Immutable declaration of a reference sequence and its provenance.
 *
 * Values must come from the dataset provider or an independently verified source;
 * this type deliberately has no inferred organism, assembly, or annotation defaults.
 */
data class DnaReferenceManifest(
    val taxonId: String,
    val taxonLabel: String,
    val accessionVersion: String,
    val assembly: String,
    val sequenceSha256: String,
    val annotationRelease: String,
    val sourceReference: String,
    val sourceSha256: String,
    val sourceSizeBytes: Long,
    val retrievedAtUtc: String,
    val authorized: Boolean,
    val authorizationEvidenceReference: String
)

class ReferenceManifestValidationException(message: String) : IllegalArgumentException(message)

object ReferenceManifestValidator {
    private val accessionVersionPattern = Regex("^[A-Za-z][A-Za-z0-9_]*\\.\\d+$")
    private val sha256Pattern = Regex("^[0-9a-fA-F]{64}$")
    private val timestampPattern =
        Regex("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z$")

    fun validate(manifest: DnaReferenceManifest): DnaReferenceManifest {
        requireText(manifest.taxonId, "taxonId")
        requireText(manifest.taxonLabel, "taxonLabel")
        requireText(manifest.assembly, "assembly")
        requireText(manifest.annotationRelease, "annotationRelease")
        requireText(manifest.sourceReference, "sourceReference")
        requireText(manifest.authorizationEvidenceReference, "authorizationEvidenceReference")

        if (!accessionVersionPattern.matches(manifest.accessionVersion)) {
            throw ReferenceManifestValidationException("accessionVersion must include an explicit accession.version suffix.")
        }
        if (!sha256Pattern.matches(manifest.sequenceSha256)) {
            throw ReferenceManifestValidationException("sequenceSha256 must be a 64-character hexadecimal SHA-256 digest.")
        }
        if (!sha256Pattern.matches(manifest.sourceSha256)) {
            throw ReferenceManifestValidationException("sourceSha256 must be a 64-character hexadecimal SHA-256 digest.")
        }
        if (manifest.sourceSizeBytes < 0L) {
            throw ReferenceManifestValidationException("sourceSizeBytes cannot be negative.")
        }
        if (!timestampPattern.matches(manifest.retrievedAtUtc)) {
            throw ReferenceManifestValidationException("retrievedAtUtc must be an explicit UTC ISO-8601 timestamp ending in Z.")
        }
        if (!manifest.authorized) {
            throw ReferenceManifestValidationException("Reference intake requires an explicit authorization record.")
        }
        return manifest
    }

    private fun requireText(value: String, field: String) {
        if (value.isBlank()) throw ReferenceManifestValidationException("$field must be explicitly supplied.")
    }
}
