package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AlignmentRunManifestTest {
    private fun reference() = DnaReferenceManifest(
        taxonId = "NCBI:taxid:12345",
        taxonLabel = "Declared test taxon",
        accessionVersion = "AB123456.2",
        assembly = "assembly-1",
        sequenceSha256 = "a".repeat(64),
        annotationRelease = "annotation-1",
        sourceReference = "https://example.org/ref.fa",
        sourceSha256 = "b".repeat(64),
        sourceSizeBytes = 100L,
        retrievedAtUtc = "2026-12-02T05:00:00Z",
        authorized = true,
        authorizationEvidenceReference = "consent:study-1"
    )

    private fun validManifest() = AlignmentRunManifest(
        sampleId = "sample-001",
        inputReadSha256 = listOf("c".repeat(64), "d".repeat(64)),
        inputReadSourceReferences = listOf("reads_R1.fastq", "reads_R2.fastq"),
        reference = reference(),
        alignerName = "declared-aligner",
        alignerVersion = "1.2.3",
        commandArguments = listOf("--preset", "map-ont", "--threads", "4"),
        outputFormat = "BAM",
        outputSha256 = "e".repeat(64),
        executionLogSha256 = "f".repeat(64),
        runEnvironment = "linux-x86_64; container digest sha256:declared",
        executedAtUtc = "2026-12-02T05:30:00Z",
        authorized = true,
        authorizationEvidenceReference = "consent:study-1"
    )

    @Test
    fun acceptsCompletePairedEndAlignmentRecord() {
        val manifest = validManifest()
        assertEquals(manifest, AlignmentRunManifestValidator.validate(manifest))
    }

    @Test
    fun acceptsSingleEndReadAndCramFormat() {
        val manifest = validManifest().copy(
            inputReadSha256 = listOf("c".repeat(64)),
            inputReadSourceReferences = listOf("reads.fastq"),
            outputFormat = "CRAM"
        )
        assertEquals(manifest, AlignmentRunManifestValidator.validate(manifest))
    }

    @Test
    fun rejectsMissingReadDigestOrMismatchedSourceReferences() {
        assertThrows(AlignmentManifestValidationException::class.java) {
            AlignmentRunManifestValidator.validate(validManifest().copy(inputReadSha256 = emptyList()))
        }
        assertThrows(AlignmentManifestValidationException::class.java) {
            AlignmentRunManifestValidator.validate(validManifest().copy(inputReadSourceReferences = listOf("reads_R1.fastq")))
        }
    }

    @Test
    fun rejectsMissingToolArgumentsAndUnsupportedOutputFormat() {
        assertThrows(AlignmentManifestValidationException::class.java) {
            AlignmentRunManifestValidator.validate(validManifest().copy(commandArguments = emptyList()))
        }
        assertThrows(AlignmentManifestValidationException::class.java) {
            AlignmentRunManifestValidator.validate(validManifest().copy(outputFormat = "VCF"))
        }
    }

    @Test
    fun rejectsInvalidDigestsTimestampsAndAuthorization() {
        assertThrows(AlignmentManifestValidationException::class.java) {
            AlignmentRunManifestValidator.validate(validManifest().copy(outputSha256 = "bad"))
        }
        assertThrows(AlignmentManifestValidationException::class.java) {
            AlignmentRunManifestValidator.validate(validManifest().copy(executedAtUtc = "2026-02-30T05:00:00Z"))
        }
        assertThrows(AlignmentManifestValidationException::class.java) {
            AlignmentRunManifestValidator.validate(validManifest().copy(authorized = false))
        }
        assertThrows(AlignmentManifestValidationException::class.java) {
            AlignmentRunManifestValidator.validate(validManifest().copy(reference = reference().copy(authorized = false)))
        }
    }
}
