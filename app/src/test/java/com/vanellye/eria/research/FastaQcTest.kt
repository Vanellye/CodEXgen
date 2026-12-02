package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream

class FastaQcTest {
    private fun input(value: String) = ByteArrayInputStream(value.toByteArray(Charsets.US_ASCII))

    @Test
    fun summarizesMultilineRecordsCompositionAndN50() {
        val result = FastaQc.analyze(input(">contig1 description\nACGT\nACGT\n>contig2\nGGCC\n"))
        assertEquals(2L, result.summary.records)
        assertEquals(12L, result.summary.totalBases)
        assertEquals(4L, result.summary.minimumLength)
        assertEquals(8L, result.summary.maximumLength)
        assertEquals(8L, result.summary.n50)
        assertEquals(2L, result.summary.a)
        assertEquals(4L, result.summary.c)
        assertEquals(4L, result.summary.g)
        assertEquals(2L, result.summary.t)
        assertEquals(0.6666666666666666, result.summary.gcFractionCanonical!!, 1e-12)
    }

    @Test
    fun acceptsIupacAmbiguityAndReportsNullGcWithoutCanonicalBases() {
        val result = FastaQc.analyze(input(">ambiguous\nRYSWKMBDHVN\n"))
        assertEquals(11L, result.summary.ambiguousBases)
        assertNull(result.summary.gcFractionCanonical)
    }

    @Test
    fun rejectsEmptyInputAndSequenceBeforeHeader() {
        assertThrows(FastaValidationException::class.java) { FastaQc.analyze(input("")) }
        assertThrows(FastaValidationException::class.java) { FastaQc.analyze(input("ACGT\n")) }
    }

    @Test
    fun rejectsEmptyHeaderAndEmptyRecord() {
        assertThrows(FastaValidationException::class.java) { FastaQc.analyze(input(">\nACGT\n")) }
        assertThrows(FastaValidationException::class.java) { FastaQc.analyze(input(">one\n>two\nACGT\n")) }
        assertThrows(FastaValidationException::class.java) { FastaQc.analyze(input(">one\n")) }
    }

    @Test
    fun rejectsInvalidSequenceSymbols() {
        assertThrows(FastaValidationException::class.java) {
            FastaQc.analyze(input(">one\nACGTX\n"))
        }
    }
}
