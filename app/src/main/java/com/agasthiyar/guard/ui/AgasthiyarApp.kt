package com.agasthiyar.guard.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.agasthiyar.guard.permissions.SpecialPermission
import com.agasthiyar.guard.permissions.isGranted
import com.agasthiyar.guard.ui.onboarding.PermissionOnboardingScreen

@Composable
fun AgasthiyarApp() {
    val context = LocalContext.current
    // Checked once at launch, not every recomposition — this is what previously always started
    // `false`, showing the onboarding gate on every single app open even when every permission
    // was already granted, instead of only the first time.
    var onboardingComplete by remember {
        mutableStateOf(SpecialPermission.entries.all { isGranted(context, it) })
    }

    if (onboardingComplete) {
        MainScaffold()
    } else {
        PermissionOnboardingScreen(onAllGranted = { onboardingComplete = true })
    }
}
