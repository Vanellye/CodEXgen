package com.vanellye.eria.odyssey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OdysseyAlternatingPipelineTest {
    @Test
    fun alternatesOutboundAndInboundWithMonotonicSequence() {
        val pipeline = OdysseyAlternatingPipeline()

        val first = pipeline.complete(OdysseyDirection.OUTBOUND, "out-1")
        val second = pipeline.complete(OdysseyDirection.INBOUND, "in-1")
        val third = pipeline.complete(OdysseyDirection.OUTBOUND, "out-2")

        assertEquals(1L, first.sequence)
        assertEquals(2L, second.sequence)
        assertEquals(3L, third.sequence)
        assertEquals(OdysseyDirection.INBOUND, pipeline.nextDirection)
        assertEquals(3, pipeline.events.size)
    }

    @Test
    fun rejectsInboundAsFirstStepWithoutChangingState() {
        val pipeline = OdysseyAlternatingPipeline()

        assertThrows(IllegalStateException::class.java) {
            pipeline.complete(OdysseyDirection.INBOUND, "reply")
        }

        assertEquals(OdysseyDirection.OUTBOUND, pipeline.nextDirection)
        assertEquals(0, pipeline.events.size)
    }

    @Test
    fun rejectsBlankEnvelopeIdWithoutAdvancing() {
        val pipeline = OdysseyAlternatingPipeline()

        assertThrows(IllegalArgumentException::class.java) {
            pipeline.complete(OdysseyDirection.OUTBOUND, " ")
        }

        assertEquals(OdysseyDirection.OUTBOUND, pipeline.nextDirection)
        assertEquals(0, pipeline.events.size)
    }

    @Test
    fun rejectsDuplicateDirectionUntilOppositeDirectionCompletes() {
        val pipeline = OdysseyAlternatingPipeline()
        pipeline.complete(OdysseyDirection.OUTBOUND, "out-1")

        assertThrows(IllegalStateException::class.java) {
            pipeline.complete(OdysseyDirection.OUTBOUND, "out-2")
        }

        assertEquals(OdysseyDirection.INBOUND, pipeline.nextDirection)
        assertEquals(1, pipeline.events.size)
    }
}
