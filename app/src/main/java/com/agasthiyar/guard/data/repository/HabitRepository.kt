package com.agasthiyar.guard.data.repository

import com.agasthiyar.guard.data.local.HabitCompletionEntity
import com.agasthiyar.guard.data.local.HabitDao
import com.agasthiyar.guard.data.local.HabitEntity
import kotlinx.coroutines.flow.Flow

class HabitRepository(private val dao: HabitDao) {
    fun observeHabits(): Flow<List<HabitEntity>> = dao.observeAll()
    fun observeCompletions(): Flow<List<HabitCompletionEntity>> = dao.observeAllCompletions()

    suspend fun addHabit(name: String) {
        dao.insert(HabitEntity(name = name, createdAt = System.currentTimeMillis()))
    }

    suspend fun deleteHabit(habit: HabitEntity) = dao.delete(habit)

    /** [date] is ISO-8601 "yyyy-MM-dd" ([java.time.LocalDate.toString]). */
    suspend fun setDone(habitId: Long, date: String, done: Boolean) {
        if (done) dao.setDone(habitId, date) else dao.setNotDone(habitId, date)
    }
}
