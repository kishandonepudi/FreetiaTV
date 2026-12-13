package com.freetia.tv.data.repository

import com.freetia.tv.data.model.ChannelEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class StartupScopeTest {
    private fun channel(id: Long) = ChannelEntity(id = id, playlistId = 1, name = "C$id", streamUrl = "x", number = id.toInt())

    @Test
    fun fallsBackToPlaylist_whenFavouritesAreEmpty() {
        assertEquals(ChannelScope.Playlist, StartupRules.scopeOrFallback(ChannelScope.Favourites, emptyList()))
    }

    @Test
    fun fallsBackToPlaylist_whenGroupIsDeletedOrEmpty() {
        assertEquals(ChannelScope.Playlist, StartupRules.scopeOrFallback(ChannelScope.Group(7), emptyList()))
    }

    @Test
    fun keepsGroup_whenItHasChannels() {
        assertEquals(ChannelScope.Group(7), StartupRules.scopeOrFallback(ChannelScope.Group(7), listOf(channel(1))))
    }

    @Test
    fun opensFirstChannelOfList_whenLastChannelIsNotInIt() {
        val list = listOf(channel(5), channel(6))
        assertEquals(5L, StartupRules.startupChannel(list, true, 99, 0)?.id)
    }

    @Test
    fun resumesLastChannelOfList_whenItIsInIt() {
        val list = listOf(channel(5), channel(6))
        assertEquals(6L, StartupRules.startupChannel(list, true, 6, 0)?.id)
    }

    @Test
    fun choiceIsPlaylistKey_whenScopeIsPlaylist() {
        assertEquals("playlist:3", StartupRules.choiceKey("playlist", 3))
    }

    @Test
    fun choiceIsGroupKey_whenScopeIsGroup() {
        assertEquals("group:4", StartupRules.choiceKey("group:4", 3))
    }

    @Test
    fun parsesPlaylistChoice_withItsId() {
        assertEquals(ChannelScope.Playlist to 3L, StartupRules.parseChoice("playlist:3"))
    }

    @Test
    fun parsesFavouritesChoice_withoutPlaylist() {
        assertEquals(ChannelScope.Favourites to null, StartupRules.parseChoice("favourites"))
    }
}
