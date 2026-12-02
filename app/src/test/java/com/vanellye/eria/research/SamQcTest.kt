package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream

class SamQcTest {
    private fun parse(text: String, refs: Map<String, Long>? = null) =
        SamQc.analyze(ByteArrayInputStream(text.toByteArray(Charsets.US_ASCII)), refs)

    private val sam = """@HD\tVN:1.6\tSO:coordinate
@SQ\tSN:chr1\tLN:100
@SQ\tSN:chr2\tLN:200
r1\t0\tchr1\t10\t60\t4M\t*\t0\t0\tACGT\tIIII
r2\t1024\tchr1\t20\t10\t2M1I1M\t*\t0\t0\tACGTT\tIIIII
r3\t4\t*\t0\t0\t*\t*\t0\t0\tN\t!
""".replace("\\t", "\t")

    @Test
    fun summarizesMappedUnmappedDuplicateAndMapqMetrics() {
        val result = parse(sam)
        assertEquals(3L, result.records)
        assertEquals(2L, result.mappedRecords)
        assertEquals(1L, result.unmappedRecords)
        assertEquals(1L, result.duplicateRecords)
        assertEquals(1L, result.lowMapqRecords)
        assertEquals(35.0, result.meanMapqMapped!!, 0.000001)
        assertTrue(result.coordinateSorted)
        assertEquals(0.6666666667, result.mappedFraction, 0.000001)
    }

    @Test
    fun checksReferenceManifestAndCigarBounds() {
        assertEquals(3L, parse(sam, mapOf("chr1" to 100L, "chr2" to 200L)).records)
        assertThrows(SamValidationException::class.java) { parse(sam, mapOf("chr1" to 99L)) }
        assertThrows(SamValidationException::class.java) {
            parse(sam.replace("chr1\\t10", "chr1\\t99"))
        }
    }

    @Test
    fun rejectsMalformedRecordsAndUnsortedCoordinateData() {
        assertThrows(SamValidationException::class.java) {
            parse(sam.replace("4M", "bad"))
        }
        assertThrows(SamValidationException::class.java) {
            parse(sam.replace("chr1\\t20", "chr1\\t5"))
        }
        assertThrows(SamValidationException::class.java) {
            parse(sam.replace("ACGT\\tIIII", "ACG\\tIIII"))
        }
    }

    @Test
    fun doesNotClaimCoordinateSortWhenHeaderDoesNotDeclareIt() {
        val unsortedHeader = sam.replace("SO:coordinate", "SO:unsorted")
        assertFalse(parse(unsortedHeader).coordinateSorted)
    }
}
