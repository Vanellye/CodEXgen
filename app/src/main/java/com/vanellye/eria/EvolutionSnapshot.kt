package com.vanellye.eria

import org.json.JSONArray
import org.json.JSONObject

data class EvolutionStep(val title: String, val status: String, val detail: String)

data class EvolutionSnapshot(
    val branch: String,
    val commit: String,
    val workflowRun: String,
    val capturedAt: String,
    val overallStatus: String,
    val steps: List<EvolutionStep>,
    val recentChanges: List<String>
) {
    companion object {
        fun fromJson(source: String): EvolutionSnapshot {
            val root = JSONObject(source)
            val stepsJson = root.optJSONArray("steps") ?: JSONArray()
            val steps = (0 until stepsJson.length()).map { index ->
                val item = stepsJson.getJSONObject(index)
                EvolutionStep(
                    title = item.optString("title", "Unlabelled step"),
                    status = item.optString("status", "unverified"),
                    detail = item.optString("detail", "")
                )
            }
            val changesJson = root.optJSONArray("recent_changes") ?: JSONArray()
            val changes = (0 until changesJson.length()).map { changesJson.optString(it) }
            return EvolutionSnapshot(
                branch = root.optString("branch", "unknown"),
                commit = root.optString("commit", "unknown"),
                workflowRun = root.optString("workflow_run", "not supplied"),
                capturedAt = root.optString("captured_at", "not supplied"),
                overallStatus = root.optString("overall_status", "snapshot unavailable"),
                steps = steps,
                recentChanges = changes
            )
        }
    }
}
