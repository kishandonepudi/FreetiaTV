package com.freetia.tv.data.repository

/**
 * Which channels the player steps through and the guide shows: the whole active playlist, the user's favourites
 * or one of their groups. Stored as text for the startup choice.
 */
sealed interface ChannelScope {
    data object Playlist : ChannelScope
    data object Favourites : ChannelScope
    data class Group(val id: Long) : ChannelScope

    fun encode(): String = when (this) {
        Playlist -> PLAYLIST
        Favourites -> FAVOURITES
        is Group -> "$GROUP_PREFIX$id"
    }

    companion object {
        private const val PLAYLIST = "playlist"
        private const val FAVOURITES = "favourites"
        private const val GROUP_PREFIX = "group:"

        /** Unknown or damaged text falls back to the playlist, which always works. */
        fun decode(stored: String): ChannelScope = when {
            stored == FAVOURITES -> Favourites
            stored.startsWith(GROUP_PREFIX) ->
                stored.removePrefix(GROUP_PREFIX).toLongOrNull()?.takeIf { it > 0 }?.let(::Group) ?: Playlist
            else -> Playlist
        }

        /** The next list for "hold Left": playlist, favourites, then each group, wrapping round. */
        fun next(current: ChannelScope, groupIds: List<Long>): ChannelScope {
            val order = listOf(Playlist, Favourites) + groupIds.map(::Group)
            val at = order.indexOf(current)
            return order[(at + 1).mod(order.size)]
        }
    }
}
