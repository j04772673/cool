package com.realworld.game.location

import com.realworld.game.model.Fmt
import com.realworld.game.model.Vehicle
import kotlinx.coroutines.flow.MutableStateFlow

enum class Phase { IDLE, RECORDING, PAUSED }

data class LiveStats(
    val phase: Phase = Phase.IDLE,
    val vehicle: Vehicle = Vehicle.OTHER,
    val distanceM: Double = 0.0,
    val elapsedSec: Long = 0,
    val movingSec: Long = 0,
    val currentMph: Double = 0.0,
    val maxMph: Double = 0.0,
    val accuracyM: Float? = null,
    val route: List<Pair<Double, Double>> = emptyList()
) {
    val avgMph: Double
        get() = if (movingSec > 0) distanceM / movingSec * Fmt.MPS_TO_MPH else 0.0
}

/** Shared live state, written by TrackingService and read by the UI. */
object TrackingState {
    val stats = MutableStateFlow(LiveStats())
}
