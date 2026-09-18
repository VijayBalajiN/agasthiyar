package com.agasthiyar.guard.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One weekly recurring class window. [dayOfWeek] follows JS/Java `Calendar` convention
 * (Sun=1..Sat=7 for [java.util.Calendar], or Sun=0..Sat=6 if we standardize on that —
 * whichever this project's date utilities use; pick one and keep it consistent everywhere
 * a day-of-week int crosses a boundary). Start/end are minutes since midnight so windows
 * are simple integer range checks.
 */
@Entity(tableName = "class_schedule")
data class ClassScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val className: String,
)
