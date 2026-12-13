package com.freetia.tv.data.epg

import com.freetia.tv.FreetiaApp
import com.freetia.tv.data.model.EpgChannelEntity
import com.freetia.tv.data.model.EpgOverrideEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Result of a manual guide pick, so the screen can say whether the new programmes are already there. */
enum class FixResult { Linked, NeedsRefresh }

/** Manual "wrong or missing guide" fixes for one channel, kept as overrides the importer applies on every run. */
class EpgMatchFixer(private val app: FreetiaApp) {
    private val db = app.database

    fun channelList(playlistId: Long) = XmltvChannelList(app.filesDir, playlistId)

    suspend fun currentOverride(playlistId: Long, channelKey: String): String? = withContext(Dispatchers.IO) {
        db.epgOverrideDao().forPlaylist(playlistId).firstOrNull { it.channelKey == channelKey }?.epgChannelId
    }

    suspend fun searchChannels(playlistId: Long, query: String): List<XmltvChannelInfo> =
        withContext(Dispatchers.IO) { channelList(playlistId).search(query) }

    suspend fun hasChannelList(playlistId: Long): Boolean =
        withContext(Dispatchers.IO) { channelList(playlistId).hasList() }

    /**
     * Saves the pick and, when that XMLTV channel's programmes are already stored, links the channel to them at once.
     * Otherwise the link waits for the next guide download ([FixResult.NeedsRefresh]); the stored guide is never
     * replaced here, so the grid keeps working in the meantime.
     */
    suspend fun pick(playlistId: Long, channelId: Long, channelKey: String, xmltvId: String): FixResult =
        withContext(Dispatchers.IO) {
            db.epgOverrideDao().upsert(EpgOverrideEntity(playlistId = playlistId, channelKey = channelKey, epgChannelId = xmltvId))
            val have = db.epgDao().hasProgrammesFor(xmltvId, System.currentTimeMillis())
            if (!have) return@withContext FixResult.NeedsRefresh
            val old = db.epgDao().getEpgChannel(channelId)
            if (old != null) db.epgDao().updateEpgChannel(old.copy(epgChannelId = xmltvId))
            else db.epgDao().insertEpgChannel(EpgChannelEntity(channelId = channelId, epgChannelId = xmltvId))
            FixResult.Linked
        }

    /** Back to the automatic match; it is recomputed by the next guide download. */
    suspend fun clear(playlistId: Long, channelKey: String) = withContext(Dispatchers.IO) {
        db.epgOverrideDao().delete(playlistId, channelKey)
    }
}
