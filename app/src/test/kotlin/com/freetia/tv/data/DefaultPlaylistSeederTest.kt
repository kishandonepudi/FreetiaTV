package com.freetia.tv.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultPlaylistSeederTest {
    private val india = DefaultPlaylist("India", "https://example.com/in.m3u", "IN")
    private val telugu = DefaultPlaylist("Telugu", "https://example.com/te.m3u", "IN")
    private val both = listOf(india, telugu)

    @Test
    fun addsEveryDefault_whenFreshInstall() {
        assertEquals(both, pendingDefaults(both, seededCount = 0, legacySeeded = false))
    }

    @Test
    fun addsOnlyTheNewDefault_whenOldInstallHadTheFirst() {
        assertEquals(listOf(telugu), pendingDefaults(both, seededCount = 0, legacySeeded = true))
    }

    @Test
    fun addsNothing_whenAllAlreadyOffered() {
        assertEquals(emptyList<DefaultPlaylist>(), pendingDefaults(both, seededCount = 2, legacySeeded = true))
    }

    @Test
    fun addsNothing_whenFlavorHasNoDefaults() {
        assertEquals(emptyList<DefaultPlaylist>(), pendingDefaults(emptyList(), seededCount = 0, legacySeeded = false))
    }
}
