package com.realworld.game.game

import com.realworld.game.location.GeoMath
import com.realworld.game.model.Stop
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Rewards {
    const val MIN_LEG_M = 100.0
    const val CHECKIN_RADIUS_M = 40.0
    const val MAX_BOARD_BASE = 10
    const val CUSTOM_PER_DAY_FULL = 5

    fun totalDistance(stops: List<Stop>): Double =
        stops.zipWithNext().sumOf { (a, b) -> GeoMath.meters(a.lat, a.lon, b.lat, b.lon) }

    fun difficulty(totalM: Double, level: Int = 1): String {
        val scaled = totalM / (1.0 + (level - 1) * 0.04)
        return when {
            scaled < 500 -> "EASY"
            scaled < 1500 -> "MEDIUM"
            scaled < 3500 -> "HARD"
            else -> "EXTREME"
        }
    }

    fun compute(totalM: Double, stopCount: Int, custom: Boolean, level: Int): Triple<Int, Int, Int> {
        val levelBonus = 1.0 + (level - 1) * 0.03
        val cap = if (custom) 450 else 800
        val pts = max(12, min(cap, ((totalM / 9.0).roundToInt() + 22 * stopCount) * levelBonus).roundToInt())
        val coins = max(2, (pts / 2.2).roundToInt())
        val xp = max(8, (pts * 0.65 + stopCount * 5).roundToInt())
        return Triple(pts, coins, xp)
    }
}
