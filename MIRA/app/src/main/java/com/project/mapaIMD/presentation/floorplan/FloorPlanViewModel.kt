package com.project.mapaIMD.presentation.floorplan

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.mapaIMD.data.database.AppDatabase
import com.project.mapaIMD.data.repository.FloorPlanRepository
import com.project.mapaIMD.data.repository.KnownAccessPointRepository
import com.project.mapaIMD.domain.model.FloorElementKind
import com.project.mapaIMD.domain.model.PlanePoint
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class FloorPlanViewModel(
    private val repository: FloorPlanRepository,
    knownAccessPoints: KnownAccessPointRepository,
) : ViewModel() {
    val segments = repository.segments.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val extentMeters = repository.extentMeters.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 10)
    val accessPoints = knownAccessPoints.accessPoints.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun add(kind: FloorElementKind, start: PlanePoint, end: PlanePoint): Boolean = try {
        repository.add(kind, start, end)
        true
    } catch (_: Exception) {
        false
    }

    suspend fun setExtent(meters: Int): Boolean = try {
        repository.setExtent(meters)
        true
    } catch (_: Exception) {
        false
    }

    suspend fun undo(): Boolean = try {
        repository.undo()
        true
    } catch (_: Exception) {
        false
    }

    suspend fun delete(id: Long): Boolean = try {
        repository.delete(id)
        true
    } catch (_: Exception) {
        false
    }

    suspend fun clearPlan(): Boolean = try {
        repository.clear()
        true
    } catch (_: Exception) {
        false
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(FloorPlanViewModel::class.java))
                val database = AppDatabase.get(context)
                return FloorPlanViewModel(
                    FloorPlanRepository(database.floorPlanDao()),
                    KnownAccessPointRepository(database.knownAccessPointDao()),
                ) as T
            }
        }
    }
}
