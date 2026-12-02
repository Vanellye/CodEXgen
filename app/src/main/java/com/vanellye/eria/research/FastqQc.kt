package com.vanellye.eria.research

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Streaming, read-only FASTQ quality-control parser.
 *
 * Supports strict four-line FASTQ records with Phred+33 quality characters.
 * It does not align reads, infer a reference, or modify sequence data.
 */
data class FastqQcSummary(
    val records: Long,
    val bases: Long,
    val canonicalBases: Long,
    val ambiguousBases: Long,
    val a: Long,
    val c: Long,
    val g: Long,
    val t: Long,
    val gcFractionCanonical: Double?,
    val meanPhred: Double,
    val minimumPhred: Int,
    val maximumPhred: Int
)

data class FastqQcResult(
    val summary: FastqQcSummary,
    val inputFormat: String = "FASTQ four-line; Phred+33",
    val interpretation: String =
        "Descriptive read QC only; no alignment, variant call, or biological conclusion."
)

class FastqValidationException(message: String) : IllegalArgumentException(message)

object FastqQc {
    private const val IUPAC_BASES = "ACGTRYSWKMBDHVN"

    /**
     * Parses incrementally, retaining aggregate counts only.
     * The caller is responsible for hashing and preserving the original input bytes.
     */
    fun analyze(input: InputStream): FastqQcResult {
        var records = 0L
        var bases = 0L
        var canonical = 0L
        var ambiguous = 0L
        var a = 0L
        var c = 0L
        var g = 0L
        var t = 0L
        var qualitySum = 0L
        var qualityCount = 0L
        var minQuality = Int.MAX_VALUE
        var maxQuality = Int.MIN_VALUE

        BufferedReader(InputStreamReader(input, Charsets.US_ASCII)).use { reader ->
            var lineNumber = 0L
            while (true) {
                val header = reader.readLine() ?: break
                lineNumber++
                val sequence = reader.readLine()
                    ?: throw FastqValidationException("Truncated FASTQ after header at line $lineNumber.")
                lineNumber++
                val separator = reader.readLine()
                    ?: throw FastqValidationException("Truncated FASTQ after sequence at line $lineNumber.")
                lineNumber++
                val quality = reader.readLine()
                    ?: throw FastqValidationException("Truncated FASTQ after separator at line $lineNumber.")
                lineNumber++

                if (!header.startsWith("@") || header.length == 1) {
                    throw FastqValidationException("Invalid FASTQ header at line ${lineNumber - 3}.")
                }
                if (sequence.isEmpty()) {
                    throw FastqValidationException("Empty sequence for record ${records + 1}.")
                }
                if (!separator.startsWith("+")) {
                    throw FastqValidationException("Invalid FASTQ separator at line ${lineNumber - 1}.")
                }
                if (quality.length != sequence.length) {
                    throw FastqValidationException(
                        "Sequence/quality length mismatch for record ${records + 1}: ${sequence.length} vs ${quality.length}."
                    )
                }

                sequence.forEach { rawBase ->
                    val base = rawBase.uppercaseChar()
                    if (base !in IUPAC_BASES) {
                        throw FastqValidationException("Invalid IUPAC base '$rawBase' in record ${records + 1}.")
                    }
                    bases++
                    when (base) {
                        'A' -> { a++; canonical++ }
                        'C' -> { c++; canonical++ }
                        'G' -> { g++; canonical++ }
                        'T' -> { t++; canonical++ }
                        else -> ambiguous++
                    }
                }

                quality.forEach { char ->
                    val score = char.code - 33
                    if (score !in 0..93) {
                        throw FastqValidationException("Invalid Phred+33 quality character in record ${records + 1}.")
                    }
                    qualitySum += score
                    qualityCount++
                    if (score < minQuality) minQuality = score
                    if (score > maxQuality) maxQuality = score
                }
                records++
            }
        }

        if (records == 0L) throw FastqValidationException("FASTQ input contains no records.")
        val gc = if (canonical == 0L) null else (g + c).toDouble() / canonical.toDouble()
        return FastqQcResult(
            FastqQcSummary(
                records = records,
                bases = bases,
                canonicalBases = canonical,
                ambiguousBases = ambiguous,
                a = a,
                c = c,
                g = g,
                t = t,
                gcFractionCanonical = gc,
                meanPhred = qualitySum.toDouble() / qualityCount.toDouble(),
                minimumPhred = minQuality,
                maximumPhred = maxQuality
            )
        )
    }
}
