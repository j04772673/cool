package com.realworld.game.game

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Level / XP / rank system for Phase 3.
 * XP comes from mission completion and real distance traveled.
 * Higher levels unlock longer, harder generated missions and better rewards.
 */
object Progression {
    const val MAX_LEVEL = 50

    /** XP required to go from (level) -> (level+1). */
    fun xpForLevel(level: Int): Int {
        if (level < 1) return 50
        return (40 * level.toDouble().pow(1.45) + 30).roundToInt()
    }

    fun totalXpToReach(level: Int): Int {
        var t = 0
        for (l in 1 until level.coerceAtMost(MAX_LEVEL)) t += xpForLevel(l)
        return t
    }

    data class LevelInfo(
        val level: Int,
        val xpIntoLevel: Int,
        val xpNeeded: Int,
        val title: String,
        val progress: Float
    )

    fun info(totalXp: Int): LevelInfo {
        var remaining = totalXp.coerceAtLeast(0)
        var level = 1
        while (level < MAX_LEVEL) {
            val need = xpForLevel(level)
            if (remaining < need) {
                return LevelInfo(level, remaining, need, titleFor(level), remaining.toFloat() / need)
            }
            remaining -= need
            level++
        }
        return LevelInfo(MAX_LEVEL, 0, 1, titleFor(MAX_LEVEL), 1f)
    }

    fun titleFor(level: Int): String = when {
        level >= 45 -> "Legend of the Road"
        level >= 35 -> "Master Courier"
        level >= 25 -> "Elite Runner"
        level >= 18 -> "Seasoned Scout"
        level >= 12 -> "Trail Blazer"
        level >= 8 -> "Path Finder"
        level >= 5 -> "Street Runner"
        level >= 3 -> "Courier"
        else -> "Rookie Courier"
    }

    /** Mission leg range scales with level (meters). */
    fun legRange(level: Int, tier: Int): ClosedFloatingPointRange<Double> {
        val base = when (tier) {
            0 -> 120.0 to 350.0
            1 -> 350.0 to 900.0
            2 -> 250.0 to 700.0
            else -> 400.0 to 1200.0
        }
        val mult = 1.0 + (level - 1) * 0.06
        val cap = 1.0 + (level - 1) * 0.09
        return (base.first * mult)..(base.second * cap)
    }

    fun stopCount(level: Int, tier: Int): Int {
        val extra = when {
            level >= 30 -> 2
            level >= 15 -> 1
            else -> 0
        }
        return when (tier) {
            2 -> 3 + extra
            3 -> 4 + extra / 2
            else -> 2 + if (level >= 20 && tier == 1) 1 else 0
        }.coerceAtMost(6)
    }

    fun boardSlots(base: Int, level: Int): Int =
        (base + level / 10).coerceAtMost(16)
}
