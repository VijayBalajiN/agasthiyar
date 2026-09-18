package com.agasthiyar.guard.data.repository

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.agasthiyar.guard.data.SettingsStore
import com.agasthiyar.guard.data.local.AgasthiyarDatabase
import com.agasthiyar.guard.data.local.AppMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private lateinit var db: AgasthiyarDatabase
    private lateinit var settingsStore: SettingsStore

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AgasthiyarDatabase::class.java).build()
        settingsStore = SettingsStore(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appRulesRepository_seedDefaultsIfEmpty_seedsOnlyOnce() = runBlocking {
        val repo = AppRulesRepository(db.trackedAppDao())
        repo.seedDefaultsIfEmpty()
        val afterFirstSeed = repo.observeAll().first()
        assertEquals(DEFAULT_SEED_APPS.size, afterFirstSeed.size)

        repo.setMode("com.instagram.android", "Instagram", AppMode.BLOCK)
        repo.seedDefaultsIfEmpty() // should be a no-op now
        val afterSecondSeed = repo.observeAll().first()
        assertEquals(DEFAULT_SEED_APPS.size, afterSecondSeed.size)
        assertEquals(AppMode.BLOCK, afterSecondSeed.first { it.packageName == "com.instagram.android" }.mode)
    }

    @Test
    fun overrideRepository_recordOverride_logsAttemptAndResetsStreak() = runBlocking {
        settingsStore.setStreak(6)
        val repo = OverrideRepository(db.overrideHistoryDao(), settingsStore)

        repo.recordOverride("com.instagram.android", "Instagram", "Needed to send a work file over DM.")

        val history = repo.observeHistory().first()
        assertEquals(1, history.size)
        assertEquals("Needed to send a work file over DM.", history.first().reason)
        assertEquals(0, repo.streak.first())
    }
}
