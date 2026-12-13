package com.realworld.game.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.realworld.game.location.TrackingController

fun hasFineLocation(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** True when location permission is granted; rechecks whenever the app resumes. */
@Composable
fun rememberLocationGranted(): Boolean {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasFineLocation(context)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) granted = hasFineLocation(context)
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    return granted
}

/**
 * Returns a "gate": call gate { ... } and the block runs once location permission is granted.
 * If it isn't yet, the gate explains why and asks first.
 */
@Composable
fun rememberLocationGate(): (() -> Unit) -> Unit {
    val context = LocalContext.current
    var showWhy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val p = pending
        pending = null
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) p?.invoke()
        else Toast.makeText(context, "Location permission is needed for this.", Toast.LENGTH_LONG).show()
    }

    if (showWhy) {
        AlertDialog(
            onDismissRequest = { showWhy = false; pending = null },
            title = { Text("Location access") },
            text = {
                Text(
                    "REALWORLD uses your phone's GPS to show you on the map, measure speed and " +
                        "distance, and check you in at mission stops. It only tracks while an activity " +
                        "is running, and a notification stays visible while it does. Your data stays on this phone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showWhy = false
                    val perms = mutableListOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                    if (Build.VERSION.SDK_INT >= 33) perms += Manifest.permission.POST_NOTIFICATIONS
                    launcher.launch(perms.toTypedArray())
                }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showWhy = false; pending = null }) { Text("Not now") } }
        )
    }

    return { onReady ->
        if (hasFineLocation(context)) onReady()
        else { pending = onReady; showWhy = true }
    }
}

@Composable
fun rememberTrackingStarter(vm: MainViewModel, gate: (() -> Unit) -> Unit, onStarted: () -> Unit): () -> Unit {
    val context = LocalContext.current
    return {
        gate {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            if (!lm.isLocationEnabled) {
                Toast.makeText(context, "Turn on Location in your phone settings first.", Toast.LENGTH_LONG).show()
            } else {
                TrackingController.start(context, vm.vehicle.value)
                onStarted()
            }
        }
    }
}
