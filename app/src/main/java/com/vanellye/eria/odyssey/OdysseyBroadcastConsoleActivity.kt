package com.vanellye.eria.odyssey

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/** User-controlled Odyssey SIM cellular + BLE broadcast console. */
class OdysseyBroadcastConsoleActivity : Activity() {
    private lateinit var endpoint: EditText
    private lateinit var payload: EditText
    private lateinit var recipients: EditText
    private lateinit var status: TextView
    private val cellular by lazy { OdysseyCellularTransport(this) }
    private val beacon by lazy { OdysseyBluetoothBeacon(this) }
    private var preparedEnvelope: GodMagicEnvelope? = null
    private val permissionRequest = 7204

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 36)
        }
        root.addView(TextView(this).apply {
            text = "ODYSSEY GODmagic BROADCAST"
            textSize = 22f
        })
        root.addView(TextView(this).apply {
            text = "Many → One → Many · Carrier HTTPS + Bluetooth LE discovery"
            textSize = 13f
        })
        endpoint = EditText(this).apply {
            hint = "Your HTTPS receiver endpoint"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        root.addView(endpoint, match())
        payload = EditText(this).apply {
            hint = "Payload to converge and broadcast"
            minLines = 4
            gravity = android.view.Gravity.TOP
        }
        root.addView(payload, match())
        recipients = EditText(this).apply {
            hint = "Recipient IDs, comma-separated (optional)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT
        }
        root.addView(recipients, match())
        root.addView(Button(this).apply {
            text = "Prepare encrypted envelope"
            setOnClickListener { prepareEnvelope() }
        })
        root.addView(Button(this).apply {
            text = "Broadcast over cellular + BLE"
            setOnClickListener { broadcast() }
        })
        root.addView(Button(this).apply {
            text = "Receive from cellular endpoint"
            setOnClickListener { receive() }
        })
        root.addView(Button(this).apply {
            text = "Stop BLE beacon"
            setOnClickListener {
                beacon.stop()
                status.text = "BLE beacon stopped."
            }
        })
        status = TextView(this).apply {
            text = "Idle. No data is transmitted until you press Broadcast."
            textSize = 14f
            setPadding(0, 24, 0, 0)
        }
        root.addView(status)
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
    }

    private fun prepareEnvelope() {
        val text = payload.text?.toString().orEmpty()
        if (text.isBlank()) {
            status.text = "Enter one or more lines first; each nonblank line becomes a source atom."
            return
        }
        runCatching {
            val atoms = text.lineSequence().filter { it.isNotBlank() }
                .mapIndexed { index, line -> GodMagicAtom("local-device-$index", line) }.toList()
            val envelope = GodMagicProtocol.seal(atoms)
            preparedEnvelope = envelope
            status.text = "Prepared ${atoms.size} source atoms in envelope ${envelope.envelopeId}\nSHA-256: ${envelope.sha256}\nEncrypted locally with Android Keystore AES-256-GCM."
        }.onFailure { status.text = "Preparation failed: ${it.message}" }
    }

    private fun broadcast() {
        val envelope = preparedEnvelope
        if (envelope == null) {
            status.text = "Prepare an envelope before broadcasting."
            return
        }
        if (!hasBlePermissions()) {
            requestBlePermissions()
            return
        }
        val url = endpoint.text?.toString().orEmpty().trim()
        if (url.isBlank()) {
            status.text = "Enter an HTTPS receiver endpoint to use cellular delivery."
            return
        }
        runCatching {
            beacon.start(envelope.envelopeId) { message -> runOnUiThread { status.append("\n$message") } }
        }.onFailure { status.append("\nBLE: ${it.message}") }
        val recipientIds = recipients.text?.toString().orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        cellular.postToRecipients(envelope, url, recipientIds) { result ->
            runOnUiThread {
                status.append(
                    when {
                        result.isSuccess -> "\nCarrier HTTPS accepted: HTTP ${result.getOrThrow()}."
                        else -> "\nCellular HTTPS failed: ${result.exceptionOrNull()?.message}"
                    }
                )
            }
        }
    }

    private fun receive() {
        val url = endpoint.text?.toString().orEmpty().trim()
        if (url.isBlank()) {
            status.text = "Enter an HTTPS receiver endpoint first."
            return
        }
        cellular.fetch(url) { result ->
            runOnUiThread {
                status.text = result.fold(
                    onSuccess = { bytes -> "Cellular receive verified. Decrypted payload:\n" + bytes.toString(Charsets.UTF_8) },
                    onFailure = { error -> "Cellular receive failed: ${error.message}" }
                )
            }
        }
    }

    private fun hasBlePermissions(): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return listOf(Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT)
            .all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }
    }

    private fun requestBlePermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT),
                permissionRequest
            )
        }
    }

    override fun onDestroy() {
        beacon.stop()
        super.onDestroy()
    }

    private fun match() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 16 }
}
