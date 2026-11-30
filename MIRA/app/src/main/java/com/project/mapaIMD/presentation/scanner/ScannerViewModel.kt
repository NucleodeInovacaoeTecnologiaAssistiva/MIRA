package com.project.mapaIMD.presentation.scanner

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.mapaIMD.data.wifi.AndroidWifiPrerequisites
import com.project.mapaIMD.data.wifi.AndroidWifiScanner
import com.project.mapaIMD.data.wifi.WifiPrerequisites
import com.project.mapaIMD.data.wifi.WifiScanStatus
import com.project.mapaIMD.data.wifi.WifiScanner
import com.project.mapaIMD.data.database.AppDatabase
import com.project.mapaIMD.data.repository.ScanLogRepository
import com.project.mapaIMD.domain.model.WifiMeasurement
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ScannerPhase {
    IDLE,
    NEEDS_PERMISSION,
    WIFI_OFF,
    LOCATION_OFF,
    SCANNING,
    RESULTS,
    EMPTY,
    ERROR,
}

enum class ScanNotice {
    FRESH,
    OLD_RESULTS,
    REQUEST_REJECTED,
    TIMED_OUT,
    WAIT_BEFORE_RETRY,
    FAILED,
}

data class ScannerUiState(
    val phase: ScannerPhase = ScannerPhase.IDLE,
    val measurements: List<WifiMeasurement> = emptyList(),
    val rttSupportedByDevice: Boolean = false,
    val notice: ScanNotice? = null,
    val logSaveFailed: Boolean = false,
)

class ScannerViewModel(
    private val scanner: WifiScanner,
    private val prerequisites: WifiPrerequisites,
    private val logs: ScanLogRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ScannerUiState())
    val state: StateFlow<ScannerUiState> = mutableState.asStateFlow()

    private var lastScanRequestElapsedMillis: Long? = null

    fun refreshPrerequisites() {
        val phase = when {
            !prerequisites.hasScanPermission() -> ScannerPhase.NEEDS_PERMISSION
            !prerequisites.isWifiEnabled() -> ScannerPhase.WIFI_OFF
            !prerequisites.isLocationEnabled() -> ScannerPhase.LOCATION_OFF
            mutableState.value.phase == ScannerPhase.SCANNING -> ScannerPhase.SCANNING
            mutableState.value.measurements.isNotEmpty() -> ScannerPhase.RESULTS
            else -> ScannerPhase.IDLE
        }
        mutableState.update {
            it.copy(phase = phase, rttSupportedByDevice = prerequisites.isRttSupported())
        }
    }

    fun scan() {
        refreshPrerequisites()
        val current = mutableState.value
        if (current.phase == ScannerPhase.SCANNING || current.phase == ScannerPhase.NEEDS_PERMISSION ||
            current.phase == ScannerPhase.WIFI_OFF || current.phase == ScannerPhase.LOCATION_OFF
        ) return

        val now = SystemClock.elapsedRealtime()
        if (lastScanRequestElapsedMillis?.let { now - it < MIN_SCAN_INTERVAL_MS } == true) {
            mutableState.update { it.copy(notice = ScanNotice.WAIT_BEFORE_RETRY) }
            return
        }

        lastScanRequestElapsedMillis = now
        val startedAtEpochMillis = System.currentTimeMillis()
        mutableState.update { it.copy(phase = ScannerPhase.SCANNING, notice = null, logSaveFailed = false) }
        viewModelScope.launch {
            val batch = try {
                scanner.scan()
            } catch (error: CancellationException) {
                throw error
            } catch (error: SecurityException) {
                mutableState.update { it.copy(phase = ScannerPhase.NEEDS_PERMISSION, notice = null) }
                recordFailure(startedAtEpochMillis, "PERMISSION_REVOKED")
                return@launch
            } catch (error: Exception) {
                mutableState.update { it.copy(phase = ScannerPhase.ERROR, notice = ScanNotice.FAILED) }
                recordFailure(startedAtEpochMillis, "ERROR")
                return@launch
            }

            val notice = when (batch.status) {
                WifiScanStatus.UPDATED -> ScanNotice.FRESH
                WifiScanStatus.RESULTS_NOT_UPDATED -> ScanNotice.OLD_RESULTS
                WifiScanStatus.REQUEST_REJECTED -> ScanNotice.REQUEST_REJECTED
                WifiScanStatus.TIMED_OUT -> ScanNotice.TIMED_OUT
            }
            mutableState.update {
                it.copy(
                    phase = if (batch.measurements.isEmpty()) ScannerPhase.EMPTY else ScannerPhase.RESULTS,
                    measurements = batch.measurements,
                    notice = notice,
                )
            }
            try {
                logs.record(batch, startedAtEpochMillis)
            } catch (error: Exception) {
                mutableState.update { it.copy(logSaveFailed = true) }
            }
        }
    }

    private suspend fun recordFailure(startedAtEpochMillis: Long, status: String) {
        try {
            logs.recordFailure(startedAtEpochMillis, status)
        } catch (error: Exception) {
            mutableState.update { it.copy(logSaveFailed = true) }
        }
    }

    companion object {
        private const val MIN_SCAN_INTERVAL_MS = 30_000L

        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(ScannerViewModel::class.java))
                return ScannerViewModel(
                    AndroidWifiScanner(context),
                    AndroidWifiPrerequisites(context),
                    ScanLogRepository(AppDatabase.get(context)),
                ) as T
            }
        }
    }
}
