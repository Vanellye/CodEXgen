package com.vanellye.eria.orchid

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Read-only loader for the bundled ORCHID symbol database.
 * The JSON asset is data only; it is never interpreted as executable code.
 */
data class OrchidDatabaseRecord(
    val id: String,
    val kind: String,
    val name: String,
    val glyph: String,
    val meaning: String,
    val status: String,
    val aliases: List<String>,
    val keywords: List<String>,
    val origin: String = "UNSPECIFIED",
    val generatorVersion: String? = null,
    val specHash: String? = null,
    val vectorPaths: List<List<Pair<Float, Float>>> = emptyList()
)

class OrchidSymbolDatabase(context: Context) {
    private val records: List<OrchidDatabaseRecord>

    var loadError: String? = null
        private set

    init {
        val result = runCatching {
            val source = context.applicationContext.assets
                .open("orchid/orchid-symbol-database.v1.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val root = JSONObject(source)
            require(root.optString("format") == "ORCHID_SYMBOL_DATABASE") {
                "Unsupported ORCHID database format."
            }
            require(root.optString("schemaVersion").startsWith("1.")) {
                "Unsupported ORCHID database schema version."
            }
            val loaded = mutableListOf<OrchidDatabaseRecord>()
            listOf("records", "keywordRecords").forEach { collection ->
                val array = root.getJSONArray(collection)
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    loaded += OrchidDatabaseRecord(
                        id = item.getString("id"),
                        kind = item.getString("kind"),
                        name = item.getString("name"),
                        glyph = item.getString("glyph"),
                        meaning = item.optString("meaning"),
                        status = item.optString("status", "unspecified"),
                        aliases = item.optStringArray("aliases"),
                        keywords = item.optStringArray("keywords"),
                        origin = item.optString("origin", "UNSPECIFIED")
                    )
                }
            }
            val generatedSource = context.applicationContext.assets
                .open("orchid/generated-seven-layer-symbols.v1.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val generatedRoot = JSONObject(generatedSource)
            require(generatedRoot.optString("format") == "ORCHID_GENERATED_SYMBOLS") {
                "Unsupported generated ORCHID symbol format."
            }
            val generatorVersion = generatedRoot.getJSONObject("generator").getString("version")
            val generated = generatedRoot.getJSONArray("symbols")
            for (index in 0 until generated.length()) {
                val item = generated.getJSONObject(index)
                val pathsArray = item.getJSONArray("vectorPaths")
                val paths = pathsArray.toVectorPaths()
                val id = item.getString("id")
                val seed = item.getString("seed")
                val parameters = item.getJSONObject("generationParameters")
                val family = parameters.getString("family")
                val variant = parameters.getInt("variant")
                val recordVersion = item.getString("generatorVersion")
                val expectedSpecHash = sha256("$seed|$id|$family|$variant|$recordVersion")
                val expectedContentHash = sha256(pathsArray.toString())
                require(recordVersion == generatorVersion) { "Generator version mismatch: $id" }
                require(item.getString("specHash") == expectedSpecHash) { "Symbol specification hash mismatch: $id" }
                require(item.getString("contentHash") == expectedContentHash) { "Symbol vector hash mismatch: $id" }
                require(paths.isNotEmpty() && paths.all { stroke -> stroke.size >= 2 }) {
                    "Generated symbol has invalid vector geometry: $id"
                }
                require(paths.flatten().all { (x, y) -> x in 0f..1000f && y in 0f..1000f }) {
                    "Generated symbol coordinate out of bounds: $id"
                }
                loaded += OrchidDatabaseRecord(
                    id = id,
                    kind = item.getString("kind"),
                    name = item.getString("name"),
                    glyph = item.getString("glyph"),
                    meaning = item.optString("meaning"),
                    status = item.optString("status", "generated-unreviewed"),
                    aliases = item.optStringArray("aliases"),
                    keywords = item.optStringArray("keywords"),
                    origin = item.getString("origin"),
                    generatorVersion = recordVersion,
                    specHash = item.getString("specHash"),
                    vectorPaths = paths
                )
            }
            require(loaded.map { it.id }.toSet().size == loaded.size) {
                "ORCHID database contains duplicate record IDs."
            }
            require(loaded.all { it.id.isNotBlank() && it.glyph.isNotBlank() }) {
                "ORCHID records require stable IDs and non-empty glyphs."
            }
            loaded.toList()
        }
        records = result.getOrElse { error ->
            loadError = error.message ?: "ORCHID symbol database unavailable."
            emptyList()
        }
    }

    fun all(): List<OrchidDatabaseRecord> = records

    fun findById(id: String): OrchidDatabaseRecord? =
        records.firstOrNull { it.id == id }

    fun search(query: String, kind: String? = null): List<OrchidDatabaseRecord> {
        val needle = query.trim().lowercase(Locale.ROOT)
        if (needle.isEmpty()) return emptyList()
        return records.filter { record ->
            (kind == null || record.kind == kind) &&
                sequenceOf(record.name, record.meaning, record.glyph)
                    .plus(record.aliases.asSequence())
                    .plus(record.keywords.asSequence())
                    .any { it.lowercase(Locale.ROOT).contains(needle) }
        }
    }

    fun insertText(id: String): String =
        findById(id)?.glyph ?: error("Unknown ORCHID symbol ID: $id")

    private fun JSONArray.toVectorPaths(): List<List<Pair<Float, Float>>> =
        (0 until length()).map { strokeIndex ->
            val stroke = getJSONArray(strokeIndex)
            (0 until stroke.length()).map { pointIndex ->
                val point = stroke.getJSONArray(pointIndex)
                point.getDouble(0).toFloat() to point.getDouble(1).toFloat()
            }
        }

    private fun sha256(value: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }

    private fun JSONObject.optStringArray(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optString(index).takeIf { it.isNotBlank() }
        }
    }
}
