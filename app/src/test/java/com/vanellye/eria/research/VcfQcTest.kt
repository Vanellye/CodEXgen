package com.vanellye.eria.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream

class VcfQcTest {
    private fun parse(text: String, samples: List<String>? = null, contigs: Map<String, Long>? = null) =
        VcfQc.analyze(ByteArrayInputStream(text.toByteArray(Charsets.US_ASCII)), samples, contigs)

    private val valid = """##fileformat=VCFv4.3
##contig=<ID=chr1,length=1000>
##contig=<ID=chr2,length=2000>
#CHROM\\tPOS\\tID\\tREF\\tALT\\tQUAL\\tFILTER\\tINFO\\tFORMAT\\tS1\\tS2
chr1\\t10\\t.\\tA\\tG\\t40\\tPASS\\t.\\tGT:DP\\t0/1:20\\t./.:0
chr2\\t200\\trs1\\tC\\tT\\t.\\tq10\\t.\\tGT:DP\\t1|1:8\\t0/0:12
""".replace("\\\\t", "\\t")

    @Test
    fun summarizesRecordsFiltersAndGenotypeMissingness() {
        val result = parse(valid)
        assertEquals("VCFv4.3", result.version)
        assertEquals(2L, result.records)
        assertEquals(listOf("S1", "S2"), result.samples)
        assertEquals(1L, result.filteredRecords)
        assertEquals(1L, result.unfilteredRecords)
        assertEquals(1L, result.recordsWithMissingGenotypes)
        assertEquals(4L, result.genotypeCalls)
        assertEquals(1L, result.missingGenotypeCalls)
        assertEquals(0.25, result.genotypeMissingFraction!!, 0.000001)
    }

    @Test
    fun validatesDeclaredSamplesAndContigLengthsExactly() {
        assertEquals(2L, parse(valid, listOf("S1", "S2"), mapOf("chr1" to 1000L, "chr2" to 2000L)).records)
        assertThrows(VcfValidationException::class.java) {
            parse(valid, listOf("S2", "S1"))
        }
        assertThrows(VcfValidationException::class.java) {
            parse(valid, contigs = mapOf("chr1" to 1000L))
        }
    }

    @Test
    fun rejectsMissingHeaderUndeclaredContigAndOutOfBoundsPosition() {
        assertThrows(VcfValidationException::class.java) {
            parse("#CHROM\\tPOS\\tID\\tREF\\tALT\\tQUAL\\tFILTER\\tINFO\\nchr1\\t1\\t.\\tA\\tC\\t.\\tPASS\\t.\\n")
        }
        assertThrows(VcfValidationException::class.java) {
            parse(valid.replace("chr1\\t10", "chr3\\t10"))
        }
        assertThrows(VcfValidationException::class.java) {
            parse(valid.replace("chr1\\t10", "chr1\\t1001"))
        }
    }

    @Test
    fun rejectsMalformedColumnsQualityAndGenotypes() {
        assertThrows(VcfValidationException::class.java) {
            parse(valid.replace("40\\tPASS", "NaN\\tPASS"))
        }
        assertThrows(VcfValidationException::class.java) {
            parse(valid.replace("0/1:20", "0/x:20"))
        }
        assertThrows(VcfValidationException::class.java) {
            parse(valid.replace("0/1:20", "0/1"))
        }
    }

    @Test
    fun handlesRecordsWithoutSampleColumns() {
        val text = """##fileformat=VCFv4.2
##contig=<ID=ctg,length=20>
#CHROM\\tPOS\\tID\\tREF\\tALT\\tQUAL\\tFILTER\\tINFO
ctg\\t3\\t.\\tA\\tC\\t10\\t.\\t.
""".replace("\\\\t", "\\t")
        val result = parse(text)
        assertEquals(emptyList<String>(), result.samples)
        assertEquals(0L, result.genotypeCalls)
        assertNull(result.genotypeMissingFraction)
    }
}
