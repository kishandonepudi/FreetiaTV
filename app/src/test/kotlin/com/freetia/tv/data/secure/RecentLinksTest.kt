package com.freetia.tv.data.secure

import com.freetia.tv.data.secure.PlaylistUrlStore.Companion.MAX_RECENT_LINKS
import com.freetia.tv.data.secure.PlaylistUrlStore.Companion.withRecent
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentLinksTest {
    @Test
    fun movesLinkToFront_whenAddedAgain() {
        assertEquals(listOf("b", "a", "c"), withRecent(listOf("a", "b", "c"), "b"))
    }

    @Test
    fun dropsOldest_whenOverTheCap() {
        val full = (1..MAX_RECENT_LINKS).map { "l$it" }
        val next = withRecent(full, "new")
        assertEquals(MAX_RECENT_LINKS, next.size)
        assertEquals("new", next.first())
        assertEquals(false, "l$MAX_RECENT_LINKS" in next)
    }

    @Test
    fun ignoresLink_whenItHasANewline() {
        assertEquals(listOf("a"), withRecent(listOf("a"), "x\ny"))
    }
}
