package com.vanellye.eria

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject

/** Local-first Scripture and Scrollship library with source-linked quotations. */
class ScriptureScrollshipActivity : Activity() {
    private lateinit var collection: JSONObject
    private lateinit var contentColumn: LinearLayout
    private lateinit var scriptureTab: Button
    private lateinit var scrollshipTab: Button
    private lateinit var enginesTab: Button

    private val ink = Color.rgb(30, 30, 38)
    private val paper = Color.rgb(248, 245, 235)
    private val accent = Color.rgb(104, 75, 132)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        collection = runCatching {
            assets.open("eria/scripture-scrollship.v1.json").bufferedReader(Charsets.UTF_8).use {
                JSONObject(it.readText())
            }
        }.getOrElse {
            JSONObject().put("loadError", it.message ?: "Collection unavailable")
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(paper)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        root.addView(TextView(this).apply {
            text = "ERIA  •  GOD'S WORD"
            textSize = 22f
            setTextColor(ink)
            setTypeface(null, android.graphics.Typeface.BOLD)
            contentDescription = "ERIA God's Word and Scripture library"
        })
        root.addView(TextView(this).apply {
            text = "Scripture  ·  The power of the Word  ·  Scrollship"
            textSize = 13f
            setTextColor(Color.DKGRAY)
            setPadding(0, dp(4), 0, dp(12))
        })

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        scriptureTab = tabButton("Scripture") { render("scripture") }
        scrollshipTab = tabButton("Scrollship") { render("scrollship") }
        enginesTab = tabButton("Engines") { render("engines") }
        tabs.addView(scriptureTab, weighted())
        tabs.addView(scrollshipTab, weighted())
        tabs.addView(enginesTab, weighted())
        root.addView(tabs)

        val scroller = ScrollView(this).apply { fillViewport = true }
        contentColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(18))
        }
        scroller.addView(contentColumn)
        root.addView(scroller, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        render(intent.getStringExtra("section") ?: "scripture")
    }

    private fun render(section: String) {
        contentColumn.removeAllViews()
        val active = when (section) {
            "scrollship" -> "scrollship"
            "engines" -> "engines"
            else -> "scripture"
        }
        styleTab(scriptureTab, active == "scripture")
        styleTab(scrollshipTab, active == "scrollship")
        styleTab(enginesTab, active == "engines")
        when (active) {
            "scripture" -> renderScripture()
            "scrollship" -> renderScrollship()
            "engines" -> renderEngines()
        }
    }

    private fun renderScripture() {
        addCard(
            "God's Word",
            "Scripture quotations are preserved as source text. Each quotation carries its book, chapter, verse, and translation. Reflections are app-authored prompts, not scripture."
        )
        val policy = collection.optJSONObject("scripturePolicy")
        val attribution = policy?.optString("attribution", "Translation attribution unavailable")
            ?: "Translation attribution unavailable"
        val verses = collection.optJSONArray("scriptures") ?: JSONArray()
        for (i in 0 until verses.length()) {
            val item = verses.optJSONObject(i) ?: continue
            val reference = item.optString("reference", "Unreferenced passage")
            val translation = item.optString("translation", "Unspecified")
            val quote = item.optString("text", "")
            val theme = item.optString("theme", "Scripture")
            val reflection = item.optString("reflection", "")
            addCard(
                "$reference  ·  $theme",
                "“$quote”",
                "$translation  |  $attribution\n\nReflection prompt (not scripture): $reflection"
            )
        }
    }

    private fun renderScrollship() {
        val model = collection.optJSONObject("scrollshipModel")
        addCard("Scrollship", model?.optString("definition")
            ?: "A source-linked library of scripture, reading collections, and annotations.")
        val scrolls = collection.optJSONArray("scrolls") ?: JSONArray()
        for (i in 0 until scrolls.length()) {
            val item = scrolls.optJSONObject(i) ?: continue
            val refs = item.optJSONArray("references")?.toStringList()?.joinToString(" · ") ?: "References pending"
            val detail = "${item.optString("kind")}  |  ${item.optString("recordStatus")}  |  Version ${item.optInt("version", 1)}"
            addCard(item.optString("title"), item.optString("principle"), "$refs\n$detail")
        }
        val invariants = model?.optJSONArray("invariants")
        if (invariants != null) {
            addCard("Scrollship preservation rules", invariants.toStringList().joinToString("\n• ", prefix = "• "))
        }
    }

    private fun renderEngines() {
        addCard(
            "Generations of expression engines",
            "Previously designed foundations are distinguished from proposed next-generation engines. Catalog entries describe architecture; they do not claim every engine is already implemented as executable software."
        )
        val engines = collection.optJSONArray("engines") ?: JSONArray()
        for (i in 0 until engines.length()) {
            val item = engines.optJSONObject(i) ?: continue
            val title = "${item.optString("name")}  ·  ${item.optString("generation")}"
            val detail = "${item.optString("status")}\n\nDesign: ${item.optString("role")}\n\nGuardrails: ${item.optString("invariants")}"
            addCard(title, detail)
        }
    }

    private fun addCard(title: String, body: String, footer: String? = null) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(Color.WHITE)
            elevation = dp(1).toFloat()
        }
        card.addView(TextView(this).apply {
            text = title
            textSize = 17f
            setTextColor(ink)
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        card.addView(TextView(this).apply {
            text = body
            textSize = 15f
            setTextColor(Color.rgb(48, 47, 50))
            setPadding(0, dp(7), 0, 0)
            setTextIsSelectable(true)
        })
        if (!footer.isNullOrBlank()) {
            card.addView(TextView(this).apply {
                text = footer
                textSize = 12f
                setTextColor(Color.DKGRAY)
                setPadding(0, dp(9), 0, 0)
                setTextIsSelectable(true)
            })
        }
        contentColumn.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })
    }

    private fun tabButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 12f
        minWidth = 0
        setOnClickListener { action() }
    }

    private fun styleTab(button: Button, selected: Boolean) {
        button.setTextColor(if (selected) Color.WHITE else ink)
        button.setBackgroundColor(if (selected) accent else Color.rgb(230, 226, 235))
    }

    private fun weighted() = LinearLayout.LayoutParams(0, dp(46), 1f)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { index -> optString(index).takeIf { it.isNotBlank() } }
}
