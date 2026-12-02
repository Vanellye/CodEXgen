package com.vanellye.eria.odyssey

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/** User-controlled named-channel SIM transmission console. */
class OdysseyBroadcastConsoleActivity : Activity() {
    private lateinit var endpoint: EditText
    private lateinit var payload: EditText
    private lateinit var recipients: EditText
    private lateinit var modePicker: Spinner
    private lateinit var status: TextView
    private val cellular by lazy { OdysseyCellularTransport(this) }
    private val beacon by lazy { OdysseyBluetoothBeacon(this) }
    private var preparedPlan: OdysseyTransmissionPlan? = null
    private var preparedFanOut: Map<String, ByteArray> = emptyMap()
    private val pipeline = OdysseyAlternatingPipeline()
    private val permissionRequest = 7204
    private val modes = OdysseyTransmissionMode.values().toList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 36)
        }
        root.addView(TextView(this).apply {
            text = "ODYSSEY • TRANSMISSION TOOLS"
            textSize = 23f
        })
        root.addView(TextView(this).apply {
            text = "Many → One → Many · SIM cellular HTTPS · optional BLE discovery"
            textSize = 13f
        })
        root.addView(TextView(this).apply { text = "Transmission channel" })
        modePicker = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@OdysseyBroadcastConsoleActivity,
                android.R.layout.simple_spinner_dropdown_item,
                modes.map { "${it.name} — ${it.description}" }
            )
        }
        root.addView(modePicker, match())
        endpoint = EditText(this).apply {
            hint = "HTTPS receiver / fan-out endpoint"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        root.addView(endpoint, match())
        payload = EditText(this).apply {
            hint = "Source inputs — one source per line"
            minLines = 5
            gravity = android.view.Gravity.TOP
        }
        root.addView(payload, match())
        root.addView(Button(this).apply {
            text = "Populate many → one"
            setOnClickListener { prepareManyToOne() }
        })
        recipients = EditText(this).apply {
            hint = "Recipient IDs — comma, semicolon, or newline separated"
            minLines = 2
            gravity = android.view.Gravity.TOP
        }
        root.addView(recipients, match())
        root.addView(Button(this).apply {
            text = "Populate one → many"
            setOnClickListener { prepareOneToMany() }
        })
        root.addView(Button(this).apply {
            text = "Run next alternating SIM step (send ↔ receive)"
            setOnClickListener { runNextPipelineStep() }
        })
        root.addView(Button(this).apply {
            text = "Transmit prepared envelope over SIM (manual step)"
            setOnClickListener { transmit() }
        })
        root.addView(Button(this).apply {
            text = "Receive and verify from SIM endpoint (manual step)"
            setOnClickListener { receive() }
        })
        root.addView(Button(this).apply {
            text = "Start optional BLE discovery beacon"
            setOnClickListener { startBeacon() }
        })
        root.addView(Button(this).apply {
            text = "Stop BLE beacon"
            setOnClickListener {
                beacon.stop()
                status.text = "BLE discovery beacon stopped."
            }
        })
        status = TextView(this).apply {
            text = "Ready. Select a channel and populate many-to-one and one-to-many. The alternating pipeline sends first, then receives, repeating only after each successful step."
            textSize = 14f
            setPadding(0, 24, 0, 0)
        }
        root.addView(status)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun selectedMode(): OdysseyTransmissionMode =
        modes.getOrElse(modePicker.selectedItemPosition) { OdysseyTransmissionMode.GODMAGIC }

    private fun prepareManyToOne() {
        runCatching {
            val plan = OdysseyPopulateTools.manyToOne(selectedMode(), payload.text?.toString().orEmpty())
            preparedPlan = plan
            preparedFanOut = emptyMap()
            status.text = buildString {
                append("MANY → ONE populated\n")
                append("Channel: ${plan.mode.wireName}\n")
                append("Sources combined: ${plan.sources.size}\n")
                append("Envelope: ${plan.envelope.envelopeId}\n")
                append("SHA-256: ${plan.envelope.sha256}\n")
                append("Encryption: Android Keystore AES-256-GCM\n")
                append("State: prepared locally; not transmitted")
            }
        }.onFailure { status.text = "Many-to-one preparation failed: ${it.message}" }
    }

    private fun prepareOneToMany() {
        val plan = preparedPlan
        if (plan == null) {
            status.text = "Populate many-to-one first."
            return
        }
        runCatching {
            preparedFanOut = OdysseyPopulateTools.oneToMany(plan, recipients.text?.toString().orEmpty())
            status.text = buildString {
                append("ONE → MANY populated\n")
                append("Channel: ${plan.mode.wireName}\n")
                append("Unique recipient payloads prepared: ${preparedFanOut.size}\n")
                append("Envelope: ${plan.envelope.envelopeId}\n")
                append("State: recipient copies prepared locally; not transmitted")
            }
        }.onFailure { status.text = "One-to-many preparation failed: ${it.message}" }
    }

    private fun runNextPipelineStep() {
        when (pipeline.nextDirection) {
            OdysseyDirection.OUTBOUND -> transmit()
            OdysseyDirection.INBOUND -> receive()
        }
    }

    private fun transmit() {
        runCatching { pipeline.requireNext(OdysseyDirection.OUTBOUND) }.onFailure {
            status.text = it.message ?: "Pipeline direction mismatch."
            return
        }
        val plan = preparedPlan
        if (plan == null) {
            status.text = "Populate many-to-one before transmitting."
            return
        }
        val url = endpoint.text?.toString().orEmpty().trim()
        if (!url.startsWith("https://", ignoreCase = true)) {
            status.text = "Enter a valid HTTPS receiver endpoint."
            return
        }
        val recipientIds = preparedFanOut.keys.toList()
        if (recipientIds.isEmpty()) {
            status.text = "Populate one-to-many with at least one recipient before transmitting."
            return
        }
        // BLE is optional and never blocks carrier-data transmission.
        if (hasBlePermissions()) {
            runCatching {
                beacon.start(plan.envelope.envelopeId) { message ->
                    runOnUiThread { status.append("\n$message") }
                }
            }.onFailure { status.append("\nBLE unavailable: ${it.message}") }
        } else {
            requestBlePermissions()
        }
        status.text = "Sending ${plan.mode.wireName} envelope to ${recipientIds.size} recipient(s) over carrier HTTPS…"
        cellular.postToRecipients(plan.envelope, url, recipientIds) { result ->
            runOnUiThread {
                status.text = result.fold(
                    onSuccess = { code ->
                        val event = pipeline.complete(OdysseyDirection.OUTBOUND, plan.envelope.envelopeId)
                        "Outbound step #${event.sequence} accepted: HTTP $code\nChannel: ${plan.mode.wireName}\nRecipients: ${recipientIds.size}\n${pipeline.status()}\nEndpoint acceptance is not proof of recipient delivery."
                    },
                    onFailure = { error -> "Cellular transmission failed: ${error.message}" }
                )
            }
        }
    }

    private fun receive() {
        runCatching { pipeline.requireNext(OdysseyDirection.INBOUND) }.onFailure {
            status.text = it.message ?: "Pipeline direction mismatch."
            return
        }
        val url = endpoint.text?.toString().orEmpty().trim()
        if (!url.startsWith("https://", ignoreCase = true)) {
            status.text = "Enter a valid HTTPS receiver endpoint first."
            return
        }
        cellular.fetch(url) { result ->
            runOnUiThread {
                status.text = result.fold(
                    onSuccess = { bytes ->
                        val envelopeId = "received-${System.currentTimeMillis()}"
                        val event = pipeline.complete(OdysseyDirection.INBOUND, envelopeId)
                        "Inbound step #${event.sequence} decrypted and hash-verified locally:\n" + bytes.toString(Charsets.UTF_8) + "\n\n${pipeline.status()}"
                    },
                    onFailure = { error -> "Cellular receive failed: ${error.message}" }
                )
            }
        }
    }

    private fun startBeacon() {
        if (!hasBlePermissions()) {
            requestBlePermissions()
            status.text = "Grant Bluetooth advertising permissions, then tap Start BLE discovery beacon again."
            return
        }
        val envelopeId = preparedPlan?.envelope?.envelopeId ?: "odyssey-discovery"
        beacon.start(envelopeId) { message -> runOnUiThread { status.text = message } }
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
