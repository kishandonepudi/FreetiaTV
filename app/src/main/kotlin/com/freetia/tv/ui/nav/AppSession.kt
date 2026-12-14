package com.freetia.tv.ui.nav

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.freetia.tv.FreetiaApp
import com.freetia.tv.core.safety.ChannelFilter
import com.freetia.tv.core.util.DeviceDetector
import com.freetia.tv.data.database.ChannelRef
import com.freetia.tv.data.model.ChannelEntity
import com.freetia.tv.data.lang.LanguageOrder
import com.freetia.tv.data.lang.LanguageRules
import com.freetia.tv.data.model.PlaylistEntity
import com.freetia.tv.data.settings.ChannelSort
import com.freetia.tv.data.repository.ChannelScope
import com.freetia.tv.data.repository.StartupRules
import com.freetia.tv.ui.components.BrandToastState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Activity-scoped app state shared by screens: the active playlist and its (Child Safe filtered) channels, the
 * toast host and the full-exit action. Screens read it with `LocalAppSession.current`.
 */
@Stable
class AppSession(
    private val app: FreetiaApp,
    scope: CoroutineScope,
    val toast: BrandToastState,
    /** Full exit (§3.12): stop playback, run the exit cache clear, close the process. */
    val exitApp: () -> Unit,
) {
    private val selectedPlaylistId = MutableStateFlow<Long?>(null)

    /** null until the first database read. */
    val playlists: StateFlow<List<PlaylistEntity>?> =
        app.playlistRepository.observeAll().stateIn(scope, SharingStarted.Eagerly, null)

    /** In-session choice, then the startup rules: Startup setting, last used, default flag, priority 1 (§3.1). */
    val activePlaylist: StateFlow<PlaylistEntity?> =
        combine(
            playlists.filterNotNull(), selectedPlaylistId,
            app.settings.defaultPlaylistId.flow, app.settings.lastPlaylistId.flow,
        ) { list, selected, startup, last ->
            list.firstOrNull { it.id == selected } ?: StartupRules.select(list, startup, last)
        }.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, null)

    /**
     * Slim rows of [activePlaylist]'s channels; null while loading. Re-queried only when the active playlist id
     * changes. Full rows are resolved by id (`ChannelDao.observeById`) where a screen needs them.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val channels: StateFlow<List<ChannelRef>?> = activePlaylist
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else channelsFor(id).onStart<List<ChannelRef>?> { emit(null) }
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    /** Last channel shown in the player, so the list can restore focus to it. */
    var lastWatchedChannelId: Long? by mutableStateOf(null)

    private val _channelScope = MutableStateFlow<ChannelScope>(ChannelScope.Playlist)

    /**
     * The list the player steps through and the guide shows (playlist, favourites or a group). Starts from the
     * Startup setting; a change in the player lasts for this session only.
     */
    val channelScope: StateFlow<ChannelScope> = _channelScope

    init {
        scope.launch { _channelScope.value = ChannelScope.decode(app.settings.startupScope.get()) }
    }

    fun setChannelScope(value: ChannelScope) { _channelScope.value = value }

    private val homeCategories = androidx.compose.runtime.mutableStateMapOf<Long, String>()

    /** Home's selected rail entry ("All", a category or "lang:xx") per playlist; kept here so a player round-trip never resets it. */
    fun homeCategory(playlistId: Long?): String? = homeCategories[playlistId ?: 0L]

    fun setHomeCategory(playlistId: Long?, key: String) { homeCategories[playlistId ?: 0L] = key }

    /**
     * Makes the player's Up/Down follow the list a channel was opened from: a language view gives that language,
     * any other Home view drops a language left over from earlier. Favourites and groups stay as the user set them.
     */
    fun followHomeList(categoryKey: String) {
        val code = categoryKey.takeIf { it.startsWith(LANG_KEY) }?.removePrefix(LANG_KEY)
        when {
            code != null -> _channelScope.value = ChannelScope.Language(code)
            _channelScope.value is ChannelScope.Language -> _channelScope.value = ChannelScope.Playlist
        }
    }

    private val _startupOffer = MutableStateFlow<StartupOffer?>(null)

    /** A pending "Open this when Freetia starts?" question; a host dialog shows it and calls accept or dismiss. */
    val startupOffer: StateFlow<StartupOffer?> = _startupOffer

    fun offerStartup(offer: StartupOffer) { _startupOffer.value = offer }

    /** Asked once, the first time a favourite is added; later favourites never ask again. */
    fun onFavouriteAdded() {
        app.appScope.launch {
            val s = app.settings
            if (s.favouritesStartupOffered.get() || s.startupScope.get() == ChannelScope.Favourites.encode()) return@launch
            s.favouritesStartupOffered.set(true)
            offerStartup(StartupOffer(ChannelScope.Favourites, playlistId = null, label = "Favourites"))
        }
    }

    fun acceptStartupOffer() {
        val offer = _startupOffer.value ?: return
        _startupOffer.value = null
        app.appScope.launch {
            app.settings.startupScope.set(offer.scope.encode())
            offer.playlistId?.let { app.settings.defaultPlaylistId.set(it) }
        }
    }

    fun dismissStartupOffer() { _startupOffer.value = null }

    /**
     * Switches the source shown by Home and the player without leaving the player (§3.1 "Switching"). A user's
     * choice is [remember]ed so it reopens next start; the startup fallback passes false, so one failed load does not
     * replace the user's playlist for good.
     */
    fun selectPlaylist(id: Long, remember: Boolean = true) {
        selectedPlaylistId.value = id
        if (remember) app.appScope.launch { app.settings.lastPlaylistId.set(id) }
    }

    /**
     * The user's preferred languages when channels are sorted by language, null for plain channel-number order.
     * Home, the player's Up/Down and the paged list all read this, so they agree on the order.
     */
    val languageSort: Flow<List<String>?> =
        combine(app.settings.channelSort.flow, app.settings.preferredLanguages.flow) { sort, stored ->
            if (sort == ChannelSort.LANGUAGE) LanguageOrder.parsePreferred(stored) else null
        }.distinctUntilChanged()

    /** A playlist's channels (slim rows) with Child Safe Mode and "hide dead streams" applied. */
    fun channelsFor(playlistId: Long): Flow<List<ChannelRef>> =
        combine(
            app.database.channelDao().observeRefs(playlistId).settle(),
            app.settings.childSafeMode.flow,
            app.settings.hideDeadStreams.flow,
            languageSort,
        ) { list, childSafe, hideDead, preferred ->
            sortedByLanguage(ChannelFilter.visible(list, childSafe, hideDead), preferred, { it.autoLanguage }, { it.number })
        }.distinctUntilChanged().flowOn(Dispatchers.Default)

    /**
     * Slim rows of a favourites or group [scope] with the same Child Safe and hide-dead rules as [channelsFor].
     * [ChannelScope.Playlist] is the session list, so it yields nothing here.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun scopedChannelsFor(scope: ChannelScope): Flow<List<ChannelRef>> {
        // A language is a slice of the playlist, which channelsFor already filters and sorts.
        if (scope is ChannelScope.Language) {
            val pid = activePlaylist.value?.id ?: return flowOf(emptyList())
            return channelsFor(pid).map { list -> list.filter { scope.code in LanguageRules.split(it.autoLanguage) } }
        }
        val rows: Flow<List<ChannelRef>> = when (scope) {
            ChannelScope.Playlist, is ChannelScope.Language -> flowOf(emptyList())
            ChannelScope.Favourites -> app.settings.activeProfileId.flow
                .flatMapLatest { app.database.favouriteDao().observeFavouriteRefs(it) }
            is ChannelScope.Group -> app.database.groupDao().observeGroupChannelRefs(scope.id)
        }
        return combine(rows, app.settings.childSafeMode.flow, app.settings.hideDeadStreams.flow) { list, childSafe, hideDead ->
            ChannelFilter.visible(list, childSafe, hideDead)
        }.distinctUntilChanged().flowOn(Dispatchers.Default)
    }

    /** Full rows for the Home list, which needs logos and stream URLs; only used below its paging threshold. */
    fun fullChannelsFor(playlistId: Long): Flow<List<ChannelEntity>> =
        combine(
            app.database.channelDao().getByPlaylistFlow(playlistId).settle(),
            app.settings.childSafeMode.flow,
            app.settings.hideDeadStreams.flow,
            languageSort,
        ) { list, childSafe, hideDead, preferred ->
            sortedByLanguage(ChannelFilter.visible(list, childSafe, hideDead), preferred, { it.autoLanguage }, { it.number })
        }.distinctUntilChanged().flowOn(Dispatchers.Default)

    /**
     * Saves a new playlist (URL into encrypted storage) and downloads it. appScope, not a UI scope: the first
     * download must finish even if the user leaves the app meanwhile.
     */
    fun addPlaylist(name: String, url: String, updateOnStartup: Boolean) {
        app.appScope.launch {
            val hadOthers = playlists.value.orEmpty().isNotEmpty()
            val saved = app.playlistRepository.addNew(name, url, updateOnStartup)
            withContext(Dispatchers.IO) { app.playlistUrlStore.rememberLink(url) }
            selectPlaylist(saved.id)
            // Asked before the download so the question is not hidden behind a slow first sync.
            when {
                hadOthers -> offerStartup(StartupOffer(ChannelScope.Playlist, saved.id, saved.name))
                DeviceDetector.isTV(app) && !app.settings.autoStartOnTv.get() ->
                    offerStartup(StartupOffer(ChannelScope.Playlist, null, saved.name, autoStartOnTv = true))
            }
            app.playlistSyncer.sync(saved, force = true)
        }
    }
}

private const val LANG_KEY = "lang:"

private fun <T> sortedByLanguage(
    list: List<T>, preferred: List<String>?, language: (T) -> String, number: (T) -> Int,
): List<T> = if (preferred == null) list else LanguageOrder.of(preferred, list.asSequence().map(language)).sort(list, language, number)

/**
 * A sync or health check invalidates the channels table many times in a row; each Room emission would re-read and
 * re-filter the whole playlist. The first emission passes at once (cold start), later ones are debounced.
 */
@OptIn(FlowPreview::class)
private fun <T> Flow<T>.settle(ms: Long = 300): Flow<T> = flow {
    var first = true
    emitAll(debounce { if (first) { first = false; 0L } else ms })
}

/** [playlistId] is set for a playlist offer, which also makes it the startup playlist; [autoStartOnTv] is the TV question. */
data class StartupOffer(
    val scope: ChannelScope,
    val playlistId: Long?,
    val label: String,
    /** The very first playlist on a TV asks about opening when the TV turns on instead of what to open. */
    val autoStartOnTv: Boolean = false,
)

val LocalAppSession =staticCompositionLocalOf<AppSession> { error("No AppSession provided") }
