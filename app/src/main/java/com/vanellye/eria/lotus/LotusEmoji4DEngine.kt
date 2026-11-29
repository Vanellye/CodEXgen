package com.vanellye.eria.lotus

/**
 * Deterministic, locally generated 4D-inspired emoji compositions.
 *
 * "4D" is a visual design language, not a claim of literal fourth-dimensional
 * rendering: glyph, color, spatial depth, and a temporal phase are combined.
 */
data class LotusEmoji4D(
    val seed: String,
    val depthLayers: Int,
    val phase: Int,
    val palette: Int,
    val representation: String
)

object LotusEmoji4DEngine {
    private val palettes = listOf(
        listOf("#F9A8D4", "#C084FC", "#818CF8"),
        listOf("#67E8F9", "#60A5FA", "#A78BFA"),
        listOf("#FDE68A", "#FB923C", "#F472B6"),
        listOf("#86EFAC", "#2DD4BF", "#38BDF8"),
        listOf("#E9D5FF", "#F5D0FE", "#FBCFE8")
    )

    fun invent(seed: String): LotusEmoji4D {
        val normalized = seed.trim()
        require(normalized.isNotEmpty()) { "Enter one or more emoji to invent a composition." }
        require(normalized.codePointCount(0, normalized.length) <= 8) {
            "Use up to eight Unicode code points per composition."
        }
        val hash = normalized.hashCode().toLong().let { if (it < 0) -it else it }
        val layers = 5 + (hash % 5).toInt()
        val phase = ((hash ushr 3) % 4).toInt()
        val palette = ((hash ushr 5) % palettes.size).toInt()
        val colors = palettes[palette]
        val description = buildString {
            append("LOTUS-4D|").append(normalized)
            append("|depth=").append(layers)
            append("|phase=").append(phase)
            append("|palette=").append(palette)
            append("|colors=").append(colors.joinToString(","))
            append("|axes=glyph,color,depth,time")
        }
        return LotusEmoji4D(normalized, layers, phase, palette, description)
    }

    fun palettes(): List<List<String>> = palettes

    fun textCard(design: LotusEmoji4D): String = buildString {
        append(design.seed).append('\n')
        append("✧ LOTUS 4D · ").append(design.depthLayers).append(" depth layers · phase ")
            .append(design.phase).append('\n')
        append("Palette ").append(design.palette + 1).append(" · glyph / color / depth / time")
    }
}
