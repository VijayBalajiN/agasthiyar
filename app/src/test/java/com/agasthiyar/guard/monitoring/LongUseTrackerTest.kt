package com.agasthiyar.guard.monitoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LongUseTrackerTest {
    private val threshold = 20 * 60 * 1000L
    private val grace = 60 * 1000L
    private val heartbeat = 30 * 1000L // shorter than grace, per the calling contract
    private val tracker = LongUseTracker(thresholdMillis = threshold, graceMillis = grace)

    /** Simulates the app staying foreground with regular heartbeats, no gaps. */
    private fun heartbeatUntil(packageName: String, from: Long, to: Long): Boolean {
        var now = from
        var fired = false
        while (now <= to) {
            fired = tracker.onForeground(packageName, now) || fired
            now += heartbeat
        }
        return fired
    }

    @Test
    fun `does not fire before threshold`() {
        assertFalse(heartbeatUntil("com.app", from = 0, to = threshold - 1))
    }

    @Test
    fun `fires once threshold is crossed via steady heartbeats`() {
        assertTrue(heartbeatUntil("com.app", from = 0, to = threshold + heartbeat))
    }

    @Test
    fun `does not fire again once already shown in the same session`() {
        val lastBeat = ((threshold + heartbeat) / heartbeat) * heartbeat
        heartbeatUntil("com.app", from = 0, to = lastBeat)
        assertFalse(tracker.onForeground("com.app", now = lastBeat + heartbeat))
    }

    @Test
    fun `brief switch within grace window does not reset the session`() {
        // com.app foreground for a while, with a steady heartbeat, ending at lastSeenAt.
        val lastSeenAt = 10 * 60 * 1000L
        assertFalse(heartbeatUntil("com.app", from = 0, to = lastSeenAt))
        // Switch to another app for 30s (under the 60s grace window)...
        assertFalse(tracker.onForeground("com.other", now = lastSeenAt + 30_000))
        // ...then back — the original session's clock should not have reset, so resuming
        // heartbeats reaches the threshold at the same total elapsed time as if the user
        // had never left.
        assertFalse(heartbeatUntil("com.app", from = lastSeenAt + 30_000, to = threshold - 1))
        assertTrue(tracker.onForeground("com.app", now = threshold))
    }

    @Test
    fun `switch beyond grace window resets the session`() {
        val lastSeenAt = 10 * 60 * 1000L
        assertFalse(heartbeatUntil("com.app", from = 0, to = lastSeenAt))
        // Away for longer than the grace window.
        val returnAt = lastSeenAt + grace + 5_000
        assertFalse(tracker.onForeground("com.app", now = returnAt)) // session reset, elapsed starts over
        assertFalse(heartbeatUntil("com.app", from = returnAt, to = returnAt + threshold - 1))
        assertTrue(tracker.onForeground("com.app", now = returnAt + threshold))
    }

    @Test
    fun `elapsedMillis reflects the session anchor`() {
        tracker.onForeground("com.app", now = 1000)
        assertEquals(500L, tracker.elapsedMillis("com.app", now = 1500))
    }

    @Test
    fun `millisUntilThreshold is null once the nudge has shown`() {
        heartbeatUntil("com.app", from = 0, to = threshold + heartbeat)
        assertEquals(null, tracker.millisUntilThreshold("com.app", now = threshold + heartbeat * 2))
    }
}
