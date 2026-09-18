package com.agasthiyar.guard.blocking

import com.agasthiyar.guard.data.local.AppMode
import com.agasthiyar.guard.data.repository.AppRulesRepository
import com.agasthiyar.guard.data.repository.ScheduleRepository
import java.util.concurrent.ConcurrentHashMap

/**
 * Resolves the mode that should actually be enforced for a foreground app right now:
 * the stored per-app rule, forced to BLOCK during the sleep window (Section 4) or a
 * class window (Section 5), with a temporary unlock from a successful override always
 * taking precedence over either.
 */
class BlockEngine(
    private val appRulesRepository: AppRulesRepository,
    private val scheduleRepository: ScheduleRepository,
) {
    private val temporaryUnlockExpiryMillis = ConcurrentHashMap<String, Long>()

    suspend fun getEffectiveMode(packageName: String): AppMode {
        if (isTemporarilyUnlocked(packageName)) return AppMode.OFF

        val entity = appRulesRepository.getEntity(packageName)
        val isFlaggedApp = entity != null
        if (isFlaggedApp && (scheduleRepository.isWithinSleepWindowNow() || scheduleRepository.isWithinClassWindowNow())) {
            return AppMode.BLOCK
        }

        return entity?.mode ?: AppMode.OFF
    }

    /** Section 2 step 5: a successful override unlocks the app for a fixed window. */
    fun grantTemporaryUnlock(packageName: String, durationMillis: Long) {
        temporaryUnlockExpiryMillis[packageName] = System.currentTimeMillis() + durationMillis
    }

    private fun isTemporarilyUnlocked(packageName: String): Boolean {
        val expiry = temporaryUnlockExpiryMillis[packageName] ?: return false
        if (System.currentTimeMillis() >= expiry) {
            temporaryUnlockExpiryMillis.remove(packageName)
            return false
        }
        return true
    }
}
