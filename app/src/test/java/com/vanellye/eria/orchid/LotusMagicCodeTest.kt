package com.vanellye.eria.orchid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LotusMagicCodeTest {
    @Test
    fun combinesManyAndExpandsOneWithoutLosingOrderOrDuplicates() {
        val original = listOf("🌺 Lotus", "alpha", "alpha", "line one\nline two", "終")
        val code = LotusMagicCode.combine(original)
        assertEquals(original, LotusMagicCode.expand(code))
        assertEquals(true, code.startsWith("LMC1."))
    }

    @Test
    fun rejectsDamagedMagicCode() {
        val code = LotusMagicCode.combine(listOf("one", "two"))
        val damaged = code.dropLast(1) + if (code.last() == '0') "1" else "0"
        assertThrows(IllegalArgumentException::class.java) {
            LotusMagicCode.expand(damaged)
        }
    }

    @Test
    fun rejectsEmptyInput() {
        assertThrows(IllegalArgumentException::class.java) {
            LotusMagicCode.combine(emptyList())
        }
    }
}
