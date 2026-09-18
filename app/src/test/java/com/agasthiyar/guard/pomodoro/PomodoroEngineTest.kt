package com.agasthiyar.guard.pomodoro

import org.junit.Assert.assertEquals
import org.junit.Test

class PomodoroEngineTest {
    private val config = PomodoroConfig(
        workMinutes = 25,
        shortBreakMinutes = 5,
        longBreakMinutes = 15,
        sessionsBeforeLongBreak = 4,
    )

    @Test
    fun `durations convert minutes to millis`() {
        assertEquals(25 * 60_000L, PomodoroEngine.durationMillis(PomodoroPhase.WORK, config))
        assertEquals(5 * 60_000L, PomodoroEngine.durationMillis(PomodoroPhase.SHORT_BREAK, config))
        assertEquals(15 * 60_000L, PomodoroEngine.durationMillis(PomodoroPhase.LONG_BREAK, config))
    }

    @Test
    fun `work is followed by a short break for the first few sessions`() {
        assertEquals(PomodoroPhase.SHORT_BREAK, PomodoroEngine.nextPhase(PomodoroPhase.WORK, completedWorkSessions = 1, config))
        assertEquals(PomodoroPhase.SHORT_BREAK, PomodoroEngine.nextPhase(PomodoroPhase.WORK, completedWorkSessions = 2, config))
        assertEquals(PomodoroPhase.SHORT_BREAK, PomodoroEngine.nextPhase(PomodoroPhase.WORK, completedWorkSessions = 3, config))
    }

    @Test
    fun `work is followed by a long break every sessionsBeforeLongBreak sessions`() {
        assertEquals(PomodoroPhase.LONG_BREAK, PomodoroEngine.nextPhase(PomodoroPhase.WORK, completedWorkSessions = 4, config))
        assertEquals(PomodoroPhase.LONG_BREAK, PomodoroEngine.nextPhase(PomodoroPhase.WORK, completedWorkSessions = 8, config))
    }

    @Test
    fun `both break kinds are always followed by work`() {
        assertEquals(PomodoroPhase.WORK, PomodoroEngine.nextPhase(PomodoroPhase.SHORT_BREAK, completedWorkSessions = 1, config))
        assertEquals(PomodoroPhase.WORK, PomodoroEngine.nextPhase(PomodoroPhase.LONG_BREAK, completedWorkSessions = 4, config))
    }
}
