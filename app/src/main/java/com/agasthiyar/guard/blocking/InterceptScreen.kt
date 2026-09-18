package com.agasthiyar.guard.blocking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun InterceptScreen(
    appName: String,
    step: InterceptStep,
    onClose: () -> Unit,
    onStartOverride: () -> Unit,
    onConfirmReason: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
        )
        Spacer(modifier = Modifier.height(18.dp))

        when (step) {
            InterceptStep.Blocked -> BlockedContent(appName, onClose, onStartOverride)
            is InterceptStep.Delay -> DelayContent(step.secondsLeft, onClose)
            is InterceptStep.Reason -> ReasonContent(step.checking, step.rejection, onClose, onConfirmReason)
            InterceptStep.Unlocked -> UnlockedContent(onClose)
        }
    }
}

@Composable
private fun StepIndicator(stepsDone: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        repeat(3) { i ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .background(
                        if (i < stepsDone) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                    ),
            )
        }
    }
    Spacer(modifier = Modifier.height(22.dp))
}

@Composable
private fun ColumnScope.BlockedContent(appName: String, onClose: () -> Unit, onStartOverride: () -> Unit) {
    Text("$appName is blocked", style = MaterialTheme.typography.headlineSmall)
    Text(
        "This app is off-limits right now. That's the system working as designed.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
    Spacer(modifier = Modifier.weight(1f))
    Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    Spacer(modifier = Modifier.height(10.dp))
    OutlinedButton(onClick = onStartOverride, modifier = Modifier.fillMaxWidth()) { Text("Request override") }
}

@Composable
private fun ColumnScope.DelayContent(secondsLeft: Int, onClose: () -> Unit) {
    StepIndicator(stepsDone = 1)
    Text("Step 1 — Wait it out", style = MaterialTheme.typography.headlineSmall)
    Text(
        "If the urge is still there once this reaches zero, you can continue.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
    Spacer(modifier = Modifier.weight(1f))
    Text(
        "%d:%02d".format(secondsLeft / 60, secondsLeft % 60),
        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Text(
        "Most urges pass before this hits zero.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.weight(1f))
    Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Never mind, stay blocked") }
}

@Composable
private fun ColumnScope.ReasonContent(
    checking: Boolean,
    rejection: String?,
    onClose: () -> Unit,
    onConfirmReason: (String) -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    StepIndicator(stepsDone = 2)
    Text("Step 2 — Explain why", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Write the actual reason. Vague or lazy answers get bounced back.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
    )
    OutlinedTextField(
        value = reason,
        onValueChange = { reason = it },
        enabled = !checking,
        placeholder = { Text("Why do you need this right now?") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 3,
    )
    Text(
        "${reason.trim().length}/$MIN_REASON_LENGTH characters",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        textAlign = TextAlign.End,
    )
    if (rejection != null) {
        Text(
            rejection,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    Spacer(modifier = Modifier.weight(1f))
    Button(onClick = onClose, modifier = Modifier.fillMaxWidth(), enabled = !checking) {
        Text("Never mind, stay blocked")
    }
    Spacer(modifier = Modifier.height(10.dp))
    OutlinedButton(
        onClick = { onConfirmReason(reason) },
        enabled = !checking && reason.trim().length >= MIN_REASON_LENGTH,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(if (checking) "Checking your reason…" else "Unlock for 5 minutes")
    }
}

@Composable
private fun ColumnScope.UnlockedContent(onClose: () -> Unit) {
    Text("Unlocked for 5 minutes", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Logged to your override history.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
    Spacer(modifier = Modifier.weight(1f))
    Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Return to dashboard") }
}
