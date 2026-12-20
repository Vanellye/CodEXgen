package org.eria.yoro

import java.io.File
import java.security.MessageDigest

data class PossibilityRecord(
    val marker: String,
    val sourceSha256: String,
    val byteOffset: Int,
    val role: String = "positive-possibility"
)
data class Exchange(
    val profile: String,
    val sourceSha256: String,
    val byteLength: Int,
    val tokens: List<String>,
    val possibilities: List<PossibilityRecord>
)
data class SemanticInterpretation(val kind: String, val rawValue: Long? = null, val rawCapacity: Long? = null, val byteLength: Int? = null, val positiveRole: String)

object YoroPositivePossibility {
    const val PROFILE = "yoro-star-exchange/1"
    const val ZERO_TOKEN = "☆"
    const val POSSIBILITY_MARKER = "·"
    private const val ROLE = "positive-possibility"

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }

    fun encode(input: ByteArray): Exchange {
        val bytes = input.copyOf()
        val digest = sha256(bytes)
        val tokens = bytes.map { b ->
            val value = b.toInt() and 0xff
            if (value == 0) ZERO_TOKEN else "%02X".format(value)
        }
        val records = bytes.indices.filter { bytes[it].toInt() == 0 }
            .map { PossibilityRecord(POSSIBILITY_MARKER, digest, it, ROLE) }
        return Exchange(PROFILE, digest, bytes.size, tokens, records)
    }

    fun decode(exchange: Exchange): ByteArray {
        require(exchange.profile == PROFILE) { "Unsupported exchange profile" }
        require(exchange.byteLength >= 0 && exchange.tokens.size == exchange.byteLength) { "Token count mismatch" }
        require(exchange.sourceSha256.matches(Regex("[0-9a-f]{64}"))) { "Invalid source digest" }
        val zeroOffsets = mutableListOf<Int>()
        val bytes = exchange.tokens.mapIndexed { offset, token ->
            when {
                token == ZERO_TOKEN -> { zeroOffsets += offset; 0 }
                token.matches(Regex("(?!00$)[0-9A-F]{2}")) -> token.toInt(16)
                else -> throw IllegalArgumentException("Invalid byte token at offset $offset")
            }
        }.map { it.toByte() }.toByteArray()
        require(exchange.possibilities.size == zeroOffsets.size) { "Possibility record count mismatch" }
        exchange.possibilities.forEachIndexed { i, record ->
            require(record.marker == POSSIBILITY_MARKER && record.role == ROLE &&
                record.sourceSha256 == exchange.sourceSha256 && record.byteOffset == zeroOffsets[i]) {
                "Invalid positive-possibility provenance"
            }
        }
        require(sha256(bytes) == exchange.sourceSha256) { "Source digest mismatch" }
        return bytes
    }

    fun interpretSigned(value: Long): SemanticInterpretation =
        SemanticInterpretation("signed", rawValue = value, positiveRole =
            if (value < 0) "boundary-signal" else if (value == 0L) "origin-reference" else "forward-magnitude")

    fun interpretState(kind: String, capacity: Long? = null, bytes: ByteArray? = null): SemanticInterpretation =
        when (kind) {
            "null" -> SemanticInterpretation(kind, positiveRole = "explicit-absence")
            "void" -> SemanticInterpretation(kind, positiveRole = "intentional-no-return")
            "gap" -> {
                require(capacity != null && capacity >= 0) { "Gap capacity must be nonnegative" }
                SemanticInterpretation(kind, rawCapacity = capacity, positiveRole = "reserved-capacity")
            }
            "missing" -> SemanticInterpretation(kind, positiveRole = "unresolved-input")
            "bytes" -> {
                require(bytes != null) { "Byte state requires bytes" }
                SemanticInterpretation(kind, byteLength = bytes.size, positiveRole =
                    if (bytes.isEmpty()) "preserved-empty-content" else "preserved-content")
            }
            else -> throw IllegalArgumentException("Unknown semantic state")
        }

    fun validateVectors(file: File): Int {
        var count = 0
        file.readLines().filter { it.isNotBlank() && !it.startsWith("#") }.forEach { line ->
            val fields = line.split("|")
            require(fields.size == 5) { "Malformed vector: $line" }
            val raw = if (fields[1].isEmpty()) byteArrayOf() else fields[1].chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            val exchange = encode(raw)
            val expectedTokens = if (fields[3] == "-") emptyList() else fields[3].split(".")
            val expectedOffsets = if (fields[4] == "-") emptyList() else fields[4].split(",").map { it.toInt() }
            require(exchange.sourceSha256 == fields[2] && exchange.tokens == expectedTokens) { "Exchange vector mismatch: ${fields[0]}" }
            require(exchange.possibilities.map { it.byteOffset } == expectedOffsets) { "Possibility offset mismatch: ${fields[0]}" }
            require(decode(exchange).contentEquals(raw)) { "Round-trip mismatch: ${fields[0]}" }
            count++
        }
        return count
    }
}

fun main(args: Array<String>) {
    require(args.size == 1) { "Usage: YoroPositivePossibilityConformance <vector.tsv>" }
    val count = YoroPositivePossibility.validateVectors(File(args[0]))
    for (value in 0..255) {
        val raw = byteArrayOf(value.toByte())
        check(YoroPositivePossibility.decode(YoroPositivePossibility.encode(raw)).contentEquals(raw))
    }
    check(YoroPositivePossibility.interpretSigned(-1).rawValue == -1L)
    check(YoroPositivePossibility.interpretSigned(-1).positiveRole == "boundary-signal")
    check(YoroPositivePossibility.interpretSigned(0).positiveRole == "origin-reference")
    check(YoroPositivePossibility.interpretState("null").positiveRole == "explicit-absence")
    check(YoroPositivePossibility.interpretState("void").positiveRole == "intentional-no-return")
    check(YoroPositivePossibility.interpretState("gap", capacity = 0).positiveRole == "reserved-capacity")
    check(YoroPositivePossibility.interpretState("missing").positiveRole == "unresolved-input")
    check(YoroPositivePossibility.interpretState("bytes", bytes = byteArrayOf()).positiveRole == "preserved-empty-content")
    val forged = YoroPositivePossibility.encode(byteArrayOf(0, 1)).copy(
        possibilities = listOf(PossibilityRecord("·", "0".repeat(64), 1))
    )
    check(runCatching { YoroPositivePossibility.decode(forged) }.isFailure)
    println("Kotlin positive-possibility vectors passed: $count; exhaustive byte round-trips: 256")
}
