package com.agasthiyar.guard.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A simple yes/no daily habit the user wants to track (e.g. "Read a chapter", "No YouTube") —
 * TickTick-style: no target count or quantity, just "did I do this today". [createdAt] orders
 * the list (oldest first) since Room's insert order isn't otherwise stable.
 */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)
