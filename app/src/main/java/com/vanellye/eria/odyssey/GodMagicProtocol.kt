package com.vanellye.eria.odyssey

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Deterministic Odyssey envelope: many source atoms converge into one authenticated
 * envelope; one envelope can be expanded into individually addressed deliveries.
 *
 * The "GODmagic" label is the user's symbolic naming for this data protocol;
 * it does not imply paranormal or interdimensional transmission.
 */
data class GodMagicAtom(val sourceId: String, val value: String)

data class GodMagicEnvelope(
    val envelopeId: String,
    val createdAtEpochMs: Long,
    val atomCount: Int,
    val channel: String,
    val sha256: String,
    val encryptedPayloadBase64: String,
    val ivBase64: String
) {
    fun toJson(): JSONObject = JSONObject()
        .put("protocol", "ODYSSEY-GODMAGIC-1")
        .put("envelopeId", envelopeId)
        .put("createdAtEpochMs", createdAtEpochMs)
        .put("atomCount", atomCount)
        .put("channel", channel)
        .put("sha256", sha256)
        .put("cipher", "AES-256-GCM")
        .put("iv", ivBase64)
        .put("payload", encryptedPayloadBase64)
}

object GodMagicProtocol {
    private const val KEY_ALIAS = "eria.odyssey.godmagic.v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"

    /** Many-to-one: preserve each input atom and its source identity in one envelope. */
    fun converge(atoms: List<GodMagicAtom>, channel: String = "GODMAGIC"): ByteArray {
        require(atoms.isNotEmpty()) { "At least one source atom is required." }
        val json = JSONObject()
            .put("protocol", "ODYSSEY-GODMAGIC-1")
            .put("channel", channel)
            .put("direction", "MANY_TO_ONE")
            .put("atoms", JSONArray().also { array ->
                atoms.forEach { atom ->
                    require(atom.sourceId.isNotBlank()) { "Atom sourceId cannot be blank." }
                    array.put(JSONObject().put("sourceId", atom.sourceId).put("value", atom.value))
                }
            })
        return json.toString().toByteArray(Charsets.UTF_8)
    }

    /** One-to-many: fan one verified envelope payload out into recipient-specific copies. */
    fun expand(payload: ByteArray, recipientIds: List<String>, channel: String = "GODMAGIC"): Map<String, ByteArray> {
        require(recipientIds.isNotEmpty()) { "At least one recipient is required." }
        require(recipientIds.all { it.isNotBlank() }) { "Recipient IDs cannot be blank." }
        val uniqueRecipients = recipientIds.distinct()
        return uniqueRecipients.associateWith { recipient ->
            JSONObject()
                .put("protocol", "ODYSSEY-GODMAGIC-1")
                .put("channel", channel)
                .put("direction", "ONE_TO_MANY")
                .put("recipientId", recipient)
                .put("payload", Base64.encodeToString(payload, Base64.NO_WRAP))
                .toString().toByteArray(Charsets.UTF_8)
        }
    }

    fun seal(atoms: List<GodMagicAtom>, channel: String = "GODMAGIC"): GodMagicEnvelope {
        val clear = converge(atoms, channel)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(clear)
        val digest = MessageDigest.getInstance("SHA-256").digest(clear)
            .joinToString("") { "%02x".format(it) }
        return GodMagicEnvelope(
            envelopeId = java.util.UUID.randomUUID().toString(),
            createdAtEpochMs = System.currentTimeMillis(),
            atomCount = atoms.size,
            channel = channel,
            sha256 = digest,
            encryptedPayloadBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        )
    }

    /** Local-device verification/decryption. Peers need an explicitly provisioned shared key. */
    fun open(envelope: GodMagicEnvelope): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateKey(),
            GCMParameterSpec(128, Base64.decode(envelope.ivBase64, Base64.NO_WRAP))
        )
        val clear = cipher.doFinal(Base64.decode(envelope.encryptedPayloadBase64, Base64.NO_WRAP))
        val actual = MessageDigest.getInstance("SHA-256").digest(clear)
            .joinToString("") { "%02x".format(it) }
        check(actual.equals(envelope.sha256, ignoreCase = true)) { "Envelope integrity check failed." }
        return clear
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
