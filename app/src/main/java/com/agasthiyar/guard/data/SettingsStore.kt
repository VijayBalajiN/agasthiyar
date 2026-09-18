package com.agasthiyar.guard.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.agasthiyar.guard.pomodoro.PomodoroPhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "agasthiyar_settings")

/** The scalar, app-wide settings from the spec that don't belong in a Room table. */
class SettingsStore(private val context: Context) {

    private object Keys {
        val STREAK = intPreferencesKey("streak")
        val BEDTIME_CUTOFF = stringPreferencesKey("bedtime_cutoff") // "HH:mm"
        val WAKE_TIME = stringPreferencesKey("wake_time") // "HH:mm"
        val CLASS_LOCK_ENABLED = booleanPreferencesKey("class_lock_enabled")
        val CLASS_SILENCE_ENABLED = booleanPreferencesKey("class_silence_enabled")
        val PROTECT_UNINSTALL_ENABLED = booleanPreferencesKey("protect_uninstall_enabled")
        val UNINSTALL_COOLDOWN_REQUESTED_AT = androidx.datastore.preferences.core.longPreferencesKey(
            "uninstall_cooldown_requested_at",
        )
        val BLOCKED_ATTEMPTS_DATE = stringPreferencesKey("blocked_attempts_date") // "yyyy-MM-dd"
        val BLOCKED_ATTEMPTS_COUNT = androidx.datastore.preferences.core.intPreferencesKey("blocked_attempts_count")
        val YOUTUBE_BLOCK_NON_SUBSCRIPTION_VIDEOS = booleanPreferencesKey("youtube_block_non_subscription_videos")

        val POMODORO_WORK_MINUTES = intPreferencesKey("pomodoro_work_minutes")
        val POMODORO_SHORT_BREAK_MINUTES = intPreferencesKey("pomodoro_short_break_minutes")
        val POMODORO_LONG_BREAK_MINUTES = intPreferencesKey("pomodoro_long_break_minutes")
        val POMODORO_SESSIONS_BEFORE_LONG_BREAK = intPreferencesKey("pomodoro_sessions_before_long_break")
        val POMODORO_PHASE = stringPreferencesKey("pomodoro_phase") // PomodoroPhase.name
        val POMODORO_PHASE_END_AT = androidx.datastore.preferences.core.longPreferencesKey("pomodoro_phase_end_at")
        val POMODORO_REMAINING_MILLIS_WHEN_PAUSED = androidx.datastore.preferences.core.longPreferencesKey(
            "pomodoro_remaining_millis_when_paused",
        )
        val POMODORO_RUNNING = booleanPreferencesKey("pomodoro_running")
        val POMODORO_SESSIONS_DATE = stringPreferencesKey("pomodoro_sessions_date") // "yyyy-MM-dd"
        val POMODORO_SESSIONS_COMPLETED = intPreferencesKey("pomodoro_sessions_completed")
    }

    val streak: Flow<Int> = context.dataStore.data.map { it[Keys.STREAK] ?: 0 }
    suspend fun setStreak(value: Int) {
        context.dataStore.edit { it[Keys.STREAK] = value }
    }

    val bedtimeCutoff: Flow<String> = context.dataStore.data.map { it[Keys.BEDTIME_CUTOFF] ?: "23:00" }
    suspend fun setBedtimeCutoff(value: String) {
        context.dataStore.edit { it[Keys.BEDTIME_CUTOFF] = value }
    }

    /**
     * Not in the original spec — the prototype only asked for a bedtime cutoff, with no
     * explicit "until when" for the overnight window. A wake time is added here so the
     * sleep-lock window has a defined end; defaults to 7:00 AM, editable in Schedule.
     */
    val wakeTime: Flow<String> = context.dataStore.data.map { it[Keys.WAKE_TIME] ?: "07:00" }
    suspend fun setWakeTime(value: String) {
        context.dataStore.edit { it[Keys.WAKE_TIME] = value }
    }

    val classLockEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.CLASS_LOCK_ENABLED] ?: true }
    suspend fun setClassLockEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.CLASS_LOCK_ENABLED] = value }
    }

    val classSilenceEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.CLASS_SILENCE_ENABLED] ?: true }
    suspend fun setClassSilenceEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.CLASS_SILENCE_ENABLED] = value }
    }

    val protectUninstallEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.PROTECT_UNINSTALL_ENABLED] ?: true }
    suspend fun setProtectUninstallEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.PROTECT_UNINSTALL_ENABLED] = value }
    }

    /** null = no active removal request. Section 6's "not one tap" uninstall cooldown. */
    val uninstallCooldownRequestedAt: Flow<Long?> =
        context.dataStore.data.map { it[Keys.UNINSTALL_COOLDOWN_REQUESTED_AT] }
    suspend fun setUninstallCooldownRequestedAt(value: Long?) {
        context.dataStore.edit {
            if (value == null) it.remove(Keys.UNINSTALL_COOLDOWN_REQUESTED_AT) else it[Keys.UNINSTALL_COOLDOWN_REQUESTED_AT] = value
        }
    }

    val blockedAttemptsToday: Flow<Int> = context.dataStore.data.map {
        if (it[Keys.BLOCKED_ATTEMPTS_DATE] == todayString()) it[Keys.BLOCKED_ATTEMPTS_COUNT] ?: 0 else 0
    }

    /** Section 3's "Blocked attempts" stat — every time the Blocked screen is shown, not just overrides. */
    suspend fun recordBlockedAttempt() {
        context.dataStore.edit {
            val today = todayString()
            val current = if (it[Keys.BLOCKED_ATTEMPTS_DATE] == today) it[Keys.BLOCKED_ATTEMPTS_COUNT] ?: 0 else 0
            it[Keys.BLOCKED_ATTEMPTS_DATE] = today
            it[Keys.BLOCKED_ATTEMPTS_COUNT] = current + 1
        }
    }

    /**
     * Section 1 extension: even from the allowed Subscriptions tab, opening a video exposes
     * recommendations/related-sidebar/autoplay-next — all different paths to a video that
     * wasn't reached via Subscriptions. This closes that loophole (see
     * `restricted/RestrictedNavPolicy.kt`'s `YoutubeNavPolicy` for how it's enforced).
     */
    val youtubeBlockNonSubscriptionVideos: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.YOUTUBE_BLOCK_NON_SUBSCRIPTION_VIDEOS] ?: true }
    suspend fun setYoutubeBlockNonSubscriptionVideos(value: Boolean) {
        context.dataStore.edit { it[Keys.YOUTUBE_BLOCK_NON_SUBSCRIPTION_VIDEOS] = value }
    }

    val pomodoroWorkMinutes: Flow<Int> = context.dataStore.data.map { it[Keys.POMODORO_WORK_MINUTES] ?: 25 }
    suspend fun setPomodoroWorkMinutes(value: Int) {
        context.dataStore.edit { it[Keys.POMODORO_WORK_MINUTES] = value }
    }

    val pomodoroShortBreakMinutes: Flow<Int> =
        context.dataStore.data.map { it[Keys.POMODORO_SHORT_BREAK_MINUTES] ?: 5 }
    suspend fun setPomodoroShortBreakMinutes(value: Int) {
        context.dataStore.edit { it[Keys.POMODORO_SHORT_BREAK_MINUTES] = value }
    }

    val pomodoroLongBreakMinutes: Flow<Int> =
        context.dataStore.data.map { it[Keys.POMODORO_LONG_BREAK_MINUTES] ?: 15 }
    suspend fun setPomodoroLongBreakMinutes(value: Int) {
        context.dataStore.edit { it[Keys.POMODORO_LONG_BREAK_MINUTES] = value }
    }

    val pomodoroSessionsBeforeLongBreak: Flow<Int> =
        context.dataStore.data.map { it[Keys.POMODORO_SESSIONS_BEFORE_LONG_BREAK] ?: 4 }
    suspend fun setPomodoroSessionsBeforeLongBreak(value: Int) {
        context.dataStore.edit { it[Keys.POMODORO_SESSIONS_BEFORE_LONG_BREAK] = value }
    }

    val pomodoroPhase: Flow<PomodoroPhase> = context.dataStore.data.map {
        it[Keys.POMODORO_PHASE]?.let { name -> runCatching { PomodoroPhase.valueOf(name) }.getOrNull() }
            ?: PomodoroPhase.WORK
    }

    /**
     * [phaseEndAt] is an absolute epoch-millis timestamp rather than a stored duration, so a
     * running timer's remaining time survives the app process dying — it's recomputed from
     * "now" on restart instead of depending on a coroutine having kept ticking the whole time.
     * Null while paused or idle; [remainingMillisWhenPaused] holds the frozen value instead.
     */
    val pomodoroPhaseEndAt: Flow<Long?> = context.dataStore.data.map { it[Keys.POMODORO_PHASE_END_AT] }
    val pomodoroRemainingMillisWhenPaused: Flow<Long?> =
        context.dataStore.data.map { it[Keys.POMODORO_REMAINING_MILLIS_WHEN_PAUSED] }
    val pomodoroRunning: Flow<Boolean> = context.dataStore.data.map { it[Keys.POMODORO_RUNNING] ?: false }

    suspend fun setPomodoroRunState(
        phase: PomodoroPhase,
        phaseEndAt: Long?,
        remainingMillisWhenPaused: Long?,
        running: Boolean,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.POMODORO_PHASE] = phase.name
            prefs[Keys.POMODORO_RUNNING] = running
            if (phaseEndAt == null) prefs.remove(Keys.POMODORO_PHASE_END_AT) else prefs[Keys.POMODORO_PHASE_END_AT] = phaseEndAt
            if (remainingMillisWhenPaused == null) {
                prefs.remove(Keys.POMODORO_REMAINING_MILLIS_WHEN_PAUSED)
            } else {
                prefs[Keys.POMODORO_REMAINING_MILLIS_WHEN_PAUSED] = remainingMillisWhenPaused
            }
        }
    }

    val pomodoroSessionsCompletedToday: Flow<Int> = context.dataStore.data.map {
        if (it[Keys.POMODORO_SESSIONS_DATE] == todayString()) it[Keys.POMODORO_SESSIONS_COMPLETED] ?: 0 else 0
    }

    /** Called each time a WORK phase runs to completion (not on break completion). */
    suspend fun recordPomodoroSessionCompleted() {
        context.dataStore.edit {
            val today = todayString()
            val current = if (it[Keys.POMODORO_SESSIONS_DATE] == today) it[Keys.POMODORO_SESSIONS_COMPLETED] ?: 0 else 0
            it[Keys.POMODORO_SESSIONS_DATE] = today
            it[Keys.POMODORO_SESSIONS_COMPLETED] = current + 1
        }
    }

    private fun todayString(): String {
        val cal = java.util.Calendar.getInstance()
        return "%04d-%02d-%02d".format(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH),
        )
    }
}
