package com.vanellye.eria.lotus

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject

/** Lotus studio for reversible expression packing, GOD's Word, and transient data. */
class LotusMagicStudioActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var code: EditText
    private lateinit var atomSummary: TextView
    private lateinit var emojiInput: EditText
    private lateinit var emojiPreview: LotusEmoji4DPreviewView
    private lateinit var emojiDescription: TextView
    private var currentEmojiDesign: LotusEmoji4D? = null
    private lateinit var result: TextView
    private lateinit var scripture: JSONArray
    private val atoms = mutableListOf<LotusAtom>()
    private val vault = LotusTransientSession.vault
    private var transientKey: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scripture = runCatching {
            val json = assets.open("lotus/god-word-kjv.v1.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            JSONObject(json).getJSONArray("entries")
        }.getOrElse { JSONArray() }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(16))
            setBackgroundColor(Color.rgb(22, 18, 34))
        }
        root.addView(TextView(this).apply {
            text = "LOTUS  ✧  MAGIC CODE"
            textSize = 23f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "GOD'S WORD  ·  TRANSIENT DATA  ·  MANY ⇄ ONE ⇄ MANY"
            textSize = 12f
            setTextColor(Color.rgb(211, 190, 235))
            setPadding(0, dp(5), 0, dp(12))
        })

        root.addView(TextView(this).apply {
            text = "✧ LOTUS 4D EMOJI INVENTION"
            textSize = 18f
            setTextColor(Color.rgb(249, 168, 212))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(16), 0, dp(6))
        })
        root.addView(TextView(this).apply {
            text = "Invent a layered emoji from glyph + color + spatial depth + temporal phase."
            textSize = 12f
            setTextColor(Color.rgb(211, 190, 235))
            setPadding(0, 0, 0, dp(6))
        })
        emojiInput = EditText(this).apply {
            setText("🌺")
            hint = "Enter emoji seed"
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            textSize = 22f
            singleLine = true
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(Color.rgb(47, 39, 62))
        }
        root.addView(emojiInput, matchWrap())
        emojiPreview = LotusEmoji4DPreviewView(this)
        root.addView(emojiPreview, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(176)
        ).apply { setMargins(0, dp(4), 0, dp(4)) })
        val emojiActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        emojiActions.addView(actionButton("Invent 4D emoji") { inventEmoji() }, weighted())
        emojiActions.addView(actionButton("Add to composition") { addEmojiToComposition() }, weighted())
        root.addView(emojiActions)
        emojiDescription = TextView(this).apply {
            text = "Ready to invent · deterministic layered design"
            textSize = 12f
            setTextColor(Color.rgb(211, 190, 235))
            setPadding(0, dp(4), 0, dp(12))
            setTextIsSelectable(true)
        }
        root.addView(emojiDescription, matchWrap())

        input = EditText(this).apply {
            hint = "Write an expression. Unicode and line breaks are preserved."
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            textSize = 15f
            minLines = 3
            maxLines = 7
            gravity = android.view.Gravity.TOP
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(Color.rgb(47, 39, 62))
        }
        root.addView(input, matchWrap())

        val addRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        addRow.addView(actionButton("Add expression") { addExpression() }, weighted())
        addRow.addView(actionButton("Add GOD's Word") { chooseScripture() }, weighted())
        root.addView(addRow)

        atomSummary = TextView(this).apply {
            text = "0 expressions in this composition"
            textSize = 12f
            setTextColor(Color.rgb(211, 190, 235))
            setPadding(0, dp(8), 0, dp(8))
        }
        root.addView(atomSummary)

        val packRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        packRow.addView(actionButton("Many → One") { pack() }, weighted())
        packRow.addView(actionButton("One → Many") { expand() }, weighted())
        root.addView(packRow)

        code = EditText(this).apply {
            hint = "LMC1 magic code appears here"
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            textSize = 12f
            minLines = 4
            maxLines = 8
            gravity = android.view.Gravity.TOP
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(Color.rgb(47, 39, 62))
        }
        root.addView(code, matchWrap())

        val utilityRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        utilityRow.addView(actionButton("Copy code") { copyCode() }, weighted())
        utilityRow.addView(actionButton("Share code") { shareCode() }, weighted())
        utilityRow.addView(actionButton("Recall transient") { recallTransient() }, weighted())
        utilityRow.addView(actionButton("Clear session") { clearSession() }, weighted())
        root.addView(utilityRow)

        result = TextView(this).apply {
            text = "Integrity: awaiting composition"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, dp(12), 0, dp(8))
            setTextIsSelectable(true)
        }
        root.addView(result, matchWrap())

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        refreshSummary()
    }

    private fun inventEmoji() {
        runCatching { LotusEmoji4DEngine.invent(emojiInput.text?.toString().orEmpty()) }
            .onSuccess { design ->
                currentEmojiDesign = design
                emojiPreview.show(design)
                emojiDescription.text = LotusEmoji4DEngine.textCard(design) +
                    "\\n\\n${design.representation}"
            }
            .onFailure { error -> emojiDescription.text = "Invention needs a valid emoji seed: ${error.message}" }
    }

    private fun addEmojiToComposition() {
        if (currentEmojiDesign == null) inventEmoji()
        val selected = currentEmojiDesign ?: return
        atoms += LotusAtom(kind = "emoji4d", text = selected.representation)
        refreshSummary()
        result.text = "4D emoji design added as a portable Lotus composition atom."
    }
    private fun addExpression() {
        val value = input.text?.toString().orEmpty()
        if (value.isEmpty()) {
            result.text = "Enter an expression first. Empty entries are not packed."
            return
        }
        atoms += LotusAtom(kind = "expression", text = value)
        input.text?.clear()
        refreshSummary()
        result.text = "Expression added to the in-memory composition."
    }

    private fun chooseScripture() {
        if (scripture.length() == 0) {
            result.text = "The local KJV scripture collection could not be loaded."
            return
        }
        val labels = (0 until scripture.length()).map { index ->
            val verse = scripture.getJSONObject(index)
            "${verse.optString("reference")}  ·  ${verse.optString("theme")}"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Add God's Word · King James Version")
            .setItems(labels) { _, which ->
                val verse = scripture.getJSONObject(which)
                atoms += LotusAtom(
                    kind = "scripture",
                    text = verse.getString("text"),
                    sourceReference = verse.getString("reference"),
                    translation = "KJV"
                )
                refreshSummary()
                result.text = "Added ${verse.optString("reference")} as an attributed scripture atom."
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun pack() {
        val pending = input.text?.toString().orEmpty()
        if (pending.isNotEmpty()) atoms += LotusAtom(kind = "expression", text = pending)
        if (atoms.isEmpty()) {
            result.text = "Add an expression or scripture passage before packing."
            return
        }
        runCatching { LotusMagicCodeEngine.manyToOne(atoms.toList()) }
            .onSuccess { packed ->
                code.setText(packed)
                transientKey = vault.put(packed, 5 * 60 * 1000L)
                LotusTransientSession.lastKey = transientKey
                input.text?.clear()
                result.text = "LMC1 packed ${atoms.size} ordered atoms. the established CRC32 integrity check is embedded. A memory-only transient copy is held for 5 minutes; it is not written to disk."
                refreshSummary()
            }
            .onFailure { error -> result.text = "Pack failed: ${error.message}" }
    }

    private fun expand() {
        val value = code.text?.toString().orEmpty()
        if (value.isBlank()) {
            result.text = "Paste or create an LMC1 code first."
            return
        }
        runCatching { LotusMagicCodeEngine.oneToMany(value) }
            .onSuccess { decoded ->
                val lines = decoded.atoms.mapIndexed { index, atom ->
                    val source = if (atom.sourceReference != null) " [${atom.sourceReference} · ${atom.translation ?: "unspecified"}]" else ""
                    "${index + 1}. ${atom.kind}$source\n${atom.text}"
                }
                result.text = "INTEGRITY VERIFIED · CRC32 ${decoded.integrityCrc32}\n${decoded.atoms.size} atoms expanded in original order.\n\n${lines.joinToString("\n\n")}"
            }
            .onFailure { error -> result.text = "Expansion rejected: ${error.message}" }
    }

    private fun copyCode() {
        val value = code.text?.toString().orEmpty()
        if (value.isBlank()) {
            result.text = "There is no magic code to copy."
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Lotus LMC1 Magic Code", value))
        result.text = "LMC1 code copied."
    }

    private fun shareCode() {
        val value = code.text?.toString().orEmpty()
        if (value.isBlank()) {
            result.text = "There is no magic code to share."
            return
        }
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, value)
        }, "Share Lotus Magic Code"))
    }

    private fun recallTransient() {
        val key = transientKey ?: LotusTransientSession.lastKey
        val restored = key?.let { vault.get(it) }
        if (restored == null) {
            result.text = "No active transient code. It may have expired or the app process may have ended."
            return
        }
        code.setText(restored)
        result.text = "Transient LMC1 restored from memory. Integrity will be checked when you expand it."
    }

    private fun clearSession() {
        atoms.clear()
        input.text?.clear()
        code.text?.clear()
        vault.clear()
        transientKey = null
        LotusTransientSession.lastKey = null
        refreshSummary()
        result.text = "Transient session cleared from memory."
    }

    private fun refreshSummary() {
        atomSummary.text = "${atoms.size} expressions in this composition · ${vault.size()} transient item(s) in memory"
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 11f
        minWidth = 0
        setOnClickListener { action() }
    }

    private fun weighted() = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
        setMargins(dp(2), dp(2), dp(2), dp(2))
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { setMargins(0, dp(4), 0, dp(4)) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

private object LotusTransientSession {
    val vault = LotusTransientVault()
    var lastKey: String? = null
}
