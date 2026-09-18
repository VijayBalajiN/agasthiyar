package com.agasthiyar.guard.data.repository

import com.agasthiyar.guard.data.local.ClassScheduleEntity

/** [dayOfWeek] follows [java.util.Calendar.DAY_OF_WEEK]: Sunday=1 .. Saturday=7. */
fun isWithinClassWindow(schedule: List<ClassScheduleEntity>, dayOfWeek: Int, nowMinuteOfDay: Int): Boolean =
    schedule.any { it.dayOfWeek == dayOfWeek && nowMinuteOfDay in it.startMinuteOfDay until it.endMinuteOfDay }
