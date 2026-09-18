package com.agasthiyar.guard.browser

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Closes the loophole where a flagged app's own mode (Block or Restricted) has no effect
 * if the same service is opened as a website in the browser instead of the native app —
 * e.g. instagram.com in Chrome, with Instagram itself set to Restricted. The accessibility
 * service has no way to enforce Restricted mode's in-page granularity on a website (that
 * needs a browser extension, which is Mac-only per the project spec), so the *website* for
 * a Block- or Restricted-mode app is treated as fully blocked in-browser rather than
 * partially restricted. Best-effort, like the rest of Restricted-mode nav interception:
 * matches on the address bar's displayed text, which varies by browser and can change
 * with browser updates.
 */
object BrowserBlockPolicy {
    /** Browsers this can watch. Chromium-based browsers other than Chrome likely share `url_bar`. */
    val KNOWN_BROWSER_PACKAGES = setOf(
        "com.android.chrome",
        "com.sec.android.app.sbrowser",
        "org.mozilla.firefox",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.opera.browser",
    )

    private val urlBarResourceIdSuffixes = listOf(
        "url_bar",
        "location_bar_edit_text",
        "mozac_browser_toolbar_url_view",
    )

    /** domain substring -> the native app package whose mode should govern it */
    private val domainToPackage = mapOf(
        "instagram.com" to "com.instagram.android",
        "youtube.com" to "com.google.android.youtube",
        "youtu.be" to "com.google.android.youtube",
        "tiktok.com" to "com.zhiliaoapp.musically",
        "twitter.com" to "com.twitter.android",
        "x.com" to "com.twitter.android",
        "reddit.com" to "com.reddit.frontpage",
        "snapchat.com" to "com.snapchat.android",
    )

    /** Finds the address bar's current text, or null if it can't be located. */
    fun extractUrlBarText(root: AccessibilityNodeInfo): String? {
        val idSuffix = root.viewIdResourceName?.substringAfter(":id/")
        if (idSuffix != null && urlBarResourceIdSuffixes.contains(idSuffix)) {
            (root.text ?: root.contentDescription)?.toString()?.let { return it }
        }
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            extractUrlBarText(child)?.let { return it }
        }
        return null
    }

    /** The tracked app package this URL bar text belongs to, or null if it matches none. */
    fun matchDomain(urlBarText: String): String? {
        val lower = urlBarText.lowercase()
        return domainToPackage.entries.firstOrNull { (domain, _) -> lower.contains(domain) }?.value
    }
}
