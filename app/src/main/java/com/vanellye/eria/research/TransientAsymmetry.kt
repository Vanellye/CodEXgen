package com.vanellye.eria.research

import java.math.BigInteger

data class AsymmetryPoint(
    val eventIndex: Long,
    val timestampNanos: Long,
    val leftValue: Double,
    val rightValue: Double,
    val signedDelta: Double,
    val normalizedDelta: Double
)

data class AsymmetryAnalysis(
    val unit: String,
    val epsilon: Double,
    val maxTimestampSkewNanos: Long,
    val sourceEvidenceClasses: List<EvidenceClass>,
    val points: List<AsymmetryPoint>,
    val derivedFromSha256: List<String>,
    val interpretation: String =
        "Paired-stream asymmetry is a derived data descriptor; it does not establish molecular coupling, biological response, or causation."
)

object TransientAsymmetryAnalyzer {
    private val sha256Pattern = Regex("^[a-fA-F0-9]{64}$")

    /**
     * Compares two already-authorized, read-only numeric streams.
     * Event indices must match exactly; timestamp skew must remain within the
     * predeclared tolerance. No biological actuation or exposure is supported.
     */
    fun compare(
        left: List<TransientPoint>,
        right: List<TransientPoint>,
        epsilon: Double,
        maxTimestampSkewNanos: Long = 0
    ): AsymmetryAnalysis {
        if (left.isEmpty() || right.isEmpty()) {
            throw StreamValidationException("Both paired streams must contain at least one point.")
        }
        if (left.size != right.size) {
            throw StreamValidationException("Paired streams must have equal point counts.")
        }
        if (!epsilon.isFinite() || epsilon <= 0.0) {
            throw StreamValidationException("epsilon must be finite and greater than zero.")
        }
        if (maxTimestampSkewNanos < 0) {
            throw StreamValidationException("maxTimestampSkewNanos must be non-negative.")
        }

        val units = (left + right).map { it.unit }.distinct()
        if (units.size != 1) {
            throw StreamValidationException("Paired streams must use the same unit.")
        }

        val points = left.indices.map { index ->
            val l = left[index]
            val r = right[index]
            if (l.eventIndex < 0 || r.eventIndex < 0 || l.eventIndex != r.eventIndex) {
                throw StreamValidationException("Paired event indices must be equal and non-negative.")
            }
            if (index > 0 && l.eventIndex <= left[index - 1].eventIndex) {
                throw StreamValidationException("Paired event indices must be strictly ascending.")
            }
            if (!l.value.isFinite() || !r.value.isFinite()) {
                throw StreamValidationException("Paired values must be finite at event ${l.eventIndex}.")
            }
            if (l.sourceRef.isBlank() || r.sourceRef.isBlank()) {
                throw StreamValidationException("Both source references are required at event ${l.eventIndex}.")
            }
            if (!sha256Pattern.matches(l.sourceSha256) || !sha256Pattern.matches(r.sourceSha256)) {
                throw StreamValidationException("Both source SHA-256 digests must be valid at event ${l.eventIndex}.")
            }
            val skew = BigInteger.valueOf(l.timestampNanos)
                .subtract(BigInteger.valueOf(r.timestampNanos)).abs()
            if (skew > BigInteger.valueOf(maxTimestampSkewNanos)) {
                throw StreamValidationException("Timestamp skew exceeds the declared tolerance at event ${l.eventIndex}.")
            }
            val delta = l.value - r.value
            val denominator = kotlin.math.abs(l.value) + kotlin.math.abs(r.value) + epsilon
            if (!delta.isFinite() || !denominator.isFinite() || denominator <= 0.0) {
                throw StreamValidationException("Asymmetry calculation overflow at event ${l.eventIndex}.")
            }
            AsymmetryPoint(
                eventIndex = l.eventIndex,
                timestampNanos = l.timestampNanos,
                leftValue = l.value,
                rightValue = r.value,
                signedDelta = delta,
                normalizedDelta = delta / denominator
            )
        }

        return AsymmetryAnalysis(
            unit = units.single(),
            epsilon = epsilon,
            maxTimestampSkewNanos = maxTimestampSkewNanos,
            sourceEvidenceClasses = (left + right).map { it.evidenceClass }.distinct(),
            points = points,
            derivedFromSha256 = (left + right).map { it.sourceSha256 }.distinct()
        )
    }
}
