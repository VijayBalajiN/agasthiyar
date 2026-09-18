package com.agasthiyar.guard.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OverrideHistoryDao {
    @Query("SELECT * FROM override_history ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<OverrideHistoryEntity>>

    @Insert
    suspend fun insert(entry: OverrideHistoryEntity)

    @Query("SELECT COUNT(*) FROM override_history")
    suspend fun count(): Int
}
