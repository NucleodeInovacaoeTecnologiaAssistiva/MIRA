package com.project.mapaIMD.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "known_access_points")
data class KnownAccessPointEntity(
    @PrimaryKey val bssid: String,
    val ssid: String?,
    val xMeters: Double,
    val yMeters: Double,
    val frequencyMhz: Int?,
    val supportsRtt: Boolean?,
)
