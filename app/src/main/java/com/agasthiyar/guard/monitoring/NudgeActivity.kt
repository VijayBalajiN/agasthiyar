package com.agasthiyar.guard.monitoring

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import com.agasthiyar.guard.ui.theme.AgasthiyarTheme
import kotlin.random.Random

/** Section 3's long-use check-in — a full-screen interrupt, not a lock (both actions just dismiss). */
class NudgeActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PACKAGE_NAME = "package_name"
        const val EXTRA_ELAPSED_MINUTES = "elapsed_minutes"

        // Ported verbatim from attention_guard_prototype.jsx's NUDGE_LINES — original
        // copy already written for this project, not reproduced from elsewhere.
        private val NUDGE_LINES = listOf(
            "Twenty focused minutes now beats another hour of scrolling later.",
            "You already know what you'd rather be doing right now.",
            "This is the moment most people give up. You don't have to.",
            "Nothing here is going anywhere. Your focus might.",
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: run { finish(); return }
        val elapsedMinutes = intent.getIntExtra(EXTRA_ELAPSED_MINUTES, 20)
        val appName = resolveAppLabel(packageName)
        val message = NUDGE_LINES[Random.nextInt(NUDGE_LINES.size)]

        setContent {
            AgasthiyarTheme {
                BackHandler(onBack = ::finish)
                NudgeScreen(
                    appName = appName,
                    elapsedMinutes = elapsedMinutes,
                    message = message,
                    onTakeBreak = ::finish,
                    onKeepGoing = ::finish,
                )
            }
        }
    }

    private fun resolveAppLabel(packageName: String): String = try {
        val pm = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }
}
