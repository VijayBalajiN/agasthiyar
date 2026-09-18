package com.agasthiyar.guard.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One row per app the user has configured — either one of the seeded flagged apps
 * (Instagram, YouTube, etc., which have a real [mode]) or any other installed app
 * that's been marked Work (exempt from long-use check-ins). An app with no row here
 * is assumed [AppMode.OFF] and not Work, matching the spec's stated defaults.
 */
@Entity(tableName = "tracked_apps")
data class TrackedAppEntity(
    @PrimaryKey val packageName: String,
    val displayName: String,
    val mode: AppMode,
    val isWork: Boolean,
)
