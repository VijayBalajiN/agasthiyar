package com.agasthiyar.guard.habits

import java.time.LocalDate

/** Pure streak math, kept separate from the DB/UI so it's unit-testable without a real clock. */
object HabitStreak {
    /**
     * Consecutive days done, counting back from [today]. Not having done [today] *yet* doesn't
     * by itself break an existing streak — the day just isn't counted until it's marked, so
     * counting starts from yesterday instead. Any other gap zeroes it.
     */
    fun currentStreak(doneDates: Set<LocalDate>, today: LocalDate): Int {
        var streak = 0
        var date = if (today in doneDates) today else today.minusDays(1)
        while (date in doneDates) {
            streak++
            date = date.minusDays(1)
        }
        return streak
    }
}
