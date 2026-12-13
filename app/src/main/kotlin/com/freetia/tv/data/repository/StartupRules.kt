package com.freetia.tv.data.repository

import com.freetia.tv.data.model.ChannelEntity
import com.freetia.tv.data.model.PlaylistEntity

/** Pure rules from §3.1, kept free of Android types so they are unit-tested on the JVM. */
object StartupRules {

    /**
     * One playlist opens directly. Otherwise: the Settings startup playlist, then the one the user last picked or
     * added, then the default flag, then priority 1. Last used beats the flag because the foss build seeds a flagged
     * playlist, and a user who adds their own expects theirs to come back next time.
     */
    fun select(playlists: List<PlaylistEntity>, settingsStartupId: Long = 0L, lastUsedId: Long = 0L): PlaylistEntity? {
        val ordered = playlists.sortedBy { it.priority }
        if (ordered.size <= 1) return ordered.firstOrNull()
        return ordered.firstOrNull { it.id == settingsStartupId }
            ?: ordered.firstOrNull { it.id == lastUsedId }
            ?: ordered.firstOrNull { it.isDefault }
            ?: ordered.first()
    }

    /**
     * The chosen playlist first, then the failure fallback: each next priority after it, wrapping to the higher
     * priorities that come before it.
     */
    fun candidates(
        playlists: List<PlaylistEntity>,
        settingsStartupId: Long = 0L,
        lastUsedId: Long = 0L,
    ): List<PlaylistEntity> {
        val ordered = playlists.sortedBy { it.priority }
        val first = select(ordered, settingsStartupId, lastUsedId) ?: return emptyList()
        val at = ordered.indexOf(first)
        return ordered.drop(at) + ordered.take(at)
    }

    /**
     * Resume the last channel when the setting is on and it still exists; otherwise (or when it is gone) the first
     * channel. null only for an empty list.
     */
    fun startupChannel(
        channels: List<ChannelEntity>,
        resume: Boolean,
        lastChannelId: Long,
        lastChannelNumber: Int,
    ): ChannelEntity? {
        if (resume) {
            channels.firstOrNull { it.id == lastChannelId }?.let { return it }
            if (lastChannelNumber > 0) channels.firstOrNull { it.number == lastChannelNumber }?.let { return it }
        }
        return channels.firstOrNull()
    }

    /**
     * The list the user asked to open at start, or the playlist when that list is gone or empty (a deleted group,
     * no favourites yet), so startup never lands on a blank player.
     */
    fun scopeOrFallback(wanted: ChannelScope, listed: List<ChannelEntity>): ChannelScope =
        if (wanted != ChannelScope.Playlist && listed.isEmpty()) ChannelScope.Playlist else wanted

    /** One key per row of the "Open at start" choice: a playlist, Favourites or a group. */
    fun choiceKey(storedScope: String, playlistId: Long): String =
        when (val scope = ChannelScope.decode(storedScope)) {
            ChannelScope.Playlist -> "$PLAYLIST_KEY$playlistId"
            else -> scope.encode()
        }

    /** The scope to store and, for a playlist row, the playlist to make the startup playlist. */
    fun parseChoice(key: String): Pair<ChannelScope, Long?> =
        if (key.startsWith(PLAYLIST_KEY)) ChannelScope.Playlist to (key.removePrefix(PLAYLIST_KEY).toLongOrNull() ?: 0L)
        else ChannelScope.decode(key) to null

    private const val PLAYLIST_KEY = "playlist:"

    /** Moves the matching item by [delta] places; unchanged at either end or when nothing matches. */
    fun <T> move(list: List<T>, delta: Int, matches: (T) -> Boolean): List<T> {
        val from = list.indexOfFirst(matches)
        if (from < 0) return list
        val to = from + delta
        if (to !in list.indices) return list
        return list.toMutableList().apply { add(to, removeAt(from)) }
    }
}
