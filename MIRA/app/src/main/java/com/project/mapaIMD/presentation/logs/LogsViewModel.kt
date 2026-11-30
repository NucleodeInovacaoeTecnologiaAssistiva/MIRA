package com.project.mapaIMD.presentation.logs

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.mapaIMD.data.database.AppDatabase
import com.project.mapaIMD.data.repository.LoggedScan
import com.project.mapaIMD.data.repository.ScanLogRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class LogsViewModel(repository: ScanLogRepository) : ViewModel() {
    val history: StateFlow<List<LoggedScan>> = repository.history.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(LogsViewModel::class.java))
                return LogsViewModel(ScanLogRepository(AppDatabase.get(context))) as T
            }
        }
    }
}
