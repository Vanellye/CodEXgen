package com.vanellye.eria.lotus

import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.ParcelUuid
import android.util.Base64
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.json.JSONObject
import java.util.concurrent.Executors

/**
 * Cellular transport uses the handset's ordinary carrier data connection through Android's
 * network stack. It does not access SIM secrets, alter carrier provisioning, or control RF power.
 */
class LotusCellularTransport {
    private val executor = Executors.newSingleThreadExecutor()

    fun fetch(httpsEndpoint: String, callback: (Result<ByteArray>) -> Unit) {\n        require(httpsEndpoint.startsWith("https://", ignoreCase = true)) { "Only HTTPS endpoints are permitted." }\n        executor.execute {\n            val result = runCatching {\n                val connection = (URL(httpsEndpoint).openConnection() as HttpURLConnection).apply {\n                    requestMethod = "GET"; connectTimeout = 15_000; readTimeout = 20_000\n                    setRequestProperty("Accept", "application/json")\n                    setRequestProperty("X-Lotus-Protocol", "LOTUS-GODMAGIC-1")\n                }\n                try {\n                    val status = connection.responseCode\n                    if (status !in 200..299) error("HTTPS endpoint returned HTTP $status")\n                    val json = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }\n                    val obj = JSONObject(json)\n                    val envelope = GodMagicEnvelope(\n                        envelopeId = obj.getString("envelopeId"),\n                        createdAtEpochMs = obj.getLong("createdAtEpochMs"),\n                        atomCount = obj.getInt("atomCount"),\n                        sha256 = obj.getString("sha256"),\n                        encryptedPayloadBase64 = obj.getString("payload"),\n                        ivBase64 = obj.getString("iv")\n                    )\n                    GodMagicProtocol.open(envelope)\n                } finally { connection.disconnect() }\n            }\n            callback(result)\n        }\n    }\n\n    fun post(envelope: GodMagicEnvelope, httpsEndpoint: String, callback: (Result<Int>) -> Unit) {
        require(httpsEndpoint.startsWith("https://", ignoreCase = true)) {
            "Only HTTPS endpoints are permitted."
        }
        executor.execute {
            val result = runCatching {
                val connection = (URL(httpsEndpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("X-Lotus-Protocol", "LOTUS-GODMAGIC-1")
                }
                try {
                    connection.outputStream.use { it.write(envelope.toJson().toString().toByteArray(Charsets.UTF_8)) }
                    val status = connection.responseCode
                    if (status !in 200..299) error("HTTPS endpoint returned HTTP $status")
                    status
                } finally {
                    connection.disconnect()
                }
            }
            callback(result)
        }
    }
}

/**
 * BLE advertises only a compact, non-sensitive discovery beacon containing the envelope ID
 * fingerprint. Bulk encrypted payload delivery uses the HTTPS cellular transport; BLE is not
 * misrepresented as a high-throughput data pipe.
 */
class LotusBluetoothBeacon(context: Context) {
    private val appContext = context.applicationContext
    private val serviceUuid = ParcelUuid(UUID.fromString("9f7a1001-7c6d-4e31-9c41-4c4f54555331"))
    private var advertiser: BluetoothLeAdvertiser? = null
    private var callback: AdvertiseCallback? = null

    fun start(envelopeId: String, onStatus: (String) -> Unit): Boolean {
        val adapter = BluetoothAdapter.getDefaultAdapter()
        if (adapter == null || !adapter.isEnabled) {
            onStatus("Bluetooth is unavailable or disabled.")
            return false
        }
        val ble = adapter.bluetoothLeAdvertiser
        if (ble == null) {
            onStatus("This device does not support BLE advertising.")
            return false
        }
        val fingerprint = Base64.encodeToString(
            envelopeId.toByteArray(Charsets.UTF_8).take(8).toByteArray(),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        ).take(8)
        // A UUID-only beacon fits the BLE advertising packet budget. The encrypted
        // payload and envelope fingerprint travel over the HTTPS cellular channel.
        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(serviceUuid)
            .build()
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_POWER)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_LOW)
            .setConnectable(false)
            .build()
        val listener = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                onStatus("BLE discovery beacon active.")
            }
            override fun onStartFailure(errorCode: Int) {
                onStatus("BLE advertising failed (code $errorCode).")
            }
        }
        return runCatching {
            advertiser = ble
            callback = listener
            ble.startAdvertising(settings, data, listener)
            true
        }.getOrElse {
            onStatus("BLE advertising could not start: ${it.message}")
            false
        }
    }

    fun stop() {
        val current = callback ?: return
        runCatching { advertiser?.stopAdvertising(current) }
        callback = null
        advertiser = null
    }
}
