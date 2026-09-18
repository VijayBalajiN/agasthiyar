package com.agasthiyar.guard.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agasthiyar.guard.AgasthiyarApplication
import com.agasthiyar.guard.data.local.AppMode
import com.agasthiyar.guard.data.local.TrackedAppEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val flaggedApps: List<TrackedAppEntity> = emptyList(),
    val screenTimeMillisToday: Long = 0,
    val unlocksToday: Int = 0,
    val blockedAttemptsToday: Int = 0,
    val streak: Int = 0,
    val pomodoroSessionsToday: Int = 0,
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val app get() = getApplication<AgasthiyarApplication>()

    private val _usageStats = MutableStateFlow(Pair(0L, 0))

    val uiState: StateFlow<DashboardUiState> = combine(
        app.appRulesRepository.observeAll(),
        app.overrideRepository.streak,
        app.settingsStore.blockedAttemptsToday,
        app.settingsStore.pomodoroSessionsCompletedToday,
        _usageStats,
    ) { apps, streak, blockedAttempts, pomodoroSessions, usageStats ->
        DashboardUiState(
            flaggedApps = apps,
            screenTimeMillisToday = usageStats.first,
            unlocksToday = usageStats.second,
            blockedAttemptsToday = blockedAttempts,
            streak = streak,
            pomodoroSessionsToday = pomodoroSessions,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    init {
        refreshUsageStats()
    }

    fun refreshUsageStats() {
        viewModelScope.launch {
            val trackedPackages = app.appRulesRepository.observeAll().first()
                .filter { it.mode != AppMode.OFF }
                .map { it.packageName }
                .toSet()
            val screenTime = app.usageStatsRepository.screenTimeMillisToday(trackedPackages)
            val unlocks = app.usageStatsRepository.unlocksToday()
            _usageStats.value = Pair(screenTime, unlocks)
        }
    }
}
