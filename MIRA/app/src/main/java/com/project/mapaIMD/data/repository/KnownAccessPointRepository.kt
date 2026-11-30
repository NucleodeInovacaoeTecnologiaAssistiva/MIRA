package com.project.mapaIMD.data.repository

import com.project.mapaIMD.data.database.KnownAccessPointDao
import com.project.mapaIMD.data.database.KnownAccessPointEntity
import com.project.mapaIMD.domain.model.AccessPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class KnownAccessPointRepository(private val dao: KnownAccessPointDao) {
    suspend fun exists(bssid: String): Boolean = dao.exists(bssid)

    suspend fun coordinatesUsedByAnother(x: Double, y: Double, bssid: String): Boolean =
        dao.coordinatesUsedByAnother(x, y, bssid)

    val accessPoints: Flow<List<AccessPoint>> = dao.observeAll().map { rows ->
        rows.map { row ->
            AccessPoint(
                bssid = row.bssid,
                ssid = row.ssid,
                xMeters = row.xMeters,
                yMeters = row.yMeters,
                frequencyMhz = row.frequencyMhz,
                supportsRtt = row.supportsRtt,
            )
        }
    }

    suspend fun save(accessPoint: AccessPoint) {
        dao.upsert(
            KnownAccessPointEntity(
                bssid = accessPoint.bssid,
                ssid = accessPoint.ssid,
                xMeters = accessPoint.xMeters,
                yMeters = accessPoint.yMeters,
                frequencyMhz = accessPoint.frequencyMhz,
                supportsRtt = accessPoint.supportsRtt,
            ),
        )
    }

    suspend fun delete(bssid: String) = dao.delete(bssid)
}
