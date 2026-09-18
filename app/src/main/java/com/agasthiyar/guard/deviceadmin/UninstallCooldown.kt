package com.agasthiyar.guard.deviceadmin

const val UNINSTALL_COOLDOWN_MILLIS = 3 * 24 * 60 * 60 * 1000L

/** Section 6: removing the app takes a real deliberate step, not one tap. */
sealed interface UninstallCooldownState {
    data object NotRequested : UninstallCooldownState
    data class CoolingDown(val daysRemaining: Int) : UninstallCooldownState
    data object ReadyToConfirm : UninstallCooldownState
}

fun uninstallCooldownState(requestedAt: Long?, now: Long = System.currentTimeMillis()): UninstallCooldownState {
    if (requestedAt == null) return UninstallCooldownState.NotRequested
    val elapsed = now - requestedAt
    if (elapsed >= UNINSTALL_COOLDOWN_MILLIS) return UninstallCooldownState.ReadyToConfirm
    val remainingMillis = UNINSTALL_COOLDOWN_MILLIS - elapsed
    val daysRemaining = ((remainingMillis + (24 * 60 * 60 * 1000L) - 1) / (24 * 60 * 60 * 1000L)).toInt()
    return UninstallCooldownState.CoolingDown(daysRemaining)
}
