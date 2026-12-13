package com.realworld.game.game

import com.realworld.game.model.Vehicle
import java.util.Calendar
import kotlin.random.Random

/**
 * Runtime helpers for unlocked abilities. Pure functions — ViewModel owns state.
 */
object Abilities {
    const val EAGLE_EYE = "EAGLE_EYE"
    const val IRON_LEGS = "IRON_LEGS"
    const val NIGHT_OWL = "NIGHT_OWL"
    const val SECOND_WIND = "SECOND_WIND"
    const val PATHFINDER = "PATHFINDER"
    const val LUCKY_CRATE = "LUCKY_CRATE"
    const val GHOST_TRAIL = "GHOST_TRAIL"
    const val TURBO_MARK = "TURBO_MARK"

    data class MissionPayout(
        val points: Int,
        val coins: Int,
        val xp: Int,
        val bonusNote: String? = null
    )

    fun checkInRadiusM(base: Double, owned: Set<String>, checkInBonusM: Double): Double {
        var r = base + checkInBonusM
        if (EAGLE_EYE in owned) r += 25.0
        return r
    }

    fun applyOnComplete(
        basePoints: Int,
        baseCoins: Int,
        baseXp: Int,
        vehicle: Vehicle,
        owned: Set<String>,
        secondWindReady: Boolean,
        xpBoost: Boolean,
        coinBoost: Boolean
    ): Pair<MissionPayout, Boolean> {
        var pts = basePoints.toDouble()
        var coins = baseCoins.toDouble()
        var xp = baseXp.toDouble()
        val notes = mutableListOf<String>()
        var usedSecondWind = false

        if (IRON_LEGS in owned && vehicle in setOf(Vehicle.WALKING, Vehicle.RUNNING)) {
            pts *= 1.30
            notes += "Iron Legs +30% pts"
        }
        if (NIGHT_OWL in owned && isNight()) {
            xp *= 1.40
            notes += "Night Owl +40% XP"
        }
        if (SECOND_WIND in owned && secondWindReady) {
            coins *= 1.50
            usedSecondWind = true
            notes += "Second Wind +50% coins"
        }
        if (xpBoost) {
            xp *= 2.0
            notes += "XP Surge x2"
        }
        if (coinBoost) {
            coins *= 1.75
            notes += "Coin Magnet +75%"
        }
        if (LUCKY_CRATE in owned && Random.nextFloat() < 0.15f) {
            val bonus = Random.nextInt(25, 81)
            coins += bonus
            notes += "Lucky Crate +$bonus coins!"
        }

        return MissionPayout(
            points = pts.toInt().coerceAtLeast(1),
            coins = coins.toInt().coerceAtLeast(1),
            xp = xp.toInt().coerceAtLeast(1),
            bonusNote = notes.takeIf { it.isNotEmpty() }?.joinToString(" · ")
        ) to usedSecondWind
    }

    private fun isNight(): Boolean {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return h >= 20 || h < 5
    }

    fun label(id: String): String = when (id) {
        EAGLE_EYE -> "Eagle Eye"
        IRON_LEGS -> "Iron Legs"
        NIGHT_OWL -> "Night Owl"
        SECOND_WIND -> "Second Wind"
        PATHFINDER -> "Pathfinder"
        LUCKY_CRATE -> "Lucky Crate"
        GHOST_TRAIL -> "Ghost Trail"
        TURBO_MARK -> "Turbo Mark"
        else -> id
    }

    fun blurb(id: String): String = when (id) {
        EAGLE_EYE -> "+25 m check-in range"
        IRON_LEGS -> "+30% points on foot"
        NIGHT_OWL -> "+40% XP after 8 PM"
        SECOND_WIND -> "+50% coins once / day"
        PATHFINDER -> "Missions dodge hazards"
        LUCKY_CRATE -> "15% bonus coin drop"
        GHOST_TRAIL -> "ETA to next stop"
        TURBO_MARK -> "Drop a personal beacon"
        else -> ""
    }
}
