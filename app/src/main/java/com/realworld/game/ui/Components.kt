package com.realworld.game.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.realworld.game.data.TripEntity
import com.realworld.game.model.Fmt
import com.realworld.game.model.Vehicle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
}

fun TripEntity.title(): String {
    val date = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(startTime))
    return "${Vehicle.from(vehicle).label} · $date"
}

fun TripEntity.summary(): String =
    "${Fmt.miles(distanceM)} mi · ${Fmt.duration(elapsedSec)} · avg ${Fmt.mph(avgMph)} / max ${Fmt.mph(maxMph)} mph"
