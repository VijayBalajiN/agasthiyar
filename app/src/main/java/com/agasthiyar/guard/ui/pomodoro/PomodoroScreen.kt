package com.agasthiyar.guard.ui.pomodoro

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agasthiyar.guard.pomodoro.PomodoroPhase
import com.agasthiyar.guard.pomodoro.PomodoroUiState
import com.agasthiyar.guard.ui.components.AgasthiyarCard
import java.util.concurrent.TimeUnit

@Composable
fun PomodoroScreen(viewModel: PomodoroViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.start() }

    fun startWithPermissionCheck() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.start()
        }
    }

    LazyColumn(
        // Without this, the soft keyboard simply draws on top of the bottom of the list —
        // including the very duration fields the keyboard is open to edit — instead of the
        // list resizing to make room for it.
        modifier = Modifier.fillMaxWidth().imePadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text("Focus timer", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Work in fixed sprints with real breaks — the thing to reach for instead of a scroll.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        item {
            TimerCard(
                state = state,
                onStart = ::startWithPermissionCheck,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onSkip = viewModel::skip,
                onStop = viewModel::stop,
            )
        }

        item {
            Text(
                "${state.sessionsCompletedToday} focus session${if (state.sessionsCompletedToday == 1) "" else "s"} completed today",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            SectionLabel("Durations")
            DurationSettings(
                enabled = !state.isActive,
                workMinutes = state.config.workMinutes,
                shortBreakMinutes = state.config.shortBreakMinutes,
                longBreakMinutes = state.config.longBreakMinutes,
                sessionsBeforeLongBreak = state.config.sessionsBeforeLongBreak,
                onSetWorkMinutes = viewModel::setWorkMinutes,
                onSetShortBreakMinutes = viewModel::setShortBreakMinutes,
                onSetLongBreakMinutes = viewModel::setLongBreakMinutes,
                onSetSessionsBeforeLongBreak = viewModel::setSessionsBeforeLongBreak,
            )
            if (state.isActive) {
                Text(
                    "Stop the current session to change durations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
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
private fun TimerCard(
    state: PomodoroUiState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
) {
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                phaseLabel(state.phase),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                formatDuration(state.remainingMillis),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            val progress = if (state.totalMillisForPhase > 0) {
                1f - (state.remainingMillis.toFloat() / state.totalMillisForPhase.toFloat())
            } else {
                0f
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    !state.isActive -> Button(onClick = onStart) { Text("Start") }
                    state.isPaused -> Button(onClick = onResume) { Text("Resume") }
                    else -> Button(onClick = onPause) { Text("Pause") }
                }
                if (state.isActive) {
                    OutlinedButton(onClick = onSkip) { Text("Skip") }
                    OutlinedButton(onClick = onStop) { Text("Stop") }
                }
            }
        }
    }
}

@Composable
private fun DurationSettings(
    enabled: Boolean,
    workMinutes: Int,
    shortBreakMinutes: Int,
    longBreakMinutes: Int,
    sessionsBeforeLongBreak: Int,
    onSetWorkMinutes: (Int) -> Unit,
    onSetShortBreakMinutes: (Int) -> Unit,
    onSetLongBreakMinutes: (Int) -> Unit,
    onSetSessionsBeforeLongBreak: (Int) -> Unit,
) {
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        MinutesField("Focus", workMinutes, enabled, onSetWorkMinutes)
        MinutesField("Short break", shortBreakMinutes, enabled, onSetShortBreakMinutes)
        MinutesField("Long break", longBreakMinutes, enabled, onSetLongBreakMinutes)
        MinutesField(
            "Focus sessions before a long break",
            sessionsBeforeLongBreak,
            enabled,
            onSetSessionsBeforeLongBreak,
            suffix = "",
        )
    }
}

@Composable
private fun MinutesField(
    label: String,
    value: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    suffix: String = " min",
) {
    // `text` used to be keyed on `value` directly (`remember(value) { ... }`), so every
    // keystroke — which calls onChange, which round-trips through DataStore and back into
    // this same `value` param — reset the field mid-edit, scrambling whatever was being
    // typed (observed live: "25" turning into "155", "225"). Fix: only let the external
    // value overwrite the local buffer while the field isn't the one being edited.
    var text by remember { mutableStateOf(value.toString()) }
    var isFocused by remember { mutableStateOf(false) }
    LaunchedEffect(value) {
        if (!isFocused) text = value.toString()
    }
    val focusManager = LocalFocusManager.current

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 12.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { input ->
                text = input.filter { it.isDigit() }.take(3)
                text.toIntOrNull()?.takeIf { it > 0 }?.let(onChange)
            },
            enabled = enabled,
            singleLine = true,
            suffix = if (suffix.isNotEmpty()) ({ Text(suffix) }) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier
                .width(110.dp)
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    // Leaving the field with an empty or invalid buffer (e.g. cleared it and
                    // tapped away) should snap back to the last real value, not leave it blank.
                    if (!focusState.isFocused && text.toIntOrNull()?.let { it > 0 } != true) {
                        text = value.toString()
                    }
                },
        )
    }
}

private fun phaseLabel(phase: PomodoroPhase): String = when (phase) {
    PomodoroPhase.WORK -> "FOCUS"
    PomodoroPhase.SHORT_BREAK -> "SHORT BREAK"
    PomodoroPhase.LONG_BREAK -> "LONG BREAK"
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(millis.coerceAtLeast(0))
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
