package com.vanellye.eria.orchid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SilkMirrorCodecTest {
    @Test fun tokenRoundTripsToKnownSilhouette() {
        val token = SilkMirrorCodec.encode("SILK-WARRIOR-001")
        assertEquals("$" + "ilk{SILK-WARRIOR-001}", token)
        assertNotNull(SilkMirrorCodec.find("SILK-WARRIOR-001"))
        assertEquals("⚔⃟◇", SilkMirrorCodec.render(token))
    }

    @Test fun unknownTokensArePreserved() {
        val source = "before $" + "ilk{UNKNOWN-999} after"
        assertEquals(source, SilkMirrorCodec.render(source))
    }

    @Test fun eachSilhouetteHasFourNamedAxesAndStableIdentity() {
        assertEquals(8, SilkMirrorCodec.silhouettes.size)
        assertEquals(64, SilkMirrorCodec.generatedSymbols.size)
        assertEquals(8, SilkMirrorCodec.generatedSymbols.map { it.baseId }.distinct().size)
        assertEquals(8, SilkMirrorCodec.generatedSymbols.map { it.trailName }.distinct().size)
        assertTrue(SilkMirrorCodec.generatedSymbols.all { it.emoji_4d.isNotBlank() && it.textFallback == it.emoji_4d })
        assertNotNull(SilkMirrorCodec.find("SILK-RETURNING-LINK-001"))
        assertTrue(SilkMirrorCodec.silhouettes.all {
            it.id.isNotBlank() && it.x.isNotBlank() && it.y.isNotBlank() &&
                it.z.isNotBlank() && it.w.isNotBlank() && it.glyph.isNotBlank()
        })
    }
}
