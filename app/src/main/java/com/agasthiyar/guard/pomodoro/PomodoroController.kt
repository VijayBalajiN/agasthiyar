package com.agasthiyar.guard.pomodoro

import android.content.Context
import com.agasthiyar.guard.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PomodoroUiState(
    val phase: PomodoroPhase = PomodoroPhase.WORK,
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val remainingMillis: Long = PomodoroConfig().workMinutes * 60_000L,
    val totalMillisForPhase: Long = PomodoroConfig().workMinutes * 60_000L,
    val sessionsCompletedToday: Int = 0,
    val config: PomodoroConfig = PomodoroConfig(),
    /** Absolute end time while running-and-unpaused; drives the tick loop. Not for UI display. */
    internal val phaseEndAt: Long? = null,
)

/**
 * Owns the actual Pomodoro timer state. Lives as a process-scoped singleton (created once by
 * `AgasthiyarApplication`, same pattern as the repositories) rather than inside a ViewModel, so
 * a session survives navigating away from the Pomodoro tab or the hosting Activity being
 * destroyed — only [PomodoroTimerService] dying (or the whole process being killed) actually
 * stops the countdown.
 *
 * Ticking is driven off an absolute end-timestamp persisted to [SettingsStore], not an
 * in-memory duration, so a session correctly "catches up" (fires the phase transition it
 * missed) if the process was killed and relaunched mid-phase — same reasoning as the
 * accessibility-service force-stop risk the project spec already accepts as a known,
 * unresolved limitation rather than something fully solved.
 */
class PomodoroController(context: Context, private val settingsStore: SettingsStore) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    private val _state = MutableStateFlow(PomodoroUiState())
    val state: StateFlow<PomodoroUiState> = _state

    private val config: StateFlow<PomodoroConfig> = combine(
        settingsStore.pomodoroWorkMinutes,
        settingsStore.pomodoroShortBreakMinutes,
        settingsStore.pomodoroLongBreakMinutes,
        settingsStore.pomodoroSessionsBeforeLongBreak,
    ) { work, short, long, sessions ->
        PomodoroConfig(work, short, long, sessions)
    }.stateIn(scope, SharingStarted.Eagerly, PomodoroConfig())

    init {
        scope.launch {
            config.collect { newConfig ->
                val s = _state.value
                _state.value = if (s.isActive) s.copy(config = newConfig) else idleState(newConfig)
            }
        }
        scope.launch {
            settingsStore.pomodoroSessionsCompletedToday.collect { count ->
                _state.value = _state.value.copy(sessionsCompletedToday = count)
            }
        }
        scope.launch { rehydrate() }
    }

    /** One-shot read of whatever run state was persisted before this process last died. */
    private suspend fun rehydrate() {
        if (!settingsStore.pomodoroRunning.first()) return

        val phase = settingsStore.pomodoroPhase.first()
        val endAt = settingsStore.pomodoroPhaseEndAt.first()
        val remainingWhenPaused = settingsStore.pomodoroRemainingMillisWhenPaused.first()
        val cfg = config.first()
        val isPaused = endAt == null

        _state.value = _state.value.copy(
            phase = phase,
            isActive = true,
            isPaused = isPaused,
            remainingMillis = if (isPaused) (remainingWhenPaused ?: 0L) else (endAt!! - now()).coerceAtLeast(0),
            totalMillisForPhase = PomodoroEngine.durationMillis(phase, cfg),
            config = cfg,
            phaseEndAt = endAt,
        )
        if (isPaused) return

        // The elapsed phase (or several, in principle) may already be over — e.g. the process
        // was killed for longer than the phase duration. Catch up immediately rather than
        // waiting for startTicking's first delay(1000) to notice.
        if (endAt!! - now() <= 0) {
            advancePhase()
        } else {
            // Re-arm the alarm on every rehydrate, not just in beginPhase() — if the process was
            // killed and relaunched mid-phase, whatever alarm was scheduled before is still
            // pending at the same time (AlarmManager alarms outlive the process, just not a
            // reboot), so this is normally a harmless re-schedule to the same instant. It's the
            // only way back for the one case where it isn't harmless: a device reboot clears all
            // alarms outright, and this is the first opportunity to notice and re-arm one.
            PomodoroAlarmScheduler.schedule(appContext, endAt)
            startTicking()
        }
    }

    fun start() {
        if (_state.value.isActive) return
        val cfg = config.value
        beginPhase(PomodoroPhase.WORK, cfg, sessionsCompletedToday = _state.value.sessionsCompletedToday)
    }

    fun pause() {
        val s = _state.value
        if (!s.isActive || s.isPaused) return
        tickJob?.cancel()
        PomodoroAlarmScheduler.cancel(appContext)
        _state.value = s.copy(isPaused = true, phaseEndAt = null)
        scope.launch { settingsStore.setPomodoroRunState(s.phase, phaseEndAt = null, remainingMillisWhenPaused = s.remainingMillis, running = true) }
    }

    fun resume() {
        val s = _state.value
        if (!s.isActive || !s.isPaused) return
        val endAt = now() + s.remainingMillis
        PomodoroAlarmScheduler.schedule(appContext, endAt)
        _state.value = s.copy(isPaused = false, phaseEndAt = endAt)
        scope.launch { settingsStore.setPomodoroRunState(s.phase, phaseEndAt = endAt, remainingMillisWhenPaused = null, running = true) }
        startTicking()
    }

    /** Manually advance to the next phase early, without waiting out the countdown. */
    fun skip() {
        if (!_state.value.isActive) return
        tickJob?.cancel()
        scope.launch { advancePhase() }
    }

    fun stop() {
        tickJob?.cancel()
        PomodoroAlarmScheduler.cancel(appContext)
        _state.value = idleState(config.value)
        scope.launch { settingsStore.setPomodoroRunState(PomodoroPhase.WORK, phaseEndAt = null, remainingMillisWhenPaused = null, running = false) }
    }

    private fun beginPhase(phase: PomodoroPhase, cfg: PomodoroConfig, sessionsCompletedToday: Int) {
        val duration = PomodoroEngine.durationMillis(phase, cfg)
        val endAt = now() + duration
        PomodoroAlarmScheduler.schedule(appContext, endAt)
        _state.value = PomodoroUiState(
            phase = phase,
            isActive = true,
            isPaused = false,
            remainingMillis = duration,
            totalMillisForPhase = duration,
            sessionsCompletedToday = sessionsCompletedToday,
            config = cfg,
            phaseEndAt = endAt,
        )
        scope.launch { settingsStore.setPomodoroRunState(phase, phaseEndAt = endAt, remainingMillisWhenPaused = null, running = true) }
        startTicking()
    }

    /** Advances past a just-finished phase; used both when the countdown naturally hits zero and for a manual [skip]. */
    private suspend fun advancePhase() {
        val s = _state.value
        val cfg = config.value
        var sessionsCompletedToday = s.sessionsCompletedToday
        if (s.phase == PomodoroPhase.WORK) {
            settingsStore.recordPomodoroSessionCompleted()
            sessionsCompletedToday += 1
        }
        val nextPhase = PomodoroEngine.nextPhase(s.phase, sessionsCompletedToday, cfg)
        beginPhase(nextPhase, cfg, sessionsCompletedToday)
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                delay(1000)
                val s = _state.value
                if (!s.isActive || s.isPaused) return@launch
                val endAt = s.phaseEndAt ?: return@launch
                val remaining = endAt - now()
                if (remaining <= 0) {
                    advancePhase()
                } else {
                    _state.value = s.copy(remainingMillis = remaining)
                }
            }
        }
    }

    private fun idleState(cfg: PomodoroConfig): PomodoroUiState {
        val duration = PomodoroEngine.durationMillis(PomodoroPhase.WORK, cfg)
        return PomodoroUiState(
            phase = PomodoroPhase.WORK,
            isActive = false,
            isPaused = false,
            remainingMillis = duration,
            totalMillisForPhase = duration,
            sessionsCompletedToday = _state.value.sessionsCompletedToday,
            config = cfg,
        )
    }

    private fun now() = System.currentTimeMillis()
}
