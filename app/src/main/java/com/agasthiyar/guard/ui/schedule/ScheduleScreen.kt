package com.agasthiyar.guard.ui.schedule

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agasthiyar.guard.data.local.ClassScheduleEntity
import com.agasthiyar.guard.ui.components.AgasthiyarCard

private val DAY_LABELS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat") // index+1 == Calendar.DAY_OF_WEEK

@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    var editingBedtime by remember { mutableStateOf(false) }
    var editingWakeTime by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text("Schedule", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Locks apply automatically during these windows — nothing to remember to turn on.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        item {
            Text(
                "Sleep lock",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
                TimeRow("Bedtime cutoff", state.bedtimeCutoff, onClick = { editingBedtime = true })
                TimeRow("Wake time", state.wakeTime, onClick = { editingWakeTime = true })
                Text(
                    "At the cutoff, every flagged app — including ones normally in Restricted mode — " +
                        "drops to fully blocked until wake time. Calls and real messaging are never " +
                        "affected, at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }

        item {
            Text(
                "Class lock",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
                ToggleRow(
                    "Lock blocked apps during class",
                    state.classLockEnabled,
                    onToggle = viewModel::setClassLockEnabled,
                )
                if (state.classLockEnabled) {
                    ToggleRow(
                        "Silence everything except repeat callers",
                        state.classSilenceEnabled,
                        onToggle = viewModel::setClassSilenceEnabled,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        items(state.classSchedule.size) { index ->
            val entry = state.classSchedule[index]
            ClassEntryRow(entry, onDelete = { viewModel.removeClassEntry(entry) })
        }

        item {
            AddClassCard(onAdd = viewModel::addClassEntry)
        }
    }

    if (editingBedtime) {
        TimePickerDialog(
            initial = state.bedtimeCutoff,
            onDismiss = { editingBedtime = false },
            onConfirm = { viewModel.setBedtimeCutoff(it); editingBedtime = false },
        )
    }
    if (editingWakeTime) {
        TimePickerDialog(
            initial = state.wakeTime,
            onDismiss = { editingWakeTime = false },
            onConfirm = { viewModel.setWakeTime(it); editingWakeTime = false },
        )
    }
}

@Composable
private fun ClassEntryRow(entry: ClassScheduleEntity, onDelete: () -> Unit) {
    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(entry.className, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${DAY_LABELS[entry.dayOfWeek - 1]} · ${formatMinuteOfDay(entry.startMinuteOfDay)}" +
                        "–${formatMinuteOfDay(entry.endMinuteOfDay)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onDelete) { Text("Remove") }
        }
    }
}

@Composable
private fun AddClassCard(onAdd: (dayOfWeek: Int, start: Int, end: Int, name: String) -> Unit) {
    var selectedDay by remember { mutableStateOf(2) } // Monday
    var startTime by remember { mutableStateOf("09:00") }
    var endTime by remember { mutableStateOf("10:30") }
    var className by remember { mutableStateOf("") }
    var editingStart by remember { mutableStateOf(false) }
    var editingEnd by remember { mutableStateOf(false) }

    AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
        Text("Add a class", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DAY_LABELS.forEachIndexed { index, label ->
                FilterChip(
                    selected = selectedDay == index + 1,
                    onClick = { selectedDay = index + 1 },
                    label = { Text(label) },
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { editingStart = true }) { Text("Start: $startTime") }
            TextButton(onClick = { editingEnd = true }) { Text("End: $endTime") }
        }
        OutlinedTextField(
            value = className,
            onValueChange = { className = it },
            placeholder = { Text("Class name") },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )
        Button(
            onClick = {
                onAdd(selectedDay, minuteOfDay(startTime), minuteOfDay(endTime), className.trim())
                className = ""
            },
            enabled = className.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        ) { Text("Add") }
    }

    if (editingStart) {
        TimePickerDialog(startTime, onDismiss = { editingStart = false }, onConfirm = { startTime = it; editingStart = false })
    }
    if (editingEnd) {
        TimePickerDialog(endTime, onDismiss = { editingEnd = false }, onConfirm = { endTime = it; editingEnd = false })
    }
}

private fun minuteOfDay(hhmm: String): Int {
    val (h, m) = hhmm.split(":").map { it.toInt() }
    return h * 60 + m
}

private fun formatMinuteOfDay(minutes: Int): String =
    "%02d:%02d".format(minutes / 60, minutes % 60)

@Composable
private fun TimeRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        TextButton(onClick = onClick) { Text(value) }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val (initialHour, initialMinute) = remember(initial) {
        initial.split(":").map { it.toInt() }.let { it[0] to it[1] }
    }
    val pickerState: TimePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true,
    )

    Dialog(onDismissRequest = onDismiss) {
        AgasthiyarCard(modifier = Modifier.fillMaxWidth()) {
            TimePicker(state = pickerState)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = {
                        val hh = pickerState.hour.toString().padStart(2, '0')
                        val mm = pickerState.minute.toString().padStart(2, '0')
                        onConfirm("$hh:$mm")
                    },
                    modifier = Modifier.padding(start = 8.dp),
                ) { Text("Set") }
            }
        }
    }
}
