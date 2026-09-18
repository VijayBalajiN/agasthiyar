package com.agasthiyar.guard.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build

data class LaunchableApp(val packageName: String, val displayName: String)

/**
 * Every app with a launcher icon — matches the <queries> filter in the manifest, so this
 * works without QUERY_ALL_PACKAGES. Section 3's "every other app on the device" list is
 * built from this, not a hardcoded seed.
 */
fun getLaunchableApps(context: Context): List<LaunchableApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    val resolveInfos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
    }

    return resolveInfos
        .distinctBy { it.activityInfo.packageName }
        .map { LaunchableApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .sortedBy { it.displayName.lowercase() }
}
