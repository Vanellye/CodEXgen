package com.vanellye.eria.research

import org.junit.Assert.*
import org.junit.Test

class TransientStreamAnalyzerTest {
    private val digest = "a".repeat(64)
    private fun point(i: Long, t: Long, v: Double, unit: String = "nm") =
        TransientPoint(i, t, v, unit, EvidenceClass.MEASURED, "fixture:$i", digest)

    @Test fun segmentsAscendingEventStreamAndDerivesWindowFeatures() {
        val result = TransientStreamAnalyzer.analyze(
            listOf(point(10, 0, 1.0), point(11, 1_000_000_000, 2.0), point(12, 2_000_000_000, 4.0)),
            windowSize = 2
        )
        assertEquals(listOf(10L, 11L, 12L), result.orderedPoints.map { it.eventIndex })
        assertEquals(2, result.windows.size)
        assertEquals(1.0, result.windows.first().slopePerSecond!!, 1e-9)
        assertEquals(4.0, result.windows.last().mean, 1e-9)
        assertEquals(0.0, result.windows.last().netChange, 1e-9)
        assertEquals(EvidenceClass.DERIVED, result.evidenceClass)
    }

    @Test fun preservesEventOrderAndReportsClockRegression() {
        val result = TransientStreamAnalyzer.analyze(
            listOf(point(1, 100, 1.0), point(2, 90, 2.0)),
            windowSize = 2
        )
        assertEquals(listOf(1L, 2L), result.orderedPoints.map { it.eventIndex })
        assertEquals(listOf(2L), result.timestampRegressions)
        assertNull(result.windows.single().slopePerSecond)
    }

    @Test fun mixedSourceEvidenceRemainsExplicitWhileOutputIsDerived() {
        val result = TransientStreamAnalyzer.analyze(
            listOf(
                point(1, 0, 1.0),
                point(2, 1_000_000_000, 2.0).copy(evidenceClass = EvidenceClass.SIMULATED)
            ),
            windowSize = 2
        )
        assertEquals(EvidenceClass.DERIVED, result.evidenceClass)
        assertEquals(setOf(EvidenceClass.MEASURED, EvidenceClass.SIMULATED), result.sourceEvidenceClasses.toSet())
    }

    @Test fun computesSlopeAcrossLongTimestampRangeWithoutOverflow() {
        val result = TransientStreamAnalyzer.analyze(
            listOf(point(1, Long.MIN_VALUE, 1.0), point(2, Long.MAX_VALUE, 3.0)),
            windowSize = 2
        )
        assertNotNull(result.windows.single().slopePerSecond)
        assertTrue(result.windows.single().slopePerSecond!! > 0.0)
    }

    @Test fun rejectsEmptyStream() {
        try {
            TransientStreamAnalyzer.analyze(emptyList(), 2)
            fail("Expected empty stream rejection")
        } catch (_: StreamValidationException) { }
    }

    @Test fun rejectsMixedUnits() {
        try {
            TransientStreamAnalyzer.analyze(listOf(point(1, 0, 1.0), point(2, 1, 2.0, "GHz")), 2)
            fail("Expected unit mismatch rejection")
        } catch (_: StreamValidationException) { }
    }

    @Test fun rejectsNonAscendingEventIndex() {
        try {
            TransientStreamAnalyzer.analyze(listOf(point(2, 0, 1.0), point(2, 1, 2.0)), 2)
            fail("Expected event ordering rejection")
        } catch (_: StreamValidationException) { }
    }

    @Test fun rejectsInvalidDigestAndNonFiniteValue() {
        try {
            TransientStreamAnalyzer.analyze(listOf(point(1, 0, Double.NaN)), 2)
            fail("Expected non-finite value rejection")
        } catch (_: StreamValidationException) { }
        try {
            TransientStreamAnalyzer.analyze(
                listOf(point(1, 0, 1.0).copy(sourceSha256 = "bad")), 2
            )
            fail("Expected digest rejection")
        } catch (_: StreamValidationException) { }
    }
}
