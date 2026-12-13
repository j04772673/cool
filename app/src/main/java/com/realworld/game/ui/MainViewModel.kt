package com.realworld.game.ui

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.realworld.game.data.AppDatabase
import com.realworld.game.data.AreaEntity
import com.realworld.game.data.HazardEntity
import com.realworld.game.data.MissionEntity
import com.realworld.game.data.ProfileEntity
import com.realworld.game.data.RewardEntity
import com.realworld.game.data.UnlockEntity
import com.realworld.game.game.Abilities
import com.realworld.game.game.MissionGenerator
import com.realworld.game.game.Progression
import com.realworld.game.game.Rewards
import com.realworld.game.game.Shop
import com.realworld.game.game.ShopCategory
import com.realworld.game.location.GeoMath
import com.realworld.game.location.LocationHelper
import com.realworld.game.model.Stop
import com.realworld.game.model.Stops
import com.realworld.game.model.Vehicle
import com.realworld.game.model.stops
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val dao = db.tripDao()
    private val game = db.gameDao()
    private val prefs = app.getSharedPreferences("realworld", Context.MODE_PRIVATE)

    val vehicle = MutableStateFlow(Vehicle.from(prefs.getString("vehicle", Vehicle.WALKING.name)))
    val selectedAreaId = MutableStateFlow(prefs.getLong("areaId", -1L))
    val mapStyleSatellite = MutableStateFlow(prefs.getBoolean("sat", false))
    val sandboxMode = MutableStateFlow(false)

    // one-shot boosts
    private val xpBoostPending = MutableStateFlow(prefs.getBoolean("xpBoost", false))
    private val coinBoostPending = MutableStateFlow(prefs.getBoolean("coinBoost", false))

    // turbo mark beacon
    val turboMark = MutableStateFlow<Pair<Double, Double>?>(null)

    val trips = dao.finishedTrips().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val missions = game.missions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val areas = game.areas().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val hazards = game.hazards().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val rewards = game.rewards().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val unlocks = game.unlocks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val profile = game.profile().map { it ?: ProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileEntity())

    val activeMission: StateFlow<MissionEntity?> = missions
        .map { list -> list.firstOrNull { it.status == "ACTIVE" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val selectedArea: StateFlow<AreaEntity?> = combine(areas, selectedAreaId) { list, id ->
        list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val ownedIds: StateFlow<Set<String>> = unlocks.map { it.map { u -> u.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val abilityIds: StateFlow<Set<String>> = ownedIds.map { owned ->
        Shop.items.filter { it.abilityId != null && it.id in owned }.mapNotNull { it.abilityId }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 4)
    private var checkingIn = false

    fun setVehicle(v: Vehicle) {
        vehicle.value = v
        prefs.edit().putString("vehicle", v.name).apply()
    }

    fun setArea(id: Long) {
        selectedAreaId.value = id
        prefs.edit().putLong("areaId", id).apply()
    }

    fun toggleSatellite() {
        mapStyleSatellite.value = !mapStyleSatellite.value
        prefs.edit().putBoolean("sat", mapStyleSatellite.value).apply()
    }

    fun setSandbox(on: Boolean) { sandboxMode.value = on }

    fun toast(msg: String) { toasts.tryEmit(msg) }

    // ---- Missions ----
    fun refreshMissions() {
        viewModelScope.launch(Dispatchers.IO) {
            val p = game.profileOnce() ?: ProfileEntity()
            refreshSecondWind(p)
            val avail = game.countAvailable()
            val slots = Progression.boardSlots(p.boardSlots, p.level)
            val need = slots - avail - if (activeMission.value != null) 1 else 0
            if (need <= 0) { toast("Board is full"); return@launch }
            LocationHelper.current(getApplication()) { loc ->
                if (loc == null) { toast("Need a GPS fix to place missions"); return@current }
                viewModelScope.launch(Dispatchers.IO) {
                    val area = selectedArea.value?.let { Stops.decodePoints(it.pointsJson) }
                    val haz = game.hazardsOnce().map { Stops.decodePoints(it.pointsJson) }
                    val pathfinder = Abilities.PATHFINDER in abilityIds.value
                    val gen = MissionGenerator.generate(
                        loc.latitude, loc.longitude, area, haz,
                        need.coerceAtMost(6), System.currentTimeMillis(), p.level, pathfinder
                    )
                    gen.forEach { game.insertMission(it) }
                    toast(if (gen.isEmpty()) "Couldn't place missions safely — try a play area"
                          else "Added ${gen.size} mission(s)")
                }
            }
        }
    }

    fun acceptMission(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = missions.value
            if (list.any { it.status == "ACTIVE" }) { toast("Finish your active mission first"); return@launch }
            val m = list.firstOrNull { it.id == id } ?: return@launch
            game.updateMission(m.copy(status = "ACTIVE", nextStop = 0))
            toast("Mission accepted: ${m.name}")
        }
    }

    fun abandonMission() {
        viewModelScope.launch(Dispatchers.IO) {
            val m = activeMission.value ?: return@launch
            game.updateMission(m.copy(status = "AVAILABLE", nextStop = 0))
            toast("Mission returned to board")
        }
    }

    fun deleteMission(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { game.deleteMission(id) }
    }

    fun createCustomMission(stops: List<Stop>) {
        if (stops.size < 2) { toast("Need at least 2 stops"); return }
        for (i in 1 until stops.size) {
            val d = GeoMath.meters(stops[i - 1].lat, stops[i - 1].lon, stops[i].lat, stops[i].lon)
            if (d < Rewards.MIN_LEG_M) {
                toast("Stops must be at least ${Rewards.MIN_LEG_M.roundToInt()} m apart")
                return
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val p = game.profileOnce() ?: ProfileEntity()
            val total = Rewards.totalDistance(stops)
            val (rp, rc, rx) = Rewards.compute(total, stops.size, custom = true, level = p.level)
            val m = MissionEntity(
                name = "Custom delivery",
                type = "DELIVERY", status = "AVAILABLE",
                stopsJson = Stops.encode(stops),
                difficulty = Rewards.difficulty(total, p.level),
                packageType = "Custom", rewardPoints = rp, rewardCoins = rc, rewardXp = rx,
                custom = true, createdAt = System.currentTimeMillis()
            )
            game.insertMission(m)
            toast("Custom mission added (+$rp pts)")
        }
    }

    fun createSandboxMission(stops: List<Stop>) {
        if (stops.size < 2) { toast("Drop at least 2 waypoints"); return }
        viewModelScope.launch(Dispatchers.IO) {
            val p = game.profileOnce() ?: ProfileEntity()
            game.insertMission(MissionGenerator.sandbox(stops, p.level, System.currentTimeMillis()))
            sandboxMode.value = false
            toast("Sandbox route ready — accept it on Missions")
        }
    }

    fun checkIn() {
        val m = activeMission.value ?: return
        val stops = m.stops()
        val target = stops.getOrNull(m.nextStop) ?: return
        if (checkingIn) return
        checkingIn = true
        toast("Checking your position…")
        LocationHelper.current(getApplication()) { loc ->
            if (loc == null) {
                checkingIn = false
                toast("Couldn't get a GPS fix. Check that Location is on.")
                return@current
            }
            if (loc.hasAccuracy() && loc.accuracy > 50f) {
                checkingIn = false
                toast("GPS is too rough (${loc.accuracy.roundToInt()} m). Wait a moment.")
                return@current
            }
            val radius = Abilities.checkInRadiusM(
                Rewards.CHECKIN_RADIUS_M, abilityIds.value, profile.value.checkInBonusM
            )
            val d = GeoMath.meters(loc.latitude, loc.longitude, target.lat, target.lon)
            val slack = if (loc.hasAccuracy()) min(loc.accuracy, 20f).toDouble() else 20.0
            if (d > radius + slack) {
                checkingIn = false
                toast("You're ${d.roundToInt()} m from ${target.label}. Get within ${radius.roundToInt()} m.")
                return@current
            }
            advance(m, stops)
        }
    }

    private fun advance(m: MissionEntity, stops: List<Stop>) {
        viewModelScope.launch(Dispatchers.IO) {
            val next = m.nextStop + 1
            if (next < stops.size) {
                game.updateMission(m.copy(nextStop = next))
                toast(
                    if (m.type == "DELIVERY" && m.nextStop == 0)
                        "Package collected! Head to ${stops[next].label}."
                    else "Checked in. Next: ${stops[next].label}."
                )
            } else {
                completeMission(m)
            }
            checkingIn = false
        }
    }

    private suspend fun completeMission(m: MissionEntity) {
        val now = System.currentTimeMillis()
        var pts = m.rewardPoints
        var coins = m.rewardCoins
        var xp = m.rewardXp
        if (m.custom && game.countCompletedCustomSince(startOfDay()) >= Rewards.CUSTOM_PER_DAY_FULL) {
            pts = max(1, pts / 4); coins = max(1, coins / 4); xp = max(1, xp / 4)
            toast("Daily custom limit — reward reduced to 25%")
        }
        val p0 = game.profileOnce() ?: ProfileEntity()
        refreshSecondWind(p0)
        val p = game.profileOnce() ?: p0
        val (payout, usedSw) = Abilities.applyOnComplete(
            pts, coins, xp, vehicle.value, abilityIds.value,
            p.secondWindReady, xpBoostPending.value, coinBoostPending.value
        )
        if (xpBoostPending.value) {
            xpBoostPending.value = false
            prefs.edit().putBoolean("xpBoost", false).apply()
        }
        if (coinBoostPending.value) {
            coinBoostPending.value = false
            prefs.edit().putBoolean("coinBoost", false).apply()
        }
        game.updateMission(m.copy(status = "COMPLETED", nextStop = m.stops().size, completedAt = now))
        game.insertReward(
            RewardEntity(time = now, points = payout.points, coins = payout.coins, xp = payout.xp, reason = m.name)
        )
        val newXp = p.xp + payout.xp
        val info = Progression.info(newXp)
        val updated = p.copy(
            xp = newXp,
            level = info.level,
            title = if (p.title.startsWith("Shadow") || p.title.startsWith("Storm")) p.title else info.title,
            totalPoints = p.totalPoints + payout.points,
            coins = p.coins + payout.coins,
            missionsDone = p.missionsDone + 1,
            secondWindReady = if (usedSw) false else p.secondWindReady,
            secondWindDay = if (usedSw) startOfDay() else p.secondWindDay
        )
        game.upsertProfile(updated)
        val levelUp = info.level > p.level
        val msg = buildString {
            append("Mission complete! +${payout.points} pts, +${payout.coins} coins, +${payout.xp} XP")
            payout.bonusNote?.let { append(" ($it)") }
            if (levelUp) append("  ★ LEVEL UP → ${info.level} ${info.title}!")
        }
        toast(msg)
    }

    private suspend fun refreshSecondWind(p: ProfileEntity) {
        val today = startOfDay()
        if (!p.secondWindReady && p.secondWindDay < today) {
            game.upsertProfile(p.copy(secondWindReady = true, secondWindDay = today))
        }
    }

    // ---- Areas & hazards ----
    fun saveArea(name: String, points: List<Pair<Double, Double>>) {
        if (points.size < 3) { toast("Draw at least 3 points"); return }
        viewModelScope.launch(Dispatchers.IO) {
            val id = game.insertArea(
                AreaEntity(name = name.ifBlank { "Play area" }, pointsJson = Stops.encodePoints(points),
                    createdAt = System.currentTimeMillis())
            )
            setArea(id)
            toast("Play area saved")
        }
    }

    fun deleteArea(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            game.deleteArea(id)
            if (selectedAreaId.value == id) setArea(-1L)
        }
    }

    fun saveHazard(name: String, kind: String, points: List<Pair<Double, Double>>) {
        if (points.size < 3) { toast("Mark at least 3 corners"); return }
        viewModelScope.launch(Dispatchers.IO) {
            game.insertHazard(
                HazardEntity(
                    name = name.ifBlank { kind.lowercase().replaceFirstChar { it.uppercase() } },
                    kind = kind,
                    pointsJson = Stops.encodePoints(points),
                    createdAt = System.currentTimeMillis()
                )
            )
            toast("Hazard marked — missions will avoid it")
        }
    }

    fun deleteHazard(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { game.deleteHazard(id) }
    }

    fun setTurboMark(lat: Double, lon: Double) {
        if (Abilities.TURBO_MARK !in abilityIds.value) {
            toast("Unlock Turbo Mark in the Garage first")
            return
        }
        turboMark.value = lat to lon
        toast("Beacon dropped")
        viewModelScope.launch {
            kotlinx.coroutines.delay(30 * 60 * 1000L)
            if (turboMark.value == lat to lon) turboMark.value = null
        }
    }

    fun clearTurboMark() { turboMark.value = null }

    // ---- Garage / shop ----
    fun buy(itemId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val item = Shop.byId(itemId) ?: return@launch
            val p = game.profileOnce() ?: ProfileEntity()
            val owned = game.unlockIds().toSet()
            if (item.permanent && itemId in owned) { toast("Already owned"); return@launch }
            if (p.level < item.minLevel) { toast("Requires level ${item.minLevel}"); return@launch }
            if (p.coins < item.cost) { toast("Need ${item.cost} coins (you have ${p.coins})"); return@launch }

            game.upsertProfile(p.copy(coins = p.coins - item.cost))
            when (item.category) {
                ShopCategory.ABILITY, ShopCategory.COSMETIC, ShopCategory.UPGRADE -> {
                    game.insertUnlock(UnlockEntity(id = itemId, purchasedAt = System.currentTimeMillis()))
                    applyUpgrade(itemId)
                    if (item.category == ShopCategory.COSMETIC) applyCosmetic(itemId)
                }
                ShopCategory.BOOST -> {
                    when (itemId) {
                        "boost_xp_hour" -> {
                            xpBoostPending.value = true
                            prefs.edit().putBoolean("xpBoost", true).apply()
                        }
                        "boost_coin_hour" -> {
                            coinBoostPending.value = true
                            prefs.edit().putBoolean("coinBoost", true).apply()
                        }
                    }
                }
            }
            toast("Purchased: ${item.name}")
        }
    }

    private suspend fun applyUpgrade(itemId: String) {
        val p = game.profileOnce() ?: return
        when (itemId) {
            "upgrade_board_2" -> game.upsertProfile(p.copy(boardSlots = p.boardSlots + 2))
            "upgrade_board_4" -> game.upsertProfile(p.copy(boardSlots = p.boardSlots + 4))
            "upgrade_checkin_10" -> game.upsertProfile(p.copy(checkInBonusM = p.checkInBonusM + 10.0))
            "upgrade_checkin_20" -> game.upsertProfile(p.copy(checkInBonusM = p.checkInBonusM + 20.0))
        }
    }

    private suspend fun applyCosmetic(itemId: String) {
        val p = game.profileOnce() ?: return
        val title = when (itemId) {
            "cosmetic_title_shadow" -> "Shadow Runner"
            "cosmetic_title_storm" -> "Storm Rider"
            else -> return
        }
        game.upsertProfile(p.copy(title = title))
    }

    fun deleteTrip(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteTrip(id) }
    }

    fun addDistanceToProfile(meters: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val p = game.profileOnce() ?: return@launch
            game.upsertProfile(p.copy(distanceM = p.distanceM + meters))
        }
    }

    private fun startOfDay(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
