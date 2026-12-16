package com.vanellye.eria.research

import java.math.BigInteger

/**
 * Read-only, in-silico time-series analysis for authorized molecular research data.
 * Event index defines order; timestamps are retained as measured metadata and never
 * silently used to reorder records. No biological actuation or exposure is supported.
 */
enum class EvidenceClass { MEASURED, DERIVED, SIMULATED, LITERATURE, HYPOTHESIS }

data class TransientPoint(
    val eventIndex: Long,
    val timestampNanos: Long,
    val value: Double,
    val unit: String,
    val evidenceClass: EvidenceClass,
    val sourceRef: String,
    val sourceSha256: String
)

data class TransientWindow(
    val firstEventIndex: Long,
    val lastEventIndex: Long,
    val count: Int,
    val mean: Double,
    val minimum: Double,
    val maximum: Double,
    val netChange: Double,
    val slopePerSecond: Double?
)

data class TransientAnalysis(
    val unit: String,
    val evidenceClass: EvidenceClass,
    val sourceEvidenceClasses: List<EvidenceClass>,
    val orderedPoints: List<TransientPoint>,
    val windows: List<TransientWindow>,
    val timestampRegressions: List<Long>,
    val derivedFromSha256: List<String>,
    val interpretation: String =
        "Derived temporal features only; no biological effect, coupling, or causation is established."
)

class StreamValidationException(message: String) : IllegalArgumentException(message)

object TransientStreamAnalyzer {
    private val sha256Pattern = Regex("^[a-fA-F0-9]{64}$")

    fun analyze(points: List<TransientPoint>, windowSize: Int): TransientAnalysis {
        if (points.isEmpty()) throw StreamValidationException("Stream must contain at least one point.")
        if (windowSize < 2) throw StreamValidationException("windowSize must be at least 2.")

        points.forEachIndexed { i, point ->
            if (point.eventIndex < 0) throw StreamValidationException("eventIndex must be non-negative.")
            if (!point.value.isFinite()) throw StreamValidationException("Non-finite value at event ${point.eventIndex}.")
            if (point.unit.isBlank()) throw StreamValidationException("Unit is required at event ${point.eventIndex}.")
            if (point.sourceRef.isBlank()) throw StreamValidationException("sourceRef is required at event ${point.eventIndex}.")
            if (!sha256Pattern.matches(point.sourceSha256)) {
                throw StreamValidationException("A valid source SHA-256 is required at event ${point.eventIndex}.")
            }
            if (i > 0 && point.eventIndex <= points[i - 1].eventIndex) {
                throw StreamValidationException("eventIndex must be strictly ascending; input order is preserved.")
            }
        }

        val units = points.map { it.unit }.distinct()
        if (units.size != 1) throw StreamValidationException("Mixed units are not comparable; normalize explicitly before analysis.")

        val timestampRegressions = points.zipWithNext()
            .filter { (a, b) -> b.timestampNanos < a.timestampNanos }
            .map { (_, b) -> b.eventIndex }

        val windows = points.chunked(windowSize).map { block ->
            val values = block.map { it.value }
            val elapsedNanos = BigInteger.valueOf(block.last().timestampNanos)
                .subtract(BigInteger.valueOf(block.first().timestampNanos))
            val elapsedSeconds = elapsedNanos.toDouble() / 1e9
            val slope = if (elapsedSeconds > 0.0 && elapsedSeconds.isFinite()) {
                (block.last().value - block.first().value) / elapsedSeconds
            } else null
            TransientWindow(
                firstEventIndex = block.first().eventIndex,
                lastEventIndex = block.last().eventIndex,
                count = block.size,
                mean = values.average(),
                minimum = values.minOrNull()!!,
                maximum = values.maxOrNull()!!,
                netChange = values.last() - values.first(),
                slopePerSecond = slope
            )
        }

        val classes = points.map { it.evidenceClass }.distinct()
        return TransientAnalysis(
            unit = units.single(),
            evidenceClass = EvidenceClass.DERIVED,
            sourceEvidenceClasses = classes,
            orderedPoints = points.toList(),
            windows = windows,
            timestampRegressions = timestampRegressions,
            derivedFromSha256 = points.map { it.sourceSha256 }.distinct()
        )
    }
}
