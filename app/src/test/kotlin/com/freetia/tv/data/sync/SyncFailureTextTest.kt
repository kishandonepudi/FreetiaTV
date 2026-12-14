package com.freetia.tv.data.sync

import java.io.IOException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncFailureTextTest {
    @Test
    fun saysLinkGone_whenServerAnswers404() {
        assertEquals("the link no longer exists", SyncFailureText.reason(IOException("HTTP 404")))
    }

    @Test
    fun saysAccessRefused_whenServerAnswers403() {
        assertEquals("the server refused access", SyncFailureText.reason(IOException("HTTP 403")))
    }

    @Test
    fun saysNoInternet_whenHostUnknown() {
        assertEquals("no internet, or the address is wrong", SyncFailureText.reason(UnknownHostException("x")))
    }

    @Test
    fun promisesNoSavedChannels_whenPlaylistNeverLoaded() {
        val text = SyncFailureText.toast("Telugu", "the link no longer exists", neverLoaded = true)
        assertEquals("Telugu has no channels: the link no longer exists. Check its link in Playlists.", text)
    }

    @Test
    fun mentionsSavedChannels_whenPlaylistLoadedBefore() {
        assertTrue(SyncFailureText.toast("India", "the server took too long", false).endsWith("Showing saved channels."))
    }
}
