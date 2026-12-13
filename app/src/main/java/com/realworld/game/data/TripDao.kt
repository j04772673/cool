package com.realworld.game.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Insert
    suspend fun insertTrip(t: TripEntity): Long

    @Update
    suspend fun updateTrip(t: TripEntity)

    @Insert
    suspend fun insertPoints(pts: List<TrackPointEntity>)

    @Query("SELECT * FROM trips WHERE finished = 1 ORDER BY startTime DESC")
    fun finishedTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun trip(id: Long): TripEntity?

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteTrip(id: Long)

    @Query("SELECT * FROM track_points WHERE tripId = :tripId ORDER BY time ASC")
    suspend fun pointsFor(tripId: Long): List<TrackPointEntity>
}
