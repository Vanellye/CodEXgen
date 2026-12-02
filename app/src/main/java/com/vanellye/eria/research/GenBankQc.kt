package com.vanellye.eria.research

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.security.MessageDigest

/**
 * Read-only streaming parser for GenBank flat-file records.
 *
 * It extracts record identity fields and aggregate sequence QC only. The caller
 * remains responsible for retaining and hashing the exact original source bytes.
 */
data class GenBankRecordSummary(
    val locus: String,
    val accession: String,
    val version: String,
    val sequenceLength: Long,
    val sequenceSha256: String,
    val a: Long,
    val c: Long,
    val g: Long,
    val t: Long,
    val ambiguousBases: Long,
    val gcFractionCanonical: Double?,
    val hasFeaturesSection: Boolean
)

data class GenBankQcResult(
    val records: List<GenBankRecordSummary>,
    val inputFormat: String = "GenBank flat file",
    val interpretation: String =
        "Record identity and sequence QC only; no organism inference, alignment, variant call, or biological conclusion."
)

class GenBankValidationException(message: String) : IllegalArgumentException(message)

object GenBankQc {
    private const val IUPAC_BASES = "ACGTRYSWKMBDHVN"

    fun analyze(input: InputStream): GenBankQcResult {
        val records = mutableListOf<GenBankRecordSummary>()
        var builder: RecordBuilder? = null

        BufferedReader(InputStreamReader(input, Charsets.US_ASCII)).use { reader ->
            var lineNumber = 0L
            while (true) {
                val line = reader.readLine() ?: break
                lineNumber++
                if (line.trim() == "//") {
                    val active = builder
                        ?: throw GenBankValidationException("Record terminator without a LOCUS record at line $lineNumber.")
                    records += active.finish(lineNumber)
                    builder = null
                    continue
                }

                if (builder == null) {
                    if (line.isBlank()) continue
                    if (!line.startsWith("LOCUS")) {
                        throw GenBankValidationException("Expected LOCUS at line $lineNumber.")
                    }
                    builder = RecordBuilder(line, lineNumber)
                    continue
                }

                val active = builder
                if (!active.inOrigin) {
                    when {
                        line.startsWith("LOCUS") ->
                            throw GenBankValidationException("Previous GenBank record is missing // before line $lineNumber.")
                        line.startsWith("ACCESSION") -> active.setAccession(valueAfterKey(line, "ACCESSION", lineNumber))
                        line.startsWith("VERSION") -> active.setVersion(valueAfterKey(line, "VERSION", lineNumber))
                        line.startsWith("FEATURES") -> active.hasFeatures = true
                        line.startsWith("ORIGIN") -> {
                            if (!active.hasFeatures) {
                                throw GenBankValidationException("Missing FEATURES section before ORIGIN at line $lineNumber.")
                            }
                            if (active.accession.isNullOrBlank() || active.version.isNullOrBlank()) {
                                throw GenBankValidationException("Missing ACCESSION or VERSION before ORIGIN at line $lineNumber.")
                            }
                            active.inOrigin = true
                        }
                    }
                } else {
                    active.consumeSequenceLine(line, lineNumber)
                }
            }
        }

        if (builder != null) {
            throw GenBankValidationException("Unterminated GenBank record; missing // at end of input.")
        }
        if (records.isEmpty()) throw GenBankValidationException("GenBank input contains no records.")
        return GenBankQcResult(records)
    }

    private fun valueAfterKey(line: String, key: String, lineNumber: Long): String {
        val value = line.removePrefix(key).trim().split(Regex("\\s+")).firstOrNull().orEmpty()
        if (value.isBlank()) throw GenBankValidationException("Empty $key field at line $lineNumber.")
        return value
    }

    private class RecordBuilder(locusLine: String, lineNumber: Long) {
        val locus: String = GenBankQc.valueAfterKey(locusLine, "LOCUS", lineNumber)
        var accession: String? = null
            private set
        var version: String? = null
            private set
        var hasFeatures: Boolean = false
        var inOrigin: Boolean = false
        private var sequenceLength = 0L
        private var a = 0L
        private var c = 0L
        private var g = 0L
        private var t = 0L
        private var ambiguous = 0L
        private val digest = MessageDigest.getInstance("SHA-256")

        fun setAccession(value: String) {
            if (accession != null) throw GenBankValidationException("Duplicate ACCESSION field in $locus.")
            accession = value
        }

        fun setVersion(value: String) {
            if (version != null) throw GenBankValidationException("Duplicate VERSION field in $locus.")
            version = value
        }

        fun consumeSequenceLine(line: String, lineNumber: Long) {
            line.forEach { raw ->
                when {
                    raw.isWhitespace() || raw.isDigit() -> Unit
                    raw.uppercaseChar() in GenBankQc.IUPAC_BASES -> {
                        val base = raw.uppercaseChar()
                        digest.update(base.code.toByte())
                        sequenceLength++
                        when (base) {
                            'A' -> a++
                            'C' -> c++
                            'G' -> g++
                            'T' -> t++
                            else -> ambiguous++
                        }
                    }
                    else -> throw GenBankValidationException("Invalid ORIGIN symbol '$raw' at line $lineNumber.")
                }
            }
        }

        fun finish(lineNumber: Long): GenBankRecordSummary {
            val accessionValue = accession
                ?: throw GenBankValidationException("Missing ACCESSION in $locus before line $lineNumber.")
            val versionValue = version
                ?: throw GenBankValidationException("Missing VERSION in $locus before line $lineNumber.")
            if (!hasFeatures) throw GenBankValidationException("Missing FEATURES section in $locus.")
            if (!inOrigin) throw GenBankValidationException("Missing ORIGIN section in $locus.")
            if (sequenceLength == 0L) throw GenBankValidationException("Empty ORIGIN sequence in $locus.")
            val canonical = a + c + g + t
            return GenBankRecordSummary(
                locus = locus,
                accession = accessionValue,
                version = versionValue,
                sequenceLength = sequenceLength,
                sequenceSha256 = digest.digest().joinToString("") { "%02x".format(it) },
                a = a,
                c = c,
                g = g,
                t = t,
                ambiguousBases = ambiguous,
                gcFractionCanonical = if (canonical == 0L) null else (g + c).toDouble() / canonical,
                hasFeaturesSection = hasFeatures
            )
        }
    }
}
