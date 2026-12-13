package com.realworld.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.realworld.game.game.Abilities
import com.realworld.game.location.GeoMath
import com.realworld.game.location.LiveStats
import com.realworld.game.location.Phase
import com.realworld.game.location.TrackingController
import com.realworld.game.location.TrackingState
import com.realworld.game.model.Fmt
import com.realworld.game.model.Stop
import com.realworld.game.model.Stops
import com.realworld.game.model.stops
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import kotlin.math.roundToInt

@Composable
fun MapScreen(
    vm: MainViewModel,
    locationGranted: Boolean,
    startTracking: () -> Unit,
    gate: (() -> Unit) -> Unit
) {
    val live by TrackingState.stats.collectAsStateWithLifecycle()
    val vehicle by vm.vehicle.collectAsStateWithLifecycle()
    val active by vm.activeMission.collectAsStateWithLifecycle()
    val area by vm.selectedArea.collectAsStateWithLifecycle()
    val hazards by vm.hazards.collectAsStateWithLifecycle()
    val sat by vm.mapStyleSatellite.collectAsStateWithLifecycle()
    val abilities by vm.abilityIds.collectAsStateWithLifecycle()
    val turbo by vm.turboMark.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp

    var showFinish by remember { mutableStateOf(false) }
    var recenter by remember { mutableStateOf(0) }
    var expanded by remember { mutableStateOf(false) }
    var drawMode by remember { mutableStateOf<String?>(null) } // null | AREA | HAZARD_* | SANDBOX
    var drawPts by remember { mutableStateOf(listOf<Pair<Double, Double>>()) }
    var hazardKind by remember { mutableStateOf("WATER") }

    val stops = remember(active) { active?.stops() ?: emptyList() }
    val areaPts = remember(area) { area?.let { Stops.decodePoints(it.pointsJson) } }
    val hazardPolys = remember(hazards) { hazards.map { Stops.decodePoints(it.pointsJson) } }

    // Ghost Trail ETA
    val etaText = remember(live, active, abilities) {
        if (Abilities.GHOST_TRAIL !in abilities) null
        else {
            val m = active ?: return@remember null
            val next = m.stops().getOrNull(m.nextStop) ?: return@remember null
            val last = live.route.lastOrNull() ?: return@remember null
            val dist = GeoMath.meters(last.first, last.second, next.lat, next.lon)
            val spd = live.currentMph.coerceAtLeast(1.0)
            val hours = (dist / Fmt.M_PER_MI) / spd
            val mins = (hours * 60).roundToInt().coerceAtLeast(1)
            "${Fmt.miles(dist)} mi · ~$mins min"
        }
    }

    Box(Modifier.fillMaxSize()) {
        LiveMap(
            locationGranted = locationGranted,
            route = live.route,
            recenter = recenter,
            stops = stops,
            nextIndex = active?.nextStop ?: 0,
            area = areaPts,
            hazards = hazardPolys,
            draw = drawPts,
            beacon = turbo,
            satellite = sat,
            onMapClick = { lat, lon ->
                when {
                    drawMode != null -> drawPts = drawPts + (lat to lon)
                    Abilities.TURBO_MARK in abilities -> {
                        // long-press handled separately; short tap ignored
                    }
                }
            },
            onMapLongClick = { lat, lon ->
                if (drawMode == null) vm.setTurboMark(lat, lon)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top-right tools
        Column(
            Modifier.align(Alignment.TopEnd).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallFloatingActionButton(onClick = { recenter++ }) {
                Icon(Icons.Filled.MyLocation, "Center", Modifier.size(20.dp))
            }
            SmallFloatingActionButton(onClick = { vm.toggleSatellite() }) {
                Icon(Icons.Filled.Layers, if (sat) "Street" else "Satellite", Modifier.size(20.dp))
            }
            SmallFloatingActionButton(onClick = {
                drawMode = if (drawMode == null) "HAZARD" else null
                drawPts = emptyList()
            }) {
                Icon(Icons.Filled.Warning, "Hazards", Modifier.size(20.dp))
            }
        }

        // Compact speed pill — top-left, never covers the whole map
        if (live.phase != Phase.IDLE) {
            CompactSpeedPill(
                live = live,
                eta = etaText,
                expanded = expanded,
                onToggle = { expanded = !expanded },
                modifier = Modifier
                    .align(if (landscape) Alignment.CenterStart else Alignment.TopStart)
                    .padding(10.dp)
                    .widthIn(max = if (landscape) 160.dp else 220.dp)
            )
        }

        // Bottom control strip — slim by default
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(10.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (drawMode != null) {
                    DrawBar(
                        mode = drawMode!!,
                        count = drawPts.size,
                        hazardKind = hazardKind,
                        onKind = { hazardKind = it },
                        onUndo = { if (drawPts.isNotEmpty()) drawPts = drawPts.dropLast(1) },
                        onCancel = { drawMode = null; drawPts = emptyList() },
                        onSave = {
                            when (drawMode) {
                                "AREA" -> vm.saveArea("Play area", drawPts)
                                "SANDBOX" -> {
                                    val stops = drawPts.mapIndexed { i, p ->
                                        Stop(p.first, p.second, if (i == 0) "Start" else if (i == drawPts.lastIndex) "Finish" else "WP ${i + 1}")
                                    }
                                    vm.createSandboxMission(stops)
                                }
                                else -> vm.saveHazard("", hazardKind, drawPts)
                            }
                            drawMode = null; drawPts = emptyList()
                        },
                        onSwitchSandbox = { drawMode = "SANDBOX"; drawPts = emptyList() },
                        onSwitchArea = { drawMode = "AREA"; drawPts = emptyList() }
                    )
                } else {
                    active?.let { m ->
                        val next = stops.getOrNull(m.nextStop)
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(m.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
                                Text(
                                    "Next: ${next?.label ?: "-"} (${m.nextStop + 1}/${stops.size})",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
                                )
                            }
                            Button(onClick = { gate { vm.checkIn() } }, modifier = Modifier.height(40.dp)) {
                                Text("Check in", fontSize = 13.sp)
                            }
                        }
                    }

                    if (live.phase == Phase.IDLE) {
                        if (!locationGranted) {
                            Text(
                                "Location is off. You'll be asked when you start.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { drawMode = "SANDBOX"; drawPts = emptyList() },
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) { Text("Sandbox", fontSize = 13.sp) }
                            Button(
                                onClick = startTracking,
                                modifier = Modifier.weight(1.4f).height(44.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Start · ${vehicle.label}", fontSize = 13.sp)
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (live.phase == Phase.RECORDING) TrackingController.pause(context)
                                    else TrackingController.resume(context)
                                },
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                val paused = live.phase == Phase.PAUSED
                                Icon(if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, null, Modifier.size(18.dp))
                                Text(if (paused) "Resume" else "Pause", fontSize = 13.sp)
                            }
                            Button(
                                onClick = { showFinish = true },
                                modifier = Modifier.weight(1f).height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Filled.Stop, null, Modifier.size(18.dp))
                                Text("Finish", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFinish) {
        AlertDialog(
            onDismissRequest = { showFinish = false },
            title = { Text("Finish activity?") },
            text = { Text("${Fmt.miles(live.distanceM)} mi in ${Fmt.duration(live.elapsedSec)}") },
            confirmButton = {
                TextButton(onClick = {
                    showFinish = false
                    TrackingController.finish(context, true)
                    vm.addDistanceToProfile(live.distanceM)
                }) { Text("Save trip") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showFinish = false
                    TrackingController.finish(context, false)
                }) { Text("Discard") }
            }
        )
    }
}

@Composable
private fun CompactSpeedPill(
    live: LiveStats,
    eta: String?,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Fmt.mph(live.currentMph),
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(" mph", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    null, Modifier.size(18.dp)
                )
            }
            Text(
                "${Fmt.miles(live.distanceM)} mi · ${Fmt.duration(live.elapsedSec)}" +
                    if (live.phase == Phase.PAUSED) " · paused" else "",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            eta?.let {
                Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Medium)
            }
            if (expanded) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniStat("Avg", "${Fmt.mph(live.avgMph)}")
                    MiniStat("Max", "${Fmt.mph(live.maxMph)}")
                    MiniStat("Move", Fmt.duration(live.movingSec))
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DrawBar(
    mode: String,
    count: Int,
    hazardKind: String,
    onKind: (String) -> Unit,
    onUndo: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onSwitchSandbox: () -> Unit,
    onSwitchArea: () -> Unit
) {
    val title = when (mode) {
        "AREA" -> "Draw play area"
        "SANDBOX" -> "Sandbox waypoints"
        else -> "Mark hazard"
    }
    Text("$title · $count pts", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    if (mode == "HAZARD") {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("WATER", "SWAMP", "ROCKS", "BUILDING", "OTHER").forEach { k ->
                val sel = hazardKind == k
                Text(
                    k.lowercase().replaceFirstChar { it.uppercase() },
                    fontSize = 11.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .background(
                            if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onKind(k) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        if (mode != "SANDBOX") {
            TextButton(onClick = onSwitchSandbox) { Text("Sandbox", fontSize = 12.sp) }
        }
        if (mode != "AREA") {
            TextButton(onClick = onSwitchArea) { Text("Area", fontSize = 12.sp) }
        }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onUndo) { Text("Undo") }
        TextButton(onClick = onCancel) { Text("Cancel") }
        Button(onClick = onSave, enabled = count >= 2) { Text("Save") }
    }
}

@Composable
private fun LiveMap(
    locationGranted: Boolean,
    route: List<Pair<Double, Double>>,
    recenter: Int,
    stops: List<Stop>,
    nextIndex: Int,
    area: List<Pair<Double, Double>>?,
    hazards: List<List<Pair<Double, Double>>>,
    draw: List<Pair<Double, Double>>,
    beacon: Pair<Double, Double>?,
    satellite: Boolean,
    onMapClick: (Double, Double) -> Unit,
    onMapLongClick: (Double, Double) -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val mapView = rememberMapView()
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    var styleKey by remember { mutableStateOf(0) }

    LaunchedEffect(satellite) { styleKey++ }

    AndroidView(
        modifier = modifier,
        factory = {
            mapView.also { mv ->
                mv.getMapAsync { m ->
                    map = m
                    m.addOnMapClickListener { ll ->
                        onMapClick(ll.latitude, ll.longitude); true
                    }
                    m.addOnMapLongClickListener { ll ->
                        onMapLongClick(ll.latitude, ll.longitude); true
                    }
                }
            }
        },
        update = { }
    )

    LaunchedEffect(styleKey, map) {
        val m = map ?: return@LaunchedEffect
        styleReady = false
        val cb = Style.OnStyleLoaded { style ->
            MapOverlay.install(style)
            styleReady = true
            MapOverlay.enableLocation(context, m, locationGranted)
        }
        if (satellite) {
            m.setStyle(Style.Builder().fromJson(MapOverlay.SATELLITE_STYLE_JSON), cb)
        } else {
            m.setStyle(MapOverlay.STREET_STYLE, cb)
        }
    }

    LaunchedEffect(styleReady, locationGranted) {
        if (styleReady) MapOverlay.enableLocation(context, map, locationGranted)
    }

    LaunchedEffect(recenter) {
        val lc = map?.locationComponent ?: return@LaunchedEffect
        if (locationGranted && lc.isLocationComponentActivated) {
            lc.cameraMode = CameraMode.TRACKING
            lc.zoomWhileTracking(16.0)
        }
    }

    LaunchedEffect(route, stops, nextIndex, area, hazards, draw, beacon, styleReady) {
        val style = map?.style ?: return@LaunchedEffect
        if (!styleReady) return@LaunchedEffect
        MapOverlay.setLine(style, MapOverlay.ROUTE, route)
        MapOverlay.setArea(style, area)
        MapOverlay.setHazards(style, hazards)
        MapOverlay.setDraw(style, draw)
        val pts = stops.map { it.lat to it.lon }
        MapOverlay.setLine(style, MapOverlay.LEGS, pts)
        MapOverlay.setPoints(style, MapOverlay.STOPS, pts.filterIndexed { i, _ -> i != nextIndex })
        MapOverlay.setPoints(style, MapOverlay.NEXT, pts.filterIndexed { i, _ -> i == nextIndex })
        MapOverlay.setPoints(style, MapOverlay.BEACON, beacon?.let { listOf(it) } ?: emptyList())
    }
}
