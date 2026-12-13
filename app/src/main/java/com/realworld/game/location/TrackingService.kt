package com.realworld.game.location

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.realworld.game.MainActivity
import com.realworld.game.data.AppDatabase
import com.realworld.game.data.TrackPointEntity
import com.realworld.game.data.TripDao
import com.realworld.game.data.TripEntity
import com.realworld.game.model.Fmt
import com.realworld.game.model.Vehicle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * Foreground service that records a trip with real GPS fixes.
 * Rejects fixes with poor accuracy or physically implausible jumps.
 */
class TrackingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var client: FusedLocationProviderClient
    private lateinit var dao: TripDao

    private var tripId = 0L
    private var lastLoc: Location? = null
    private var lastFixAt = 0L
    private var rejects = 0
    private var ticker: Job? = null

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach { handle(it) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        client = LocationServices.getFusedLocationProviderClient(this)
        dao = AppDatabase.get(this).tripDao()
        val ch = NotificationChannel(CHANNEL, "Trip recording", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(intent)
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            ACTION_STOP -> finish(intent.getBooleanExtra(EXTRA_SAVE, true))
        }
        return START_NOT_STICKY
    }

    private fun start(intent: Intent) {
        if (TrackingState.stats.value.phase != Phase.IDLE) return
        val vehicle = Vehicle.from(intent.getStringExtra(EXTRA_VEHICLE))
        ServiceCompat.startForeground(
            this, NOTIF_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        )
        TrackingState.stats.value = LiveStats(phase = Phase.RECORDING, vehicle = vehicle)
        lastLoc = null
        lastFixAt = 0L
        rejects = 0
        scope.launch {
            tripId = withContext(Dispatchers.IO) {
                dao.insertTrip(TripEntity(vehicle = vehicle.name, startTime = System.currentTimeMillis()))
            }
            requestUpdates()
        }
        startTicker()
    }

    @SuppressLint("MissingPermission")
    private fun requestUpdates() {
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
            .setMinUpdateIntervalMillis(500L)
            .build()
        try {
            client.requestLocationUpdates(req, callback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            finish(save = false)
        }
    }

    private fun pause() {
        if (TrackingState.stats.value.phase != Phase.RECORDING) return
        client.removeLocationUpdates(callback)
        lastLoc = null
        TrackingState.stats.update { it.copy(phase = Phase.PAUSED, currentMph = 0.0) }
    }

    private fun resume() {
        if (TrackingState.stats.value.phase != Phase.PAUSED) return
        TrackingState.stats.update { it.copy(phase = Phase.RECORDING) }
        requestUpdates()
    }

    private fun finish(save: Boolean) {
        val s = TrackingState.stats.value
        if (s.phase == Phase.IDLE) return
        client.removeLocationUpdates(callback)
        ticker?.cancel()
        val id = tripId
        TrackingState.stats.value = LiveStats()
        scope.launch {
            withContext(Dispatchers.IO) {
                if (save) {
                    dao.finishTrip(
                        id, System.currentTimeMillis(), s.distanceM,
                        s.movingSec, s.elapsedSec, s.avgMph, s.maxMph
                    )
                } else {
                    dao.deleteTrip(id)
                }
            }
            if (TrackingState.stats.value.phase == Phase.IDLE) {
                ServiceCompat.stopForeground(this@TrackingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun handle(loc: Location) {
        if (TrackingState.stats.value.phase != Phase.RECORDING) return

        if (!loc.hasAccuracy() || loc.accuracy > MAX_ACCURACY_M) {
            TrackingState.stats.update {
                it.copy(accuracyM = if (loc.hasAccuracy()) loc.accuracy else null)
            }
            return
        }

        val prev = lastLoc
        var moved = 0.0
        var mps = if (loc.hasSpeed()) loc.speed.toDouble() else 0.0
        var accept = true

        if (prev != null) {
            val d = GeoMath.meters(prev.latitude, prev.longitude, loc.latitude, loc.longitude)
            val dt = (loc.elapsedRealtimeNanos - prev.elapsedRealtimeNanos) / 1e9
            if (dt <= 0.0) return
            val implied = d / dt
            if (implied > MAX_PLAUSIBLE_MPS) {
                // GPS glitch. If we keep seeing "jumps", the old anchor was the bad one.
                rejects++
                if (rejects >= 5) { lastLoc = loc; rejects = 0 }
                return
            }
            rejects = 0
            if (!loc.hasSpeed()) mps = implied
            if (d >= MIN_STEP_M) moved = d else accept = false
        }

        if (accept) lastLoc = loc
        if (mps < MIN_MOVING_MPS) mps = 0.0
        val mph = mps * Fmt.MPS_TO_MPH
        lastFixAt = SystemClock.elapsedRealtime()

        TrackingState.stats.update { st ->
            st.copy(
                distanceM = st.distanceM + moved,
                currentMph = mph,
                maxMph = max(st.maxMph, mph),
                accuracyM = loc.accuracy,
                route = if (accept) st.route + (loc.latitude to loc.longitude) else st.route
            )
        }

        if (accept) {
            val id = tripId
            scope.launch(Dispatchers.IO) {
                dao.insertPoint(
                    TrackPointEntity(
                        tripId = id, lat = loc.latitude, lon = loc.longitude,
                        time = loc.time, accuracy = loc.accuracy, speedMph = mph
                    )
                )
            }
        }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                delay(1000)
                if (TrackingState.stats.value.phase != Phase.RECORDING) continue
                val fresh = SystemClock.elapsedRealtime() - lastFixAt < 5000
                TrackingState.stats.update {
                    it.copy(
                        elapsedSec = it.elapsedSec + 1,
                        movingSec = if (fresh && it.currentMph >= 1.0) it.movingSec + 1 else it.movingSec,
                        currentMph = if (fresh) it.currentMph else 0.0
                    )
                }
            }
        }
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, TrackingService::class.java)
                .setAction(ACTION_STOP).putExtra(EXTRA_SAVE, true),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("REALWORLD is recording")
            .setContentText("Tracking your trip with GPS")
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(0, "Finish & save", stop)
            .build()
    }

    override fun onDestroy() {
        client.removeLocationUpdates(callback)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.realworld.game.START"
        const val ACTION_PAUSE = "com.realworld.game.PAUSE"
        const val ACTION_RESUME = "com.realworld.game.RESUME"
        const val ACTION_STOP = "com.realworld.game.STOP"
        const val EXTRA_VEHICLE = "vehicle"
        const val EXTRA_SAVE = "save"
        private const val CHANNEL = "tracking"
        private const val NOTIF_ID = 1001
        private const val MAX_ACCURACY_M = 30f
        private const val MAX_PLAUSIBLE_MPS = 70.0 // ~157 mph; faster = GPS glitch
        private const val MIN_STEP_M = 3.0
        private const val MIN_MOVING_MPS = 0.5
    }
}
