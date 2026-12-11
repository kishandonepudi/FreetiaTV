package com.freetia.tv.data

import com.freetia.tv.BuildConfig
import com.freetia.tv.data.model.PlaylistEntity
import com.freetia.tv.data.repository.PlaylistRepository
import com.freetia.tv.data.settings.SettingsRepository

internal data class DefaultPlaylist(val name: String, val url: String, val region: String)

/** The flavor's default playlists in order; the store flavor's fields are all empty, so this is empty there. */
internal val flavorDefaults: List<DefaultPlaylist>
    get() = listOf(
        DefaultPlaylist(BuildConfig.DEFAULT_PLAYLIST_NAME, BuildConfig.DEFAULT_PLAYLIST_URL, BuildConfig.DEFAULT_PLAYLIST_REGION),
        DefaultPlaylist(BuildConfig.DEFAULT_PLAYLIST_2_NAME, BuildConfig.DEFAULT_PLAYLIST_2_URL, BuildConfig.DEFAULT_PLAYLIST_2_REGION),
    ).filter { it.url.isNotBlank() }

/**
 * Which defaults still need adding. Installs from before the count existed only ever got the first one, so the
 * old flag counts as one; a default appended in a later build is offered once to existing users too.
 */
internal fun pendingDefaults(defaults: List<DefaultPlaylist>, seededCount: Int, legacySeeded: Boolean): List<DefaultPlaylist> {
    val done = maxOf(seededCount, if (legacySeeded) 1 else 0)
    return defaults.drop(done)
}

/**
 * Adds each of the flavor's default playlists once. Runs once per default so a user who deletes one does not get it
 * back.
 */
class DefaultPlaylistSeeder(
    private val repository: PlaylistRepository,
    private val settings: SettingsRepository,
) {
    suspend fun seedIfNeeded(): Boolean {
        val defaults = flavorDefaults
        if (defaults.isEmpty()) return false
        val pending = pendingDefaults(defaults, settings.defaultPlaylistsSeededCount.get(), settings.defaultPlaylistSeeded.get())
        if (pending.isEmpty()) return false

        val firstEver = pending.size == defaults.size
        val alreadyDone = defaults.size - pending.size
        pending.forEachIndexed { i, d ->
            repository.add(
                PlaylistEntity(
                    name = d.name,
                    sourceUrl = "",
                    region = d.region,
                    // Only the very first default opens at start; a later addition must not take over the user's choice.
                    isDefault = firstEver && i == 0,
                    updateOnStartup = true,
                    resumeLastChannel = true,
                    backgroundRefreshIntervalMinutes = 24 * 60,
                ),
                url = d.url,
            )
            // After each add, so being killed between two adds never re-adds the first one on the next start.
            settings.defaultPlaylistsSeededCount.set(alreadyDone + i + 1)
            settings.defaultPlaylistSeeded.set(true)
        }
        return true
    }
}
