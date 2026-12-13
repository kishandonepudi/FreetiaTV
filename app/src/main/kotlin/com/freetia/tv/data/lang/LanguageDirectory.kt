package com.freetia.tv.data.lang

import androidx.room.withTransaction
import com.freetia.tv.data.database.FreetiaDatabase
import com.freetia.tv.data.model.LanguageDirectoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/**
 * Keeps the channel-to-language table and applies languages to the channels in the database.
 */
class LanguageDirectory(
    private val db: FreetiaDatabase,
    http: OkHttpClient,
    url: String = DirectoryFetcher.FEEDS_URL,
) {
    private val fetcher = DirectoryFetcher(http, url)
    private val dao = db.languageDirectoryDao()
    private val channels = db.channelDao()

    /** Replaces the stored directory in one transaction after a full successful download; false keeps the old one. */
    suspend fun download(): Boolean = fetcher.downloadInto { parsed ->
        db.withTransaction {
            dao.clear()
            parsed.entries.chunked(BATCH).forEach { chunk ->
                dao.upsert(chunk.map { LanguageDirectoryEntity(it.key, it.value.joinToString(";")) })
            }
        }
    }

    /**
     * Recomputes `autoLanguage` for one playlist in id-ordered batches and writes only the rows that changed.
     * Without the directory (switched off) only tags and words in the name count. Returns false when [shouldStop]
     * ended it early; the next run continues, since unchanged rows are skipped.
     */
    suspend fun applyTo(playlistId: Long, useDirectory: Boolean, shouldStop: () -> Boolean = { false }): Boolean =
        withContext(Dispatchers.IO) {
            var after = 0L
            while (true) {
                if (shouldStop()) return@withContext false
                val rows = channels.languageRows(playlistId, after, BATCH)
                if (rows.isEmpty()) break
                after = rows.last().id
                val keys = if (useDirectory) {
                    rows.map { LanguageRules.directoryKey(it.tvgId) }.filter { it.isNotEmpty() }.distinct()
                } else emptyList()
                val known = if (keys.isEmpty()) emptyMap() else dao.forIds(keys).associate { it.tvgId to it.languages }
                val changed = rows.mapNotNull { row ->
                    val value = LanguageRules.resolve(
                        row.tvgLanguage, row.name, row.groupTitle, known[LanguageRules.directoryKey(row.tvgId)],
                    )
                    if (value == row.autoLanguage) null else row.id to value
                }
                if (changed.isNotEmpty()) db.withTransaction { changed.forEach { (id, v) -> channels.setAutoLanguage(id, v) } }
            }
            true
        }

    suspend fun applyToAll(playlistIds: List<Long>, useDirectory: Boolean, shouldStop: () -> Boolean = { false }): Boolean {
        for (id in playlistIds) if (!applyTo(id, useDirectory, shouldStop)) return false
        return true
    }

    companion object {
        private const val BATCH = 500
    }
}
