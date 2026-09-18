package com.agasthiyar.guard.monitoring

import android.app.NotificationManager
import android.content.Context

/**
 * Section 5: during class, silence everything except a second call from the same
 * number within Android's native 15-minute repeat-caller window. Deliberately uses only
 * that native behavior — no custom call-count tracking, per the spec's explicit decision
 * to defer that as a nice-to-have.
 */
object ClassDndPolicy {
    fun enableRepeatCallersOnly(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) return
        nm.setNotificationPolicy(
            NotificationManager.Policy(NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS, 0, 0),
        )
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
    }

    fun restoreNormal(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) return
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
    }
}
