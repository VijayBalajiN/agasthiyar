package com.agasthiyar.guard.blocking

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agasthiyar.guard.ui.theme.AgasthiyarTheme

/**
 * The full-screen "app is blocked" intercept, launched by the accessibility service on
 * top of whatever the user just opened. Walks blocked -> delay -> reason -> unlocked,
 * matching the prototype's override flow (Section 2 of the spec).
 */
class InterceptActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PACKAGE_NAME = "package_name"
    }

    /**
     * [launchMode]="singleTask" means a second launch (e.g. blocking a different app right
     * after closing this one) resumes this same instance via [onNewIntent] rather than
     * creating a new one — without this override, [onCreate]'s `intent` would stay pinned
     * to whichever app was blocked *first*, showing the wrong name for every app after that
     * until the process restarts. Found live: blocking Instagram via the browser, closing
     * it, then triggering YouTube's block kept showing "Instagram is blocked".
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: run { finish(); return }
        val appName = resolveAppLabel(packageName)

        setContent {
            AgasthiyarTheme {
                val viewModel: InterceptViewModel = viewModel(
                    factory = InterceptViewModelFactory(application, packageName, appName),
                )
                val step by viewModel.step.collectAsState()

                BackHandler(onBack = ::closeAndGoHome)
                InterceptScreen(
                    appName = appName,
                    step = step,
                    onClose = ::closeAndGoHome,
                    onStartOverride = viewModel::startOverride,
                    onConfirmReason = viewModel::confirmReason,
                )
            }
        }
    }

    /**
     * Finishing alone would resume the blocked app's task underneath this one (it was
     * started as its own task via FLAG_ACTIVITY_NEW_TASK), immediately re-triggering the
     * intercept. Going home first avoids that bounce.
     */
    private fun closeAndGoHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
        finish()
    }

    private fun resolveAppLabel(packageName: String): String = try {
        val pm = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }
}
