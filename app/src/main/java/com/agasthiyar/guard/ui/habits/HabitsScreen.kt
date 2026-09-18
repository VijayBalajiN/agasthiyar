package com.agasthiyar.guard.ui.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agasthiyar.guard.ui.components.AgasthiyarCard

@Composable
fun HabitsScreen(viewModel: HabitsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text("Habits", style = MaterialTheme.typography.headlineSmall)
            Text(
                "The other half of the system — track what you're building, not just what you're blocking.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (state.habits.isEmpty()) {
            item {
                Text(
                    "No habits yet — add one below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(state.habits, key = { it.habit.id }) { habitState ->
            HabitRow(
                state = habitState,
                onToggleToday = { done -> viewModel.toggleToday(habitState.habit, done) },
                onDelete = { viewModel.deleteHabit(habitState.habit) },
            )
        }

        item {
            AddHabitCard(onAdd = viewModel::addHabit)
        }
    }
}

@Composable
private fun HabitRow(
    state: HabitUiState,
    onToggleToday: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(state.habit.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (state.currentStreak > 0) {
                        "${state.currentStreak} day${if (state.currentStreak == 1) "" else "s"} streak"
                    } else {
                        "No streak yet"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.doneToday) {
                Button(onClick = { onToggleToday(false) }) { Text("Done") }
            } else {
                OutlinedButton(onClick = { onToggleToday(true) }) { Text("Mark done") }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayStrip(state.recentDays)
            TextButton(onClick = onDelete) { Text("Remove") }
        }
    }
}

@Composable
private fun DayStrip(days: List<Boolean>) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        days.forEach { done ->
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

@Composable
private fun AddHabitCard(onAdd: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Text("Add a habit", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text("e.g. Read a chapter, No YouTube") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )
        Button(
            onClick = { onAdd(name); name = "" },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        ) { Text("Add") }
    }
}
