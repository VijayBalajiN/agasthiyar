package com.agasthiyar.guard.ui.settings

import android.app.Application
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agasthiyar.guard.AgasthiyarApplication
import com.agasthiyar.guard.data.LaunchableApp
import com.agasthiyar.guard.data.getLaunchableApps
import com.agasthiyar.guard.data.local.AppMode
import com.agasthiyar.guard.data.local.OverrideHistoryEntity
import com.agasthiyar.guard.data.local.TrackedAppEntity
import com.agasthiyar.guard.data.repository.DEFAULT_SEED_APPS
import com.agasthiyar.guard.deviceadmin.AgasthiyarDeviceAdminReceiver
import com.agasthiyar.guard.deviceadmin.UninstallCooldownState
import com.agasthiyar.guard.deviceadmin.uninstallCooldownState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val SEED_PACKAGE_NAMES = DEFAULT_SEED_APPS.map { it.packageName }.toSet()

data class OtherAppUi(val packageName: String, val displayName: String, val isWork: Boolean)

data class SettingsUiState(
    val flaggedApps: List<TrackedAppEntity> = emptyList(),
    val otherApps: List<OtherAppUi> = emptyList(),
    val history: List<OverrideHistoryEntity> = emptyList(),
    val protectUninstallEnabled: Boolean = true,
    val cooldownState: UninstallCooldownState = UninstallCooldownState.NotRequested,
    val hasApiKey: Boolean = false,
    val youtubeBlockNonSubscriptionVideos: Boolean = true,
)

const val YOUTUBE_PACKAGE_NAME = "com.google.android.youtube"

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app get() = getApplication<AgasthiyarApplication>()
    private val deviceAdminComponent
        get() = ComponentName(app, AgasthiyarDeviceAdminReceiver::class.java)

    private val _launchableApps = MutableStateFlow<List<LaunchableApp>>(emptyList())
    private val _hasApiKey = MutableStateFlow(app.apiKeyStore.getApiKey() != null)

    val uiState: StateFlow<SettingsUiState> = combine(
        app.appRulesRepository.observeAll(),
        app.overrideRepository.observeHistory(),
        app.settingsStore.protectUninstallEnabled,
        app.settingsStore.uninstallCooldownRequestedAt,
        _launchableApps,
        _hasApiKey,
        app.settingsStore.youtubeBlockNonSubscriptionVideos,
    ) { values ->
        val trackedApps = values[0] as List<TrackedAppEntity>
        val history = values[1] as List<OverrideHistoryEntity>
        val protectEnabled = values[2] as Boolean
        val cooldownRequestedAt = values[3] as Long?
        val launchableApps = values[4] as List<LaunchableApp>
        val hasApiKey = values[5] as Boolean
        val youtubeBlockNonSubscriptionVideos = values[6] as Boolean

        val workFlags = trackedApps.associate { it.packageName to it.isWork }
        val otherApps = launchableApps
            .filter { it.packageName !in SEED_PACKAGE_NAMES && it.packageName != app.packageName }
            .map { OtherAppUi(it.packageName, it.displayName, workFlags[it.packageName] ?: false) }

        SettingsUiState(
            flaggedApps = trackedApps.filter { it.packageName in SEED_PACKAGE_NAMES },
            otherApps = otherApps,
            history = history,
            protectUninstallEnabled = protectEnabled,
            cooldownState = uninstallCooldownState(cooldownRequestedAt),
            hasApiKey = hasApiKey,
            youtubeBlockNonSubscriptionVideos = youtubeBlockNonSubscriptionVideos,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    init {
        _launchableApps.value = getLaunchableApps(app)
    }

    fun setApiKey(key: String) {
        app.apiKeyStore.setApiKey(key)
        _hasApiKey.value = true
    }

    fun clearApiKey() {
        app.apiKeyStore.clearApiKey()
        _hasApiKey.value = false
    }

    fun setAppMode(packageName: String, displayName: String, mode: AppMode) {
        viewModelScope.launch { app.appRulesRepository.setMode(packageName, displayName, mode) }
    }

    fun setOtherAppWork(packageName: String, displayName: String, isWork: Boolean) {
        viewModelScope.launch { app.appRulesRepository.setWork(packageName, displayName, isWork) }
    }

    fun setYoutubeBlockNonSubscriptionVideos(enabled: Boolean) {
        viewModelScope.launch { app.settingsStore.setYoutubeBlockNonSubscriptionVideos(enabled) }
    }

    fun setProtectUninstallEnabled(enabled: Boolean) {
        viewModelScope.launch { app.settingsStore.setProtectUninstallEnabled(enabled) }
    }

    fun requestUninstallRemoval() {
        viewModelScope.launch { app.settingsStore.setUninstallCooldownRequestedAt(System.currentTimeMillis()) }
    }

    fun cancelUninstallRemovalRequest() {
        viewModelScope.launch { app.settingsStore.setUninstallCooldownRequestedAt(null) }
    }

    /** Only reachable once the cooldown has actually elapsed — see [UninstallCooldownState]. */
    fun confirmUninstallRemoval() {
        val dpm = app.getSystemService(DevicePolicyManager::class.java)
        dpm.removeActiveAdmin(deviceAdminComponent)
        viewModelScope.launch { app.settingsStore.setUninstallCooldownRequestedAt(null) }
    }
}
