package com.project.mapaIMD.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KnownAccessPointDao {
    @Query("SELECT * FROM known_access_points ORDER BY bssid")
    fun observeAll(): Flow<List<KnownAccessPointEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM known_access_points WHERE bssid = :bssid)")
    suspend fun exists(bssid: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM known_access_points WHERE xMeters = :x AND yMeters = :y AND bssid != :bssid)")
    suspend fun coordinatesUsedByAnother(x: Double, y: Double, bssid: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(accessPoint: KnownAccessPointEntity)

    @Query("DELETE FROM known_access_points WHERE bssid = :bssid")
    suspend fun delete(bssid: String)
}
