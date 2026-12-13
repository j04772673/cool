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
import androidx.compose.material3.Card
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
import com.realworld.game.game.Progression
import com.realworld.game.model.Fmt

@Composable
fun ProfileScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val trips by vm.trips.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val rewards by vm.rewards.collectAsStateWithLifecycle()
    val areas by vm.areas.collectAsStateWithLifecycle()
    val hazards by vm.hazards.collectAsStateWithLifecycle()
    val info = Progression.info(profile.xp)

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Profile", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(profile.title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Text(
                "Level ${info.level} · ${profile.missionsDone} missions · ${Fmt.miles(profile.distanceM)} mi",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("${profile.totalPoints} points · ${profile.coins} coins · ${profile.xp} XP", fontSize = 13.sp)
        }

        item { Text("Play areas", fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
        if (areas.isEmpty()) {
            item { Text("None yet — draw one on the Map.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(areas, key = { "a${it.id}" }) { a ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(a.name, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.setArea(a.id) }) { Text("Use") }
                TextButton(onClick = { vm.deleteArea(a.id) }) { Text("Delete") }
            }
        }

        item { Text("Hazards", fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
        if (hazards.isEmpty()) {
            item {
                Text(
                    "Mark ponds, swamps, rocks or buildings on the Map so missions skip them.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(hazards, key = { "h${it.id}" }) { h ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${h.name} (${h.kind.lowercase()})", modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.deleteHazard(h.id) }) { Text("Delete") }
            }
        }

        item { Text("Saved trips", fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
        if (trips.isEmpty()) {
            item { Text("No trips yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(trips, key = { it.id }) { t ->
            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(t.title(), fontWeight = FontWeight.Medium)
                    Text(t.summary(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { vm.deleteTrip(t.id) }) { Text("Delete") }
                }
            }
        }

        item { Text("Reward log", fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
        items(rewards.take(20), key = { it.id }) { r ->
            Text(
                "+${r.points} pts · +${r.coins} ¢ · +${r.xp} XP — ${r.reason}",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}
