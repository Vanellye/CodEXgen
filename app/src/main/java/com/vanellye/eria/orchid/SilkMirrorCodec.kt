package com.vanellye.eria.orchid

import java.util.Locale

/**
 * SILK Warrior-Mirror language registry.
 * Four axes are semantic coordinates; the visual projection is an artwork,
 * not a claim that a physical 4-D object is displayed on a 2-D screen.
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
    val origin: String = "SILK_WARRIOR_MIRROR_V1",
    val emoji_4d: String = glyph,
    val textFallback: String = emoji_4d,
    val baseId: String = id,
    val trailName: String = "static",
    val phaseIndex: Int = 0,
    val status: String = "provisional"
)

object SilkMirrorCodec {
    const val LANGUAGE_ID = "SILK-WARRIOR-MIRROR"
    const val VERSION = "1.1.0"
    private val tokenPattern = Regex("""\${'$'}ilk\{([A-Z0-9-]+)}""")

    // The original eight IDs remain valid as legacy aliases and insertion choices.
    val silhouettes: List<SilkSilhouette> = listOf(
        SilkSilhouette("SILK-AXIS-001", "Tetraform", "◈⃝🜂", "width", "height", "depth", "phase", "Four-axis seed form"),
        SilkSilhouette("SILK-AXIS-002", "Hyperloop", "⟲⃞⋈", "origin", "orbit", "exchange", "cycle", "Closed loop with a reciprocal bridge"),
        SilkSilhouette("SILK-AXIS-003", "Prismatic", "◇⃤🜁", "facet", "angle", "depth", "spectrum", "Layered prism silhouette"),
        SilkSilhouette("SILK-AXIS-004", "Origin Cube", "⬡⃞⊙", "left", "up", "inward", "origin", "Origin-anchored polyhedral shell"),
        SilkSilhouette("SILK-AXIS-005", "Phase Shell", "⦿⃟⧖", "surface", "interior", "rotation", "time", "Nested shell with temporal phase"),
        SilkSilhouette("SILK-AXIS-006", "Vortex Axis", "⟳⃞↗", "axis-x", "axis-y", "axis-z", "phase-w", "Rotating four-axis direction"),
        SilkSilhouette("SILK-AXIS-007", "Weave Four", "⟲⋈⟲⃟", "strand-a", "strand-b", "cross-link", "successor", "Interwoven four-part lineage"),
        SilkSilhouette("SILK-WARRIOR-001", "Silk Warrior", "⚔⃟◇", "stance", "guard", "advance", "resolve", "The gallery's silk-warrior visual treatment")
    )

    private data class Family(
        val id: String, val name: String, val glyph: String,
        val x: String, val y: String, val z: String, val w: String, val meaning: String
    )
    private data class Trail(val name: String, val mark: String, val meaning: String)

    // Eight families x eight temporal phases = exactly 64 generated 4-D emoji records.
    private val families = listOf(
        Family("TETRAFORM", "Tetraform", "◈⃝", "width", "height", "depth", "phase", "Four-axis seed form"),
        Family("HYPERLOOP", "Hyperloop", "⟲⋈", "origin", "orbit", "exchange", "cycle", "Closed reciprocal loop"),
        Family("PRISMATIC", "Prismatic", "◇⃤", "facet", "angle", "depth", "spectrum", "Layered prism silhouette"),
        Family("ORIGIN-CUBE", "Origin Cube", "⬡⊙", "left", "up", "inward", "origin", "Origin-anchored polyhedral shell"),
        Family("PHASE-SHELL", "Phase Shell", "⦿⧖", "surface", "interior", "rotation", "time", "Nested shell with temporal phase"),
        Family("VORTEX-AXIS", "Vortex Axis", "⟳↗", "axis-x", "axis-y", "axis-z", "phase-w", "Rotating four-axis direction"),
        Family("WEAVE-FOUR", "Weave Four", "⟲⋈⃟", "strand-a", "strand-b", "cross-link", "successor", "Interwoven four-part lineage"),
        Family("RETURNING-LINK", "Returning Link", "⟲⋈⟲⤻", "origin", "return", "linkage", "time", "Three linked loops returning to their origin")
    )
    private val trails = listOf(
        Trail("Dawn", "⋯", "A first temporal trace"),
        Trail("Flow", "∿", "A continuous time-current"),
        Trail("Drift", "↝", "A gently drifting time-trail"),
        Trail("Spiral", "⤿", "A spiral through temporal phase"),
        Trail("Orbit", "⟲", "A returning orbital trace"),
        Trail("Echo", "〰", "A repeated temporal echo"),
        Trail("Return", "⤻", "A trail bending back to origin"),
        Trail("Horizon", "∞", "A continuing horizon-line")
    )

    val generatedSymbols: List<SilkSilhouette> = buildGenerated()
    val emoji4dSymbols: List<SilkSilhouette> get() = generatedSymbols
    val returningLink: SilkSilhouette = SilkSilhouette(
        "SILK-RETURNING-LINK-001", "Returning Link", "⟲⋈⟲⤻",
        "origin", "return", "linkage", "time",
        "Three linked loops returning to their origin",
        emoji_4d = "⟲⋈⟲⤻", textFallback = "⟲⋈⟲⤻",
        baseId = "RETURNING-LINK", trailName = "Return"
    )

    private fun buildGenerated(): List<SilkSilhouette> = buildList {
        families.forEachIndexed { familyIndex, family ->
            trails.forEachIndexed { phaseIndex, trail ->
                val ordinal = familyIndex * trails.size + phaseIndex + 1
                val id = "SILK-GEN-" + String.format(Locale.ROOT, "%03d", ordinal)
                val art = family.glyph + trail.mark
                add(
                    SilkSilhouette(
                        id = id,
                        name = "${family.name} · ${trail.name}",
                        glyph = family.glyph,
                        x = family.x, y = family.y, z = family.z, w = family.w,
                        meaning = "${family.meaning}; ${trail.meaning}",
                        origin = "OLPIRT_GHOST_SILK_DERIVED_V1",
                        emoji_4d = art,
                        textFallback = art,
                        baseId = family.id,
                        trailName = trail.name,
                        phaseIndex = phaseIndex,
                        status = "provisional-generated"
                    )
                )
            }
        }
    }

    fun allSymbols(): List<SilkSilhouette> = silhouettes + returningLink + generatedSymbols

    fun token(id: String): String {
        require(find(id) != null) { "Unknown SILK silhouette: ${id}" }
        return "${'$'}" + "ilk{" + id + "}"
    }

    fun find(id: String): SilkSilhouette? =
        (silhouettes + returningLink + generatedSymbols).firstOrNull { it.id == id }

    fun search(query: String): List<SilkSilhouette> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return generatedSymbols
        return allSymbols().filter {
            listOf(it.id, it.name, it.glyph, it.emoji_4d, it.meaning, it.x, it.y, it.z, it.w, it.trailName)
                .any { field -> field.lowercase(Locale.ROOT).contains(q) }
        }
    }

    /** Render only known tokens; unknown source text is retained byte-for-byte. */
    fun render(source: String): String = tokenPattern.replace(source) { match ->
        find(match.groupValues[1])?.emoji_4d ?: match.value
    }

    fun encode(id: String): String = token(id)
}
}ilk\{([A-Z0-9-]+)}""")

    // The original eight IDs remain valid as legacy aliases and insertion choices.
    val silhouettes: List<SilkSilhouette> = listOf(
        SilkSilhouette("SILK-AXIS-001", "Tetraform", "◈⃝🜂", "width", "height", "depth", "phase", "Four-axis seed form"),
        SilkSilhouette("SILK-AXIS-002", "Hyperloop", "⟲⃞⋈", "origin", "orbit", "exchange", "cycle", "Closed loop with a reciprocal bridge"),
        SilkSilhouette("SILK-AXIS-003", "Prismatic", "◇⃤🜁", "facet", "angle", "depth", "spectrum", "Layered prism silhouette"),
        SilkSilhouette("SILK-AXIS-004", "Origin Cube", "⬡⃞⊙", "left", "up", "inward", "origin", "Origin-anchored polyhedral shell"),
        SilkSilhouette("SILK-AXIS-005", "Phase Shell", "⦿⃟⧖", "surface", "interior", "rotation", "time", "Nested shell with temporal phase"),
        SilkSilhouette("SILK-AXIS-006", "Vortex Axis", "⟳⃞↗", "axis-x", "axis-y", "axis-z", "phase-w", "Rotating four-axis direction"),
        SilkSilhouette("SILK-AXIS-007", "Weave Four", "⟲⋈⟲⃟", "strand-a", "strand-b", "cross-link", "successor", "Interwoven four-part lineage"),
        SilkSilhouette("SILK-WARRIOR-001", "Silk Warrior", "⚔⃟◇", "stance", "guard", "advance", "resolve", "The gallery's silk-warrior visual treatment")
    )

    private data class Family(
        val id: String, val name: String, val glyph: String,
        val x: String, val y: String, val z: String, val w: String, val meaning: String
    )
    private data class Trail(val name: String, val mark: String, val meaning: String)

    // Eight families x eight temporal phases = exactly 64 generated 4-D emoji records.
    private val families = listOf(
        Family("TETRAFORM", "Tetraform", "◈⃝", "width", "height", "depth", "phase", "Four-axis seed form"),
        Family("HYPERLOOP", "Hyperloop", "⟲⋈", "origin", "orbit", "exchange", "cycle", "Closed reciprocal loop"),
        Family("PRISMATIC", "Prismatic", "◇⃤", "facet", "angle", "depth", "spectrum", "Layered prism silhouette"),
        Family("ORIGIN-CUBE", "Origin Cube", "⬡⊙", "left", "up", "inward", "origin", "Origin-anchored polyhedral shell"),
        Family("PHASE-SHELL", "Phase Shell", "⦿⧖", "surface", "interior", "rotation", "time", "Nested shell with temporal phase"),
        Family("VORTEX-AXIS", "Vortex Axis", "⟳↗", "axis-x", "axis-y", "axis-z", "phase-w", "Rotating four-axis direction"),
        Family("WEAVE-FOUR", "Weave Four", "⟲⋈⃟", "strand-a", "strand-b", "cross-link", "successor", "Interwoven four-part lineage"),
        Family("RETURNING-LINK", "Returning Link", "⟲⋈⟲⤻", "origin", "return", "linkage", "time", "Three linked loops returning to their origin")
    )
    private val trails = listOf(
        Trail("Dawn", "⋯", "A first temporal trace"),
        Trail("Flow", "∿", "A continuous time-current"),
        Trail("Drift", "↝", "A gently drifting time-trail"),
        Trail("Spiral", "⤿", "A spiral through temporal phase"),
        Trail("Orbit", "⟲", "A returning orbital trace"),
        Trail("Echo", "〰", "A repeated temporal echo"),
        Trail("Return", "⤻", "A trail bending back to origin"),
        Trail("Horizon", "∞", "A continuing horizon-line")
    )

    val generatedSymbols: List<SilkSilhouette> = buildGenerated()
    val emoji4dSymbols: List<SilkSilhouette> get() = generatedSymbols
    val returningLink: SilkSilhouette = SilkSilhouette(
        "SILK-RETURNING-LINK-001", "Returning Link", "⟲⋈⟲⤻",
        "origin", "return", "linkage", "time",
        "Three linked loops returning to their origin",
        emoji_4d = "⟲⋈⟲⤻", textFallback = "⟲⋈⟲⤻",
        baseId = "RETURNING-LINK", trailName = "Return"
    )

    private fun buildGenerated(): List<SilkSilhouette> = buildList {
        families.forEachIndexed { familyIndex, family ->
            trails.forEachIndexed { phaseIndex, trail ->
                val ordinal = familyIndex * trails.size + phaseIndex + 1
                val id = "SILK-GEN-" + String.format(Locale.ROOT, "%03d", ordinal)
                val art = family.glyph + trail.mark
                add(
                    SilkSilhouette(
                        id = id,
                        name = "${family.name} · ${trail.name}",
                        glyph = family.glyph,
                        x = family.x, y = family.y, z = family.z, w = family.w,
                        meaning = "${family.meaning}; ${trail.meaning}",
                        origin = "OLPIRT_GHOST_SILK_DERIVED_V1",
                        emoji_4d = art,
                        textFallback = art,
                        baseId = family.id,
                        trailName = trail.name,
                        phaseIndex = phaseIndex,
                        status = "provisional-generated"
                    )
                )
            }
        }
    }

    fun allSymbols(): List<SilkSilhouette> = silhouettes + returningLink + generatedSymbols

    fun token(id: String): String {
        require(find(id) != null) { "Unknown SILK silhouette: ${id}" }
        return "${'$'}" + "ilk{" + id + "}"
    }

    fun find(id: String): SilkSilhouette? =
        (silhouettes + returningLink + generatedSymbols).firstOrNull { it.id == id }

    fun search(query: String): List<SilkSilhouette> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return generatedSymbols
        return allSymbols().filter {
            listOf(it.id, it.name, it.glyph, it.emoji_4d, it.meaning, it.x, it.y, it.z, it.w, it.trailName)
                .any { field -> field.lowercase(Locale.ROOT).contains(q) }
        }
    }

    /** Render only known tokens; unknown source text is retained byte-for-byte. */
    fun render(source: String): String = tokenPattern.replace(source) { match ->
        find(match.groupValues[1])?.emoji_4d ?: match.value
    }

    fun encode(id: String): String = token(id)
}
