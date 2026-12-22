package com.vanellye.eria

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun EvolutionMonitorScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val snapshot = remember {
        runCatching {
            context.assets.open("evolution-status.json").bufferedReader().use {
                EvolutionSnapshot.fromJson(it.readText())
            }
        }.getOrElse {
            EvolutionSnapshot(
                branch = "not packaged",
                commit = "not packaged",
                workflowRun = "not packaged",
                capturedAt = "not packaged",
                overallStatus = "No build snapshot",
                steps = listOf(
                    EvolutionStep("Runtime foundation", "unverified", "Build metadata was not included."),
                    EvolutionStep("Typed representation", "planned", "Awaiting the typed IR lane."),
                    EvolutionStep("Security and recovery", "planned", "Awaiting independently verified gates.")
                ),
                recentChanges = emptyList()
            )
        }
    }

    Surface(color = MaterialTheme.colors.background) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Ɣơ Evolution Monitor", style = MaterialTheme.typography.h5)
            Text("Build evidence · runtime growth · preserved history", style = MaterialTheme.typography.subtitle2)
            Card(elevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(snapshot.overallStatus, style = MaterialTheme.typography.h6)
                    Text("Branch: ${snapshot.branch}")
                    Text("Commit: ${snapshot.commit}")
                    Text("Workflow run: ${snapshot.workflowRun}")
                    Text("Snapshot: ${snapshot.capturedAt}")
                }
            }
            Text("Engineering lanes", style = MaterialTheme.typography.h6)
            snapshot.steps.forEach { step ->
                Card(elevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(step.title, style = MaterialTheme.typography.subtitle1)
                            Text(step.status.uppercase(), style = MaterialTheme.typography.caption)
                        }
                        Text(step.detail, style = MaterialTheme.typography.body2)
                    }
                }
            }
            Text("Recent evolution", style = MaterialTheme.typography.h6)
            if (snapshot.recentChanges.isEmpty()) {
                Text("No commit history was packaged with this snapshot.")
            } else {
                snapshot.recentChanges.forEach { change -> Text("• $change") }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "This is a build-time evidence snapshot, not a live remote monitor. Refresh by installing a newer verified APK.",
                style = MaterialTheme.typography.caption
            )
        }
    }
}
