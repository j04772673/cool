package com.realworld.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.realworld.game.game.Abilities
import com.realworld.game.game.Progression
import com.realworld.game.game.Shop
import com.realworld.game.game.ShopCategory
import com.realworld.game.model.Fmt
import com.realworld.game.model.Vehicle

@Composable
fun GarageScreen(vm: MainViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val owned by vm.ownedIds.collectAsStateWithLifecycle()
    val abilities by vm.abilityIds.collectAsStateWithLifecycle()
    val vehicle by vm.vehicle.collectAsStateWithLifecycle()
    val info = Progression.info(profile.xp)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(profile.title, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("Level ${info.level}", fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(
                        progress = { info.progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                    )
                    Text(
                        "${info.xpIntoLevel} / ${info.xpNeeded} XP · ${profile.coins} coins · ${profile.totalPoints} pts",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        "${profile.missionsDone} missions · ${Fmt.miles(profile.distanceM)} mi lifetime",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        item {
            Text("Vehicle", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Vehicle.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { v ->
                            val sel = vehicle == v
                            OutlinedButton(
                                onClick = { vm.setVehicle(v) },
                                modifier = Modifier.weight(1f),
                                colors = if (sel) androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                ) else androidx.compose.material3.ButtonDefaults.outlinedButtonColors()
                            ) {
                                Text(v.label, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        if (abilities.isNotEmpty()) {
            item {
                Text("Unlocked abilities", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
            items(abilities.toList()) { id ->
                Card(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(Abilities.label(id), fontWeight = FontWeight.SemiBold)
                            Text(Abilities.blurb(id), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            Text("Shop", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text("Spend coins on abilities, upgrades & boosts", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        ShopCategory.entries.forEach { cat ->
            val catItems = Shop.items.filter { it.category == cat }
            item {
                Text(
                    cat.name.lowercase().replaceFirstChar { it.uppercase() },
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(catItems) { item ->
                val have = item.permanent && item.id in owned
                val locked = profile.level < item.minLevel
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (have) MaterialTheme.colorScheme.surfaceVariant
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.SemiBold)
                            Text(item.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (locked) {
                                Text("Requires level ${item.minLevel}", fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.error)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        if (have) {
                            Text("Owned", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                        } else {
                            Button(
                                onClick = { vm.buy(item.id) },
                                enabled = !locked && profile.coins >= item.cost,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("${item.cost} ¢", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
