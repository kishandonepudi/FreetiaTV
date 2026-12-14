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

    @Test
    fun languageScopeRoundTrips_whenEncoded() {
        assertEquals(ChannelScope.Language("tel"), ChannelScope.decode(ChannelScope.Language("tel").encode()))
        assertEquals("lang:tel", ChannelScope.Language("tel").encode())
    }

    @Test
    fun decodeFallsBackToPlaylist_whenLanguageCodeIsBlank() {
        assertEquals(ChannelScope.Playlist, ChannelScope.decode("lang:"))
    }

    @Test
    fun nextVisitsLanguagesAfterGroups_whenLanguagesExist() {
        val groups = listOf(7L)
        val langs = listOf("tel", "hi")
        assertEquals(ChannelScope.Language("tel"), ChannelScope.next(ChannelScope.Group(7), groups, langs))
        assertEquals(ChannelScope.Language("hi"), ChannelScope.next(ChannelScope.Language("tel"), groups, langs))
        assertEquals(ChannelScope.Playlist, ChannelScope.next(ChannelScope.Language("hi"), groups, langs))
    }

    @Test
    fun nextReturnsToPlaylist_whenCurrentLanguageIsGone() {
        assertEquals(ChannelScope.Playlist, ChannelScope.next(ChannelScope.Language("tel"), emptyList(), emptyList()))
    }

    @Test
    fun nextSkipsFavourites_whenNoneAreSaved() {
        assertEquals(ChannelScope.Group(7), ChannelScope.next(ChannelScope.Playlist, listOf(7L), emptyList(), favourites = false))
    }
}
