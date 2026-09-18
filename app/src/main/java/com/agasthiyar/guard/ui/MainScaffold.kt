package com.agasthiyar.guard.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.agasthiyar.guard.R
import com.agasthiyar.guard.ui.dashboard.DashboardScreen
import com.agasthiyar.guard.ui.habits.HabitsScreen
import com.agasthiyar.guard.ui.pomodoro.PomodoroScreen
import com.agasthiyar.guard.ui.schedule.ScheduleScreen
import com.agasthiyar.guard.ui.settings.SettingsScreen

private enum class AgasthiyarTab(val label: String, val iconRes: Int) {
    DASHBOARD("Dashboard", R.drawable.ic_tab_dashboard),
    FOCUS("Focus", R.drawable.ic_tab_focus),
    HABITS("Habits", R.drawable.ic_tab_habits),
    SCHEDULE("Schedule", R.drawable.ic_tab_schedule),
    SETTINGS("Settings", R.drawable.ic_tab_settings),
}

/** The three-tab shell from the prototype. Dashboard/Schedule are placeholders until their build-order step. */
@Composable
fun MainScaffold() {
    var selectedTab by remember { mutableStateOf(AgasthiyarTab.DASHBOARD) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                AgasthiyarTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                painter = painterResource(id = tab.iconRes),
                                contentDescription = tab.label,
                            )
                        },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        when (selectedTab) {
            AgasthiyarTab.DASHBOARD -> Box(modifier = Modifier.padding(innerPadding)) { DashboardScreen() }
            AgasthiyarTab.FOCUS -> Box(modifier = Modifier.padding(innerPadding)) { PomodoroScreen() }
            AgasthiyarTab.HABITS -> Box(modifier = Modifier.padding(innerPadding)) { HabitsScreen() }
            AgasthiyarTab.SCHEDULE -> Box(modifier = Modifier.padding(innerPadding)) { ScheduleScreen() }
            AgasthiyarTab.SETTINGS -> Box(modifier = Modifier.padding(innerPadding)) { SettingsScreen() }
        }
    }
}
