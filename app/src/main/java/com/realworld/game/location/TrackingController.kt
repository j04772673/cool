package com.realworld.game.location

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.realworld.game.model.Vehicle

object TrackingController {
    fun start(context: Context, vehicle: Vehicle) {
        val i = Intent(context, TrackingService::class.java)
            .setAction(TrackingService.ACTION_START)
            .putExtra(TrackingService.EXTRA_VEHICLE, vehicle.name)
        ContextCompat.startForegroundService(context, i)
    }

    fun pause(context: Context) = send(context, TrackingService.ACTION_PAUSE)
    fun resume(context: Context) = send(context, TrackingService.ACTION_RESUME)

    fun finish(context: Context, save: Boolean) {
        val i = Intent(context, TrackingService::class.java)
            .setAction(TrackingService.ACTION_STOP)
            .putExtra(TrackingService.EXTRA_SAVE, save)
        context.startService(i)
    }

    private fun send(context: Context, action: String) {
        context.startService(Intent(context, TrackingService::class.java).setAction(action))
    }
}
