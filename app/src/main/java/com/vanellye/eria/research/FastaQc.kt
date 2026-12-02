package com.vanellye.eria.research

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

data class FastaQcSummary(
    val records: Long,
    val totalBases: Long,
    val minimumLength: Long,
    val maximumLength: Long,
    val n50: Long,
    val a: Long,
    val c: Long,
    val g: Long,
    val t: Long,
    val ambiguousBases: Long,
    val gcFractionCanonical: Double?
)

data class FastaQcResult(
    val summary: FastaQcSummary,
    val format: String = "FASTA; IUPAC DNA",
    val interpretation: String =
        "Descriptive sequence/reference QC only; no organism identity or biological function is inferred."
)

class FastaValidationException(message: String) : IllegalArgumentException(message)

object FastaQc {
    private const val IUPAC_BASES = "ACGTRYSWKMBDHVN"

    /** Streaming parser: sequence strings are not retained; only per-record lengths and aggregate counts are kept. */
    fun analyze(input: InputStream): FastaQcResult {
        var records = 0L
        var total = 0L
        var a = 0L
        var c = 0L
        var g = 0L
        var t = 0L
        var ambiguous = 0L
        var currentLength = 0L
        val lengths = ArrayList<Long>()

        BufferedReader(InputStreamReader(input, Charsets.US_ASCII)).use { reader ->
            var lineNumber = 0L
            var sawHeader = false
            while (true) {
                val line = reader.readLine() ?: break
                lineNumber++
                if (line.startsWith(">")) {
                    if (line.length == 1 || line.substring(1).isBlank()) {
                        throw FastaValidationException("Empty FASTA header at line $lineNumber.")
                    }
                    if (sawHeader) {
                        if (currentLength == 0L) {
                            throw FastaValidationException("Empty FASTA sequence before line $lineNumber.")
                        }
                        lengths.add(currentLength)
                    }
                    sawHeader = true
                    records++
                    currentLength = 0L
                } else {
                    if (!sawHeader) {
                        throw FastaValidationException("Sequence data before first FASTA header at line $lineNumber.")
                    }
                    if (line.isEmpty()) continue
                    line.forEach { raw ->
                        val base = raw.uppercaseChar()
                        if (base !in IUPAC_BASES) {
                            throw FastaValidationException("Invalid IUPAC DNA symbol '$raw' at line $lineNumber.")
                        }
                        currentLength++
                        total++
                        when (base) {
                            'A' -> a++
                            'C' -> c++
                            'G' -> g++
                            'T' -> t++
                            else -> ambiguous++
                        }
                    }
                }
            }
            if (!sawHeader) throw FastaValidationException("FASTA input contains no records.")
            if (currentLength == 0L) throw FastaValidationException("Final FASTA record has an empty sequence.")
            lengths.add(currentLength)
        }

        val sorted = lengths.sortedDescending()
        val halfway = (total + 1L) / 2L
        var cumulative = 0L
        var n50 = 0L
        for (length in sorted) {
            cumulative += length
            if (cumulative >= halfway) {
                n50 = length
                break
            }
        }
        val canonical = a + c + g + t
        val gc = if (canonical == 0L) null else (g + c).toDouble() / canonical.toDouble()
        return FastaQcResult(
            FastaQcSummary(
                records = records,
                totalBases = total,
                minimumLength = lengths.minOrNull()!!,
                maximumLength = lengths.maxOrNull()!!,
                n50 = n50,
                a = a,
                c = c,
                g = g,
                t = t,
                ambiguousBases = ambiguous,
                gcFractionCanonical = gc
            )
        )
    }
}
