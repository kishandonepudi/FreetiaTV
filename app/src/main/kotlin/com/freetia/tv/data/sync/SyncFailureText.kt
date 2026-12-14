package com.freetia.tv.data.sync

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Plain-words reasons for a failed playlist update; "couldn't update" alone left users guessing. */
object SyncFailureText {
    private val httpCode = Regex("^HTTP (\\d{3})$")

    fun reason(e: Throwable): String {
        val code = e.message?.let { httpCode.matchEntire(it) }?.groupValues?.get(1)?.toIntOrNull()
        return when {
            code == 404 || code == 410 -> "the link no longer exists"
            code == 401 || code == 403 -> "the server refused access"
            code != null && code >= 500 -> "the server is having trouble"
            code != null -> "the server answered with an error"
            e is UnknownHostException -> "no internet, or the address is wrong"
            e is SocketTimeoutException -> "the server took too long"
            e is IOException -> "the download was interrupted"
            else -> "the playlist couldn't be read"
        }
    }

    /** A playlist that never loaded has no saved channels to fall back on, so don't promise any. */
    fun toast(playlistName: String, reason: String, neverLoaded: Boolean): String = when {
        neverLoaded -> "$playlistName has no channels: $reason. Check its link in Playlists."
        reason.isEmpty() -> "$playlistName couldn't update. Showing saved channels."
        else -> "$playlistName couldn't update ($reason). Showing saved channels."
    }
}
