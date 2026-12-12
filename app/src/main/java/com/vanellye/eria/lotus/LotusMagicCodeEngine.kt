package com.vanellye.eria.lotus

import com.vanellye.eria.orchid.LotusMagicCode
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Typed Lotus expression layer built on the established LMC1 wire format.
 *
 * The underlying LotusMagicCode codec remains authoritative: hexadecimal payload,
 * length-prefixed UTF-8 atoms, and CRC32 integrity. Typed atoms are serialized as
 * ordinary strings inside that envelope so existing LMC1 readers remain compatible.
 */
data class LotusAtom(
    val id: String = UUID.randomUUID().toString(),
    val kind: String = "expression",
    val text: String,
    val sourceReference: String? = null,
    val translation: String? = null
)

data class LotusDecoded(
    val atoms: List<LotusAtom>,
    val integrityCrc32: String,
    val createdAtEpochMs: Long,
    val transientTtlMs: Long
)

object LotusMagicCodeEngine {
    private const val ATOM_PREFIX = "LMA1"
    private const val ENVELOPE_PREFIX = "LME1"

    fun manyToOne(atoms: List<LotusAtom>, transientTtlMs: Long = 5 * 60 * 1000L): String {
        require(atoms.isNotEmpty()) { "Add at least one expression before combining." }
        require(transientTtlMs in 1_000L..86_400_000L) {
            "Transient TTL must be between 1 second and 24 hours."
        }
        val envelope = "$ENVELOPE_PREFIX|${System.currentTimeMillis()}|$transientTtlMs"
        val records = ArrayList<String>(atoms.size + 1)
        records += envelope
        atoms.forEach { atom -> records += encodeAtom(atom) }
        // Do not fork or replace the established LMC1 codec.
        return LotusMagicCode.combine(records)
    }

    fun oneToMany(code: String): LotusDecoded {
        val records = LotusMagicCode.expand(code)
        require(records.isNotEmpty()) { "Magic Code contains no expressions." }

        val header = records.firstOrNull()?.split('|')
        val hasEnvelope = header?.size == 3 && header[0] == ENVELOPE_PREFIX
        val createdAt = if (hasEnvelope) header!![1].toLongOrNull()
            ?: throw IllegalArgumentException("Magic Code timestamp is invalid.")
        else 0L
        val ttl = if (hasEnvelope) header!![2].toLongOrNull()
            ?: throw IllegalArgumentException("Magic Code transient lifetime is invalid.")
        else 0L
        if (hasEnvelope) {
            require(ttl in 1_000L..86_400_000L) { "Magic Code transient lifetime is outside supported bounds." }
        }

        val payloadRecords = if (hasEnvelope) records.drop(1) else records
        val atoms = payloadRecords.map { record ->
            if (record.startsWith("$ATOM_PREFIX|")) decodeAtom(record)
            else LotusAtom(kind = "expression", text = record)
        }
        require(atoms.isNotEmpty()) { "Magic Code contains no expression atoms." }
        return LotusDecoded(
            atoms = atoms,
            integrityCrc32 = code.trim().substringAfterLast('.'),
            createdAtEpochMs = createdAt,
            transientTtlMs = ttl
        )
    }

    private fun encodeAtom(atom: LotusAtom): String = buildString {
        append(ATOM_PREFIX).append('|')
        appendField(atom.id)
        appendField(atom.kind)
        appendField(atom.sourceReference.orEmpty())
        appendField(atom.translation.orEmpty())
        appendField(atom.text)
    }

    private fun decodeAtom(record: String): LotusAtom {
        var cursor = ATOM_PREFIX.length + 1
        fun readField(): String {
            val separator = record.indexOf(':', cursor)
            require(separator >= cursor) { "Typed Lotus atom is malformed." }
            val length = record.substring(cursor, separator).toIntOrNull()
                ?: throw IllegalArgumentException("Typed Lotus atom field length is invalid.")
            require(length >= 0 && separator + 1 + length <= record.length) {
                "Typed Lotus atom field exceeds its record."
            }
            val start = separator + 1
            cursor = start + length
            return record.substring(start, cursor)
        }
        val id = readField()
        val kind = readField()
        val source = readField()
        val translation = readField()
        val text = readField()
        require(cursor == record.length) { "Typed Lotus atom contains trailing data." }
        require(id.isNotBlank() && kind.isNotBlank()) { "Typed Lotus atom identity is missing." }
        return LotusAtom(
            id = id,
            kind = kind,
            text = text,
            sourceReference = source.takeIf { it.isNotEmpty() },
            translation = translation.takeIf { it.isNotEmpty() }
        )
    }

    private fun StringBuilder.appendField(value: String) {
        append(value.length).append(':').append(value)
    }
}

/** Volatile session store. Values disappear on process death or after TTL expiry. */
class LotusTransientVault {
    private data class Slot(val value: String, val expiresAt: Long)
    private val slots = ConcurrentHashMap<String, Slot>()

    fun put(value: String, ttlMs: Long = 5 * 60 * 1000L): String {
        require(ttlMs in 1_000L..86_400_000L)
        purgeExpired()
        val key = UUID.randomUUID().toString()
        slots[key] = Slot(value, System.currentTimeMillis() + ttlMs)
        return key
    }

    fun get(key: String): String? {
        val slot = slots[key] ?: return null
        if (slot.expiresAt <= System.currentTimeMillis()) {
            slots.remove(key, slot)
            return null
        }
        return slot.value
    }

    fun consume(key: String): String? {
        val value = get(key) ?: return null
        slots.remove(key)
        return value
    }

    fun purgeExpired() {
        val now = System.currentTimeMillis()
        slots.entries.toList().forEach { entry ->
            if (entry.value.expiresAt <= now) slots.remove(entry.key, entry.value)
        }
    }

    fun clear() = slots.clear()
    fun size(): Int { purgeExpired(); return slots.size }
}
