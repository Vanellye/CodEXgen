package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DnaReferenceManifestTest {
    private fun validManifest() = DnaReferenceManifest(
        taxonId = "NCBI:taxid:12345",
        taxonLabel = "Declared test taxon",
        accessionVersion = "AB123456.2",
        assembly = "declared-assembly-1",
        sequenceSha256 = "a".repeat(64),
        annotationRelease = "annotation-release-1",
        sourceReference = "https://example.org/reference.gb",
        sourceSha256 = "b".repeat(64),
        sourceSizeBytes = 1024L,
        retrievedAtUtc = "2026-12-02T05:00:00Z",
        authorized = true,
        authorizationEvidenceReference = "consent-record:study-001"
    )

    @Test
    fun acceptsCompleteExplicitAuthorizedManifest() {
        val manifest = validManifest()
        assertEquals(manifest, ReferenceManifestValidator.validate(manifest))
    }

    @Test
    fun rejectsMissingTaxonAndAssemblyMetadata() {
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(taxonId = " "))
        }
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(assembly = ""))
        }
    }

    @Test
    fun rejectsUnversionedAccessionAndInvalidDigests() {
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(accessionVersion = "AB123456"))
        }
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(sequenceSha256 = "not-a-digest"))
        }
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(sourceSha256 = "f".repeat(63)))
        }
    }

    @Test
    fun rejectsNegativeSizeInvalidTimestampAndMissingAuthorization() {
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(sourceSizeBytes = -1L))
        }
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(retrievedAtUtc = "yesterday"))
        }
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(retrievedAtUtc = "2026-02-30T05:00:00Z"))
        }
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(authorized = false))
        }
        assertThrows(ReferenceManifestValidationException::class.java) {
            ReferenceManifestValidator.validate(validManifest().copy(authorizationEvidenceReference = " "))
        }
    }
}
