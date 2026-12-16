package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AlignmentExecutionEvidenceTest {
    private fun input() = AlignmentInputManifest(
        sampleId = "sample-01", libraryId = "library-01", layout = "PAIRED_END",
        qualityEncoding = "Phred+33",
        reads = listOf(read("R1"), read("R2"))
    )

    private fun read(role: String) = AlignmentReadInput(
        role = role, sourceReference = "vault://study/$role.fastq",
        sourceSha256 = "a".repeat(64), sourceSizeBytes = 128L,
        qc = FastqQcSummary(1L, 4L, 4L, 0L, 1L, 1L, 1L, 1L, 0.5, 30.0, 30, 30)
    )

    private fun reference() = DnaReferenceManifest(
        taxonId = "declared:taxon", taxonLabel = "Declared test taxon",
        accessionVersion = "AB123456.1", assembly = "assembly-01",
        sequenceSha256 = "b".repeat(64), annotationRelease = "annotation-01",
        sourceReference = "vault://reference/ref.fa", sourceSha256 = "c".repeat(64),
        sourceSizeBytes = 512L, retrievedAtUtc = "2026-12-02T05:00:00Z",
        authorized = true, authorizationEvidenceReference = "consent:study-01"
    )

    private fun tool() = PinnedAlignmentTool(
        name = "test-aligner", version = "1.0.0",
        executableSha256 = "d".repeat(64), runtimeImageSha256 = "e".repeat(64),
        sourceReference = "registry://test-aligner:1.0.0"
    )

    private fun evidence() = AlignmentExecutionEvidence(
        sampleId = "sample-01", inputManifestSha256 = "f".repeat(64),
        referenceSequenceSha256 = "b".repeat(64),
        commandArguments = listOf("--preset", "test", "--threads", "2"),
        outputFormat = "BAM", outputSha256 = "1".repeat(64),
        stdoutSha256 = "2".repeat(64), stderrSha256 = "3".repeat(64),
        combinedLogSha256 = "4".repeat(64), exitCode = 0,
        startedAtUtc = "2026-12-02T05:10:00Z", finishedAtUtc = "2026-12-02T05:11:00Z",
        authorized = true, authorizationEvidenceReference = "consent:study-01"
    )

    @Test
    fun acceptsCompleteEvidenceBoundToInputAndReference() {
        assertEquals(
            evidence(),
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence())
        )
    }

    @Test
    fun rejectsSampleReferenceOrInputAdmissionMismatch() {
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence().copy(sampleId = "other"))
        }
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence().copy(referenceSequenceSha256 = "9".repeat(64)))
        }
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input().copy(layout = "AUTO"), reference(), tool(), evidence())
        }
    }

    @Test
    fun rejectsUnpinnedToolsMissingDigestsAndNonzeroExit() {
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool().copy(executableSha256 = "bad"), evidence())
        }
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence().copy(outputSha256 = "bad"))
        }
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence().copy(exitCode = 1))
        }
    }

    @Test
    fun rejectsShellStringArgumentsAndInvalidOrReversedTimestamps() {
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence().copy(commandArguments = emptyList()))
        }
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence().copy(startedAtUtc = "2026-02-30T05:10:00Z"))
        }
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence().copy(
                startedAtUtc = "2026-12-02T05:12:00Z", finishedAtUtc = "2026-12-02T05:11:00Z"
            ))
        }
    }

    @Test
    fun rejectsMissingAuthorizationAndUnsupportedOutputFormat() {
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence().copy(authorized = false))
        }
        assertThrows(AlignmentExecutionValidationException::class.java) {
            AlignmentExecutionEvidenceValidator.validate(input(), reference(), tool(), evidence().copy(outputFormat = "VCF"))
        }
    }
}
