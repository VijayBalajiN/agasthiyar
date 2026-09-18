package com.agasthiyar.guard.restricted

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Section 1's Restricted mode: "detects known nav elements... redirects or intercepts
 * taps... breaks silently when the target app updates its UI — expect occasional
 * maintenance." Matches on accessible content-descriptions/text rather than internal
 * resource IDs, since apps that support TalkBack are more likely to keep those stable.
 *
 * Verified live against the real installed Instagram app on 2026-09-05: its bottom nav
 * exposes "Home", "Search and explore", "Reels", "Message", "Notifications", "Profile"
 * as content-descriptions on clickable `FrameLayout` tab containers — but the
 * `selected=true` state lives on a *child* `tab_icon` ImageView (with no label of its
 * own), not on the labeled container itself. So "is this tab active" has to walk into
 * the subtree, not just check the labeled node.
 *
 * YouTube verified live the same day too: its bottom nav ("Home", "Shorts",
 * "Subscriptions", "You", "Create") is structurally simpler — `content-desc` and
 * `selected` both live on the same clickable `Button`, no hidden child involved. Both
 * confirmed working: a cold launch landing on Home, and tapping Shorts directly, each
 * silently redirect to Subscriptions with no visible flash of the blocked screen.
 */
interface RestrictedNavPolicy {
    /** Returns the action to take to leave a blocked screen, or null if the current screen is allowed. */
    fun findRedirectTarget(root: AccessibilityNodeInfo, options: RestrictedNavOptions = RestrictedNavOptions()): RedirectAction?
}

/** Per-package extras a policy may need beyond just the current node tree. */
data class RestrictedNavOptions(val youtubeBlockNonSubscriptionVideos: Boolean = true)

sealed interface RedirectAction {
    data class ClickNode(val node: AccessibilityNodeInfo) : RedirectAction
    /** For screens with no clickable "safe" tab to click back to, e.g. YouTube's video player. */
    data object GoBack : RedirectAction
}

object RestrictedNavPolicies {
    private val policies = mapOf<String, RestrictedNavPolicy>(
        "com.instagram.android" to InstagramNavPolicy(),
        "com.google.android.youtube" to YoutubeNavPolicy(),
    )

    fun forPackage(packageName: String): RestrictedNavPolicy? = policies[packageName]
}

/** Depth-first collection of every clickable node matching [predicate]. */
private fun findAllNodes(
    root: AccessibilityNodeInfo,
    predicate: (AccessibilityNodeInfo, String) -> Boolean,
    results: MutableList<AccessibilityNodeInfo> = mutableListOf(),
): List<AccessibilityNodeInfo> {
    val label = (root.contentDescription ?: root.text)?.toString()
    if (root.isClickable && label != null && predicate(root, label)) results.add(root)
    for (i in 0 until root.childCount) {
        root.getChild(i)?.let { findAllNodes(it, predicate, results) }
    }
    return results
}

/** Depth-first search for the first (clickable) node matching [predicate]. */
private fun findNode(root: AccessibilityNodeInfo, predicate: (AccessibilityNodeInfo, String) -> Boolean): AccessibilityNodeInfo? {
    val label = (root.contentDescription ?: root.text)?.toString()
    if (root.isClickable && label != null && predicate(root, label)) return root
    for (i in 0 until root.childCount) {
        val child = root.getChild(i) ?: continue
        findNode(child, predicate)?.let { return it }
    }
    return null
}

/** Depth-first search for the first node (clickable or not) of the given [className]. */
private fun findNodeByClass(root: AccessibilityNodeInfo, className: String): AccessibilityNodeInfo? {
    if (root.className?.toString() == className) return root
    for (i in 0 until root.childCount) {
        val child = root.getChild(i) ?: continue
        findNodeByClass(child, className)?.let { return it }
    }
    return null
}

private fun matchesAny(label: String, candidates: List<String>): Boolean {
    val lower = label.lowercase()
    return candidates.any { lower.contains(it) }
}

/** True if [node] or any descendant of it is marked selected. */
private fun hasSelectedDescendant(node: AccessibilityNodeInfo): Boolean {
    if (node.isSelected) return true
    for (i in 0 until node.childCount) {
        val child = node.getChild(i) ?: continue
        if (hasSelectedDescendant(child)) return true
    }
    return false
}

/** Is the currently *active* tab one of [tabLabels]? Checks each candidate tab's subtree. */
private fun isTabSelected(root: AccessibilityNodeInfo, tabLabels: List<String>): Boolean {
    val candidates = findAllNodes(root, predicate = { _, label -> matchesAny(label, tabLabels) })
    return candidates.any { hasSelectedDescendant(it) }
}

/** Instagram, Restricted = only Direct Messages reachable; Home, Reels, Explore blocked. */
class InstagramNavPolicy : RestrictedNavPolicy {
    private val blockedTabLabels = listOf("home", "reels", "search", "explore")
    private val dmTabLabels = listOf("direct", "message", "inbox")

    override fun findRedirectTarget(root: AccessibilityNodeInfo, options: RestrictedNavOptions): RedirectAction? {
        if (!isTabSelected(root, blockedTabLabels)) return null
        return findNode(root) { _, label -> matchesAny(label, dmTabLabels) }?.let { RedirectAction.ClickNode(it) }
    }
}

/**
 * YouTube, Restricted = only Subscriptions feed reachable; Home and Shorts blocked. Also
 * closes the recommendations/related-videos-sidebar/autoplay-next loophole: those are all
 * just different paths to a video that wasn't reached via Subscriptions, so this remembers
 * whether Subscriptions was the last tab seen before a video started, and — since the
 * currently-playing video's title turns out not to be exposed to accessibility at all,
 * unlike every *related* video's title, oddly — fingerprints "which video is this" using
 * the player seek bar's total-duration text instead. Not foolproof (two videos could share
 * a duration, and reaching a video via Search rather than a tab bypasses the check, since
 * Search has no tab-bar selection state to remember), but a solid best-effort match for
 * the common case of tapping a related video or letting autoplay continue.
 */
class YoutubeNavPolicy : RestrictedNavPolicy {
    private val blockedTabLabels = listOf("home", "shorts")
    private val subscriptionsTabLabels = listOf("subscriptions", "subscription")

    private var lastKnownTabWasSubscriptions = false
    private var approvedVideoDuration: String? = null

    override fun findRedirectTarget(root: AccessibilityNodeInfo, options: RestrictedNavOptions): RedirectAction? {
        if (isOnWatchScreen(root)) {
            return if (options.youtubeBlockNonSubscriptionVideos) handleWatchScreen(root) else null
        }
        approvedVideoDuration = null
        lastKnownTabWasSubscriptions = isTabSelected(root, subscriptionsTabLabels)

        if (!isTabSelected(root, blockedTabLabels)) return null
        return findNode(root) { _, label -> matchesAny(label, subscriptionsTabLabels) }
            ?.let { RedirectAction.ClickNode(it) }
    }

    private fun isOnWatchScreen(root: AccessibilityNodeInfo): Boolean {
        if (root.viewIdResourceName == "com.google.android.youtube:id/watch_player") return true
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            if (isOnWatchScreen(child)) return true
        }
        return false
    }

    private fun handleWatchScreen(root: AccessibilityNodeInfo): RedirectAction? {
        // Live-tested 2026-09-05: a pre-roll ad exposes its own SeekBar with a duration just
        // like a real video does. Without this check, the ad's duration gets captured as the
        // "approved" fingerprint, so the real video that plays right after it never matches and
        // gets bounced as if it were an unapproved recommendation. Skip evaluation entirely
        // while ad markers are present instead of trying to fingerprint through them.
        if (isShowingAd(root)) return null
        val duration = currentVideoDuration(root) ?: return null

        val approved = approvedVideoDuration
        return when {
            approved == null && lastKnownTabWasSubscriptions -> {
                approvedVideoDuration = duration
                null
            }
            approved == null -> RedirectAction.GoBack // opened a video without coming from Subscriptions
            approved != duration -> RedirectAction.GoBack // video changed mid-watch: recommendation/related/autoplay
            else -> null // still the approved video
        }
    }

    private fun currentVideoDuration(root: AccessibilityNodeInfo): String? {
        val seekBar = findNodeByClass(root, "android.widget.SeekBar") ?: return null
        val desc = seekBar.contentDescription?.toString() ?: return null
        return Regex("of (.+)$").find(desc)?.groupValues?.get(1)
    }

    private val adMarkerLabels = listOf("skip ad", "sponsored", "visit advertiser")

    private fun isShowingAd(root: AccessibilityNodeInfo): Boolean {
        val label = (root.contentDescription ?: root.text)?.toString()
        if (label != null && matchesAny(label, adMarkerLabels)) return true
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            if (isShowingAd(child)) return true
        }
        return false
    }
}
