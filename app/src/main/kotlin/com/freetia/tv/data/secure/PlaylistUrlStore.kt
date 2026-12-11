package com.freetia.tv.data.secure

import com.freetia.tv.core.security.EncryptionManager
import java.util.UUID

/**
 * Playlist source URLs live only in encrypted preferences (§5: they can carry tokens or credentials). Room's
 * `PlaylistEntity.sourceUrl` holds the reference returned by [put]. Never log a resolved URL.
 */
class PlaylistUrlStore(private val encryption: EncryptionManager) {

    /** Stores [url] and returns the reference to save in `PlaylistEntity.sourceUrl`. */
    fun put(url: String): String {
        val ref = REF_PREFIX + UUID.randomUUID()
        encryption.putSecret(ref, url)
        return ref
    }

    /** Replaces the URL behind an existing reference (playlist edit). */
    fun update(ref: String, url: String) {
        require(isRef(ref)) { "not a playlist URL reference" }
        encryption.putSecret(ref, url)
    }

    /** Resolves a reference to its URL; null if missing or if [ref] is not a reference. */
    fun get(ref: String): String? = if (isRef(ref)) encryption.getSecret(ref) else null

    fun remove(ref: String) {
        if (isRef(ref)) encryption.removeSecret(ref)
    }

    /**
     * Links the user added recently, newest first, so a deleted playlist can be added again without retyping the link
     * on a remote. Kept here, not in DataStore, because they carry the same tokens as playlist links. Blocking: call
     * off the main thread.
     */
    fun recentLinks(): List<String> =
        encryption.getSecret(RECENT_KEY)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    fun rememberLink(url: String) {
        encryption.putSecret(RECENT_KEY, withRecent(recentLinks(), url).joinToString("\n"))
    }

    fun forgetRecentLinks() = encryption.removeSecret(RECENT_KEY)

    companion object {
        const val REF_PREFIX = "playlist_url:"
        const val MAX_RECENT_LINKS = 5
        private const val RECENT_KEY = "recent_playlist_links"
        fun isRef(value: String) = value.startsWith(REF_PREFIX)

        /** [url] moved to the front, duplicates dropped, capped at [MAX_RECENT_LINKS]. Newlines would split it, so such a link is ignored. */
        internal fun withRecent(current: List<String>, url: String): List<String> {
            val clean = url.trim()
            if (clean.isEmpty() || '\n' in clean || '\r' in clean) return current
            return (listOf(clean) + current.filter { it != clean }).take(MAX_RECENT_LINKS)
        }
    }
}
