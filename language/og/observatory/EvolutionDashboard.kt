package com.vanellye.eria

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class EvolutionLane(val name: String, val state: String, val detail: String)

private val initialLanes = listOf(
    EvolutionLane("A · Runtime event engine", "PLANNED", "Deterministic queue, bounded work, cancellation and replay."),
    EvolutionLane("B · Typed intermediate representation", "PLANNED", "Canonical schema, type rules and semantic-equivalence tests."),
    EvolutionLane("C · Checkpoint and recovery", "PLANNED", "Versioned checkpoints, integrity checks and rollback tests."),
    EvolutionLane("D · Trust and cryptography", "RESEARCH", "QBR/0.1 provider contracts; real trust adapters remain absent."),
    EvolutionLane("E · Three Wolves defence", "DESIGN", "Static inspection, evidence preservation and quarantine workflow."),
    EvolutionLane("F · Reproducible self-hosting", "PLANNED", "Pinned toolchain, independent builds and bootstrap parity.")
)

/** Offline-first project ledger. States are explicitly labelled; no live CI claim is made. */
@Composable
fun EvolutionDashboard() {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Ɣơ Evolution Observatory", style = MaterialTheme.typography.h5)
        Text("Project ledger · offline snapshot", style = MaterialTheme.typography.caption)
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth(), elevation = 2.dp) {
            Column(Modifier.padding(12.dp)) {
                Text("Current baseline", style = MaterialTheme.typography.subtitle1)
                Text("Branch: feature/yoro-evolution-observer-20261222")
                Text("Profiles remain independently versioned. OG/0 fixtures are protected.")
                Text("Latest known PR CI: Android unit-test dependency resolution failed (Maven Central HTTP 429); newer push run is pending.")
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Parallel engineering lanes", style = MaterialTheme.typography.h6)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(initialLanes) { lane ->
                Card(Modifier.fillMaxWidth(), elevation = 1.dp) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(lane.name, style = MaterialTheme.typography.subtitle1)
                            Text(lane.state, style = MaterialTheme.typography.caption)
                        }
                        Text(lane.detail, style = MaterialTheme.typography.body2)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("This first screen is a local project ledger. Live GitHub status, signed event history, artwork and book assets require later, separately tested integrations.", style = MaterialTheme.typography.caption)
    }
}
