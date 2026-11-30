package com.project.mapaIMD.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FloorPlanDao {
    @Query("SELECT * FROM floor_segments ORDER BY id")
    fun observeSegments(): Flow<List<FloorSegmentEntity>>

    @Query("SELECT * FROM floor_plan_config WHERE id = 1")
    fun observeConfig(): Flow<FloorPlanConfigEntity?>

    @Insert
    suspend fun insert(segment: FloorSegmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConfig(config: FloorPlanConfigEntity)

    @Query("DELETE FROM floor_segments WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM floor_segments WHERE id = (SELECT MAX(id) FROM floor_segments)")
    suspend fun deleteLast()

    @Query("DELETE FROM floor_segments")
    suspend fun clear()
}
