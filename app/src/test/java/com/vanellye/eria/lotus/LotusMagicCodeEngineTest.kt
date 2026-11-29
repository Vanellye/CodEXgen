package com.vanellye.eria.lotus

import com.vanellye.eria.orchid.LotusMagicCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LotusMagicCodeEngineTest {
    @Test
    fun typedAtomsRoundTripWithOrderDuplicatesUnicodeAndNewlines() {
        val original = listOf(
            LotusAtom(id = "a", kind = "expression", text = "🌺 Lotus"),
            LotusAtom(id = "b", kind = "expression", text = "alpha"),
            LotusAtom(id = "c", kind = "expression", text = "alpha"),
            LotusAtom(id = "d", kind = "expression", text = "line one\nline two"),
            LotusAtom(id = "e", kind = "scripture", text = "Thy word is a lamp.", sourceReference = "Psalm 119:105", translation = "KJV"),
            LotusAtom(id = "f", kind = "expression", text = "終")
        )

        val code = LotusMagicCodeEngine.manyToOne(original, 60_000L)
        assertTrue(code.startsWith("LMC1."))
        val decoded = LotusMagicCodeEngine.oneToMany(code)

        assertEquals(original, decoded.atoms)
        assertTrue(decoded.integrityCrc32.matches(Regex("[0-9a-f]{8}")))
        assertTrue(decoded.createdAtEpochMs > 0L)
        assertEquals(60_000L, decoded.transientTtlMs)
    }

    @Test
    fun remainsReadableByEstablishedLmc1Decoder() {
        val original = listOf(
            LotusAtom(id = "scripture-1", kind = "scripture", text = "A verse", sourceReference = "Psalm 23:1", translation = "KJV"),
            LotusAtom(id = "expression-2", kind = "expression", text = "A second atom")
        )
        val code = LotusMagicCodeEngine.manyToOne(original)
        val legacyDecoded = LotusMagicCode.expand(code)

        assertTrue(legacyDecoded.first().startsWith("LME1|"))
        assertTrue(legacyDecoded.drop(1).all { it.startsWith("LMA1|") })
        assertEquals(original, LotusMagicCodeEngine.oneToMany(code).atoms)
    }

    @Test
    fun readsLegacyPlainTextLmc1Codes() {
        val legacyCode = LotusMagicCode.combine(listOf("one", "🌺 two", "line one\nline two", "one"))
        val decoded = LotusMagicCodeEngine.oneToMany(legacyCode)

        assertEquals(listOf("one", "🌺 two", "line one\nline two", "one"), decoded.atoms.map { it.text })
        assertTrue(decoded.atoms.all { it.kind == "expression" })
        assertEquals(0L, decoded.transientTtlMs)
    }

    @Test
    fun rejectsDamagedLmc1Checksum() {
        val code = LotusMagicCodeEngine.manyToOne(listOf(LotusAtom(text = "integrity")))
        val damaged = code.dropLast(1) + if (code.last() == '0') "1" else "0"
        var rejected = false
        try {
            LotusMagicCodeEngine.oneToMany(damaged)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    @Test
    fun transientVaultCanRecallExpireAndClear() {
        val vault = LotusTransientVault()
        val key = vault.put("temporary", 1_000L)
        assertEquals("temporary", vault.get(key))
        assertEquals(1, vault.size())
        assertNotNull(vault.consume(key))
        assertNull(vault.get(key))

        val expiring = vault.put("expire me", 1_000L)
        Thread.sleep(1_100L)
        assertNull(vault.get(expiring))

        val second = vault.put("clear me", 5_000L)
        vault.clear()
        assertNull(vault.get(second))
        assertFalse(vault.size() > 0)
    }
}
