package com.agasthiyar.guard.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackedAppDao {
    @Query("SELECT * FROM tracked_apps ORDER BY displayName ASC")
    fun observeAll(): Flow<List<TrackedAppEntity>>

    @Query("SELECT * FROM tracked_apps WHERE packageName = :packageName")
    suspend fun getByPackage(packageName: String): TrackedAppEntity?

    @Upsert
    suspend fun upsert(app: TrackedAppEntity)

    @Upsert
    suspend fun upsertAll(apps: List<TrackedAppEntity>)

    @Query("SELECT COUNT(*) FROM tracked_apps")
    suspend fun count(): Int
}
