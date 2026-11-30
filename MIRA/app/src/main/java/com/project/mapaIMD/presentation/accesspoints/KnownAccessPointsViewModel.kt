package com.project.mapaIMD.presentation.accesspoints

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.mapaIMD.data.database.AppDatabase
import com.project.mapaIMD.data.repository.KnownAccessPointRepository
import com.project.mapaIMD.data.repository.ScanLogRepository
import com.project.mapaIMD.domain.model.AccessPoint
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

data class AccessPointDraft(
    val bssid: String,
    val ssid: String,
    val xMeters: String,
    val yMeters: String,
    val frequencyMhz: String,
    val supportsRtt: Boolean?,
)

enum class AccessPointFormError {
    BSSID,
    DUPLICATE_BSSID,
    DUPLICATE_COORDINATES,
    X,
    Y,
    FREQUENCY,
    DATABASE,
}

class KnownAccessPointsViewModel(
    private val repository: KnownAccessPointRepository,
    logs: ScanLogRepository,
) : ViewModel() {
    val availableAccessPoints = logs.availableAccessPoints.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )
    val accessPoints: StateFlow<List<AccessPoint>> = repository.accessPoints.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    suspend fun save(draft: AccessPointDraft, editingBssid: String?): AccessPointFormError? {
        val bssid = draft.bssid.trim().uppercase()
        if (!BSSID_PATTERN.matches(bssid)) return AccessPointFormError.BSSID

        val x = draft.xMeters.trim().replace(',', '.').toDoubleOrNull()
        if (x == null || !x.isFinite()) return AccessPointFormError.X
        val y = draft.yMeters.trim().replace(',', '.').toDoubleOrNull()
        if (y == null || !y.isFinite()) return AccessPointFormError.Y

        val frequency = draft.frequencyMhz.trim().takeIf(String::isNotEmpty)?.toIntOrNull()
        if (draft.frequencyMhz.isNotBlank() && (frequency == null || frequency <= 0)) {
            return AccessPointFormError.FREQUENCY
        }

        return try {
            if (editingBssid == null && repository.exists(bssid)) {
                return AccessPointFormError.DUPLICATE_BSSID
            }
            if (repository.coordinatesUsedByAnother(x, y, bssid)) {
                return AccessPointFormError.DUPLICATE_COORDINATES
            }
            repository.save(
                AccessPoint(
                    bssid = bssid,
                    ssid = draft.ssid.trim().takeIf(String::isNotEmpty),
                    xMeters = x,
                    yMeters = y,
                    frequencyMhz = frequency,
                    supportsRtt = draft.supportsRtt,
                ),
            )
            null
        } catch (error: Exception) {
            AccessPointFormError.DATABASE
        }
    }

    suspend fun delete(bssid: String): Boolean = try {
        repository.delete(bssid)
        true
    } catch (error: Exception) {
        false
    }

    companion object {
        private val BSSID_PATTERN = Regex("(?:[0-9A-F]{2}:){5}[0-9A-F]{2}")

        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(KnownAccessPointsViewModel::class.java))
                val database = AppDatabase.get(context)
                return KnownAccessPointsViewModel(
                    KnownAccessPointRepository(database.knownAccessPointDao()),
                    ScanLogRepository(database),
                ) as T
            }
        }
    }
}
