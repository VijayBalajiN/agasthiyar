package com.agasthiyar.guard.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agasthiyar.guard.data.local.AppMode
import com.agasthiyar.guard.ui.components.AgasthiyarCard

@Composable
fun DashboardScreen(viewModel: DashboardViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val blockedCount = state.flaggedApps.count { it.mode == AppMode.BLOCK }
    val restrictedCount = state.flaggedApps.count { it.mode == AppMode.RESTRICTED }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Text("Today", style = MaterialTheme.typography.headlineSmall)
            Text(
                "System active — $blockedCount blocked, $restrictedCount restricted.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { StatCard("Screen time (tracked apps)", formatMillis(state.screenTimeMillisToday)) }
            item { StatCard("Unlocks today", state.unlocksToday.toString()) }
            item { StatCard("Blocked attempts", state.blockedAttemptsToday.toString()) }
            item { StatCard("Streak", "${state.streak}d") }
            item { StatCard("Focus sessions", state.pomodoroSessionsToday.toString()) }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String) {
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.headlineMedium)
    }
}

private fun formatMillis(millis: Long): String {
    val totalMinutes = millis / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
