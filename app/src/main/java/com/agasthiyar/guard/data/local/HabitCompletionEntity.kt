package com.agasthiyar.guard.data.local

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * One tick mark: [habitId] was done on [date] (ISO-8601 "yyyy-MM-dd", matching
 * [java.time.LocalDate.toString]). A row's mere existence *is* "done" — there's no boolean
 * column, since an undone day just has no row (see [HabitDao.setDone]/[HabitDao.setNotDone]).
 */
@Entity(
    tableName = "habit_completions",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class HabitCompletionEntity(
    val habitId: Long,
    val date: String,
)
