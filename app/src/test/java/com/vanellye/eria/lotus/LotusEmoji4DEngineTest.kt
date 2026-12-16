package com.vanellye.eria.lotus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LotusEmoji4DEngineTest {
    @Test
    fun inventsStableFourAxisRepresentation() {
        val first = LotusEmoji4DEngine.invent("🌺")
        val second = LotusEmoji4DEngine.invent("🌺")

        assertEquals(first, second)
        assertTrue(first.depthLayers in 5..9)
        assertTrue(first.phase in 0..3)
        assertTrue(first.palette in 0 until LotusEmoji4DEngine.palettes().size)
        assertTrue(first.representation.contains("axes=glyph,color,depth,time"))
        assertTrue(LotusEmoji4DEngine.textCard(first).contains("LOTUS 4D"))
    }

    @Test
    fun differentSeedsCanProduceDifferentDesigns() {
        val flower = LotusEmoji4DEngine.invent("🌺")
        val star = LotusEmoji4DEngine.invent("🌟")
        assertTrue(flower.seed != star.seed)
        assertTrue(flower.representation != star.representation)
    }

    @Test
    fun rejectsEmptyAndOversizedSeeds() {
        listOf("", "   ", "123456789").forEach { seed ->
            var rejected = false
            try {
                LotusEmoji4DEngine.invent(seed)
            } catch (_: IllegalArgumentException) {
                rejected = true
            }
            assertTrue("Expected rejection for seed: $seed", rejected)
        }
    }
}
