package com.agasthiyar.guard.data.repository

import com.agasthiyar.guard.data.SettingsStore
import com.agasthiyar.guard.data.local.ClassScheduleDao
import com.agasthiyar.guard.data.local.ClassScheduleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Calendar

class ScheduleRepository(
    private val classScheduleDao: ClassScheduleDao,
    private val settingsStore: SettingsStore,
) {
    fun observeClassSchedule(): Flow<List<ClassScheduleEntity>> = classScheduleDao.observeAll()

    suspend fun replaceClassSchedule(entries: List<ClassScheduleEntity>) {
        classScheduleDao.replaceAll(entries)
    }

    suspend fun addClassEntry(entry: ClassScheduleEntity) = classScheduleDao.insert(entry)
    suspend fun removeClassEntry(entry: ClassScheduleEntity) = classScheduleDao.delete(entry)

    val bedtimeCutoff: Flow<String> = settingsStore.bedtimeCutoff
    suspend fun setBedtimeCutoff(value: String) = settingsStore.setBedtimeCutoff(value)

    val wakeTime: Flow<String> = settingsStore.wakeTime
    suspend fun setWakeTime(value: String) = settingsStore.setWakeTime(value)

    val classLockEnabled: Flow<Boolean> = settingsStore.classLockEnabled
    suspend fun setClassLockEnabled(value: Boolean) = settingsStore.setClassLockEnabled(value)

    val classSilenceEnabled: Flow<Boolean> = settingsStore.classSilenceEnabled
    suspend fun setClassSilenceEnabled(value: Boolean) = settingsStore.setClassSilenceEnabled(value)

    /** Section 5: is a class in session right now, per the stored weekly schedule? */
    suspend fun isWithinClassWindowNow(): Boolean {
        if (!classLockEnabled.first()) return false
        val schedule = observeClassSchedule().first()
        val cal = Calendar.getInstance()
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return isWithinClassWindow(schedule, dayOfWeek, nowMinutes)
    }

    /** Section 4: is it currently between the bedtime cutoff and the wake time? */
    suspend fun isWithinSleepWindowNow(): Boolean {
        val bedtimeMinutes = parseMinuteOfDay(bedtimeCutoff.first())
        val wakeMinutes = parseMinuteOfDay(wakeTime.first())
        val nowMinutes = currentMinuteOfDay()

        return if (bedtimeMinutes <= wakeMinutes) {
            // Same-day window, e.g. bedtime 13:00 / wake 18:00 (unusual but valid input).
            nowMinutes in bedtimeMinutes until wakeMinutes
        } else {
            // The normal overnight case, e.g. bedtime 23:00 / wake 07:00.
            nowMinutes >= bedtimeMinutes || nowMinutes < wakeMinutes
        }
    }

    private fun currentMinuteOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private fun parseMinuteOfDay(hhmm: String): Int {
        val (h, m) = hhmm.split(":").map { it.toInt() }
        return h * 60 + m
    }
}
