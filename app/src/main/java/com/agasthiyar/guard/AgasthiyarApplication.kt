package com.agasthiyar.guard

import android.app.Application
import com.agasthiyar.guard.blocking.BlockEngine
import com.agasthiyar.guard.data.SecureApiKeyStore
import com.agasthiyar.guard.data.SettingsStore
import com.agasthiyar.guard.data.local.AgasthiyarDatabase
import com.agasthiyar.guard.data.repository.AppRulesRepository
import com.agasthiyar.guard.data.repository.HabitRepository
import com.agasthiyar.guard.data.repository.OverrideRepository
import com.agasthiyar.guard.data.repository.ScheduleRepository
import com.agasthiyar.guard.data.repository.UsageStatsRepository
import com.agasthiyar.guard.pomodoro.PomodoroController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manual service locator instead of a DI framework — the app is small enough that Hilt's
 * setup cost isn't earning its keep yet. Revisit if/when the dependency graph grows past
 * "a handful of singletons everything reads."
 */
class AgasthiyarApplication : Application() {
    private val database by lazy { AgasthiyarDatabase.getInstance(this) }
    val settingsStore by lazy { SettingsStore(this) }
    val apiKeyStore by lazy { SecureApiKeyStore(this) }

    val appRulesRepository by lazy { AppRulesRepository(database.trackedAppDao()) }
    val overrideRepository by lazy { OverrideRepository(database.overrideHistoryDao(), settingsStore) }
    val scheduleRepository by lazy { ScheduleRepository(database.classScheduleDao(), settingsStore) }
    val habitRepository by lazy { HabitRepository(database.habitDao()) }
    val usageStatsRepository by lazy { UsageStatsRepository(this) }
    val blockEngine by lazy { BlockEngine(appRulesRepository, scheduleRepository) }
    val pomodoroController by lazy { PomodoroController(this, settingsStore) }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch { appRulesRepository.seedDefaultsIfEmpty() }
    }
}
