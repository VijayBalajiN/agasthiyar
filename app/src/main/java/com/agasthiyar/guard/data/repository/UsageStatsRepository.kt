package com.agasthiyar.guard.data.repository

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.util.Calendar

/** Dashboard stats (Section 3/build-order step 7) — reads from Android's Usage Access data. */
class UsageStatsRepository(private val context: Context) {
    private val usageStatsManager get() = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    fun screenTimeMillisToday(packageNames: Set<String>): Long {
        if (packageNames.isEmpty()) return 0
        val start = startOfTodayMillis()
        val now = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, now)
        return stats.filter { it.packageName in packageNames }.sumOf { it.totalTimeInForeground }
    }

    fun unlocksToday(): Int {
        val start = startOfTodayMillis()
        val now = System.currentTimeMillis()
        val events = usageStatsManager.queryEvents(start, now)
        var count = 0
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) count++
        }
        return count
    }

    private fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
