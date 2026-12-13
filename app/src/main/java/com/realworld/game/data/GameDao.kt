package com.realworld.game.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM missions ORDER BY createdAt DESC")
    fun missions(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM missions WHERE status = 'ACTIVE' LIMIT 1")
    fun activeMission(): Flow<MissionEntity?>

    @Insert
    suspend fun insertMission(m: MissionEntity): Long

    @Update
    suspend fun updateMission(m: MissionEntity)

    @Query("DELETE FROM missions WHERE id = :id")
    suspend fun deleteMission(id: Long)

    @Query("SELECT COUNT(*) FROM missions WHERE status = 'AVAILABLE'")
    suspend fun countAvailable(): Int

    @Query("SELECT COUNT(*) FROM missions WHERE custom = 1 AND status = 'COMPLETED' AND completedAt >= :since")
    suspend fun countCompletedCustomSince(since: Long): Int

    @Query("SELECT * FROM areas ORDER BY createdAt DESC")
    fun areas(): Flow<List<AreaEntity>>

    @Insert
    suspend fun insertArea(a: AreaEntity): Long

    @Query("DELETE FROM areas WHERE id = :id")
    suspend fun deleteArea(id: Long)

    @Query("SELECT * FROM hazards ORDER BY createdAt DESC")
    fun hazards(): Flow<List<HazardEntity>>

    @Query("SELECT * FROM hazards")
    suspend fun hazardsOnce(): List<HazardEntity>

    @Insert
    suspend fun insertHazard(h: HazardEntity): Long

    @Query("DELETE FROM hazards WHERE id = :id")
    suspend fun deleteHazard(id: Long)

    @Insert
    suspend fun insertReward(r: RewardEntity)

    @Query("SELECT * FROM rewards ORDER BY time DESC LIMIT 50")
    fun rewards(): Flow<List<RewardEntity>>

    @Query("SELECT * FROM profile WHERE id = 1")
    fun profile(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE id = 1")
    suspend fun profileOnce(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(p: ProfileEntity)

    @Query("SELECT * FROM unlocks")
    fun unlocks(): Flow<List<UnlockEntity>>

    @Query("SELECT * FROM unlocks")
    suspend fun unlocksOnce(): List<UnlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnlock(u: UnlockEntity)

    @Query("SELECT id FROM unlocks")
    suspend fun unlockIds(): List<String>
}
