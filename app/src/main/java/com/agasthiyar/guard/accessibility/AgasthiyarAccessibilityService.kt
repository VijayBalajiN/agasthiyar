package com.agasthiyar.guard.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.agasthiyar.guard.AgasthiyarApplication
import com.agasthiyar.guard.blocking.InterceptActivity
import com.agasthiyar.guard.browser.BrowserBlockPolicy
import com.agasthiyar.guard.data.local.AppMode
import com.agasthiyar.guard.monitoring.ClassDndPolicy
import com.agasthiyar.guard.monitoring.LongUseTracker
import com.agasthiyar.guard.monitoring.NudgeActivity
import com.agasthiyar.guard.restricted.RedirectAction
import com.agasthiyar.guard.restricted.RestrictedNavOptions
import com.agasthiyar.guard.restricted.RestrictedNavPolicies
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground-app detection, Block enforcement (step 3), the long-use check-in (step 7),
 * and Restricted-mode nav interception (step 9).
 */
class AgasthiyarAccessibilityService : AccessibilityService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var lastCheckedPackage: String? = null
    private var heartbeatJob: Job? = null
    private var classDndJob: Job? = null

    // Restricted-mode tracking is deliberately independent of handleWindowStateChanged's
    // lastCheckedPackage: Android doesn't always fire TYPE_WINDOW_STATE_CHANGED when a
    // task is merely brought back to front rather than a new window being created, so a
    // cache fed only by that event can go stale. This one is fed directly by content
    // -changed events instead, which fire constantly while an app is actually in use.
    private var lastContentPackage: String? = null
    private var lastContentPackageIsRestricted = false
    private var lastContentPackageNavOptions = RestrictedNavOptions()
    private val longUseTracker = LongUseTracker()

    // Live-tested 2026-09-05: a GoBack redirect triggers a screen-transition animation, during
    // which several more content-changed events fire while rootInActiveWindow still reflects the
    // pre-transition screen. With no cooldown, each of those re-evaluated to the same mismatch and
    // fired another GLOBAL_ACTION_BACK — enough repeat backs to eject out of the target app
    // entirely (observed: YouTube watch screen -> all the way to the device home screen). This
    // cooldown gives the transition time to settle before the policy is consulted again.
    private var lastRedirectActionAtMillis = 0L

    /** Debounces [handleBrowserContentChanged] the same way [lastRedirectActionAtMillis] does above. */
    private var lastBrowserBlockAtMillis = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        startClassDndWatcher()
    }

    /**
     * Section 5's class-time DND has no natural "event" to hook — unlike foreground-app
     * changes, class start/end are just clock time — so this polls periodically instead.
     */
    private fun startClassDndWatcher() {
        classDndJob?.cancel()
        val app = application as AgasthiyarApplication
        classDndJob = serviceScope.launch {
            var wasSilenced = false
            while (isActive) {
                val silenceEnabled = app.scheduleRepository.classSilenceEnabled.first()
                val inClassWindow = silenceEnabled && app.scheduleRepository.isWithinClassWindowNow()
                if (inClassWindow != wasSilenced) {
                    if (inClassWindow) ClassDndPolicy.enableRepeatCallersOnly(this@AgasthiyarAccessibilityService)
                    else ClassDndPolicy.restoreNormal(this@AgasthiyarAccessibilityService)
                    wasSilenced = inClassWindow
                }
                delay(CLASS_DND_CHECK_INTERVAL_MILLIS)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> handleWindowStateChanged(event)
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> handleWindowContentChanged(event)
        }
    }

    private fun handleWindowStateChanged(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return
        // Track every foreground change, even our own package, so that Blocked-app -> our
        // app -> Blocked-app re-triggers a real check instead of being silently debounced
        // away (which would fail to re-block an app whose temporary unlock has expired).
        if (packageName == lastCheckedPackage) return
        lastCheckedPackage = packageName
        heartbeatJob?.cancel()
        if (packageName == this.packageName) return // never intercept or nudge ourselves

        val app = application as AgasthiyarApplication
        serviceScope.launch {
            val entity = app.appRulesRepository.getEntity(packageName)
            val mode = app.blockEngine.getEffectiveMode(packageName)
            if (mode == AppMode.BLOCK) {
                launchIntercept(packageName)
                return@launch
            }
            if (entity?.isWork != true) trackLongUse(packageName)
        }
    }

    /** Section 1/9: redirect away from blocked screens within a Restricted-mode app. */
    private fun handleWindowContentChanged(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return

        if (packageName in BrowserBlockPolicy.KNOWN_BROWSER_PACKAGES) {
            handleBrowserContentChanged()
            return
        }

        val policy = RestrictedNavPolicies.forPackage(packageName) ?: return

        if (packageName != lastContentPackage) {
            lastContentPackage = packageName
            val app = application as AgasthiyarApplication
            serviceScope.launch {
                lastContentPackageIsRestricted = app.blockEngine.getEffectiveMode(packageName) == AppMode.RESTRICTED
                lastContentPackageNavOptions = RestrictedNavOptions(
                    youtubeBlockNonSubscriptionVideos = app.settingsStore.youtubeBlockNonSubscriptionVideos.first(),
                )
            }
            return // mode not known synchronously yet; more content-changed events follow within milliseconds
        }
        if (!lastContentPackageIsRestricted) return

        val now = System.currentTimeMillis()
        if (now - lastRedirectActionAtMillis < REDIRECT_COOLDOWN_MILLIS) return

        val root = rootInActiveWindow ?: return
        when (val action = policy.findRedirectTarget(root, lastContentPackageNavOptions)) {
            is RedirectAction.ClickNode -> {
                action.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                lastRedirectActionAtMillis = now
            }
            RedirectAction.GoBack -> {
                performGlobalAction(GLOBAL_ACTION_BACK)
                lastRedirectActionAtMillis = now
            }
            null -> Unit
        }
    }

    /**
     * Closes the loophole where a flagged app's Block/Restricted mode has no effect if the
     * same service is reached as a website in the browser instead — e.g. instagram.com in
     * Chrome, with Instagram itself set to Restricted. See [BrowserBlockPolicy] for why the
     * website is fully blocked rather than restricted in-page. Reuses [launchIntercept] with
     * the *native app's* package name, so override history, the temporary unlock, and the
     * intercept screen's app label are all shared with that app's normal Block flow.
     */
    private fun handleBrowserContentChanged() {
        val now = System.currentTimeMillis()
        if (now - lastBrowserBlockAtMillis < BROWSER_BLOCK_COOLDOWN_MILLIS) return

        val root = rootInActiveWindow ?: return
        val urlBarText = BrowserBlockPolicy.extractUrlBarText(root) ?: return
        val mappedPackageName = BrowserBlockPolicy.matchDomain(urlBarText) ?: return

        val app = application as AgasthiyarApplication
        serviceScope.launch {
            val mode = app.blockEngine.getEffectiveMode(mappedPackageName)
            if (mode == AppMode.BLOCK || mode == AppMode.RESTRICTED) {
                lastBrowserBlockAtMillis = System.currentTimeMillis()
                launchIntercept(mappedPackageName)
            }
        }
    }

    /** Section 3: any non-Work, non-Block app gets a check-in after ~20 minutes of use. */
    private fun trackLongUse(packageName: String) {
        val now = System.currentTimeMillis()
        if (longUseTracker.onForeground(packageName, now)) {
            launchNudge(packageName)
            return
        }
        val remaining = longUseTracker.millisUntilThreshold(packageName, now) ?: return
        heartbeatJob = serviceScope.launch {
            var delayLeft = remaining
            while (isActive) {
                delay(minOf(delayLeft, HEARTBEAT_INTERVAL_MILLIS))
                if (lastCheckedPackage != packageName) return@launch
                if (longUseTracker.onForeground(packageName, System.currentTimeMillis())) {
                    launchNudge(packageName)
                    return@launch
                }
                delayLeft = longUseTracker.millisUntilThreshold(packageName, System.currentTimeMillis()) ?: return@launch
            }
        }
    }

    private fun launchIntercept(packageName: String) {
        val intent = Intent(this, InterceptActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(InterceptActivity.EXTRA_PACKAGE_NAME, packageName)
        }
        startActivity(intent)
    }

    private fun launchNudge(packageName: String) {
        val elapsedMinutes = (longUseTracker.elapsedMillis(packageName, System.currentTimeMillis()) / 60_000L).toInt()
        val intent = Intent(this, NudgeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(NudgeActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(NudgeActivity.EXTRA_ELAPSED_MINUTES, elapsedMinutes)
        }
        startActivity(intent)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        ClassDndPolicy.restoreNormal(this)
        serviceScope.cancel()
    }

    private companion object {
        const val HEARTBEAT_INTERVAL_MILLIS = 30_000L
        const val CLASS_DND_CHECK_INTERVAL_MILLIS = 60_000L
        const val REDIRECT_COOLDOWN_MILLIS = 1_500L
        const val BROWSER_BLOCK_COOLDOWN_MILLIS = 2_000L
    }
}
