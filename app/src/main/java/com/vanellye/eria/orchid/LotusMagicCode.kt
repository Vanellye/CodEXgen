package com.vanellye.eria.orchid

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.zip.CRC32

/**
 * Reversible many-to-one / one-to-many packing for Lotus.
 * LMC1 preserves item order, duplicates, Unicode, and embedded newlines.
 * CRC32 detects accidental damage; this format is not encryption or authentication.
 */
object LotusMagicCode {
    private const val PREFIX = "LMC1."
    private const val MAX_ITEMS = 4096
    private const val MAX_ITEM_BYTES = 262_144
    private const val MAX_PAYLOAD_BYTES = 524_288

    fun combine(values: List<String>): String {
        require(values.isNotEmpty()) { "Add at least one item to combine." }
        require(values.size <= MAX_ITEMS) { "Too many items (maximum $MAX_ITEMS)." }
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { out ->
            out.writeInt(values.size)
            values.forEach { value ->
                val bytes = value.toByteArray(Charsets.UTF_8)
                require(bytes.isNotEmpty()) { "Items cannot be empty." }
                require(bytes.size <= MAX_ITEM_BYTES) { "An item exceeds the size limit." }
                out.writeInt(bytes.size)
                out.write(bytes)
            }
        }
        val payload = buffer.toByteArray()
        require(payload.size <= MAX_PAYLOAD_BYTES) { "Combined code exceeds the size limit." }
        val checksum = CRC32().apply { update(payload) }.value.toString(16).padStart(8, '0')
        val hex = buildString(payload.size * 2) {
            payload.forEach { byte ->
                val value = byte.toInt() and 0xff
                append("0123456789abcdef"[value ushr 4])
                append("0123456789abcdef"[value and 0x0f])
            }
        }
        return "$PREFIX$hex.$checksum"
    }

    fun expand(code: String): List<String> {
        require(code.startsWith(PREFIX)) { "Not a Lotus magic code (expected LMC1)." }
        val parts = code.split('.')
        require(parts.size == 3 && parts[0] == "LMC1") { "Malformed Lotus magic code." }
        val hex = parts[1]
        require(hex.isNotEmpty() && hex.length % 2 == 0 && hex.length <= MAX_PAYLOAD_BYTES * 2) {
            "Magic code payload size is invalid."
        }
        val payload = ByteArray(hex.length / 2) { index ->
            val high = hex[index * 2].digitToIntOrNull(16)
            val low = hex[index * 2 + 1].digitToIntOrNull(16)
            require(high != null && low != null) { "Magic code payload is not valid hexadecimal." }
            ((high shl 4) or low).toByte()
        }
        require(payload.isNotEmpty()) { "Magic code payload is empty." }
        val expected = parts[2].lowercase()
        require(expected.matches(Regex("[0-9a-f]{8}"))) { "Magic code checksum is malformed." }
        val actual = CRC32().apply { update(payload) }.value.toString(16).padStart(8, '0')
        require(actual == expected) { "Magic code checksum failed; the code may be damaged." }

        return try {
            DataInputStream(ByteArrayInputStream(payload)).use { input ->
                val count = input.readInt()
                require(count in 1..MAX_ITEMS) { "Magic code item count is invalid." }
                val result = ArrayList<String>(count)
                repeat(count) {
                    val size = input.readInt()
                    require(size in 1..MAX_ITEM_BYTES) { "Magic code item size is invalid." }
                    val bytes = ByteArray(size)
                    input.readFully(bytes)
                    val value = Charsets.UTF_8.newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(bytes)).toString()
                    result += value
                }
                require(input.available() == 0) { "Magic code contains trailing data." }
                result
            }
        } catch (error: IllegalArgumentException) {
            throw error
        } catch (_: Exception) {
            throw IllegalArgumentException("Magic code data is incomplete or invalid.")
        }
    }
}
