package com.realworld.game.game

import com.realworld.game.data.MissionEntity
import com.realworld.game.location.GeoMath
import com.realworld.game.model.Stop
import com.realworld.game.model.Stops
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object MissionGenerator {
    val packages = listOf(
        "Small parcel", "Groceries", "Documents", "Fragile crate", "Mystery box",
        "Hot meal", "Tool kit", "Flower bouquet", "Electronics", "Care package"
    )

    fun generate(
        centerLat: Double, centerLon: Double,
        area: List<Pair<Double, Double>>?,
        hazards: List<List<Pair<Double, Double>>>,
        count: Int, now: Long, level: Int, pathfinder: Boolean
    ): List<MissionEntity> {
        val out = mutableListOf<MissionEntity>()
        var attempts = 0
        while (out.size < count && attempts < 120) {
            attempts++
            val template = out.size % 4
            val stopCount = Progression.stopCount(level, template)
            val range = Progression.legRange(level, template)
            val pts = if (area != null && area.size >= 3) inArea(area, stopCount, hazards, pathfinder)
                      else around(centerLat, centerLon, stopCount, range, hazards, pathfinder)
            if (pts == null) continue
            val pkg = packages.random()
            val stops = pts.mapIndexed { i, p ->
                Stop(p.first, p.second, when (i) {
                    0 -> "Pickup"
                    pts.lastIndex -> "Drop-off"
                    else -> "Stop ${i + 1}"
                })
            }
            val total = Rewards.totalDistance(stops)
            val (rp, rc, rx) = Rewards.compute(total, stops.size, custom = false, level = level)
            out += MissionEntity(
                name = if (stopCount >= 3) "$pkg circuit" else "$pkg delivery",
                type = "DELIVERY", status = "AVAILABLE",
                stopsJson = Stops.encode(stops),
                difficulty = Rewards.difficulty(total, level),
                packageType = pkg, rewardPoints = rp, rewardCoins = rc, rewardXp = rx,
                custom = false, createdAt = now + out.size
            )
        }
        return out
    }

    fun sandbox(stops: List<Stop>, level: Int, now: Long): MissionEntity {
        val total = Rewards.totalDistance(stops)
        val (rp, rc, rx) = Rewards.compute(total, stops.size, custom = true, level = level)
        return MissionEntity(
            name = "Sandbox run (${stops.size} stops)",
            type = "SANDBOX", status = "AVAILABLE",
            stopsJson = Stops.encode(stops),
            difficulty = Rewards.difficulty(total, level),
            packageType = "Sandbox", rewardPoints = rp, rewardCoins = rc, rewardXp = rx,
            custom = true, createdAt = now
        )
    }

    private fun around(
        lat: Double, lon: Double, n: Int,
        legRange: ClosedFloatingPointRange<Double>,
        hazards: List<List<Pair<Double, Double>>>,
        strict: Boolean
    ): List<Pair<Double, Double>>? {
        repeat(12) {
            val pts = mutableListOf<Pair<Double, Double>>()
            var ok = true
            val first = offset(lat, lon, Random.nextDouble(0.0, 6.283), Random.nextDouble(80.0, 300.0))
            if (hazards.isNotEmpty() && GeoMath.insideAny(first.first, first.second, hazards)) {
                if (strict) return@repeat else { /* allow but prefer avoid */ }
            }
            pts += first
            repeat(n - 1) {
                var placed: Pair<Double, Double>? = null
                repeat(8) {
                    val p = pts.last()
                    val cand = offset(p.first, p.second, Random.nextDouble(0.0, 6.283),
                        Random.nextDouble(legRange.start, legRange.endInclusive))
                    if (hazards.isEmpty() || !GeoMath.insideAny(cand.first, cand.second, hazards)) {
                        placed = cand; return@repeat
                    }
                    if (!strict) placed = cand
                }
                if (placed == null) { ok = false; return@repeat }
                pts += placed!!
            }
            if (ok && pts.size == n) return pts
        }
        return null
    }

    private fun inArea(
        area: List<Pair<Double, Double>>, n: Int,
        hazards: List<List<Pair<Double, Double>>>,
        strict: Boolean
    ): List<Pair<Double, Double>>? {
        val lats = area.map { it.first }
        val lons = area.map { it.second }
        val minLat = lats.min(); val maxLat = lats.max()
        val minLon = lons.min(); val maxLon = lons.max()
        repeat(40) {
            val pts = mutableListOf<Pair<Double, Double>>()
            var tries = 0
            while (pts.size < n && tries < 80) {
                tries++
                val lat = Random.nextDouble(minLat, maxLat)
                val lon = Random.nextDouble(minLon, maxLon)
                if (!GeoMath.inside(lat, lon, area)) continue
                if (hazards.isNotEmpty() && GeoMath.insideAny(lat, lon, hazards) && strict) continue
                if (pts.isNotEmpty()) {
                    val d = GeoMath.meters(pts.last().first, pts.last().second, lat, lon)
                    if (d < Rewards.MIN_LEG_M) continue
                }
                pts += lat to lon
            }
            if (pts.size == n) return pts
        }
        return null
    }

    private fun offset(lat: Double, lon: Double, bearing: Double, meters: Double): Pair<Double, Double> {
        val r = 6371000.0
        val ang = meters / r
        val lat1 = Math.toRadians(lat)
        val lon1 = Math.toRadians(lon)
        val lat2 = asin(sin(lat1) * cos(ang) + cos(lat1) * sin(ang) * cos(bearing))
        val lon2 = lon1 + Math.atan2(sin(bearing) * sin(ang) * cos(lat1), cos(ang) - sin(lat1) * sin(lat2))
        return Math.toDegrees(lat2) to Math.toDegrees(lon2)
    }
}
