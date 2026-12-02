package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream

class FastqQcTest {
    private fun input(value: String) = ByteArrayInputStream(value.toByteArray(Charsets.US_ASCII))

    @Test
    fun summarizesRecordsBasesGcAndPhred33Quality() {
        val result = FastqQc.analyze(input("@r1\nACGTN\n+\n!!!!!\n@r2\nGGCC\n+\nIIII\n"))
        assertEquals(2L, result.summary.records)
        assertEquals(9L, result.summary.bases)
        assertEquals(8L, result.summary.canonicalBases)
        assertEquals(1L, result.summary.ambiguousBases)
        assertEquals(1L, result.summary.a)
        assertEquals(2L, result.summary.c)
        assertEquals(3L, result.summary.g)
        assertEquals(2L, result.summary.t)
        assertEquals(0.625, result.summary.gcFractionCanonical!!, 1e-12)
        assertEquals(160.0 / 9.0, result.summary.meanPhred, 1e-12)
        assertEquals(0, result.summary.minimumPhred)
        assertEquals(40, result.summary.maximumPhred)
    }

    @Test
    fun acceptsIupacAmbiguityCodesAndReportsNoGcWhenNoCanonicalBases() {
        val result = FastqQc.analyze(input("@ambiguous\nRYSWKMBDHVN\n+\n!!!!!!!!!!!\n"))
        assertEquals(11L, result.summary.ambiguousBases)
        assertNull(result.summary.gcFractionCanonical)
    }

    @Test
    fun rejectsEmptyInput() {
        assertThrows(FastqValidationException::class.java) { FastqQc.analyze(input("")) }
    }

    @Test
    fun rejectsTruncatedRecord() {
        assertThrows(FastqValidationException::class.java) {
            FastqQc.analyze(input("@r1\nACGT\n+\n"))
        }
    }

    @Test
    fun rejectsSequenceQualityLengthMismatch() {
        assertThrows(FastqValidationException::class.java) {
            FastqQc.analyze(input("@r1\nACGT\n+\n!!!\n"))
        }
    }

    @Test
    fun rejectsInvalidBaseSymbols() {
        assertThrows(FastqValidationException::class.java) {
            FastqQc.analyze(input("@r1\nACGTX\n+\n!!!!!\n"))
        }
    }

    @Test
    fun rejectsQualityCharactersOutsidePhred33Range() {
        assertThrows(FastqValidationException::class.java) {
            FastqQc.analyze(input("@r1\nACGT\n+\n    \n"))
        }
    }

    @Test
    fun rejectsInvalidHeaderAndSeparator() {
        assertThrows(FastqValidationException::class.java) {
            FastqQc.analyze(input("r1\nACGT\n+\n!!!!\n"))
        }
        assertThrows(FastqValidationException::class.java) {
            FastqQc.analyze(input("@r1\nACGT\n-\n!!!!\n"))
        }
    }
}
