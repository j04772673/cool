package com.realworld.game.ui

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    MAP("Map", Icons.Filled.Map),
    MISSIONS("Missions", Icons.Filled.Flag),
    GARAGE("Garage", Icons.Filled.DirectionsCar),
    PROFILE("Profile", Icons.Filled.Person)
}

@Composable
fun AppRoot() {
    val vm: MainViewModel = viewModel()
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    val context = LocalContext.current
    val granted = rememberLocationGranted()
    val gate = rememberLocationGate()
    val startTracking = rememberTrackingStarter(vm, gate) { tab = Tab.MAP }

    LaunchedEffect(Unit) {
        vm.toasts.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, t.label) },
                        label = { Text(t.label) }
                    )
                }
            }
        }
    ) { pad ->
        when (tab) {
            Tab.HOME -> HomeScreen(
                vm, Modifier.padding(pad),
                onGoMap = { tab = Tab.MAP },
                startTracking = startTracking,
                gate = gate
            )
            Tab.MAP -> MapScreen(vm, granted, startTracking, gate)
            Tab.MISSIONS -> MissionsScreen(vm, Modifier.padding(pad), onGoMap = { tab = Tab.MAP })
            Tab.GARAGE -> androidx.compose.foundation.layout.Box(Modifier.padding(pad)) { GarageScreen(vm) }
            Tab.PROFILE -> ProfileScreen(vm, Modifier.padding(pad))
        }
    }
}
