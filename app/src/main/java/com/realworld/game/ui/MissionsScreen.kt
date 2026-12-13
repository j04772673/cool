package com.realworld.game.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.realworld.game.model.stops

@Composable
fun MissionsScreen(vm: MainViewModel, modifier: Modifier = Modifier, onGoMap: () -> Unit) {
    val missions by vm.missions.collectAsStateWithLifecycle()
    val active by vm.activeMission.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val hazards by vm.hazards.collectAsStateWithLifecycle()

    val available = missions.filter { it.status == "AVAILABLE" }
    val completed = missions.filter { it.status == "COMPLETED" }.take(8)

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Missions", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "Level ${profile.level} · longer routes as you rank up. Hazards marked: ${hazards.size}",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.refreshMissions() }, modifier = Modifier.weight(1f)) {
                    Text("Generate near me")
                }
                OutlinedButton(onClick = onGoMap, modifier = Modifier.weight(1f)) {
                    Text("Map / sandbox")
                }
            }
        }

        active?.let { m ->
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ACTIVE", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(m.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        val s = m.stops()
                        Text("Next: ${s.getOrNull(m.nextStop)?.label ?: "-"} (stop ${m.nextStop + 1} of ${s.size})")
                        Text("Reward: +${m.rewardPoints} pts · +${m.rewardCoins} coins · +${m.rewardXp} XP")
                        Text(
                            "Travel safely and legally. Check in on the Map when within range.",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onGoMap, modifier = Modifier.weight(1f)) { Text("Go to map") }
                            OutlinedButton(onClick = { vm.abandonMission() }, modifier = Modifier.weight(1f)) {
                                Text("Abandon")
                            }
                        }
                    }
                }
            }
        }

        item { Text("Available", fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }

        if (available.isEmpty()) {
            item {
                Text(
                    "No missions on the board. Tap Generate, or build a sandbox route on the Map.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(available, key = { it.id }) { m ->
            Card(shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(m.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(m.difficulty, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        "${m.stops().size} stops · ${m.type}" + if (m.custom) " · custom" else "",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("+${m.rewardPoints} pts · +${m.rewardCoins} coins · +${m.rewardXp} XP", fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.acceptMission(m.id) },
                            enabled = active == null,
                            modifier = Modifier.weight(1f)
                        ) { Text("Accept") }
                        TextButton(onClick = { vm.deleteMission(m.id) }) { Text("Delete") }
                    }
                }
            }
        }

        if (completed.isNotEmpty()) {
            item { Text("Recently completed", fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
            items(completed, key = { "c${it.id}" }) { m ->
                Text(
                    "✓ ${m.name} · +${m.rewardPoints} pts",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Spacer(Modifier.height(12.dp))
            Text(
                "Tip: mark ponds, rocks and buildings as hazards on the Map (warning button). " +
                    "Switch to satellite to see the terrain. Pathfinder ability makes generation avoid them.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
