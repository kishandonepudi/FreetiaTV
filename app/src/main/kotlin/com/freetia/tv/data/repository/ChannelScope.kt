package com.freetia.tv.data.repository

/**
 * Which channels the player steps through and the guide shows: the whole active playlist, the user's favourites
 * or one of their groups. Stored as text for the startup choice.
 */
sealed interface ChannelScope {
    data object Playlist : ChannelScope
    data object Favourites : ChannelScope
    data class Group(val id: Long) : ChannelScope

    /** Channels of the active playlist whose auto-detected languages include [code]. */
    data class Language(val code: String) : ChannelScope

    fun encode(): String = when (this) {
        Playlist -> PLAYLIST
        Favourites -> FAVOURITES
        is Group -> "$GROUP_PREFIX$id"
        is Language -> "$LANGUAGE_PREFIX$code"
    }

    companion object {
        private const val PLAYLIST = "playlist"
        private const val FAVOURITES = "favourites"
        private const val GROUP_PREFIX = "group:"
        private const val LANGUAGE_PREFIX = "lang:"

        /** Unknown or damaged text falls back to the playlist, which always works. */
        fun decode(stored: String): ChannelScope = when {
            stored == FAVOURITES -> Favourites
            stored.startsWith(GROUP_PREFIX) ->
                stored.removePrefix(GROUP_PREFIX).toLongOrNull()?.takeIf { it > 0 }?.let(::Group) ?: Playlist
            stored.startsWith(LANGUAGE_PREFIX) ->
                stored.removePrefix(LANGUAGE_PREFIX).takeIf { it.isNotBlank() }?.let(::Language) ?: Playlist
            else -> Playlist
        }

        /** The next list for "hold Left": playlist, favourites, each group, then each language, wrapping round. */
        fun next(
            current: ChannelScope, groupIds: List<Long>, languages: List<String> = emptyList(),
            favourites: Boolean = true,
        ): ChannelScope {
            val order = listOfNotNull(Playlist, Favourites.takeIf { favourites }) + groupIds.map(::Group) + languages.map(::Language)
            val at = order.indexOf(current)
            return order[(at + 1).mod(order.size)]
        }
    }
}
