package com.realworld.game.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicle: String,
    val startTime: Long,
    val endTime: Long = 0,
    val distanceM: Double = 0.0,
    val movingSec: Long = 0,
    val elapsedSec: Long = 0,
    val avgMph: Double = 0.0,
    val maxMph: Double = 0.0,
    val finished: Boolean = false,
    val missionId: Long = 0,
    val xpEarned: Int = 0
)

@Entity(
    tableName = "track_points",
    foreignKeys = [ForeignKey(
        entity = TripEntity::class,
        parentColumns = ["id"],
        childColumns = ["tripId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("tripId")]
)
data class TrackPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val lat: Double,
    val lon: Double,
    val time: Long,
    val accuracy: Float,
    val speedMph: Double
)

@Entity(tableName = "missions")
data class MissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val status: String,
    val stopsJson: String,
    val nextStop: Int = 0,
    val difficulty: String,
    val packageType: String,
    val rewardPoints: Int,
    val rewardCoins: Int,
    val rewardXp: Int = 0,
    val custom: Boolean,
    val createdAt: Long,
    val completedAt: Long = 0
)

@Entity(tableName = "areas")
data class AreaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val pointsJson: String,
    val createdAt: Long
)

@Entity(tableName = "hazards")
data class HazardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String,
    val pointsJson: String,
    val createdAt: Long
)

@Entity(tableName = "rewards")
data class RewardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val points: Int,
    val coins: Int,
    val xp: Int = 0,
    val reason: String
)

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val level: Int = 1,
    val xp: Int = 0,
    val totalPoints: Int = 0,
    val coins: Int = 0,
    val missionsDone: Int = 0,
    val distanceM: Double = 0.0,
    val title: String = "Rookie Courier",
    val equippedAbility: String = "",
    val boardSlots: Int = 10,
    val checkInBonusM: Double = 0.0,
    val secondWindReady: Boolean = true,
    val secondWindDay: Long = 0
)

@Entity(tableName = "unlocks")
data class UnlockEntity(
    @PrimaryKey val id: String,
    val purchasedAt: Long,
    val equipped: Boolean = false
)
