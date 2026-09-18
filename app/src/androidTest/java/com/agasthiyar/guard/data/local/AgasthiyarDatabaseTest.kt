package com.agasthiyar.guard.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AgasthiyarDatabaseTest {
    private lateinit var db: AgasthiyarDatabase

    @Before
    fun createDb() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AgasthiyarDatabase::class.java).build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun trackedApp_upsertAndRead_roundTrips() = runBlocking {
        val dao = db.trackedAppDao()
        dao.upsert(TrackedAppEntity("com.instagram.android", "Instagram", AppMode.RESTRICTED, isWork = false))

        val stored = dao.getByPackage("com.instagram.android")
        assertEquals("Instagram", stored?.displayName)
        assertEquals(AppMode.RESTRICTED, stored?.mode)

        dao.upsert(stored!!.copy(mode = AppMode.BLOCK))
        assertEquals(AppMode.BLOCK, dao.getByPackage("com.instagram.android")?.mode)
    }

    @Test
    fun overrideHistory_insert_appearsNewestFirst() = runBlocking {
        val dao = db.overrideHistoryDao()
        dao.insert(OverrideHistoryEntity(packageName = "com.instagram.android", appDisplayName = "Instagram", timestampMillis = 1000, reason = "first"))
        dao.insert(OverrideHistoryEntity(packageName = "com.instagram.android", appDisplayName = "Instagram", timestampMillis = 2000, reason = "second"))

        val history = dao.observeAll().first()
        assertEquals(2, history.size)
        assertEquals("second", history.first().reason)
    }

    @Test
    fun classSchedule_replaceAll_clearsPreviousWeek() = runBlocking {
        val dao = db.classScheduleDao()
        dao.replaceAll(listOf(ClassScheduleEntity(dayOfWeek = 2, startMinuteOfDay = 540, endMinuteOfDay = 630, className = "Data Structures")))
        assertEquals(1, dao.observeAll().first().size)

        dao.replaceAll(listOf(ClassScheduleEntity(dayOfWeek = 3, startMinuteOfDay = 660, endMinuteOfDay = 750, className = "Linear Algebra")))
        val schedule = dao.observeAll().first()
        assertEquals(1, schedule.size)
        assertEquals("Linear Algebra", schedule.first().className)
    }
}
