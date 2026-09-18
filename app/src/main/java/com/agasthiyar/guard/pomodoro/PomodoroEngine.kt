package com.agasthiyar.guard.pomodoro

/** Durations in minutes for one Pomodoro configuration. */
data class PomodoroConfig(
    val workMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val sessionsBeforeLongBreak: Int = 4,
)

/**
 * Pure phase-sequencing logic, kept separate from the service/timer plumbing so the "what
 * comes next" rule is unit-testable without a real clock — same split as [LongUseTracker].
 */
object PomodoroEngine {
    fun durationMillis(phase: PomodoroPhase, config: PomodoroConfig): Long = when (phase) {
        PomodoroPhase.WORK -> config.workMinutes
        PomodoroPhase.SHORT_BREAK -> config.shortBreakMinutes
        PomodoroPhase.LONG_BREAK -> config.longBreakMinutes
    } * 60_000L

    /**
     * [completedWorkSessions] is the running total *including* the WORK session that just
     * finished (i.e. the count used to decide what follows it). A long break replaces the
     * short break once that total is a multiple of [PomodoroConfig.sessionsBeforeLongBreak].
     */
    fun nextPhase(current: PomodoroPhase, completedWorkSessions: Int, config: PomodoroConfig): PomodoroPhase =
        when (current) {
            PomodoroPhase.WORK ->
                if (completedWorkSessions > 0 && completedWorkSessions % config.sessionsBeforeLongBreak == 0) {
                    PomodoroPhase.LONG_BREAK
                } else {
                    PomodoroPhase.SHORT_BREAK
                }
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PomodoroPhase.WORK
        }
}
