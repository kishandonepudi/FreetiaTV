package com.freetia.tv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AddPlaylistShortcutsTest {
    @Test
    fun prependsScheme_whenLinkHasNone() {
        assertEquals("https://example.com", applyShortcut("example.com", SHORTCUT_HTTPS))
    }

    @Test
    fun keepsLink_whenSchemeAlreadyThere() {
        assertEquals("http://example.com", applyShortcut("http://example.com", SHORTCUT_HTTPS))
    }

    @Test
    fun appendsPiece_whenOrdinaryShortcut() {
        assertEquals("example.m3u", applyShortcut("example", ".m3u"))
    }

    @Test
    fun removesLastCharacter_whenDelete() {
        assertEquals("abc", applyShortcut("abcd", SHORTCUT_DELETE))
        assertEquals("", applyShortcut("", SHORTCUT_DELETE))
    }

    @Test
    fun emptiesLink_whenClear() {
        assertEquals("", applyShortcut("https://example.com", SHORTCUT_CLEAR))
    }

    @Test
    fun hidesQueryToken_whenLabellingRecentLink() {
        val label = recentLinkLabel("https://www.example.com/get.php?username=me&password=secret")
        assertEquals("example.com/get.php", label)
        assertFalse(label.contains("secret"))
    }

    @Test
    fun hidesMiddleOfPath_whenCredentialsAreInThePath() {
        val label = recentLinkLabel("http://example.com:8080/live/someuser/somepass/playlist.m3u")
        assertEquals("example.com/…/playlist.m3u", label)
        assertFalse(label.contains("somepass"))
    }

    @Test
    fun hidesSegment_whenItIsNotAFileName() {
        assertEquals("example.com/…", recentLinkLabel("https://example.com/abc123token"))
        assertEquals("example.com/…", recentLinkLabel("http://example.com/user/secretpass"))
        assertEquals("example.com/…", recentLinkLabel("https://example.com/" + "a".repeat(40) + ".m3u"))
    }

    @Test
    fun dropsSpaces_whenKeyboardAddsThemAfterDots() {
        assertEquals("https://a.example.io/x.m3u", cleanTypedUrl("https://a. example. io/x. m3u"))
    }

    @Test
    fun dropsPrefilledScheme_whenFullLinkPasted() {
        assertEquals("http://example.com/x.m3u", cleanTypedUrl("https://http://example.com/x.m3u"))
    }

    @Test
    fun keepsLink_whenAlreadyClean() {
        assertEquals("https://example.com/x.m3u", cleanTypedUrl("https://example.com/x.m3u"))
    }
}
