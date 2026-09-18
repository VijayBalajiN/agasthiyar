package com.agasthiyar.guard.monitoring

/**
 * Section 3's ~20-minute long-use check-in, with the cumulative-with-grace-window
 * semantics from the Android build planning: a brief switch away (under [graceMillis])
 * doesn't reset the clock, only a longer absence does. Pure and clock-injectable so the
 * tricky state machine is unit-testable without waiting real minutes.
 *
 * Calling contract: [onForeground] must be called for a package both on every transition
 * to it AND periodically (at an interval shorter than [graceMillis]) for as long as it
 * stays foreground — there's no OS event for "still here, nothing changed," so without a
 * heartbeat a long unbroken dwell looks identical to the user having left and come back,
 * and the session resets incorrectly.
 */
class LongUseTracker(
    private val thresholdMillis: Long = THRESHOLD_MILLIS,
    private val graceMillis: Long = GRACE_MILLIS,
) {
    private data class Session(val anchor: Long, var lastSeenAt: Long, var nudgeShown: Boolean)

    private val sessions = mutableMapOf<String, Session>()

    /** Call on every foreground-package change (or a periodic re-check of the current one). */
    fun onForeground(packageName: String, now: Long): Boolean {
        val existing = sessions[packageName]
        val session = if (existing == null || now - existing.lastSeenAt > graceMillis) {
            Session(anchor = now, lastSeenAt = now, nudgeShown = false).also { sessions[packageName] = it }
        } else {
            existing.apply { lastSeenAt = now }
        }

        if (!session.nudgeShown && now - session.anchor >= thresholdMillis) {
            session.nudgeShown = true
            return true
        }
        return false
    }

    fun elapsedMillis(packageName: String, now: Long): Long = sessions[packageName]?.let { now - it.anchor } ?: 0

    fun millisUntilThreshold(packageName: String, now: Long): Long? {
        val session = sessions[packageName] ?: return null
        if (session.nudgeShown) return null
        return (thresholdMillis - (now - session.anchor)).coerceAtLeast(0)
    }

    companion object {
        const val THRESHOLD_MILLIS = 20 * 60 * 1000L
        const val GRACE_MILLIS = 60 * 1000L
    }
}
