package com.project.mapaIMD.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanLogDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSeenAccessPoint(accessPoint: SeenAccessPointEntity): Long

    @Query("SELECT id FROM seen_access_points WHERE bssid = :bssid LIMIT 1")
    suspend fun findSeenAccessPointId(bssid: String): Long?

    @Insert
    suspend fun insertScan(scan: ScanSessionEntity): Long

    @Insert
    suspend fun insertReadings(readings: List<ScanReadingEntity>)

    @Transaction
    @Query("SELECT * FROM scan_sessions ORDER BY id DESC")
    fun observeScans(): Flow<List<ScanWithReadings>>

    @Query("SELECT * FROM scan_readings WHERE scanId = (SELECT MAX(scanId) FROM scan_readings) ORDER BY rssiDbm DESC")
    fun observeLatestReadings(): Flow<List<ScanReadingEntity>>
}
