package com.vanellye.eria.research

import org.junit.Assert.*
import org.junit.Test

class LosslessTransientIngressTest {
    private class FakeJournal : TransientAppendOnlyJournal {
        val records = linkedMapOf<Long, TransientPoint>()
        var failNext = false

        override fun lastDurableEventIndex(): Long? = records.keys.maxOrNull()

        override fun appendAndSync(point: TransientPoint): JournalAppendResult {
            if (failNext) {
                failNext = false
                throw IllegalStateException("simulated durable-write failure")
            }
            val existing = records[point.eventIndex]
            if (existing != null) {
                if (existing != point) throw IllegalStateException("conflicting duplicate event")
                return JournalAppendResult.ALREADY_PRESENT_IDENTICAL
            }
            records[point.eventIndex] = point
            return JournalAppendResult.APPENDED
        }
    }

    private val digest = "a".repeat(64)
    private fun point(index: Long, value: Double = index.toDouble()) =
        TransientPoint(index, index * 10, value, "nm", EvidenceClass.MEASURED, "fixture:" + index, digest)

    @Test fun acceptsContiguousEventsWithoutDroppingAny() {
        val journal = FakeJournal()
        val ingress = LosslessTransientIngress(journal)
        (40L..43L).forEach { ingress.accept(point(it)) }
        assertEquals(listOf(40L, 41L, 42L, 43L), journal.records.keys.toList())
        assertEquals(43L, ingress.durableCursor())
    }

    @Test fun gapAppliesBackpressureInsteadOfSkippingAnEvent() {
        val journal = FakeJournal()
        val ingress = LosslessTransientIngress(journal)
        ingress.accept(point(10))
        try {
            ingress.accept(point(12))
            fail("Expected gap rejection")
        } catch (_: StreamValidationException) { }
        assertEquals(listOf(10L), journal.records.keys.toList())
        ingress.accept(point(11))
        ingress.accept(point(12))
        assertEquals(listOf(10L, 11L, 12L), journal.records.keys.toList())
    }

    @Test fun failedDurableWriteLeavesCursorReadyForRetry() {
        val journal = FakeJournal()
        val ingress = LosslessTransientIngress(journal)
        journal.failNext = true
        try {
            ingress.accept(point(1))
            fail("Expected storage failure")
        } catch (_: IllegalStateException) { }
        assertNull(ingress.durableCursor())
        assertTrue(journal.records.isEmpty())
        assertEquals(JournalAppendResult.APPENDED, ingress.accept(point(1)).journalResult)
        assertEquals(1L, ingress.durableCursor())
    }

    @Test fun identicalRetryIsIdempotentAndConflictingDuplicateIsNotOverwritten() {
        val journal = FakeJournal()
        val ingress = LosslessTransientIngress(journal)
        ingress.accept(point(5))
        assertEquals(JournalAppendResult.ALREADY_PRESENT_IDENTICAL, ingress.accept(point(5)).journalResult)
        try {
            ingress.accept(point(5, value = 99.0))
            fail("Expected conflicting duplicate rejection")
        } catch (_: IllegalStateException) { }
        assertEquals(5.0, journal.records.getValue(5).value, 0.0)
    }

    @Test fun restoresCursorFromJournalAndRejectsRegression() {
        val journal = FakeJournal()
        journal.appendAndSync(point(7))
        val ingress = LosslessTransientIngress(journal)
        assertEquals(7L, ingress.durableCursor())
        try {
            ingress.accept(point(6))
            fail("Expected regression rejection")
        } catch (_: StreamValidationException) { }
        ingress.accept(point(8))
        assertEquals(listOf(7L, 8L), journal.records.keys.toList())
    }

    @Test fun rejectsInvalidProvenanceAndNonFiniteValuesBeforeStorage() {
        val journal = FakeJournal()
        val ingress = LosslessTransientIngress(journal)
        try {
            ingress.accept(point(1).copy(sourceSha256 = "bad"))
            fail("Expected digest rejection")
        } catch (_: StreamValidationException) { }
        try {
            ingress.accept(point(1, Double.NaN))
            fail("Expected non-finite rejection")
        } catch (_: StreamValidationException) { }
        assertTrue(journal.records.isEmpty())
    }
}
