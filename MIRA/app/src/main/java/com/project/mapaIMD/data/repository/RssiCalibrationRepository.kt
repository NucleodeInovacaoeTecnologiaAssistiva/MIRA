package com.project.mapaIMD.data.repository

import com.project.mapaIMD.data.database.RssiCalibrationDao
import com.project.mapaIMD.data.database.RssiCalibrationEntity
import com.project.mapaIMD.domain.positioning.RssiCalibration
import kotlinx.coroutines.flow.map

class RssiCalibrationRepository(private val dao: RssiCalibrationDao) {
    val calibration = dao.observe().map { row ->
        row?.let { RssiCalibration(it.rssiAtOneMeterDbm, it.pathLossExponent, it.measured) }
            ?: RssiCalibration()
    }

    suspend fun save(calibration: RssiCalibration) {
        require(calibration.isValid())
        dao.save(RssiCalibrationEntity(
            rssiAtOneMeterDbm = calibration.rssiAtOneMeterDbm,
            pathLossExponent = calibration.pathLossExponent,
            measured = calibration.measured,
        ))
    }
}
