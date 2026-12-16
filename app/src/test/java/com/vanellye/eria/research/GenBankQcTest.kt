package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream

class GenBankQcTest {
    private fun input(value: String) = ByteArrayInputStream(value.toByteArray(Charsets.US_ASCII))

    @Test
    fun parsesRecordIdentitySequenceDigestAndBaseComposition() {
        val result = GenBankQc.analyze(input(
            "LOCUS       TEST001       5 bp    DNA     linear   PLN 01-JAN-2026\n" +
            "ACCESSION   AB123456\n" +
            "VERSION     AB123456.2\n" +
            "FEATURES             Location/Qualifiers\n" +
            "     source          1..5\n" +
            "ORIGIN\n" +
            "        1 acgtn\n" +
            "//\n"
        ))
        assertEquals(1, result.records.size)
        val record = result.records.single()
        assertEquals("TEST001", record.locus)
        assertEquals("AB123456", record.accession)
        assertEquals("AB123456.2", record.version)
        assertEquals(5L, record.sequenceLength)
        assertEquals("d254552eaf2579aa2ecb2a56439c41472f8e7de08ab3f15e898705eada76fc2d", record.sequenceSha256)
        assertEquals(1L, record.a)
        assertEquals(1L, record.c)
        assertEquals(1L, record.g)
        assertEquals(1L, record.t)
        assertEquals(1L, record.ambiguousBases)
        assertEquals(0.5, record.gcFractionCanonical!!, 1e-12)
        assertEquals(true, record.hasFeaturesSection)
    }

    @Test
    fun parsesMultipleRecordsWithoutCombiningTheirDigests() {
        val result = GenBankQc.analyze(input(
            "LOCUS       ONE 2 bp DNA\nACCESSION   A1\nVERSION     A1.1\n" +
            "FEATURES             Location/Qualifiers\nORIGIN\n  1 ac\n//\n" +
            "LOCUS       TWO 2 bp DNA\nACCESSION   B2\nVERSION     B2.3\n" +
            "FEATURES             Location/Qualifiers\nORIGIN\n  1 gt\n//\n"
        ))
        assertEquals(2, result.records.size)
        assertEquals("A1.1", result.records[0].version)
        assertEquals("B2.3", result.records[1].version)
        assertEquals(2L, result.records[0].sequenceLength)
        assertEquals(2L, result.records[1].sequenceLength)
        assertEquals(false, result.records[0].sequenceSha256 == result.records[1].sequenceSha256)
    }

    @Test
    fun rejectsEmptyInputAndMissingRecordTerminator() {
        assertThrows(GenBankValidationException::class.java) { GenBankQc.analyze(input("")) }
        assertThrows(GenBankValidationException::class.java) {
            GenBankQc.analyze(input(
                "LOCUS       TEST 2 bp DNA\nACCESSION   A1\nVERSION     A1.1\n" +
                "FEATURES             Location/Qualifiers\nORIGIN\n  1 ac\n"
            ))
        }
    }

    @Test
    fun rejectsMissingAccessionVersionOrFeatures() {
        assertThrows(GenBankValidationException::class.java) {
            GenBankQc.analyze(input("LOCUS       TEST 2 bp DNA\nFEATURES             Location/Qualifiers\nORIGIN\n  1 ac\n//\n"))
        }
        assertThrows(GenBankValidationException::class.java) {
            GenBankQc.analyze(input("LOCUS       TEST 2 bp DNA\nACCESSION   A1\nFEATURES             Location/Qualifiers\nORIGIN\n  1 ac\n//\n"))
        }
        assertThrows(GenBankValidationException::class.java) {
            GenBankQc.analyze(input("LOCUS       TEST 2 bp DNA\nACCESSION   A1\nVERSION     A1.1\nORIGIN\n  1 ac\n//\n"))
        }
    }

    @Test
    fun rejectsInvalidOriginSymbolsAndEmptyOrigin() {
        assertThrows(GenBankValidationException::class.java) {
            GenBankQc.analyze(input(
                "LOCUS       TEST 2 bp DNA\nACCESSION   A1\nVERSION     A1.1\n" +
                "FEATURES             Location/Qualifiers\nORIGIN\n  1 ax\n//\n"
            ))
        }
        assertThrows(GenBankValidationException::class.java) {
            GenBankQc.analyze(input(
                "LOCUS       TEST 0 bp DNA\nACCESSION   A1\nVERSION     A1.1\n" +
                "FEATURES             Location/Qualifiers\nORIGIN\n//\n"
            ))
        }
    }
}
