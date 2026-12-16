package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AlignmentInputManifestTest {
    private fun qc() = FastqQcSummary(
        records = 2L, bases = 8L, canonicalBases = 8L, ambiguousBases = 0L,
        a = 2L, c = 2L, g = 2L, t = 2L,
        gcFractionCanonical = 0.5, meanPhred = 30.0, minimumPhred = 20, maximumPhred = 40
    )

    private fun read(role: String, digest: String = "a".repeat(64)) = AlignmentReadInput(
        role = role, sourceReference = "vault://study-1/$role.fastq",
        sourceSha256 = digest, sourceSizeBytes = 128L, qc = qc()
    )

    private fun valid(layout: String = "PAIRED_END", reads: List<AlignmentReadInput> = listOf(read("R1"), read("R2"))) =
        AlignmentInputManifest(
            sampleId = "sample-001", libraryId = "library-001",
            layout = layout, qualityEncoding = "Phred+33", reads = reads,
            instrument = "declared-instrument", platform = "declared-platform"
        )

    @Test
    fun acceptsOrderedPairedEndInputsAndSingleEndInputs() {
        assertEquals(valid(), AlignmentInputManifestValidator.validate(valid()))
        val single = valid("SINGLE_END", listOf(read("SINGLE")))
        assertEquals(single, AlignmentInputManifestValidator.validate(single))
    }

    @Test
    fun rejectsMissingOrReorderedPairedMates() {
        assertThrows(AlignmentInputValidationException::class.java) {
            AlignmentInputManifestValidator.validate(valid(reads = listOf(read("R1"))))
        }
        assertThrows(AlignmentInputValidationException::class.java) {
            AlignmentInputManifestValidator.validate(valid(reads = listOf(read("R2"), read("R1"))))
        }
    }

    @Test
    fun rejectsUnknownLayoutAndUnspecifiedQualityEncoding() {
        assertThrows(AlignmentInputValidationException::class.java) {
            AlignmentInputManifestValidator.validate(valid().copy(layout = "AUTO"))
        }
        assertThrows(AlignmentInputValidationException::class.java) {
            AlignmentInputManifestValidator.validate(valid().copy(qualityEncoding = "UNKNOWN"))
        }
    }

    @Test
    fun rejectsInvalidSourceDigestSizeAndMissingProvenance() {
        assertThrows(AlignmentInputValidationException::class.java) {
            AlignmentInputManifestValidator.validate(valid(reads = listOf(read("R1", "bad"), read("R2"))))
        }
        assertThrows(AlignmentInputValidationException::class.java) {
            AlignmentInputManifestValidator.validate(valid(reads = listOf(read("R1").copy(sourceSizeBytes = 0L), read("R2"))))
        }
        assertThrows(AlignmentInputValidationException::class.java) {
            AlignmentInputManifestValidator.validate(valid().copy(sampleId = " "))
        }
    }

    @Test
    fun rejectsInconsistentQcCountsAndInvalidPhredStatistics() {
        assertThrows(AlignmentInputValidationException::class.java) {
            AlignmentInputManifestValidator.validate(valid(reads = listOf(read("R1").copy(qc = qc().copy(bases = 9L)), read("R2"))))
        }
        assertThrows(AlignmentInputValidationException::class.java) {
            AlignmentInputManifestValidator.validate(valid(reads = listOf(read("R1").copy(qc = qc().copy(meanPhred = Double.NaN)), read("R2"))))
        }
    }
}
