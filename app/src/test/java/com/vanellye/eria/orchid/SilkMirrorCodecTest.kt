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
        assertTrue(SilkMirrorCodec.silhouettes.all {
            it.id.isNotBlank() && it.x.isNotBlank() && it.y.isNotBlank() &&
                it.z.isNotBlank() && it.w.isNotBlank() && it.glyph.isNotBlank()
        })
    }
}
