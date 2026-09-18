package com.agasthiyar.guard.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One row per successful override — Section 2 step 5: logged locally, never synced as-is. */
@Entity(tableName = "override_history")
data class OverrideHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appDisplayName: String,
    val timestampMillis: Long,
    val reason: String,
)
