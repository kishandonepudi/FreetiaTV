package com.freetia.tv.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.freetia.tv.FreetiaApp
import java.util.concurrent.TimeUnit

/**
 * Refreshes the channel-language directory at most once a week, only on a network, and only while "Find channel
 * languages online" is on. A failed download leaves the old table and languages in place.
 */
class LanguageDirectoryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as FreetiaApp
        val settings = app.settings
        if (!settings.languageDirectoryEnabled.get()) return Result.success()
        val now = System.currentTimeMillis()
        if (now - settings.languageDirectoryFetchedAt.get() < REFRESH_MS) return Result.success()
        if (app.memoryGuard.shouldDeferBackgroundWork()) return Result.retry()

        val directory = app.languageDirectory
        if (!directory.download()) return Result.retry()
        // Stamped only once every playlist is tagged, so an interrupted run is picked up again rather than skipped.
        val done = directory.applyToAll(
            app.database.playlistDao().getAll().map { it.id }, useDirectory = true,
            shouldStop = { isStopped || app.memoryGuard.shouldDeferBackgroundWork() },
        )
        if (!done) return Result.retry()
        settings.languageDirectoryFetchedAt.set(now)
        return Result.success()
    }

    companion object {
        private const val NAME = "language_directory"
        const val REFRESH_MS = 7L * 24 * 60 * 60 * 1000

        /** Queues the daily check while the setting is on (the worker itself enforces the 7 days) and cancels it when off. */
        fun schedule(context: Context, enabled: Boolean) {
            val work = WorkManager.getInstance(context)
            if (!enabled) {
                work.cancelUniqueWork(NAME)
                return
            }
            val request = PeriodicWorkRequestBuilder<LanguageDirectoryWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            work.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
