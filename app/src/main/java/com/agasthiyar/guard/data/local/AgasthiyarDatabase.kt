package com.agasthiyar.guard.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TrackedAppEntity::class,
        OverrideHistoryEntity::class,
        ClassScheduleEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AgasthiyarDatabase : RoomDatabase() {
    abstract fun trackedAppDao(): TrackedAppDao
    abstract fun overrideHistoryDao(): OverrideHistoryDao
    abstract fun classScheduleDao(): ClassScheduleDao
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var instance: AgasthiyarDatabase? = null

        /** Adds the habit tracker's tables — an explicit migration rather than a destructive
         * fallback, since by the time this shipped there was real on-device history (override
         * log, class schedule) not worth wiping over an unrelated feature addition. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habits` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_completions` (
                        `habitId` INTEGER NOT NULL,
                        `date` TEXT NOT NULL,
                        PRIMARY KEY(`habitId`, `date`),
                        FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): AgasthiyarDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AgasthiyarDatabase::class.java,
                    "agasthiyar.db",
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
