package com.freetia.tv.data.lang

import androidx.room.withTransaction
import com.freetia.tv.data.database.FreetiaDatabase
import com.freetia.tv.data.model.LanguageDirectoryEntity
import com.freetia.tv.data.sync.CappedInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Downloads the public channel directory and keeps its channel-to-language table, then applies languages to the
 * channels in the database. Only a plain GET is sent: no ids, no headers about the user.
 */
class LanguageDirectory(
    private val db: FreetiaDatabase,
    http: OkHttpClient,
    private val url: String = FEEDS_URL,
) {
    // Own client copy so the call timeout never touches the shared streaming client.
    private val client = http.newBuilder().callTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
        .followSslRedirects(false).build()
    private val dao = db.languageDirectoryDao()
    private val channels = db.channelDao()

    /**
     * Replaces the stored directory. The table is only touched after the whole body parsed, so a failed or
     * truncated download keeps yesterday's data. Returns false on any failure.
     */
    suspend fun download(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!url.startsWith("https://")) throw IOException("HTTPS only")
            val request = Request.Builder().url(url).get().build()
            val parsed = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body ?: throw IOException("Empty response")
                if (body.contentLength() > MAX_BYTES) throw IOException("Directory too large")
                CappedInputStream(body.byteStream(), MAX_BYTES).bufferedReader(Charsets.UTF_8).use(FeedsParser::parse)
            }
            if (parsed.isEmpty()) throw IOException("Directory was empty")
            db.withTransaction {
                dao.clear()
                parsed.entries.chunked(BATCH).forEach { chunk ->
                    dao.upsert(chunk.map { LanguageDirectoryEntity(it.key, it.value.joinToString(";")) })
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Recomputes `autoLanguage` for one playlist in id-ordered batches and writes only the rows that changed.
     * Without the directory (switched off) only tags and words in the name count.
     */
    suspend fun applyTo(playlistId: Long, useDirectory: Boolean) = withContext(Dispatchers.IO) {
        var after = 0L
        while (true) {
            val rows = channels.languageRows(playlistId, after, BATCH)
            if (rows.isEmpty()) break
            after = rows.last().id
            val keys = if (useDirectory) rows.map { LanguageRules.directoryKey(it.tvgId) }.filter { it.isNotEmpty() }.distinct() else emptyList()
            val known = if (keys.isEmpty()) emptyMap() else dao.forIds(keys).associate { it.tvgId to it.languages }
            val changed = rows.mapNotNull { row ->
                val key = LanguageRules.directoryKey(row.tvgId)
                val value = LanguageRules.resolve(row.tvgLanguage, row.name, row.groupTitle, known[key])
                if (value == row.autoLanguage) null else row.id to value
            }
            if (changed.isNotEmpty()) db.withTransaction { changed.forEach { (id, v) -> channels.setAutoLanguage(id, v) } }
        }
    }

    suspend fun applyToAll(playlistIds: List<Long>, useDirectory: Boolean) {
        playlistIds.forEach { applyTo(it, useDirectory) }
    }

    companion object {
        const val FEEDS_URL = "https://iptv-org.github.io/api/feeds.json"
        const val MAX_BYTES = 30L * 1024 * 1024
        private const val BATCH = 500
    }
}
