package com.realworld.game.ui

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.realworld.game.game.Progression
import com.realworld.game.location.Phase
import com.realworld.game.location.TrackingState
import com.realworld.game.model.Fmt
import java.util.Calendar

@Composable
fun HomeScreen(
    vm: MainViewModel,
    modifier: Modifier = Modifier,
    onGoMap: () -> Unit,
    startTracking: () -> Unit,
    gate: (() -> Unit) -> Unit
) {
    val live by TrackingState.stats.collectAsStateWithLifecycle()
    val trips by vm.trips.collectAsStateWithLifecycle()
    val vehicle by vm.vehicle.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val active by vm.activeMission.collectAsStateWithLifecycle()
    val info = Progression.info(profile.xp)

    val startOfDay = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val todayM = trips.filter { it.startTime >= startOfDay }.sumOf { it.distanceM }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("REALWORLD", fontSize = 28.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Text("Phase 3 · The real world is the game world.", color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(profile.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Level ${info.level}", fontWeight = FontWeight.SemiBold)
                LinearProgressIndicator(progress = { info.progress }, modifier = Modifier.fillMaxWidth().height(8.dp))
                Text(
                    "${info.xpIntoLevel}/${info.xpNeeded} XP  ·  ${profile.coins} coins  ·  ${profile.totalPoints} pts",
                    fontSize = 12.sp
                )
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Today ${Fmt.miles(todayM)} mi · Lifetime ${Fmt.miles(profile.distanceM)} mi", fontSize = 13.sp)
                Text("Vehicle: ${vehicle.label}", fontWeight = FontWeight.SemiBold)
                if (live.phase != Phase.IDLE) {
                    Text(
                        "Tracking · ${Fmt.mph(live.currentMph)} mph · ${Fmt.miles(live.distanceM)} mi",
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium
                    )
                    Button(onClick = onGoMap, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Open live map")
                    }
                } else {
                    Button(onClick = startTracking, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Quick start activity")
                    }
                    OutlinedButton(onClick = onGoMap, modifier = Modifier.fillMaxWidth()) {
                        Text("Map & sandbox")
                    }
                }
            }
        }

        active?.let { m ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Active mission", fontWeight = FontWeight.SemiBold)
                    Text(m.name)
                    Text(
                        "Stop ${m.nextStop + 1} · +${m.rewardPoints} pts / +${m.rewardCoins} coins / +${m.rewardXp} XP",
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onGoMap, modifier = Modifier.weight(1f)) { Text("Continue") }
                        OutlinedButton(onClick = { vm.abandonMission() }, modifier = Modifier.weight(1f)) {
                            Text("Abandon")
                        }
                    }
                }
            }
        }

        Text("Recent trips", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        if (trips.isEmpty()) {
            Text("No saved trips yet. Start an activity on the Map tab.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            trips.take(5).forEach { t ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(t.title(), fontWeight = FontWeight.Medium)
                        Text(t.summary(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
