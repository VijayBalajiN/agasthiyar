package com.agasthiyar.guard.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<HabitEntity>>

    @Insert
    suspend fun insert(habit: HabitEntity)

    @Delete
    suspend fun delete(habit: HabitEntity)

    /**
     * All ticks, for every habit — small enough (one row per habit per day it was done) not
     * to bother scoping this by date range; the repository/UI slice out what they need
     * (today's state, a recent-days strip, streak calculation).
     */
    @Query("SELECT * FROM habit_completions")
    fun observeAllCompletions(): Flow<List<HabitCompletionEntity>>

    @Query("INSERT OR IGNORE INTO habit_completions (habitId, date) VALUES (:habitId, :date)")
    suspend fun setDone(habitId: Long, date: String)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND date = :date")
    suspend fun setNotDone(habitId: Long, date: String)
}
