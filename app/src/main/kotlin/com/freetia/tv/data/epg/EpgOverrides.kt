package com.freetia.tv.data.epg

import com.freetia.tv.data.database.EpgMatchRow
import com.freetia.tv.data.model.EpgOverrideEntity
import java.io.BufferedReader
import java.io.File
import java.io.IOException

/** What an override is stored against: the tvg-id when the playlist gives one, else the channel name. */
object EpgOverrideRules {
    fun channelKey(tvgId: String, name: String): String = tvgId.trim().ifBlank { name.trim() }
}

/**
 * Decides which playlist channels an XMLTV channel feeds. A manual override always wins: its channel is taken out of
 * the automatic lists so a tvg-id or name match can never also claim it, and it is attached to the XMLTV id the user
 * picked. Without an override the old rule applies: tvg-id first, display name as the fallback.
 */
class EpgMatchIndex(channels: List<EpgMatchRow>, overrides: List<EpgOverrideEntity>) {
    private val byTvg = HashMap<String, MutableList<EpgMatchRow>>()
    private val byName = HashMap<String, MutableList<EpgMatchRow>>()
    private val manual = HashMap<String, MutableList<EpgMatchRow>>()

    init {
        val chosen = overrides.associate { it.channelKey to it.epgChannelId }
        for (c in channels) {
            val target = chosen[EpgOverrideRules.channelKey(c.tvgId, c.name)]?.takeIf { it.isNotBlank() }
            if (target != null) {
                manual.getOrPut(EpgMatch.normalizeId(target)) { ArrayList() } += c
                continue
            }
            val key = c.tvgId.ifBlank { c.epgChannelId }
            if (key.isNotBlank()) byTvg.getOrPut(EpgMatch.normalizeId(key)) { ArrayList() } += c
            else EpgMatch.normalizeName(c.tvgName.ifBlank { c.name }).takeIf { it.isNotEmpty() }
                ?.let { byName.getOrPut(it) { ArrayList() } += c }
        }
    }

    /** Playlist channels fed by this XMLTV channel, or null when none. */
    fun match(xmltvId: String, displayName: String): List<EpgMatchRow>? {
        val picked = manual[EpgMatch.normalizeId(xmltvId)]
        val auto = byTvg[EpgMatch.normalizeId(xmltvId)] ?: byName[EpgMatch.normalizeName(displayName)]
        return when {
            picked == null -> auto
            auto == null -> picked
            else -> picked + auto
        }
    }
}

data class XmltvChannelInfo(val id: String, val name: String)

/**
 * The guide's XMLTV channels (id and display name only), kept so a wrong match can be fixed without downloading the
 * guide again. Programmes are only stored for channels that matched, so this is the one place the others survive.
 * One small tab-separated file per playlist, written while the guide streams in and swapped in only after a complete
 * run; at most [MAX_ENTRIES] lines.
 */
class XmltvChannelList(private val dir: File, private val playlistId: Long) {
    private val target get() = File(dir, "epg_channels_$playlistId.tsv")
    private val temp get() = File(dir, "epg_channels_$playlistId.tmp")

    class Writer internal constructor(private val file: File) : AutoCloseable {
        private val out = file.bufferedWriter()
        private var count = 0

        fun add(id: String, name: String) {
            if (count >= MAX_ENTRIES) return
            val cleanId = clean(id).take(MAX_FIELD)
            if (cleanId.isEmpty()) return
            out.write(cleanId); out.write("\t"); out.write(clean(name).take(MAX_FIELD)); out.newLine()
            count++
        }

        override fun close() = out.close()
    }

    fun openWriter(): Writer {
        dir.mkdirs()
        return Writer(temp)
    }

    fun commit() {
        if (!temp.exists()) return
        if (!temp.renameTo(target)) {
            target.delete()
            if (!temp.renameTo(target)) throw IOException("Could not save the guide channel list")
        }
    }

    fun discard() { temp.delete() }

    fun hasList(): Boolean = target.isFile

    /** Entries whose name or id contains [query] (all when blank), at most [limit], name order as in the guide file. */
    fun search(query: String, limit: Int = RESULT_LIMIT): List<XmltvChannelInfo> {
        val file = target.takeIf { it.isFile } ?: return emptyList()
        return file.bufferedReader().use { filter(it, query, limit) }
    }

    companion object {
        const val MAX_ENTRIES = 30_000
        const val RESULT_LIMIT = 100
        private const val MAX_FIELD = 200

        private fun clean(s: String): String = s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()

        fun filter(reader: BufferedReader, query: String, limit: Int): List<XmltvChannelInfo> {
            val q = query.trim().lowercase()
            val out = ArrayList<XmltvChannelInfo>()
            while (out.size < limit) {
                val line = reader.readLine() ?: break
                val tab = line.indexOf('\t')
                if (tab <= 0) continue
                val id = line.substring(0, tab)
                val name = line.substring(tab + 1)
                if (q.isEmpty() || name.lowercase().contains(q) || id.lowercase().contains(q)) out += XmltvChannelInfo(id, name)
            }
            return out
        }
    }
}
