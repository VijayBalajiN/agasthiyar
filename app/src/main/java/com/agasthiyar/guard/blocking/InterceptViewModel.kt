package com.agasthiyar.guard.blocking

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.agasthiyar.guard.AgasthiyarApplication
import com.agasthiyar.guard.data.remote.ClaudeReasonJudge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

const val OVERRIDE_DELAY_SECONDS = 300
const val MIN_REASON_LENGTH = 20
private const val UNLOCK_DURATION_MILLIS = 5 * 60 * 1000L

sealed interface InterceptStep {
    data object Blocked : InterceptStep
    data class Delay(val secondsLeft: Int) : InterceptStep
    data class Reason(val checking: Boolean, val rejection: String?) : InterceptStep
    data object Unlocked : InterceptStep
}

class InterceptViewModel(
    application: Application,
    private val packageName: String,
    private val appName: String,
) : AndroidViewModel(application) {
    private val app get() = getApplication<AgasthiyarApplication>()

    private val _step = MutableStateFlow<InterceptStep>(InterceptStep.Blocked)
    val step: StateFlow<InterceptStep> = _step

    private var delayJob: Job? = null

    init {
        viewModelScope.launch { app.settingsStore.recordBlockedAttempt() }
    }

    fun startOverride() {
        delayJob?.cancel()
        delayJob = viewModelScope.launch {
            for (secondsLeft in OVERRIDE_DELAY_SECONDS downTo 1) {
                _step.value = InterceptStep.Delay(secondsLeft)
                delay(1000)
            }
            _step.value = InterceptStep.Reason(checking = false, rejection = null)
        }
    }

    fun confirmReason(reason: String) {
        val trimmed = reason.trim()
        if (trimmed.length < MIN_REASON_LENGTH) return

        viewModelScope.launch {
            _step.value = InterceptStep.Reason(checking = true, rejection = null)
            val apiKey = app.apiKeyStore.getApiKey()
            val verdict = ClaudeReasonJudge.judge(trimmed, appName, apiKey)

            if (!verdict.valid) {
                _step.value = InterceptStep.Reason(
                    checking = false,
                    rejection = verdict.feedback.ifBlank { "That doesn't read like a real reason yet." },
                )
                return@launch
            }

            app.blockEngine.grantTemporaryUnlock(packageName, UNLOCK_DURATION_MILLIS)
            app.overrideRepository.recordOverride(packageName, appName, trimmed)
            _step.value = InterceptStep.Unlocked
        }
    }
}

class InterceptViewModelFactory(
    private val application: Application,
    private val packageName: String,
    private val appName: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        InterceptViewModel(application, packageName, appName) as T
}
