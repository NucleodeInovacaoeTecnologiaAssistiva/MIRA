package com.project.mapaIMD.presentation.localization

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.mapaIMD.data.database.AppDatabase
import com.project.mapaIMD.data.repository.FloorPlanRepository
import com.project.mapaIMD.data.repository.KnownAccessPointRepository
import com.project.mapaIMD.data.repository.RssiCalibrationRepository
import com.project.mapaIMD.data.repository.ScanLogRepository
import com.project.mapaIMD.domain.positioning.RssiCalibration
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

enum class CalibrationError { REFERENCE_RSSI, EXPONENT, DATABASE }

class LocalizationViewModel(
    private val calibrationRepository: RssiCalibrationRepository,
    floorPlan: FloorPlanRepository,
    knownAccessPoints: KnownAccessPointRepository,
    scanLogs: ScanLogRepository,
) : ViewModel() {
    val calibration = calibrationRepository.calibration.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), RssiCalibration(),
    )
    val segments = floorPlan.segments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val extentMeters = floorPlan.extentMeters.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 10)
    val accessPoints = knownAccessPoints.accessPoints.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )
    val readings = scanLogs.availableAccessPoints.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )

    suspend fun saveCalibration(referenceRssi: String, exponent: String): CalibrationError? {
        val a = referenceRssi.trim().toIntOrNull()
        if (a == null || a !in -100..-20) return CalibrationError.REFERENCE_RSSI
        val n = exponent.trim().replace(',', '.').toDoubleOrNull()
        if (n == null || !n.isFinite() || n !in 1.0..6.0) return CalibrationError.EXPONENT
        return try {
            calibrationRepository.save(RssiCalibration(a, n, measured = true))
            null
        } catch (_: Exception) {
            CalibrationError.DATABASE
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(LocalizationViewModel::class.java))
                val database = AppDatabase.get(context)
                return LocalizationViewModel(
                    RssiCalibrationRepository(database.rssiCalibrationDao()),
                    FloorPlanRepository(database.floorPlanDao()),
                    KnownAccessPointRepository(database.knownAccessPointDao()),
                    ScanLogRepository(database),
                ) as T
            }
        }
    }
}
