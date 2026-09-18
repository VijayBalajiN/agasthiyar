package com.agasthiyar.guard.data.repository

import com.agasthiyar.guard.data.local.AppMode
import com.agasthiyar.guard.data.local.TrackedAppDao
import com.agasthiyar.guard.data.local.TrackedAppEntity
import kotlinx.coroutines.flow.Flow

/** The seed list from the spec's Section 1 default table, keyed by real Android package name. */
data class SeedApp(val packageName: String, val displayName: String, val mode: AppMode)

val DEFAULT_SEED_APPS = listOf(
    SeedApp("com.instagram.android", "Instagram", AppMode.RESTRICTED),
    SeedApp("com.google.android.youtube", "YouTube", AppMode.RESTRICTED),
    SeedApp("com.zhiliaoapp.musically", "TikTok", AppMode.BLOCK),
    SeedApp("com.twitter.android", "X", AppMode.BLOCK),
    SeedApp("com.reddit.frontpage", "Reddit", AppMode.OFF),
    SeedApp("com.snapchat.android", "Snapchat", AppMode.OFF),
)

class AppRulesRepository(private val dao: TrackedAppDao) {

    fun observeAll(): Flow<List<TrackedAppEntity>> = dao.observeAll()

    /** Any app with no row is assumed [AppMode.OFF], matching the spec's stated default. */
    suspend fun getMode(packageName: String): AppMode = dao.getByPackage(packageName)?.mode ?: AppMode.OFF

    /** Null means this package isn't one Agasthiyar is tracking at all. */
    suspend fun getEntity(packageName: String): TrackedAppEntity? = dao.getByPackage(packageName)

    suspend fun seedDefaultsIfEmpty() {
        if (dao.count() > 0) return
        dao.upsertAll(
            DEFAULT_SEED_APPS.map { seed ->
                TrackedAppEntity(seed.packageName, seed.displayName, seed.mode, isWork = false)
            },
        )
    }

    suspend fun setMode(packageName: String, displayName: String, mode: AppMode) {
        val existing = dao.getByPackage(packageName)
        dao.upsert(
            existing?.copy(mode = mode)
                ?: TrackedAppEntity(packageName, displayName, mode, isWork = false),
        )
    }

    suspend fun setWork(packageName: String, displayName: String, isWork: Boolean) {
        val existing = dao.getByPackage(packageName)
        dao.upsert(
            existing?.copy(isWork = isWork)
                ?: TrackedAppEntity(packageName, displayName, AppMode.OFF, isWork = isWork),
        )
    }
}
