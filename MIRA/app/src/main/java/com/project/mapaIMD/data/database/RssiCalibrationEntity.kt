package com.project.mapaIMD.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rssi_calibration")
data class RssiCalibrationEntity(
    @PrimaryKey val id: Int = 1,
    val rssiAtOneMeterDbm: Int,
    val pathLossExponent: Double,
    val measured: Boolean,
)
