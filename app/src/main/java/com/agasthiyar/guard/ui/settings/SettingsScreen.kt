package com.agasthiyar.guard.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agasthiyar.guard.data.local.AppMode
import com.agasthiyar.guard.data.local.OverrideHistoryEntity
import com.agasthiyar.guard.data.local.TrackedAppEntity
import com.agasthiyar.guard.deviceadmin.UninstallCooldownState
import com.agasthiyar.guard.ui.components.AgasthiyarCard
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineSmall)
            Text(
                "What's blocked, what's restricted, and how hard it is to get around.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        item { SectionLabel("Apps") }
        items(state.flaggedApps, key = { it.packageName }) { app ->
            FlaggedAppRow(
                app,
                onSetMode = { mode -> viewModel.setAppMode(app.packageName, app.displayName, mode) },
                youtubeBlockNonSubscriptionVideos = state.youtubeBlockNonSubscriptionVideos,
                onSetYoutubeBlockNonSubscriptionVideos = viewModel::setYoutubeBlockNonSubscriptionVideos,
            )
        }

        item {
            SectionLabel("Long-use check-ins")
            Text(
                "Any app you can spend time in gets a check-in after a while — except the ones you mark Work.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        items(state.otherApps, key = { it.packageName }) { app ->
            OtherAppRow(
                app.displayName,
                app.isWork,
                onSetWork = { isWork -> viewModel.setOtherAppWork(app.packageName, app.displayName, isWork) },
            )
        }

        item {
            SectionLabel("Protection")
            ProtectionCard(
                protectEnabled = state.protectUninstallEnabled,
                cooldownState = state.cooldownState,
                onToggleProtect = viewModel::setProtectUninstallEnabled,
                onRequestRemoval = viewModel::requestUninstallRemoval,
                onCancelRemoval = viewModel::cancelUninstallRemovalRequest,
                onConfirmRemoval = viewModel::confirmUninstallRemoval,
            )
        }

        item {
            SectionLabel("Override reason judgment")
            ApiKeyCard(
                hasApiKey = state.hasApiKey,
                onSetApiKey = viewModel::setApiKey,
                onClearApiKey = viewModel::clearApiKey,
            )
        }

        item {
            SectionLabel("Override history")
            if (state.history.isEmpty()) {
                Text(
                    "No overrides yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(state.history, key = { it.id }) { entry -> HistoryRow(entry) }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun FlaggedAppRow(
    app: TrackedAppEntity,
    onSetMode: (AppMode) -> Unit,
    youtubeBlockNonSubscriptionVideos: Boolean,
    onSetYoutubeBlockNonSubscriptionVideos: (Boolean) -> Unit,
) {
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Text(app.displayName, style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppMode.entries.forEach { mode ->
                val selected = app.mode == mode
                if (selected) {
                    Button(onClick = { onSetMode(mode) }) { Text(mode.name) }
                } else {
                    OutlinedButton(onClick = { onSetMode(mode) }) { Text(mode.name) }
                }
            }
        }
        if (app.packageName == YOUTUBE_PACKAGE_NAME && app.mode == AppMode.RESTRICTED) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Block videos not from Subscriptions",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Switch(
                    checked = youtubeBlockNonSubscriptionVideos,
                    onCheckedChange = onSetYoutubeBlockNonSubscriptionVideos,
                )
            }
            Text(
                "Closes recommendations, the related-videos sidebar, and autoplay-next — all " +
                    "just different ways to reach a video that wasn't opened from Subscriptions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun OtherAppRow(displayName: String, isWork: Boolean, onSetWork: (Boolean) -> Unit) {
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(displayName, style = MaterialTheme.typography.bodyLarge)
            Row {
                Text(
                    if (isWork) "Work" else "Watched",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp, end = 8.dp),
                )
                Switch(checked = isWork, onCheckedChange = onSetWork)
            }
        }
    }
}

@Composable
private fun ProtectionCard(
    protectEnabled: Boolean,
    cooldownState: UninstallCooldownState,
    onToggleProtect: (Boolean) -> Unit,
    onRequestRemoval: () -> Unit,
    onCancelRemoval: () -> Unit,
    onConfirmRemoval: () -> Unit,
) {
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Hard to uninstall", style = MaterialTheme.typography.titleMedium)
            Switch(checked = protectEnabled, onCheckedChange = onToggleProtect)
        }
        if (protectEnabled) {
            Text(
                "Removing the app requires a 3-day cooldown request — no single-tap uninstall.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            )
            when (cooldownState) {
                UninstallCooldownState.NotRequested ->
                    OutlinedButton(onClick = onRequestRemoval, modifier = Modifier.fillMaxWidth()) {
                        Text("Request removal")
                    }

                is UninstallCooldownState.CoolingDown -> {
                    Text(
                        "${cooldownState.daysRemaining} day(s) remaining before you can remove Agasthiyar.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        textAlign = TextAlign.Center,
                    )
                    OutlinedButton(onClick = onCancelRemoval, modifier = Modifier.fillMaxWidth()) {
                        Text("Cancel removal request")
                    }
                }

                UninstallCooldownState.ReadyToConfirm ->
                    Button(onClick = onConfirmRemoval, modifier = Modifier.fillMaxWidth()) {
                        Text("Confirm removal now")
                    }
            }
        }
    }
}

@Composable
private fun ApiKeyCard(hasApiKey: Boolean, onSetApiKey: (String) -> Unit, onClearApiKey: () -> Unit) {
    var keyInput by remember { mutableStateOf("") }

    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Sends only the reason text you type when requesting an override — straight to " +
                "Anthropic's API with your own key, never through any server of ours. Without a " +
                "key, a local heuristic judges reasons instead (still rejects lazy ones).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        if (hasApiKey) {
            Text(
                "API key saved.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            OutlinedButton(onClick = onClearApiKey, modifier = Modifier.fillMaxWidth()) {
                Text("Remove API key")
            }
        } else {
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                placeholder = { Text("sk-ant-...") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Button(
                onClick = { onSetApiKey(keyInput); keyInput = "" },
                enabled = keyInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("Save API key") }
        }
    }
}

@Composable
private fun HistoryRow(entry: OverrideHistoryEntity) {
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(entry.appDisplayName, style = MaterialTheme.typography.bodyLarge)
            Text(
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(entry.timestampMillis)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            entry.reason,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
