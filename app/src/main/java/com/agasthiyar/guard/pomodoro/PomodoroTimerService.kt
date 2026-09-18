package com.agasthiyar.guard.pomodoro

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.agasthiyar.guard.AgasthiyarApplication
import com.agasthiyar.guard.MainActivity
import com.agasthiyar.guard.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Foreground service whose only job is to keep the process alive (with a visible, ongoing
 * notification) while a Pomodoro session is running, and to surface Pause/Resume/Skip/Stop
 * as notification actions. All actual timer state and logic lives in [PomodoroController]
 * (an `AgasthiyarApplication` singleton) — this service just starts/stops itself in response
 * to that controller's state and renders it into a notification.
 */
class PomodoroTimerService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observeJob: Job? = null

    private val controller get() = (application as AgasthiyarApplication).pomodoroController

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Any Context.startForegroundService() call obligates this service to call
        // startForeground() promptly, regardless of what happens next — otherwise the OS
        // kills the whole app with ForegroundServiceDidNotStartInTimeException. That's not
        // just theoretical: it's reachable whenever this service isn't already alive (e.g.
        // after the process died and the UI still shows a rehydrated "active" session) and
        // the very first action delivered is Stop — the controller flips to inactive
        // synchronously, so the state collector below would go straight to its
        // stopForeground()/stopSelf() branch without ever having called startForeground()
        // first. Doing it unconditionally here, before the action even runs, closes that gap.
        startForeground(NOTIFICATION_ID, buildNotification(controller.state.value))

        when (intent?.action) {
            ACTION_START -> controller.start()
            ACTION_PAUSE -> controller.pause()
            ACTION_RESUME -> controller.resume()
            ACTION_SKIP -> controller.skip()
            ACTION_STOP -> controller.stop()
        }

        if (observeJob == null) {
            observeJob = serviceScope.launch {
                controller.state.collect { state ->
                    if (state.isActive) {
                        startForeground(NOTIFICATION_ID, buildNotification(state))
                    } else {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(state: PomodoroUiState): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val phaseLabel = when (state.phase) {
            PomodoroPhase.WORK -> "Focus"
            PomodoroPhase.SHORT_BREAK -> "Short break"
            PomodoroPhase.LONG_BREAK -> "Long break"
        }
        val remaining = formatDuration(state.remainingMillis)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_pomodoro)
            .setContentTitle("$phaseLabel — $remaining")
            .setContentText(if (state.isPaused) "Paused" else "Session ${state.sessionsCompletedToday + 1}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (state.isPaused) {
            builder.addAction(0, "Resume", actionPendingIntent(ACTION_RESUME))
        } else {
            builder.addAction(0, "Pause", actionPendingIntent(ACTION_PAUSE))
        }
        builder.addAction(0, "Skip", actionPendingIntent(ACTION_SKIP))
        builder.addAction(0, "Stop", actionPendingIntent(ACTION_STOP))

        return builder.build()
    }

    private fun actionPendingIntent(action: String): PendingIntent {
        val intent = Intent(this, PomodoroTimerService::class.java).setAction(action)
        return PendingIntent.getService(this, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.pomodoro_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.pomodoro_notification_channel_description)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    private fun formatDuration(millis: Long): String {
        val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(millis.coerceAtLeast(0))
        return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
    }

    companion object {
        private const val CHANNEL_ID = "pomodoro_timer"
        private const val NOTIFICATION_ID = 42

        const val ACTION_START = "com.agasthiyar.guard.pomodoro.START"
        const val ACTION_PAUSE = "com.agasthiyar.guard.pomodoro.PAUSE"
        const val ACTION_RESUME = "com.agasthiyar.guard.pomodoro.RESUME"
        const val ACTION_SKIP = "com.agasthiyar.guard.pomodoro.SKIP"
        const val ACTION_STOP = "com.agasthiyar.guard.pomodoro.STOP"
    }
}
