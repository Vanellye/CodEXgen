package com.vanellye.eria.research

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

data class SamQcSummary(
    val records: Long,
    val mappedRecords: Long,
    val unmappedRecords: Long,
    val duplicateRecords: Long,
    val secondaryRecords: Long,
    val supplementaryRecords: Long,
    val lowMapqRecords: Long,
    val meanMapqMapped: Double?,
    val coordinateSorted: Boolean,
    val referenceLengths: Map<String, Long>
) {
    val mappedFraction: Double
        get() = mappedRecords.toDouble() / records.toDouble()
}

/** Streaming SAM-text structural/QC parser. BAM/CRAM binary decoding is intentionally not implemented here. */
class SamValidationException(message: String) : IllegalArgumentException(message)

object SamQc {
    fun analyze(input: InputStream, expectedReferenceLengths: Map<String, Long>? = null): SamQcSummary {
        val references = linkedMapOf<String, Long>()
        var sawHeader = false
        var sawRecord = false
        var coordinateSorted = false
        var records = 0L
        var mapped = 0L
        var unmapped = 0L
        var duplicates = 0L
        var secondary = 0L
        var supplementary = 0L
        var lowMapq = 0L
        var mapqSum = 0L
        var previousReference: String? = null
        var previousPosition = 0L

        BufferedReader(InputStreamReader(input, Charsets.US_ASCII)).use { reader ->
            var lineNumber = 0L
            while (true) {
                val line = reader.readLine() ?: break
                lineNumber++
                if (line.isEmpty()) continue
                if (line.startsWith("@")) {
                    if (sawRecord) fail(lineNumber, "SAM header line appears after alignment records.")
                    sawHeader = true
                    when {
                        line.startsWith("@HD\\t") -> {
                            val so = line.split('\\t').drop(1).firstOrNull { it.startsWith("SO:") }?.substringAfter("SO:")
                            coordinateSorted = so == "coordinate"
                        }
                        line.startsWith("@SQ\\t") -> {
                            val fields = line.split('\\t').drop(1)
                            val name = fields.firstOrNull { it.startsWith("SN:") }?.substringAfter("SN:")
                                ?: fail(lineNumber, "@SQ requires SN.")
                            val length = fields.firstOrNull { it.startsWith("LN:") }?.substringAfter("LN:")?.toLongOrNull()
                                ?: fail(lineNumber, "@SQ requires integer LN.")
                            if (name.isBlank() || length <= 0L || references.putIfAbsent(name, length) != null) {
                                fail(lineNumber, "Invalid or duplicate @SQ reference declaration.")
                            }
                        }
                    }
                    continue
                }
                sawRecord = true
                if (!sawHeader || references.isEmpty()) fail(lineNumber, "SAM records require @HD/@SQ header declarations.")
                val f = line.split('\\t')
                if (f.size < 11) fail(lineNumber, "SAM record requires at least 11 mandatory fields.")
                if (f[0].isBlank() || f[0] == "*") fail(lineNumber, "QNAME must be present.")
                val flag = f[1].toIntOrNull()?.takeIf { it in 0..65535 } ?: fail(lineNumber, "FLAG must be 0..65535.")
                val position = f[3].toLongOrNull()?.takeIf { it >= 0L } ?: fail(lineNumber, "POS must be a non-negative integer.")
                val mapq = f[4].toIntOrNull()?.takeIf { it in 0..255 } ?: fail(lineNumber, "MAPQ must be 0..255.")
                val cigar = f[5]
                val sequence = f[9]
                val quality = f[10]
                val isUnmapped = (flag and 0x4) != 0
                if (isUnmapped) {
                    if (f[2] != "*" && f[2] !in references) fail(lineNumber, "Unmapped record references undeclared RNAME.")
                    if (position != 0L && f[2] == "*") fail(lineNumber, "Unmapped record with no RNAME must have POS 0.")
                    unmapped++
                } else {
                    val refLength = references[f[2]] ?: fail(lineNumber, "Mapped record uses undeclared RNAME.")
                    if (position <= 0L) fail(lineNumber, "Mapped record POS must be positive.")
                    if (cigar == "*" || sequence == "*") fail(lineNumber, "Mapped record requires CIGAR and SEQ.")
                    val spans = parseCigar(cigar, lineNumber)
                    val refSpan = spans.first
                    val querySpan = spans.second
                    if (refSpan <= 0L || position + refSpan - 1L > refLength) fail(lineNumber, "Alignment exceeds declared reference bounds.")
                    if (querySpan != sequence.length.toLong()) fail(lineNumber, "CIGAR query span does not match SEQ length.")
                    if (quality != "*" && quality.length != sequence.length) fail(lineNumber, "QUAL length does not match SEQ.")
                    if (coordinateSorted) {
                        val previous = previousReference
                        if (previous != null) {
                            val priorIndex = references.keys.indexOf(previous)
                            val currentIndex = references.keys.indexOf(f[2])
                            if (currentIndex < priorIndex || (currentIndex == priorIndex && position < previousPosition)) {
                                fail(lineNumber, "Records violate declared coordinate sort order.")
                            }
                        }
                        previousReference = f[2]
                        previousPosition = position
                    }
                    mapped++
                    mapqSum += mapq.toLong()
                    if (mapq < 20) lowMapq++
                }
                if ((flag and 0x400) != 0) duplicates++
                if ((flag and 0x100) != 0) secondary++
                if ((flag and 0x800) != 0) supplementary++
                records++
            }
        }
        if (!sawHeader || references.isEmpty() || records == 0L) {
            throw SamValidationException("SAM input requires reference headers and at least one alignment record.")
        }
        if (expectedReferenceLengths != null && references != expectedReferenceLengths) {
            throw SamValidationException("SAM @SQ names/lengths do not exactly match the pinned reference manifest.")
        }
        return SamQcSummary(
            records, mapped, unmapped, duplicates, secondary, supplementary, lowMapq,
            if (mapped == 0L) null else mapqSum.toDouble() / mapped.toDouble(),
            coordinateSorted, references.toMap()
        )
    }

    private fun parseCigar(cigar: String, lineNumber: Long): Pair<Long, Long> {
        var number = 0L
        var referenceSpan = 0L
        var querySpan = 0L
        var sawOperation = false
        for (ch in cigar) {
            if (ch.isDigit()) {
                number = try { Math.addExact(Math.multiplyExact(number, 10L), (ch - '0').toLong()) }
                catch (_: ArithmeticException) { fail(lineNumber, "CIGAR operation length overflow.") }
            } else {
                if (number <= 0L || ch !in "MIDNSHP=X") fail(lineNumber, "Malformed CIGAR.")
                if (ch in "MDN=X") referenceSpan = try { Math.addExact(referenceSpan, number) }
                    catch (_: ArithmeticException) { fail(lineNumber, "CIGAR reference span overflow.") }
                if (ch in "MIS=X") querySpan = try { Math.addExact(querySpan, number) }
                    catch (_: ArithmeticException) { fail(lineNumber, "CIGAR query span overflow.") }
                number = 0L
                sawOperation = true
            }
        }
        if (!sawOperation || number != 0L) fail(lineNumber, "Malformed CIGAR.")
        return referenceSpan to querySpan
    }

    private fun fail(lineNumber: Long, message: String): Nothing =
        throw SamValidationException("$message (line $lineNumber)")
}
