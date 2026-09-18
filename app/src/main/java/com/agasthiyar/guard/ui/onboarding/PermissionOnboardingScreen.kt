package com.agasthiyar.guard.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.agasthiyar.guard.permissions.SpecialPermission
import com.agasthiyar.guard.permissions.isGranted
import com.agasthiyar.guard.permissions.settingsIntentFor
import com.agasthiyar.guard.ui.components.AgasthiyarCard

private data class PermissionInfo(
    val permission: SpecialPermission,
    val title: String,
    val description: String,
)

private val PERMISSIONS = listOf(
    PermissionInfo(
        SpecialPermission.ACCESSIBILITY_SERVICE,
        "Accessibility Service",
        "Detects which app is in the foreground so Block mode and Restricted-mode nav limits can actually enforce anything.",
    ),
    PermissionInfo(
        SpecialPermission.USAGE_ACCESS,
        "Usage Access",
        "Powers screen-time and unlock counts, and the long-use check-in timer.",
    ),
    PermissionInfo(
        SpecialPermission.DEVICE_ADMIN,
        "Device Admin",
        "Makes Agasthiyar hard to uninstall or disable in a low-willpower moment.",
    ),
    PermissionInfo(
        SpecialPermission.NOTIFICATION_POLICY_ACCESS,
        "Notification Policy Access",
        "Lets class-lock silence everything except repeat callers during class windows.",
    ),
)

@Composable
fun PermissionOnboardingScreen(onAllGranted: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var grantedState by remember {
        mutableStateOf(PERMISSIONS.associate { it.permission to isGranted(context, it.permission) })
    }

    fun refresh() {
        grantedState = PERMISSIONS.associate { it.permission to isGranted(context, it.permission) }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val allGranted = grantedState.values.all { it }

    // `enableEdgeToEdge()` in MainActivity draws content behind system bars by default; without
    // this, the "Continue" button at the bottom can end up partly or fully underneath a
    // 3-button navigation bar (found live on a Samsung One UI device — not an issue on the
    // gesture-nav emulator this was first tested on).
    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp)) {
        Text(
            "A few permissions first",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            "Every one of these is required for the system to actually enforce anything — none of this works on willpower alone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(PERMISSIONS) { info ->
                val granted = grantedState[info.permission] == true
                AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
                    Text(info.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        info.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    )
                    Text(
                        if (granted) "Granted" else "Not granted",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (granted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    if (!granted) {
                        Button(onClick = { context.startActivity(settingsIntentFor(context, info.permission)) }) {
                            Text("Grant")
                        }
                    }
                }
            }
        }

        Button(
            onClick = onAllGranted,
            enabled = allGranted,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        ) {
            Text(if (allGranted) "Continue" else "Grant all four to continue")
        }
    }
}
