package com.project.mapaIMD.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RssiCalibrationDao {
    @Query("SELECT * FROM rssi_calibration WHERE id = 1")
    fun observe(): Flow<RssiCalibrationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(value: RssiCalibrationEntity)
}
