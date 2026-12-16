package com.vanellye.eria.research

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

/** Read-only, streaming VCF structural/QC summary. Original bytes must be preserved and hashed by caller. */
data class VcfQcSummary(
    val version: String,
    val records: Long,
    val samples: List<String>,
    val contigLengths: Map<String, Long>,
    val filteredRecords: Long,
    val unfilteredRecords: Long,
    val recordsWithMissingGenotypes: Long,
    val genotypeCalls: Long,
    val missingGenotypeCalls: Long
) {
    val genotypeMissingFraction: Double?
        get() = if ( genotypeCalls == 0L) null else missingGenotypeCalls.toDouble() / genotypeCalls.toDouble()
}

class VcfValidationException(message: String) : IllegalArgumentException(message)

/**
 * Validates VCF header/record structure and computes descriptive missingness counters.
 * It does not normalize variants, verify alleles against a reference, call variants,
 * or establish sample identity. Pass expected sample IDs and contig lengths from a
 * separately verified manifest when those checks are required.
 */
object VcfQc {
    fun analyze(
        input: InputStream,
        expectedSamples: List<String>? = null,
        expectedContigLengths: Map<String, Long>? = null
    ): VcfQcSummary {
        var version: String? = null
        val contigs = linkedMapOf<String, Long>()
        var samples: List<String>? = null
        var records = 0L
        var filtered = 0L
        var unfiltered = 0L
        var recordsWithMissingGt = 0L
        var genotypeCalls = 0L
        var missingGenotypeCalls = 0L
        var sawColumnHeader = false

        BufferedReader(InputStreamReader(input, Charsets.US_ASCII)).use { reader ->
            var lineNumber = 0L
            while (true) {
                val line = reader.readLine() ?: break
                lineNumber++
                if (line.isEmpty()) continue
                if (!sawColumnHeader) {
                    if (line.startsWith("##fileformat=")) {
                        if (version != null) fail(lineNumber, "Duplicate fileformat declaration.")
                        val declared = line.substringAfter("##fileformat=")
                        if (declared !in setOf("VCFv4.2", "VCFv4.3", "VCFv4.4", "VCFv4.5")) {
                            fail(lineNumber, "Unsupported or missing VCF version.")
                        }
                        version = declared
                    } else if (line.startsWith("##contig=<")) {
                        val id = attribute(line, "ID", lineNumber)
                        val lengthText = attribute(line, "length", lineNumber)
                        val length = lengthText.toLongOrNull()
                            ?: fail(lineNumber, "Contig length must be a positive integer.")
                        if (length <= 0L) fail(lineNumber, "Contig length must be positive.")
                        if (contigs.putIfAbsent(id, length) != null) fail(lineNumber, "Duplicate contig '$id'.")
                    } else if (line.startsWith("#CHROM\t")) {
                        if (version == null) fail(lineNumber, "VCF fileformat declaration must precede the column header.")
                        val columns = line.split('\t')
                        if (columns.size < 8) fail(lineNumber, "VCF column header must contain at least 8 columns.")
                        val fixed = listOf("#CHROM", "POS", "ID", "REF", "ALT", "QUAL", "FILTER", "INFO")
                        if (columns.take(8) != fixed) fail(lineNumber, "VCF fixed columns are missing or out of order.")
                        if (columns.size == 9 && columns[8] != "FORMAT") fail(lineNumber, "Ninth column must be FORMAT.")
                        if (columns.size > 9 && columns[8] != "FORMAT") fail(lineNumber, "Sample columns require FORMAT as column nine.")
                        val parsedSamples = if (columns.size > 9) columns.drop(9) else emptyList()
                        if (parsedSamples.any { it.isBlank() } || parsedSamples.distinct().size != parsedSamples.size) {
                            fail(lineNumber, "Sample names must be non-empty and unique.")
                        }
                        if (expectedSamples != null && parsedSamples != expectedSamples) {
                            fail(lineNumber, "VCF sample order/identity does not match the declared sample manifest.")
                        }
                        if (expectedContigLengths != null && contigs != expectedContigLengths) {
                            fail(lineNumber, "VCF contig IDs/lengths do not exactly match the declared reference manifest.")
                        }
                        samples = parsedSamples
                        sawColumnHeader = true
                    } else if (!line.startsWith("##")) {
                        fail(lineNumber, "Unexpected content before VCF column header.")
                    }
                    continue
                }

                if (line.startsWith("#")) fail(lineNumber, "Header line encountered after VCF column header.")
                val fields = line.split('\t')
                if (fields.size != if (samples!!.isEmpty()) 8 else 9 + samples!!.size) {
                    fail(lineNumber, "Record column count does not match the VCF header.")
                }
                val contig = fields[0]
                if (contig.isBlank()) fail(lineNumber, "CHROM must not be empty.")
                val contigLength = contigs[contig] ?: fail(lineNumber, "Record uses undeclared contig '$contig'.")
                val position = fields[1].toLongOrNull() ?: fail(lineNumber, "POS must be a positive integer.")
                if (position <= 0L || position > contigLength) fail(lineNumber, "POS is outside declared contig bounds.")
                if (fields[3].isBlank() || fields[3] == "." || fields[3].any { it.isWhitespace() }) {
                    fail(lineNumber, "REF must be a non-empty allele.")
                }
                if (fields[4].isBlank() || fields[4].any { it.isWhitespace() }) fail(lineNumber, "ALT must be present.")
                val quality = fields[5]
                if (quality != "." && (quality.toDoubleOrNull()?.isFinite() != true || quality.toDouble() < 0.0)) {
                    fail(lineNumber, "QUAL must be a finite non-negative number or '.'.")
                }
                val filter = fields[6]
                if (filter.isBlank()) fail(lineNumber, "FILTER must not be empty; use '.' or 'PASS' when appropriate.")
                if (filter == "." || filter == "PASS") unfiltered++ else filtered++

                if (samples!!.isNotEmpty()) {
                    val formatKeys = fields[8].split(':')
                    if (formatKeys.isEmpty() || formatKeys.any { it.isBlank() } || formatKeys.distinct().size != formatKeys.size) {
                        fail(lineNumber, "FORMAT keys must be non-empty and unique.")
                    }
                    val gtIndex = formatKeys.indexOf("GT")
                    var recordHasMissingGt = false
                    for (sampleField in fields.drop(9)) {
                        val values = sampleField.split(':')
                        if (values.size != formatKeys.size) fail(lineNumber, "Sample FORMAT value count does not match FORMAT keys.")
                        if (gtIndex >= 0) {
                            val gt = values[gtIndex]
                            genotypeCalls++
                            if (gt == "." || gt.contains('.')) {
                                missingGenotypeCalls++
                                recordHasMissingGt = true
                            } else if (!isGenotype(gt)) {
                                fail(lineNumber, "Malformed GT value.")
                            }
                        }
                    }
                    if (recordHasMissingGt) recordsWithMissingGt++
                }
                records++
            }
        }
        if (!sawColumnHeader || version == null || samples == null) {
            throw VcfValidationException("VCF is missing a valid fileformat declaration or #CHROM header.")
        }
        if (records == 0L) throw VcfValidationException("VCF contains no variant records.")
        return VcfQcSummary(
            version = version!!,
            records = records,
            samples = samples!!,
            contigLengths = contigs.toMap(),
            filteredRecords = filtered,
            unfilteredRecords = unfiltered,
            recordsWithMissingGenotypes = recordsWithMissingGt,
            genotypeCalls = genotypeCalls,
            missingGenotypeCalls = missingGenotypeCalls
        )
    }

    private fun attribute(line: String, key: String, lineNumber: Long): String {
        val match = Regex("(?:<|,)\\s*" + Regex.escape(key) + "=([^,>]+)").find(line)
            ?: fail(lineNumber, "Contig declaration requires $key.")
        return match.groupValues[1].trim().trim('"').also {
            if (it.isBlank()) fail(lineNumber, "Contig $key must not be empty.")
        }
    }

    private fun isGenotype(value: String): Boolean {
        val alleles = value.split('/', '|')
        return alleles.isNotEmpty() && alleles.all { allele ->
            allele == "." || allele.toIntOrNull()?.let { it >= 0 } == true
        }
    }

    private fun fail(lineNumber: Long, message: String): Nothing =
        throw VcfValidationException("$message (line $lineNumber)")
}
