package com.freetia.tv.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class ChannelScopeTest {

    @Test
    fun encodedScopeDecodesToTheSameScope_whenRoundTripped() {
        listOf(ChannelScope.Playlist, ChannelScope.Favourites, ChannelScope.Group(42)).forEach {
            assertEquals(it, ChannelScope.decode(it.encode()))
        }
    }

    @Test
    fun decodeFallsBackToPlaylist_whenTextIsDamaged() {
        listOf("", "group:", "group:abc", "group:-3", "group:0", "nonsense").forEach {
            assertEquals(ChannelScope.Playlist, ChannelScope.decode(it))
        }
    }

    @Test
    fun nextCyclesPlaylistFavouritesThenGroups_whenGroupsExist() {
        val groups = listOf(7L, 9L)
        assertEquals(ChannelScope.Favourites, ChannelScope.next(ChannelScope.Playlist, groups))
        assertEquals(ChannelScope.Group(7), ChannelScope.next(ChannelScope.Favourites, groups))
        assertEquals(ChannelScope.Group(9), ChannelScope.next(ChannelScope.Group(7), groups))
        assertEquals(ChannelScope.Playlist, ChannelScope.next(ChannelScope.Group(9), groups))
    }

    @Test
    fun nextReturnsToPlaylist_whenCurrentGroupWasDeleted() {
        assertEquals(ChannelScope.Playlist, ChannelScope.next(ChannelScope.Favourites, emptyList()))
        assertEquals(ChannelScope.Playlist, ChannelScope.next(ChannelScope.Group(5), emptyList()))
    }
}
