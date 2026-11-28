package com.vanellye.eria.orchid

/**
 * SILK Warrior-Mirror language layer.
 *
 * Tokens are stable symbolic identifiers; rendered glyphs are Unicode text
 * compositions. The four silhouette axes are semantic project coordinates,
 * not a claim that a 4-D object is physically rendered on a 2-D display.
 */
data class SilkSilhouette(
    val id: String,
    val name: String,
    val glyph: String,
    val x: String,
    val y: String,
    val z: String,
    val w: String,
    val meaning: String,
    val origin: String = "SILK_WARRIOR_MIRROR_V1"
)

object SilkMirrorCodec {
    const val LANGUAGE_ID = "SILK-WARRIOR-MIRROR"
    const val VERSION = "1.0.0"
    private val tokenPattern = Regex("""\$ilk\{([A-Z0-9-]+)}""")

    val silhouettes: List<SilkSilhouette> = listOf(
        SilkSilhouette("SILK-AXIS-001", "Tetraform", "◈⃝🜂", "width", "height", "depth", "phase", "Four-axis seed form"),
        SilkSilhouette("SILK-AXIS-002", "Hyperloop", "⟲⃞⋈", "origin", "orbit", "exchange", "cycle", "Closed loop with a reciprocal bridge"),
        SilkSilhouette("SILK-AXIS-003", "Prismatic", "◇⃤🜁", "facet", "angle", "depth", "spectrum", "Layered prism silhouette"),
        SilkSilhouette("SILK-AXIS-004", "Origin Cube", "⬡⃞⊙", "left", "up", "inward", "origin", "Origin-anchored polyhedral shell"),
        SilkSilhouette("SILK-AXIS-005", "Phase Shell", "⦿⃟⧖", "surface", "interior", "rotation", "time", "Nested shell with temporal phase"),
        SilkSilhouette("SILK-AXIS-006", "Vortex Axis", "⟳⃞↗", "axis-x", "axis-y", "axis-z", "phase-w", "Rotating four-axis direction"),
        SilkSilhouette("SILK-AXIS-007", "Weave Four", "⟲⋈⟲⃟", "strand-a", "strand-b", "cross-link", "successor", "Interwoven four-part lineage"),
        SilkSilhouette("SILK-WARRIOR-001", "Silk Warrior", "⚔⃟◇", "stance", "guard", "advance", "resolve", "Guarded movement with a preserved origin")
    )

    fun token(id: String): String {
        require(silhouettes.any { it.id == id }) { "Unknown SILK silhouette: $id" }
        return "$" + "ilk{" + id + "}"
    }

    fun find(id: String): SilkSilhouette? = silhouettes.firstOrNull { it.id == id }

    fun search(query: String): List<SilkSilhouette> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return silhouettes
        return silhouettes.filter {
            listOf(it.id, it.name, it.glyph, it.meaning, it.x, it.y, it.z, it.w)
                .any { field -> field.lowercase().contains(q) }
        }
    }

    /** Render only known tokens; unknown source text is retained byte-for-byte as a String. */
    fun render(source: String): String = tokenPattern.replace(source) { match ->
        find(match.groupValues[1])?.glyph ?: match.value
    }

    /** Encode a glyph selection as a portable language token with stable identity. */
    fun encode(id: String): String = token(id)
}
