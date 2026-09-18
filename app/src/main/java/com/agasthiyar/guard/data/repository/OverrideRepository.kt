package com.agasthiyar.guard.data.repository

import com.agasthiyar.guard.data.SettingsStore
import com.agasthiyar.guard.data.local.OverrideHistoryDao
import com.agasthiyar.guard.data.local.OverrideHistoryEntity
import kotlinx.coroutines.flow.Flow

class OverrideRepository(
    private val dao: OverrideHistoryDao,
    private val settingsStore: SettingsStore,
) {
    fun observeHistory(): Flow<List<OverrideHistoryEntity>> = dao.observeAll()

    val streak: Flow<Int> = settingsStore.streak

    /**
     * Section 2 step 5's original design reset the streak to 0 on every successful override,
     * regardless of how briefly the app was actually used afterward — asked to stop doing
     * that: "the blocker just breaks the streak even if i use it for like very less time,
     * dont do that". The delay + reason-check friction (the actual deterrent) stays exactly
     * as before via [ClaudeReasonJudge] and the 75s delay in `InterceptViewModel`; only the
     * streak consequence is removed. Still logs the attempt to history either way.
     */
    suspend fun recordOverride(packageName: String, appDisplayName: String, reason: String) {
        dao.insert(
            OverrideHistoryEntity(
                packageName = packageName,
                appDisplayName = appDisplayName,
                timestampMillis = System.currentTimeMillis(),
                reason = reason,
            ),
        )
    }
}
