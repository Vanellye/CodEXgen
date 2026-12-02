package com.vanellye.eria.research

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

data class SamQcSummary(
    val records: Long, val mappedRecords: Long, val unmappedRecords: Long,
    val duplicateRecords: Long, val secondaryRecords: Long, val supplementaryRecords: Long,
    val lowMapqRecords: Long, val meanMapqMapped: Double?, val coordinateSorted: Boolean,
    val referenceLengths: Map<String, Long>
) {
    val mappedFraction: Double get() = mappedRecords.toDouble() / records.toDouble()
}

class SamValidationException(message: String) : IllegalArgumentException(message)

/** Streaming SAM-text QC only. BAM/CRAM binary decoding is not implemented here. */
object SamQc {
    fun analyze(input: InputStream, expectedReferenceLengths: Map<String, Long>? = null): SamQcSummary {
        val refs = linkedMapOf<String, Long>()
        var header = false; var recordSeen = false; var sorted = false
        var records = 0L; var mapped = 0L; var unmapped = 0L; var duplicates = 0L
        var secondary = 0L; var supplementary = 0L; var lowMapq = 0L; var mapqSum = 0L
        var previousRef: String? = null; var previousPos = 0L
        BufferedReader(InputStreamReader(input, Charsets.US_ASCII)).use { reader ->
            var lineNo = 0L
            while (true) {
                val line = reader.readLine() ?: break
                lineNo++
                if (line.isEmpty()) continue
                if (line.startsWith("@")) {
                    if (recordSeen) fail(lineNo, "Header after alignment records.")
                    header = true
                    if (line.startsWith("@HD\t")) {
                        sorted = line.split('\t').drop(1).any { it == "SO:coordinate" }
                    } else if (line.startsWith("@SQ\t")) {
                        val fields = line.split('\t').drop(1)
                        val name = fields.firstOrNull { it.startsWith("SN:") }?.substringAfter("SN:")
                            ?: fail(lineNo, "@SQ requires SN.")
                        val length = fields.firstOrNull { it.startsWith("LN:") }?.substringAfter("LN:")?.toLongOrNull()
                            ?: fail(lineNo, "@SQ requires integer LN.")
                        if (name.isBlank() || length <= 0L || refs.putIfAbsent(name, length) != null)
                            fail(lineNo, "Invalid or duplicate @SQ declaration.")
                    }
                    continue
                }
                recordSeen = true
                if (!header || refs.isEmpty()) fail(lineNo, "Records require reference header declarations.")
                val f = line.split('\t')
                if (f.size < 11) fail(lineNo, "SAM record requires at least 11 fields.")
                if (f[0].isBlank() || f[0] == "*") fail(lineNo, "QNAME is required.")
                val flag = f[1].toIntOrNull()?.takeIf { it in 0..65535 } ?: fail(lineNo, "Invalid FLAG.")
                val pos = f[3].toLongOrNull()?.takeIf { it >= 0L } ?: fail(lineNo, "Invalid POS.")
                val mapq = f[4].toIntOrNull()?.takeIf { it in 0..255 } ?: fail(lineNo, "Invalid MAPQ.")
                val isUnmapped = (flag and 0x4) != 0
                if (isUnmapped) {
                    if (f[2] != "*" && f[2] !in refs) fail(lineNo, "Undeclared unmapped RNAME.")
                    if (f[2] == "*" && pos != 0L) fail(lineNo, "Unmapped record without RNAME must have POS 0.")
                    unmapped++
                } else {
                    val refLength = refs[f[2]] ?: fail(lineNo, "Mapped record uses undeclared RNAME.")
                    if (pos <= 0L || f[5] == "*" || f[9] == "*") fail(lineNo, "Mapped record requires POS, CIGAR and SEQ.")
                    val (refSpan, querySpan) = cigarSpans(f[5], lineNo)
                    val end = try { Math.addExact(pos, refSpan - 1L) }
                        catch (_: ArithmeticException) { fail(lineNo, "Reference span overflow.") }
                    if (refSpan <= 0L || end > refLength) fail(lineNo, "Alignment exceeds reference bounds.")
                    if (querySpan != f[9].length.toLong()) fail(lineNo, "CIGAR query span differs from SEQ length.")
                    if (f[10] != "*" && f[10].length != f[9].length) fail(lineNo, "QUAL length differs from SEQ length.")
                    if (sorted && previousRef != null) {
                        val oldIndex = refs.keys.indexOf(previousRef)
                        val newIndex = refs.keys.indexOf(f[2])
                        if (newIndex < oldIndex || (newIndex == oldIndex && pos < previousPos))
                            fail(lineNo, "Records violate coordinate sort order.")
                    }
                    if (sorted) { previousRef = f[2]; previousPos = pos }
                    mapped++; mapqSum += mapq.toLong()
                    if (mapq < 20) lowMapq++
                }
                if ((flag and 0x400) != 0) duplicates++
                if ((flag and 0x100) != 0) secondary++
                if ((flag and 0x800) != 0) supplementary++
                records++
            }
        }
        if (!header || refs.isEmpty() || records == 0L) throw SamValidationException("SAM requires reference headers and at least one record.")
        if (expectedReferenceLengths != null && refs != expectedReferenceLengths)
            throw SamValidationException("SAM @SQ names/lengths do not match pinned reference manifest.")
        return SamQcSummary(records, mapped, unmapped, duplicates, secondary, supplementary, lowMapq,
            if (mapped == 0L) null else mapqSum.toDouble() / mapped.toDouble(), sorted, refs.toMap())
    }

    private fun cigarSpans(cigar: String, lineNo: Long): Pair<Long, Long> {
        var n = 0L; var ref = 0L; var query = 0L; var operation = false
        for (ch in cigar) {
            if (ch.isDigit()) {
                n = try { Math.addExact(Math.multiplyExact(n, 10L), (ch - '0').toLong()) }
                    catch (_: ArithmeticException) { fail(lineNo, "CIGAR length overflow.") }
            } else {
                if (n <= 0L || ch !in "MIDNSHP=X") fail(lineNo, "Malformed CIGAR.")
                if (ch in "MDN=X") ref = try { Math.addExact(ref, n) } catch (_: ArithmeticException) { fail(lineNo, "CIGAR reference overflow.") }
                if (ch in "MIS=X") query = try { Math.addExact(query, n) } catch (_: ArithmeticException) { fail(lineNo, "CIGAR query overflow.") }
                n = 0L; operation = true
            }
        }
        if (!operation || n != 0L) fail(lineNo, "Malformed CIGAR.")
        return ref to query
    }
    private fun fail(lineNo: Long, message: String): Nothing = throw SamValidationException("$message (line $lineNo)")
}
