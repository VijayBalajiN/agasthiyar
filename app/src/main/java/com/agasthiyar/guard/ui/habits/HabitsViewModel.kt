package com.agasthiyar.guard.ui.habits

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agasthiyar.guard.AgasthiyarApplication
import com.agasthiyar.guard.data.local.HabitEntity
import com.agasthiyar.guard.habits.HabitStreak
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val STRIP_DAYS = 7

data class HabitUiState(
    val habit: HabitEntity,
    val doneToday: Boolean,
    val currentStreak: Int,
    /** Oldest to newest, always [STRIP_DAYS] long, ending today — for the small history row. */
    val recentDays: List<Boolean>,
)

data class HabitsUiState(val habits: List<HabitUiState> = emptyList())

class HabitsViewModel(application: Application) : AndroidViewModel(application) {
    private val app get() = getApplication<AgasthiyarApplication>()

    val uiState: StateFlow<HabitsUiState> = combine(
        app.habitRepository.observeHabits(),
        app.habitRepository.observeCompletions(),
    ) { habits, completions ->
        val today = LocalDate.now()
        val doneDatesByHabit = completions.groupBy({ it.habitId }, { LocalDate.parse(it.date) })
        HabitsUiState(
            habits = habits.map { habit ->
                val doneDates = doneDatesByHabit[habit.id]?.toSet() ?: emptySet()
                HabitUiState(
                    habit = habit,
                    doneToday = today in doneDates,
                    currentStreak = HabitStreak.currentStreak(doneDates, today),
                    recentDays = (STRIP_DAYS - 1 downTo 0).map { offset -> today.minusDays(offset.toLong()) in doneDates },
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HabitsUiState())

    fun addHabit(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { app.habitRepository.addHabit(trimmed) }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch { app.habitRepository.deleteHabit(habit) }
    }

    fun toggleToday(habit: HabitEntity, done: Boolean) {
        viewModelScope.launch { app.habitRepository.setDone(habit.id, LocalDate.now().toString(), done) }
    }
}
