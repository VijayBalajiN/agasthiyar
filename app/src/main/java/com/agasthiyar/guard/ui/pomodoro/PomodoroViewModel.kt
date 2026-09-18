package com.agasthiyar.guard.ui.pomodoro

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agasthiyar.guard.AgasthiyarApplication
import com.agasthiyar.guard.pomodoro.PomodoroTimerService
import com.agasthiyar.guard.pomodoro.PomodoroUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {
    private val app get() = getApplication<AgasthiyarApplication>()

    val uiState: StateFlow<PomodoroUiState> = app.pomodoroController.state

    private fun sendAction(action: String) {
        val intent = Intent(app, PomodoroTimerService::class.java).setAction(action)
        ContextCompat.startForegroundService(app, intent)
    }

    fun start() = sendAction(PomodoroTimerService.ACTION_START)
    fun pause() = sendAction(PomodoroTimerService.ACTION_PAUSE)
    fun resume() = sendAction(PomodoroTimerService.ACTION_RESUME)
    fun skip() = sendAction(PomodoroTimerService.ACTION_SKIP)
    fun stop() = sendAction(PomodoroTimerService.ACTION_STOP)

    fun setWorkMinutes(value: Int) {
        viewModelScope.launch { app.settingsStore.setPomodoroWorkMinutes(value) }
    }

    fun setShortBreakMinutes(value: Int) {
        viewModelScope.launch { app.settingsStore.setPomodoroShortBreakMinutes(value) }
    }

    fun setLongBreakMinutes(value: Int) {
        viewModelScope.launch { app.settingsStore.setPomodoroLongBreakMinutes(value) }
    }

    fun setSessionsBeforeLongBreak(value: Int) {
        viewModelScope.launch { app.settingsStore.setPomodoroSessionsBeforeLongBreak(value) }
    }
}
