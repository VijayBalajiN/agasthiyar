package com.agasthiyar.guard.pomodoro

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/**
 * Fired by [PomodoroAlarmScheduler]'s alarm-clock alarm at the exact moment a phase should
 * end — independent of whether [PomodoroTimerService] (or the app process at all) is still
 * alive to notice on its own. Actual playback (and stopping) is handled by
 * [PomodoroAlarmSoundService]; this receiver only starts it, since a receiver's `onReceive` is
 * too short-lived to safely own a looping [android.media.Ringtone] and a "Stop" action itself.
 */
class PomodoroAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ContextCompat.startForegroundService(context, Intent(context, PomodoroAlarmSoundService::class.java))
    }
}
