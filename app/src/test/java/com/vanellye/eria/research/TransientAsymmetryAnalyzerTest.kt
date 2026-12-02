package com.vanellye.eria.research

import org.junit.Assert.*
import org.junit.Test

class TransientAsymmetryAnalyzerTest {
    private val digestA = "a".repeat(64)
    private val digestB = "b".repeat(64)

    private fun point(index: Long, time: Long, value: Double, digest: String) =
        TransientPoint(index, time, value, "nm", EvidenceClass.MEASURED, "fixture:$index", digest)

    @Test fun symmetricStreamsProduceZeroAsymmetry() {
        val left = listOf(point(1, 100, 2.0, digestA), point(2, 200, 4.0, digestA))
        val right = listOf(point(1, 100, 2.0, digestB), point(2, 200, 4.0, digestB))
        val result = TransientAsymmetryAnalyzer.compare(left, right, epsilon = 1e-9)
        assertEquals(listOf(0.0, 0.0), result.points.map { it.signedDelta })
        assertEquals(listOf(0.0, 0.0), result.points.map { it.normalizedDelta })
    }

    @Test fun mirroredStreamsReverseSignedAsymmetry() {
        val a = listOf(point(1, 100, 3.0, digestA))
        val b = listOf(point(1, 100, 1.0, digestB))
        val forward = TransientAsymmetryAnalyzer.compare(a, b, epsilon = 1e-9)
        val reverse = TransientAsymmetryAnalyzer.compare(b, a, epsilon = 1e-9)
        assertEquals(-forward.points.single().signedDelta, reverse.points.single().signedDelta, 1e-12)
        assertEquals(-forward.points.single().normalizedDelta, reverse.points.single().normalizedDelta, 1e-12)
    }

    @Test fun acceptsDeclaredTimestampSkewAndPreservesEventIndex() {
        val left = listOf(point(7, 100, 2.0, digestA))
        val right = listOf(point(7, 105, 1.0, digestB))
        val result = TransientAsymmetryAnalyzer.compare(left, right, epsilon = 1e-6, maxTimestampSkewNanos = 5)
        assertEquals(7L, result.points.single().eventIndex)
        assertEquals(100L, result.points.single().timestampNanos)
    }

    @Test fun rejectsUnalignedEventsAndExcessTimestampSkew() {
        try {
            TransientAsymmetryAnalyzer.compare(
                listOf(point(1, 100, 2.0, digestA)),
                listOf(point(2, 100, 1.0, digestB)),
                epsilon = 1e-6
            )
            fail("Expected event alignment rejection")
        } catch (_: StreamValidationException) { }
        try {
            TransientAsymmetryAnalyzer.compare(
                listOf(point(1, 100, 2.0, digestA)),
                listOf(point(1, 106, 1.0, digestB)),
                epsilon = 1e-6,
                maxTimestampSkewNanos = 5
            )
            fail("Expected timestamp tolerance rejection")
        } catch (_: StreamValidationException) { }
    }

    @Test fun rejectsMixedUnitsAndInvalidEpsilon() {
        val left = listOf(point(1, 100, 2.0, digestA))
        val right = listOf(point(1, 100, 1.0, digestB).copy(unit = "GHz"))
        try {
            TransientAsymmetryAnalyzer.compare(left, right, epsilon = 1e-6)
            fail("Expected unit mismatch rejection")
        } catch (_: StreamValidationException) { }
        try {
            TransientAsymmetryAnalyzer.compare(left, left, epsilon = 0.0)
            fail("Expected epsilon rejection")
        } catch (_: StreamValidationException) { }
    }
}
