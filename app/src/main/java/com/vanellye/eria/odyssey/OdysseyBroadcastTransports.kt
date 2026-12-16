package com.vanellye.eria.odyssey

import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.ParcelUuid
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Odyssey cellular transport uses the handset's ordinary carrier data connection through Android's
 * network stack. It does not access SIM secrets, alter carrier provisioning, or control RF power.
 */
class OdysseyCellularTransport(private val context: Context) {
    private val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val executor = Executors.newSingleThreadExecutor()

    private val activeCallbacks = ThreadLocal<ConnectivityManager.NetworkCallback?>()

    private fun acquireCellularNetwork(): Network {
        val latch = CountDownLatch(1)
        val result = AtomicReference<Network?>()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                result.set(network)
                latch.countDown()
            }
            override fun onUnavailable() { latch.countDown() }
        }
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivity.requestNetwork(request, callback)
        activeCallbacks.set(callback)
        if (!latch.await(25, TimeUnit.SECONDS)) {
            releaseCellularNetwork()
            error("Timed out waiting for the SIM cellular network.")
        }
        return result.get() ?: run {
            releaseCellularNetwork()
            error("No usable SIM cellular data network is available.")
        }
    }

    private fun releaseCellularNetwork() {
        activeCallbacks.get()?.let { runCatching { connectivity.unregisterNetworkCallback(it) } }
        activeCallbacks.remove()
    }

    fun fetch(httpsEndpoint: String, callback: (Result<ByteArray>) -> Unit) {
        require(httpsEndpoint.startsWith("https://", ignoreCase = true)) { "Only HTTPS endpoints are permitted." }
        executor.execute {
            val result = runCatching {
                val network = acquireCellularNetwork()
                val connection = (network.openConnection(URL(httpsEndpoint)) as HttpURLConnection).apply {
                    requestMethod = "GET"; connectTimeout = 15_000; readTimeout = 20_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("X-Odyssey-Protocol", "ODYSSEY-GODMAGIC-1")
                    setRequestProperty("X-Odyssey-Direction", "INBOUND")
                }
                try {
                    val status = connection.responseCode
                    if (status !in 200..299) error("HTTPS endpoint returned HTTP $status")
                    val json = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val obj = JSONObject(json)
                    val envelope = GodMagicEnvelope(
                        envelopeId = obj.getString("envelopeId"),
                        createdAtEpochMs = obj.getLong("createdAtEpochMs"),
                        atomCount = obj.getInt("atomCount"),
                        channel = obj.optString("channel", "GODMAGIC"),
                        sha256 = obj.getString("sha256"),
                        encryptedPayloadBase64 = obj.getString("payload"),
                        ivBase64 = obj.getString("iv")
                    )
                    GodMagicProtocol.open(envelope)
                } finally { connection.disconnect(); releaseCellularNetwork() }
            }
            callback(result)
        }
    }

    /** Sends one encrypted envelope plus a recipient routing manifest to a fan-out endpoint. */
    fun postToRecipients(
        envelope: GodMagicEnvelope,
        httpsEndpoint: String,
        recipientIds: List<String>,
        callback: (Result<Int>) -> Unit
    ) {
        require(httpsEndpoint.startsWith("https://", ignoreCase = true)) {
            "Only HTTPS endpoints are permitted."
        }
        require(recipientIds.all { it.isNotBlank() }) { "Recipient IDs cannot be blank." }
        executor.execute {
            val result = runCatching {
                val body = JSONObject()
                    .put("protocol", "ODYSSEY-GODMAGIC-1")
                    .put("direction", "ONE_TO_MANY")
                    .put("recipientIds", org.json.JSONArray(recipientIds.distinct()))
                    .put("envelope", envelope.toJson())
                val network = acquireCellularNetwork()
                val connection = (network.openConnection(URL(httpsEndpoint)) as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("X-Odyssey-Protocol", "ODYSSEY-GODMAGIC-1")
                    setRequestProperty("X-Odyssey-Direction", "OUTBOUND")
                }
                try {
                    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val status = connection.responseCode
                    if (status !in 200..299) error("HTTPS endpoint returned HTTP $status")
                    status
                } finally { connection.disconnect(); releaseCellularNetwork() }
            }
            callback(result)
        }
    }

    fun post(envelope: GodMagicEnvelope, httpsEndpoint: String, callback: (Result<Int>) -> Unit) {
        require(httpsEndpoint.startsWith("https://", ignoreCase = true)) {
            "Only HTTPS endpoints are permitted."
        }
        executor.execute {
            val result = runCatching {
                val network = acquireCellularNetwork()
                val connection = (network.openConnection(URL(httpsEndpoint)) as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("X-Odyssey-Protocol", "ODYSSEY-GODMAGIC-1")
                }
                try {
                    connection.outputStream.use { it.write(envelope.toJson().toString().toByteArray(Charsets.UTF_8)) }
                    val status = connection.responseCode
                    if (status !in 200..299) error("HTTPS endpoint returned HTTP $status")
                    status
                } finally {
                    connection.disconnect()
                    releaseCellularNetwork()
                }
            }
            callback(result)
        }
    }
}

/**
 * BLE advertises a compact, non-sensitive service-discovery beacon. The encrypted payload
 * and envelope fingerprint travel over HTTPS; BLE is not a high-throughput payload channel.
 */
class OdysseyBluetoothBeacon(context: Context) {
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
