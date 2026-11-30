package com.project.mapaIMD.data.wifi

import com.project.mapaIMD.domain.model.WifiMeasurement

interface WifiScanner {
    suspend fun scan(): WifiScanBatch
}

data class WifiScanBatch(
    val measurements: List<WifiMeasurement>,
    val status: WifiScanStatus,
)

enum class WifiScanStatus {
    UPDATED,
    RESULTS_NOT_UPDATED,
    REQUEST_REJECTED,
    TIMED_OUT,
}
