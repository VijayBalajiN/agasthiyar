package com.agasthiyar.guard.deviceadmin

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/**
 * Being an active admin at all is what blocks casual uninstall/disable. The in-app
 * removal flow (Section 6's 3-day cooldown) lives in the Settings screen, not here —
 * this receiver can only add friction to the OS's own deactivation dialog, not block it.
 */
class AgasthiyarDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        "Removing Agasthiyar this way skips its 3-day removal cooldown. Use Settings inside " +
            "the app instead if you want that safeguard to count for something."
}
