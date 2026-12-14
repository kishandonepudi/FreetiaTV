package com.freetia.tv.ui.player

import com.freetia.tv.data.repository.ChannelScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelScopeUiTest {
    @Test fun choicesStartWithAllAndFavourites_whenGroupsExist() {
        assertEquals(
            listOf(ChannelScope.Playlist, ChannelScope.Favourites, ChannelScope.Group(4), ChannelScope.Group(9)),
            ChannelScopeUi.choices(listOf(4, 9)),
        )
    }

    @Test fun labelFallsBackToGroup_whenGroupWasDeleted() {
        assertEquals("Group", ChannelScopeUi.label(ChannelScope.Group(3), emptyMap()))
        assertEquals("Kids", ChannelScopeUi.label(ChannelScope.Group(3), mapOf(3L to "Kids")))
        assertEquals("All channels", ChannelScopeUi.label(ChannelScope.Playlist, emptyMap()))
    }

    @Test fun watchingToastShowsNameAndCount_whenListChanges() {
        assertEquals("Watching: Favourites (12)", ChannelScopeUi.watching("Favourites", 12))
    }

    @Test fun holdNeedsLongerPress_whenEasyModeIsOn() {
        assertTrue(ChannelScopeUi.isHold(1, easyMode = false))
        assertFalse(ChannelScopeUi.isHold(1, easyMode = true))
        assertTrue(ChannelScopeUi.isHold(3, easyMode = true))
        assertFalse(ChannelScopeUi.isHold(0, easyMode = false))
    }

    @Test fun osdTimeoutDoubles_whenEasyModeIsOn() {
        assertEquals(5_000L, ChannelScopeUi.osdMillis(5, false))
        assertEquals(10_000L, ChannelScopeUi.osdMillis(5, true))
    }

    @Test fun errorTextPointsAtButtons_whenDeviceIsTouch() {
        assertTrue(ChannelScopeUi.unavailableMessage(true).contains("Tap"))
        assertTrue(ChannelScopeUi.unavailableMessage(false).contains("↑"))
    }

    @Test fun nextListWraps_whenCycledFromLastGroup() {
        assertEquals(ChannelScope.Playlist, ChannelScope.next(ChannelScope.Group(2), listOf(2)))
    }

    @Test fun menuHeaderListsNowAndNext_whenGuideHasBoth() {
        fun p(start: Long, title: String) =
            com.freetia.tv.data.model.EpgProgrammeEntity(epgChannelId = 1, start = start, stop = start + 10, title = title)
        assertEquals("Now: News · Next: Film", nowNextLine(listOf(p(0, "News"), p(100, "Film")), now = 50))
        assertEquals(null, nowNextLine(emptyList(), now = 50))
    }

    @Test fun choicesEndWithLanguages_whenPlaylistHasLanguages() {
        assertEquals(
            listOf(ChannelScope.Playlist, ChannelScope.Favourites, ChannelScope.Group(4), ChannelScope.Language("tel")),
            ChannelScopeUi.choices(listOf(4), listOf("tel")),
        )
    }

    @Test fun labelUsesLanguageName_whenScopeIsLanguage() {
        assertEquals("Telugu", ChannelScopeUi.label(ChannelScope.Language("tel"), emptyMap()))
    }

    @Test fun choicesSkipFavourites_whenNoneAreSaved() {
        assertEquals(listOf(ChannelScope.Playlist), ChannelScopeUi.choices(emptyList(), emptyList(), favourites = false))
    }

    @Test fun choiceLabelShowsCount_whenListHasOne() {
        val counts = mapOf<ChannelScope, Int>(ChannelScope.Language("tel") to 42)
        assertEquals("Telugu (42)", ChannelScopeUi.choiceLabel(ChannelScope.Language("tel"), emptyMap(), counts))
        assertEquals("All channels", ChannelScopeUi.choiceLabel(ChannelScope.Playlist, emptyMap(), counts))
    }

    @Test fun followsLanguage_whenOpenedFromLanguageView() {
        assertEquals(ChannelScope.Language("tel"), ChannelScopeUi.scopeAfterOpening(ChannelScope.Playlist, "lang:tel", false))
    }

    @Test fun dropsLanguage_whenOpenedFromOtherView() {
        assertEquals(ChannelScope.Playlist, ChannelScopeUi.scopeAfterOpening(ChannelScope.Language("tel"), "All", false))
    }

    @Test fun keepsFavourites_whenOpenedFromCategory() {
        assertEquals(ChannelScope.Favourites, ChannelScopeUi.scopeAfterOpening(ChannelScope.Favourites, "News", false))
    }

    @Test fun ignoresLanguage_whenOpenedFromAllPlaylistsView() {
        assertEquals(ChannelScope.Playlist, ChannelScopeUi.scopeAfterOpening(ChannelScope.Language("tel"), "lang:hin", true))
        assertEquals(ChannelScope.Favourites, ChannelScopeUi.scopeAfterOpening(ChannelScope.Favourites, "lang:hin", true))
    }
}
