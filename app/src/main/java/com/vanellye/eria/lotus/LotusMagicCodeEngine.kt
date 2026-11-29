package com.vanellye.eria.lotus

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * LMC1 reversible many-to-one / one-to-many expression envelope.
 * It preserves atom order, duplicate atoms, exact UTF-8 text, and line breaks.
 * The transient vault is memory-only and never writes user text to disk.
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
    val integritySha256: String,
    val createdAtEpochMs: Long,
    val transientTtlMs: Long
)

object LotusMagicCodeEngine {
    private const val PREFIX = "LMC1"
    private const val DEFAULT_TTL_MS = 5 * 60 * 1000L

    fun manyToOne(atoms: List<LotusAtom>, transientTtlMs: Long = DEFAULT_TTL_MS): String {
        require(atoms.isNotEmpty()) { "Add at least one expression before combining." }
        require(transientTtlMs in 1_000L..86_400_000L) { "Transient TTL must be between 1 second and 24 hours." }
        val payload = JSONObject().apply {
            put("schema", "lotus.magic-code/1")
            put("createdAtEpochMs", System.currentTimeMillis())
            put("transientTtlMs", transientTtlMs)
            put("atoms", JSONArray().apply {
                atoms.forEach { atom ->
                    put(JSONObject().apply {
                        put("id", atom.id)
                        put("kind", atom.kind)
                        put("text", atom.text)
                        atom.sourceReference?.let { put("sourceReference", it) }
                        atom.translation?.let { put("translation", it) }
                    })
                }
            })
        }.toString()
        val bytes = payload.toByteArray(Charsets.UTF_8)
        val digest = sha256(bytes)
        val encoded = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "$PREFIX.$encoded.$digest"
    }

    fun oneToMany(code: String): LotusDecoded {
        val parts = code.trim().split('.')
        require(parts.size == 3 && parts[0] == PREFIX) { "Unsupported Lotus Magic Code. Expected LMC1." }
        val bytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val actualDigest = sha256(bytes)
        require(constantTimeEquals(actualDigest, parts[2])) { "Magic Code integrity check failed." }
        val payload = JSONObject(bytes.toString(Charsets.UTF_8))
        require(payload.optString("schema") == "lotus.magic-code/1") { "Unsupported LMC1 schema." }
        val array = payload.getJSONArray("atoms")
        val atoms = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            LotusAtom(
                id = item.getString("id"),
                kind = item.getString("kind"),
                text = item.getString("text"),
                sourceReference = item.optString("sourceReference").takeIf { it.isNotEmpty() },
                translation = item.optString("translation").takeIf { it.isNotEmpty() }
            )
        }
        require(atoms.isNotEmpty()) { "Magic Code contains no expressions." }
        return LotusDecoded(
            atoms = atoms,
            integritySha256 = actualDigest,
            createdAtEpochMs = payload.getLong("createdAtEpochMs"),
            transientTtlMs = payload.getLong("transientTtlMs")
        )
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
        return diff == 0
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
            slots.remove(key)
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
