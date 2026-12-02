package com.vanellye.eria.research

enum class JournalAppendResult { APPENDED, ALREADY_PRESENT_IDENTICAL }

/**
 * Durable storage boundary. appendAndSync must be atomic by eventIndex, durable before
 * returning, idempotent for byte-identical retries, and reject conflicting duplicates.
 * An adapter that cannot guarantee this must not be used for production ingestion.
 */
interface TransientAppendOnlyJournal {
    fun lastDurableEventIndex(): Long?
    fun appendAndSync(point: TransientPoint): JournalAppendResult
}

data class IngressReceipt(
    val eventIndex: Long,
    val journalResult: JournalAppendResult,
    val sourceSha256: String
)

/**
 * Serial lossless ingress. A gap applies backpressure: later events are rejected until
 * the missing event is retried/backfilled. No event is silently skipped or overwritten.
 * The first event may start at any non-negative index.
 *
 * Calls are synchronous and serialized. Crash recovery uses the journal's durable cursor.
 */
class LosslessTransientIngress(
    private val journal: TransientAppendOnlyJournal
) {
    private var lastAcceptedEventIndex: Long? = journal.lastDurableEventIndex()

    @Synchronized
    fun accept(point: TransientPoint): IngressReceipt {
        validate(point)
        val last = lastAcceptedEventIndex
        if (last != null) {
            if (point.eventIndex < last) {
                throw StreamValidationException("Event index regression.")
            }
            if (point.eventIndex > last) {
                if (last == Long.MAX_VALUE || point.eventIndex != last + 1L) {
                    throw StreamValidationException("Event gap; retry or backfill the missing event.")
                }
            }
        }

        // The journal must sync before returning. If it throws, the cursor remains unchanged.
        val result = journal.appendAndSync(point)
        lastAcceptedEventIndex = maxOf(last ?: point.eventIndex, point.eventIndex)
        return IngressReceipt(point.eventIndex, result, point.sourceSha256)
    }

    @Synchronized
    fun durableCursor(): Long? = lastAcceptedEventIndex

    private fun validate(point: TransientPoint) {
        if (point.eventIndex < 0) throw StreamValidationException("eventIndex must be non-negative.")
        if (!point.value.isFinite()) throw StreamValidationException("Ingress value must be finite.")
        if (point.unit.isBlank()) throw StreamValidationException("Ingress unit is required.")
        if (point.sourceRef.isBlank()) throw StreamValidationException("Ingress sourceRef is required.")
        if (!Regex("^[a-fA-F0-9]{64}$").matches(point.sourceSha256)) {
            throw StreamValidationException("Ingress requires a valid source SHA-256 digest.")
        }
    }
}
