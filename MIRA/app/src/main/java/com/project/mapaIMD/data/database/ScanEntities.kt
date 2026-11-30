package com.project.mapaIMD.data.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "scan_sessions")
data class ScanSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtEpochMillis: Long,
    val status: String,
)

@Entity(
    tableName = "scan_readings",
    foreignKeys = [ForeignKey(
        entity = ScanSessionEntity::class,
        parentColumns = ["id"],
        childColumns = ["scanId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("scanId")],
)
data class ScanReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scanId: Long,
    val apNumber: Long,
    val bssid: String,
    val ssid: String?,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val observedAtEpochMillis: Long,
    val supportsRtt: Boolean?,
)

data class ScanWithReadings(
    @Embedded val scan: ScanSessionEntity,
    @Relation(parentColumn = "id", entityColumn = "scanId")
    val readings: List<ScanReadingEntity>,
)
