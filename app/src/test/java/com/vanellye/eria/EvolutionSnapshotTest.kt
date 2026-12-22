package com.vanellye.eria

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvolutionSnapshotTest {
    @Test
    fun parsesBuildIdentityAndEngineeringSteps() {
        val source = """
            {
              "branch":"feature/test",
              "commit":"abc123",
              "workflow_run":"42",
              "captured_at":"2026-12-21T00:00:00Z",
              "overall_status":"BUILDING",
              "steps":[{"title":"Codec","status":"verified","detail":"Unit tests passed"}],
              "recent_changes":["Add monitor"]
            }
        """.trimIndent()
        val snapshot = EvolutionSnapshot.fromJson(source)
        assertEquals("feature/test", snapshot.branch)
        assertEquals("abc123", snapshot.commit)
        assertEquals("BUILDING", snapshot.overallStatus)
        assertEquals("verified", snapshot.steps.single().status)
        assertTrue(snapshot.recentChanges.contains("Add monitor"))
    }

    @Test
    fun missingOptionalArraysProduceEmptyLists() {
        val snapshot = EvolutionSnapshot.fromJson("""{"branch":"main"}""")
        assertTrue(snapshot.steps.isEmpty())
        assertTrue(snapshot.recentChanges.isEmpty())
    }
}
