package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BamCramQcEvidenceTest {
    private fun evidence() = BamCramQcEvidence(
        sampleId = "sample-01", format = "BAM",
        alignmentSha256 = "a".repeat(64), indexSha256 = "b".repeat(64),
        referenceSequenceSha256 = "c".repeat(64),
        validatorName = "samtools", validatorVersion = "1.21",
        validatorExecutableSha256 = "d".repeat(64),
        validatorArguments = listOf("quickcheck", "-v", "sample.bam"),
        validationLogSha256 = "e".repeat(64),
        totalRecords = 100, mappedRecords = 90, unmappedRecords = 10,
        duplicateRecords = 4, secondaryRecords = 2, supplementaryRecords = 1,
        meanMappingQuality = 42.5, meanDepth = 18.25, breadthAtOneX = 0.91,
        coordinateSorted = true, indexReadable = true, referenceValidated = true,
        exitCode = 0, authorized = true, authorizationEvidenceReference = "consent:study-01"
    )

    @Test fun acceptsPinnedSuccessfulBamQcEvidence() {
        assertEquals(evidence(), BamCramQcEvidenceValidator.validate(evidence(), "sample-01", "c".repeat(64)))
    }

    @Test fun requiresMatchingSampleReferenceAndBinaryFormat() {
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence(), "other", "c".repeat(64))
        }
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence(), "sample-01", "f".repeat(64))
        }
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence().copy(format = "SAM"), "sample-01", "c".repeat(64))
        }
    }

    @Test fun rejectsMissingIndexSortAndCramReferenceValidation() {
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence().copy(indexReadable = false), "sample-01", "c".repeat(64))
        }
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence().copy(coordinateSorted = false), "sample-01", "c".repeat(64))
        }
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence().copy(format = "CRAM", referenceValidated = false), "sample-01", "c".repeat(64))
        }
    }

    @Test fun rejectsInconsistentCountsMetricsAndUnsuccessfulExecution() {
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence().copy(mappedRecords = 99), "sample-01", "c".repeat(64))
        }
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence().copy(breadthAtOneX = 1.1), "sample-01", "c".repeat(64))
        }
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence().copy(exitCode = 1), "sample-01", "c".repeat(64))
        }
    }

    @Test fun rejectsUnpinnedValidatorOrMissingAuthorization() {
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence().copy(validatorExecutableSha256 = "bad"), "sample-01", "c".repeat(64))
        }
        assertThrows(BamCramQcValidationException::class.java) {
            BamCramQcEvidenceValidator.validate(evidence().copy(authorized = false), "sample-01", "c".repeat(64))
        }
    }
}
