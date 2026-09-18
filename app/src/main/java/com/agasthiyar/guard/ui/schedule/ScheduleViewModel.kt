package com.agasthiyar.guard.ui.schedule

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agasthiyar.guard.AgasthiyarApplication
import com.agasthiyar.guard.data.local.ClassScheduleEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScheduleUiState(
    val bedtimeCutoff: String = "23:00",
    val wakeTime: String = "07:00",
    val classLockEnabled: Boolean = true,
    val classSilenceEnabled: Boolean = true,
    val classSchedule: List<ClassScheduleEntity> = emptyList(),
)

class ScheduleViewModel(application: Application) : AndroidViewModel(application) {
    private val app get() = getApplication<AgasthiyarApplication>()
    private val schedule get() = app.scheduleRepository

    val uiState: StateFlow<ScheduleUiState> = combine(
        schedule.bedtimeCutoff,
        schedule.wakeTime,
        schedule.classLockEnabled,
        schedule.classSilenceEnabled,
        schedule.observeClassSchedule(),
    ) { bedtime, wake, classLock, classSilence, classSchedule ->
        ScheduleUiState(bedtime, wake, classLock, classSilence, classSchedule)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ScheduleUiState())

    fun setBedtimeCutoff(value: String) {
        viewModelScope.launch { schedule.setBedtimeCutoff(value) }
    }

    fun setWakeTime(value: String) {
        viewModelScope.launch { schedule.setWakeTime(value) }
    }

    fun setClassLockEnabled(value: Boolean) {
        viewModelScope.launch { schedule.setClassLockEnabled(value) }
    }

    fun setClassSilenceEnabled(value: Boolean) {
        viewModelScope.launch { schedule.setClassSilenceEnabled(value) }
    }

    fun addClassEntry(dayOfWeek: Int, startMinuteOfDay: Int, endMinuteOfDay: Int, className: String) {
        viewModelScope.launch {
            schedule.addClassEntry(
                ClassScheduleEntity(
                    dayOfWeek = dayOfWeek,
                    startMinuteOfDay = startMinuteOfDay,
                    endMinuteOfDay = endMinuteOfDay,
                    className = className,
                ),
            )
        }
    }

    fun removeClassEntry(entry: ClassScheduleEntity) {
        viewModelScope.launch { schedule.removeClassEntry(entry) }
    }
}
