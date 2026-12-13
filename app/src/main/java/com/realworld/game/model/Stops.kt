package com.realworld.game.model

import com.realworld.game.data.MissionEntity
import org.json.JSONArray
import org.json.JSONObject

data class Stop(val lat: Double, val lon: Double, val label: String)

object Stops {
    fun encode(stops: List<Stop>): String {
        val a = JSONArray()
        stops.forEach { a.put(JSONObject().put("lat", it.lat).put("lon", it.lon).put("label", it.label)) }
        return a.toString()
    }

    fun decode(json: String): List<Stop> {
        val a = JSONArray(json)
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            Stop(o.getDouble("lat"), o.getDouble("lon"), o.getString("label"))
        }
    }

    fun encodePoints(pts: List<Pair<Double, Double>>): String {
        val a = JSONArray()
        pts.forEach { a.put(JSONArray().put(it.first).put(it.second)) }
        return a.toString()
    }

    fun decodePoints(json: String): List<Pair<Double, Double>> {
        val a = JSONArray(json)
        return List(a.length()) { i ->
            val p = a.getJSONArray(i)
            p.getDouble(0) to p.getDouble(1)
        }
    }
}

fun MissionEntity.stops(): List<Stop> = Stops.decode(stopsJson)
