package com.agasthiyar.guard.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ClassScheduleDao {
    @Query("SELECT * FROM class_schedule ORDER BY dayOfWeek ASC, startMinuteOfDay ASC")
    fun observeAll(): Flow<List<ClassScheduleEntity>>

    @Insert
    suspend fun insert(entry: ClassScheduleEntity)

    @Delete
    suspend fun delete(entry: ClassScheduleEntity)

    @Insert
    suspend fun insertAll(entries: List<ClassScheduleEntity>)

    @Query("DELETE FROM class_schedule")
    suspend fun clearAll()

    /** The user supplies their whole weekly timetable at once, so replace it atomically. */
    @Transaction
    suspend fun replaceAll(entries: List<ClassScheduleEntity>) {
        clearAll()
        insertAll(entries)
    }
}
