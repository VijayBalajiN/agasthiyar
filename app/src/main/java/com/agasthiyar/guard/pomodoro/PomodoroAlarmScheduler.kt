package com.agasthiyar.guard.pomodoro

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.agasthiyar.guard.MainActivity

/**
 * Schedules the phase-end alert as a real OS alarm rather than relying on
 * [PomodoroController]'s in-process coroutine tick still being alive at the exact moment a
 * phase ends — a foreground service can still be killed by aggressive OEM battery management
 * (Samsung's "sleeping apps" among them) well before a 25-minute session naturally finishes,
 * the same underlying risk already documented for the accessibility service's force-stop
 * behavior. `setAlarmClock` is the one AlarmManager API that's exempt from Doze/App Standby and
 * needs no extra permission grant, because it's meant for exactly this: a user-visible alarm
 * that must fire on time regardless of what else the OS wants to kill.
 */
object PomodoroAlarmScheduler {
    private const val REQUEST_CODE = 4201

    private fun alarmPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, PomodoroAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /**
     * `setAlarmClock` is documented as the Doze-immune, no-permission-needed way to schedule a
     * user-facing alarm — except that's not quite true in practice: found live on a Samsung One
     * UI device, calling it without [android.permission.SCHEDULE_EXACT_ALARM] granted throws
     * `SecurityException` and crashes the whole app (it's declared in the manifest, but on some
     * OS versions/OEM skins the user still has to flip it on under Settings → Apps → Agasthiyar
     * → Alarms & reminders). Checking [AlarmManager.canScheduleExactAlarms] first and falling
     * back to an inexact-but-Doze-aware alarm means a missing grant costs some timing precision,
     * never a crash.
     */
    fun schedule(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val showIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val canScheduleExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canScheduleExact) {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                alarmPendingIntent(context),
            )
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, alarmPendingIntent(context))
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(alarmPendingIntent(context))
    }
}
