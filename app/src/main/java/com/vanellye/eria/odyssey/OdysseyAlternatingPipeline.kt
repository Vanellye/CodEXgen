package com.vanellye.eria.odyssey

/** Strict in-session duplex sequencing: OUTBOUND, then INBOUND, repeating. */
enum class OdysseyDirection { OUTBOUND, INBOUND }

data class OdysseyPipelineEvent(
    val sequence: Long,
    val direction: OdysseyDirection,
    val envelopeId: String
)

class OdysseyAlternatingPipeline {
    var nextDirection: OdysseyDirection = OdysseyDirection.OUTBOUND
        private set
    private var nextSequence: Long = 1
    private val mutableEvents = mutableListOf<OdysseyPipelineEvent>()
    val events: List<OdysseyPipelineEvent> get() = mutableEvents.toList()

    @Synchronized
    fun requireNext(direction: OdysseyDirection) {
        check(direction == nextDirection) {
            "Alternating pipeline expects $nextDirection before $direction."
        }
    }

    @Synchronized
    fun complete(direction: OdysseyDirection, envelopeId: String): OdysseyPipelineEvent {
        requireNext(direction)
        require(envelopeId.isNotBlank()) { "Envelope ID cannot be blank." }
        val event = OdysseyPipelineEvent(nextSequence++, direction, envelopeId)
        mutableEvents += event
        nextDirection = if (direction == OdysseyDirection.OUTBOUND) {
            OdysseyDirection.INBOUND
        } else {
            OdysseyDirection.OUTBOUND
        }
        return event
    }

    @Synchronized
    fun status(): String = "Next: $nextDirection · completed exchanges: ${mutableEvents.size}"
}
