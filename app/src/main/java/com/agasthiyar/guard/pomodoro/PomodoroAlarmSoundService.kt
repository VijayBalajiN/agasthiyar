package com.agasthiyar.guard.pomodoro

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.agasthiyar.guard.MainActivity
import com.agasthiyar.guard.R

/**
 * Actually plays (and can actually stop) the phase-end alarm sound triggered by
 * [PomodoroAlarmReceiver]. Playing an alarm-type [Ringtone] and never calling [Ringtone.stop]
 * on it — the previous approach, entirely inside the receiver — rings indefinitely: alarm-type
 * sounds are deliberately treated as looping by the system's ringtone player, unlike a
 * notification chime, precisely because that's the convention for a real alarm. Reported live:
 * "its ringing but i do not have a way to stop the ringing". Fixed by moving playback into a
 * short-lived foreground service that (a) always auto-stops itself after [MAX_RING_MILLIS] as a
 * hard ceiling so it can never ring forever even if ignored, and (b) posts a notification with
 * an explicit "Stop" action for stopping it immediately.
 */
class PomodoroAlarmSoundService : Service() {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private val autoStop = Runnable { stopRinging() }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopRinging()
            return START_NOT_STICKY
        }

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        startRinging()
        handler.postDelayed(autoStop, MAX_RING_MILLIS)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        // Safety net if the service is torn down some other way (e.g. the system reclaiming
        // it) without stopRinging() having run — never leave the vibrator/ringtone active.
        ringtone?.stop()
        vibrator?.cancel()
        handler.removeCallbacks(autoStop)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startRinging() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            // repeat = 0 (loop from the start of the pattern) rather than -1 (play once) — a
            // single buzz is easy to miss under a real alarm sound; this keeps pulsing until
            // stopRinging() cancels it, same spirit as the sound looping.
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 300, 400, 600), 0))
        }
        runCatching {
            val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ringtone = RingtoneManager.getRingtone(this, uri)
            ringtone?.play()
        }
    }

    private fun stopRinging() {
        ringtone?.stop()
        vibrator?.cancel()
        handler.removeCallbacks(autoStop)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(): android.app.Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            0,
            Intent(this, PomodoroAlarmSoundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_pomodoro)
            .setContentTitle("Time's up")
            .setContentText("Tap Stop to silence the alarm.")
            .setOngoing(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Focus timer alarm",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "The \"time's up\" alert with a Stop button — sound is played manually, not by this channel."
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "pomodoro_alarm"
        private const val NOTIFICATION_ID = 43

        /** Hard ceiling so an unattended/missed alert can never ring forever. */
        private const val MAX_RING_MILLIS = 30_000L

        const val ACTION_STOP = "com.agasthiyar.guard.pomodoro.ALARM_STOP"
    }
}
