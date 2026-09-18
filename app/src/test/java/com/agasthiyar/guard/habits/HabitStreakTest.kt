package com.agasthiyar.guard.habits

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HabitStreakTest {
    private val today = LocalDate.of(2026, 9, 16)

    @Test
    fun `zero when nothing done`() {
        assertEquals(0, HabitStreak.currentStreak(emptySet(), today))
    }

    @Test
    fun `counts today when already marked`() {
        assertEquals(1, HabitStreak.currentStreak(setOf(today), today))
    }

    @Test
    fun `not having done today yet does not break a streak still in progress`() {
        val doneDates = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(3))
        assertEquals(3, HabitStreak.currentStreak(doneDates, today))
    }

    @Test
    fun `a gap zeroes the streak`() {
        val doneDates = setOf(today.minusDays(2), today.minusDays(3)) // yesterday missing
        assertEquals(0, HabitStreak.currentStreak(doneDates, today))
    }

    @Test
    fun `consecutive run including today counts every day`() {
        val doneDates = setOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(3))
        assertEquals(4, HabitStreak.currentStreak(doneDates, today))
    }

    @Test
    fun `an old isolated date far in the past does not count`() {
        val doneDates = setOf(today.minusDays(30))
        assertEquals(0, HabitStreak.currentStreak(doneDates, today))
    }
}
