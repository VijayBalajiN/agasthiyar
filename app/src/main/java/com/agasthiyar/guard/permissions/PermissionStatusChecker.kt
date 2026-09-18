package com.agasthiyar.guard.permissions

import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import com.agasthiyar.guard.accessibility.AgasthiyarAccessibilityService
import com.agasthiyar.guard.deviceadmin.AgasthiyarDeviceAdminReceiver

/** The four special grants the spec's Android permissions checklist calls for. */
enum class SpecialPermission {
    ACCESSIBILITY_SERVICE,
    USAGE_ACCESS,
    DEVICE_ADMIN,
    NOTIFICATION_POLICY_ACCESS,
}

fun isGranted(context: Context, permission: SpecialPermission): Boolean = when (permission) {
    SpecialPermission.ACCESSIBILITY_SERVICE -> isAccessibilityServiceEnabled(context)
    SpecialPermission.USAGE_ACCESS -> isUsageAccessGranted(context)
    SpecialPermission.DEVICE_ADMIN -> isDeviceAdminActive(context)
    SpecialPermission.NOTIFICATION_POLICY_ACCESS -> isNotificationPolicyAccessGranted(context)
}

/** Intent that takes the user to the right place to grant this permission. */
fun settingsIntentFor(context: Context, permission: SpecialPermission): Intent = when (permission) {
    SpecialPermission.ACCESSIBILITY_SERVICE ->
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    SpecialPermission.USAGE_ACCESS ->
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    SpecialPermission.DEVICE_ADMIN ->
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, deviceAdminComponentName(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Makes Agasthiyar hard to uninstall in a low-willpower moment.",
            )
        }

    SpecialPermission.NOTIFICATION_POLICY_ACCESS ->
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
}

private fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = ComponentName(context, AgasthiyarAccessibilityService::class.java).flattenToString()
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: return false
    return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
}

private fun isUsageAccessGranted(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName,
    )
    return mode == AppOpsManager.MODE_ALLOWED
}

private fun isDeviceAdminActive(context: Context): Boolean {
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    return dpm.isAdminActive(deviceAdminComponentName(context))
}

private fun isNotificationPolicyAccessGranted(context: Context): Boolean {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    return nm.isNotificationPolicyAccessGranted
}

private fun deviceAdminComponentName(context: Context) =
    ComponentName(context, AgasthiyarDeviceAdminReceiver::class.java)
