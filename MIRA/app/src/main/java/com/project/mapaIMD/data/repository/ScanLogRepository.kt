package com.project.mapaIMD.data.repository

import android.os.SystemClock
import androidx.room.withTransaction
import com.project.mapaIMD.data.database.AppDatabase
import com.project.mapaIMD.data.database.ScanReadingEntity
import com.project.mapaIMD.data.database.ScanSessionEntity
import com.project.mapaIMD.data.database.SeenAccessPointEntity
import com.project.mapaIMD.data.wifi.WifiScanBatch
import kotlinx.coroutines.flow.map

data class LoggedScan(
    val id: Long,
    val startedAtEpochMillis: Long,
    val status: String,
    val readings: List<LoggedReading>,
)

data class LoggedReading(
    val apNumber: Long,
    val bssid: String,
    val ssid: String?,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val observedAtEpochMillis: Long,
    val supportsRtt: Boolean?,
)

data class AvailableAccessPoint(
    val apNumber: Long,
    val bssid: String,
    val ssid: String?,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val supportsRtt: Boolean?,
    val observedAtEpochMillis: Long,
)

class ScanLogRepository(private val database: AppDatabase) {
    private val dao = database.scanLogDao()

    val availableAccessPoints = dao.observeLatestReadings().map { readings ->
        readings.map { reading ->
            AvailableAccessPoint(
                apNumber = reading.apNumber,
                bssid = reading.bssid,
                ssid = reading.ssid,
                rssiDbm = reading.rssiDbm,
                frequencyMhz = reading.frequencyMhz,
                supportsRtt = reading.supportsRtt,
                observedAtEpochMillis = reading.observedAtEpochMillis,
            )
        }
    }

    val history = dao.observeScans().map { scans ->
        scans.map { row ->
            LoggedScan(
                id = row.scan.id,
                startedAtEpochMillis = row.scan.startedAtEpochMillis,
                status = row.scan.status,
                readings = row.readings.sortedByDescending { it.rssiDbm }.map { reading ->
                    LoggedReading(
                        apNumber = reading.apNumber,
                        bssid = reading.bssid,
                        ssid = reading.ssid,
                        rssiDbm = reading.rssiDbm,
                        frequencyMhz = reading.frequencyMhz,
                        observedAtEpochMillis = reading.observedAtEpochMillis,
                        supportsRtt = reading.supportsRtt,
                    )
                },
            )
        }
    }

    suspend fun record(batch: WifiScanBatch, startedAtEpochMillis: Long) {
        database.withTransaction {
            val scanId = dao.insertScan(
                ScanSessionEntity(startedAtEpochMillis = startedAtEpochMillis, status = batch.status.name),
            )
            val nowEpochMillis = System.currentTimeMillis()
            val nowElapsedNanos = SystemClock.elapsedRealtimeNanos()
            val readings = batch.measurements.map { measurement ->
                val bssid = measurement.bssid.uppercase()
                val insertedId = dao.insertSeenAccessPoint(SeenAccessPointEntity(bssid = bssid))
                val apNumber = if (insertedId > 0) insertedId else {
                    checkNotNull(dao.findSeenAccessPointId(bssid))
                }
                val ageMillis = ((nowElapsedNanos - measurement.timestampElapsedRealtimeNanos) /
                    1_000_000L).coerceAtLeast(0L)
                ScanReadingEntity(
                    scanId = scanId,
                    apNumber = apNumber,
                    bssid = bssid,
                    ssid = measurement.ssid,
                    rssiDbm = measurement.rssiDbm,
                    frequencyMhz = measurement.frequencyMhz,
                    observedAtEpochMillis = nowEpochMillis - ageMillis,
                    supportsRtt = measurement.supportsRtt,
                )
            }
            dao.insertReadings(readings)
        }
    }

    suspend fun recordFailure(startedAtEpochMillis: Long, status: String) {
        dao.insertScan(ScanSessionEntity(startedAtEpochMillis = startedAtEpochMillis, status = status))
    }
}
