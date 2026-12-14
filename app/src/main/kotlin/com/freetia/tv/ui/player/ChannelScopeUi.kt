package com.freetia.tv.ui.player

import com.freetia.tv.data.lang.LanguageRules
import com.freetia.tv.data.repository.ChannelScope

/** Pure rules for the player's list choice and long-press shortcuts, kept apart so they can be unit tested. */
object ChannelScopeUi {
    const val ALL_CHANNELS = "All channels"

    /** All channels, Favourites, then each group, in the order the right-side menu and the hold-Left cycle use. */
    fun choices(groupIds: List<Long>, languages: List<String> = emptyList(), favourites: Boolean = true): List<ChannelScope> =
        listOfNotNull(ChannelScope.Playlist, ChannelScope.Favourites.takeIf { favourites }) + groupIds.map(ChannelScope::Group) +
            languages.map(ChannelScope::Language)

    /** A group that was deleted meanwhile reads as "Group" rather than crashing or showing nothing. */
    fun label(scope: ChannelScope, groupNames: Map<Long, String>): String = when (scope) {
        ChannelScope.Playlist -> ALL_CHANNELS
        ChannelScope.Favourites -> "Favourites"
        is ChannelScope.Group -> groupNames[scope.id] ?: "Group"
        is ChannelScope.Language -> LanguageRules.nameOf(scope.code)
    }

    /** Menu row text: the list name with its size, so an empty-looking list is never a surprise. */
    fun choiceLabel(scope: ChannelScope, groupNames: Map<Long, String>, counts: Map<ChannelScope, Int>): String {
        val n = counts[scope] ?: return label(scope, groupNames)
        return "${label(scope, groupNames)} ($n)"
    }

    /**
     * The list the player should follow after a channel is opened from Home's [categoryKey]: a language view gives
     * that language, any other view drops a language left over from earlier, and favourites or groups stay. The
     * merged all-playlists view has no single playlist, so a language there would zap across playlists.
     */
    fun scopeAfterOpening(current: ChannelScope, categoryKey: String, allPlaylistsView: Boolean): ChannelScope {
        val picked = ChannelScope.decode(categoryKey) as? ChannelScope.Language
        return when {
            picked != null && !allPlaylistsView -> picked
            current is ChannelScope.Language -> ChannelScope.Playlist
            else -> current
        }
    }

    fun watching(label: String, count: Int): String = "Watching: $label ($count)"

    /** Repeat counts a held key must reach; easy mode asks for a longer hold so a slow press is never a hold. */
    fun holdRepeats(easyMode: Boolean): Int = if (easyMode) 3 else 1

    fun isHold(repeatCount: Int, easyMode: Boolean): Boolean = repeatCount >= holdRepeats(easyMode)

    /** Easy mode keeps the banner and OSD up twice as long. */
    fun osdMillis(seconds: Int, easyMode: Boolean): Long = seconds * 1_000L * (if (easyMode) 2 else 1)

    /** "Press ↑ or ↓" means nothing on a phone or tablet without a remote. */
    fun unavailableMessage(touch: Boolean): String =
        if (touch) "This channel isn't available right now. Tap ⏮ ⏭ for another channel." else UNAVAILABLE_MESSAGE
}
