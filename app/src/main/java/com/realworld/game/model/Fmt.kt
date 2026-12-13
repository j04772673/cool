package com.realworld.game.model

import java.util.Locale

object Fmt {
    const val M_PER_MI = 1609.344
    const val MPS_TO_MPH = 2.23694

    fun miles(meters: Double): String = String.format(Locale.US, "%.2f", meters / M_PER_MI)
    fun mph(v: Double): String = String.format(Locale.US, "%.1f", v)
    fun duration(sec: Long): String {
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }
}
