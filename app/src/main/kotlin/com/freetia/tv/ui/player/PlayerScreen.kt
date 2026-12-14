package com.freetia.tv.ui.player

import android.util.Log
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.freetia.tv.BuildConfig
import com.freetia.tv.FreetiaApp
import com.freetia.tv.data.epg.CatchupRequest
import com.freetia.tv.data.database.ChannelRef
import com.freetia.tv.data.model.ChannelEntity
import com.freetia.tv.data.model.GroupEntity
import com.freetia.tv.data.repository.ChannelScope
import com.freetia.tv.data.repository.LibraryRepository
import com.freetia.tv.data.settings.HoldAction
import com.freetia.tv.ui.nav.LocalAppSession
import com.freetia.tv.data.settings.AspectRatioMode
import com.freetia.tv.data.settings.ColorAction
import com.freetia.tv.data.settings.ColorButton
import com.freetia.tv.playback.BufferValues
import com.freetia.tv.core.system.PipState
import com.freetia.tv.playback.PlaybackHost
import com.freetia.tv.core.system.BackgroundPolicy
import com.freetia.tv.playback.PlayerFactory
import androidx.lifecycle.Lifecycle
import androidx.media3.common.MediaMetadata
import com.freetia.tv.playback.bufferValues
import com.freetia.tv.ui.components.LocalBrandToast
import com.freetia.tv.ui.library.PlayerLibraryRows
import com.freetia.tv.ui.nav.LocalNavigator
import com.freetia.tv.ui.nav.Route
import com.freetia.tv.ui.nav.route
import com.freetia.tv.ui.theme.LocalBrand
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "PlayerScreen"

// CONTROLS is touch only: a remote never opens it, so TV keys keep their meaning (Left = channel list,
// Right or Menu = options, OK = info banner).
private enum class Overlay { NONE, CONTROLS, CHANNELS, MENU }

private const val CONTROLS_HIDE_MS = 4_000L
private const val SWIPE_THRESHOLD_DP = 64
private const val LOCK_SETTLE_MS = 8_000L
private val KEYS_KEEPING_CONTROLS = setOf(
    AndroidKeyEvent.KEYCODE_BACK, AndroidKeyEvent.KEYCODE_VOLUME_UP, AndroidKeyEvent.KEYCODE_VOLUME_DOWN,
    AndroidKeyEvent.KEYCODE_VOLUME_MUTE,
)

/** Survives the screen being rebuilt on a channel change, so long-press Back can return to the previous channel. */
object PlayerHistory {
    var previousId: Long = 0
    var currentId: Long = 0

    fun visit(id: Long) {
        if (id != currentId) { previousId = currentId; currentId = id }
    }
}

@Composable
fun PlayerScreen(
    channel: ChannelEntity,
    channels: List<ChannelRef>,
    onChannelChange: (ChannelRef) -> Unit,
    listScope: ChannelScope,
    groups: List<GroupEntity>,
    languages: List<String>,
    listCounts: Map<ChannelScope, Int>,
    onScopeChange: (ChannelScope) -> Unit,
) {
    val app = LocalContext.current.applicationContext as FreetiaApp
    // The buffer preset is read once per player, so a change applies the next time the player opens.
    val buffer by produceState<BufferValues?>(null) {
        val s = app.settings
        value = bufferValues(s.bufferMode.get(), s.bufferMinMs.get(), s.bufferMaxMs.get())
    }
    val resolved = buffer
    if (resolved == null) {
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }
    PlayerContent(channel, channels, onChannelChange, listScope, groups, languages, listCounts, onScopeChange, resolved)
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerContent(
    channel: ChannelEntity,
    channels: List<ChannelRef>,
    onChannelChange: (ChannelRef) -> Unit,
    listScope: ChannelScope,
    groups: List<GroupEntity>,
    languages: List<String>,
    listCounts: Map<ChannelScope, Int>,
    onScopeChange: (ChannelScope) -> Unit,
    buffer: BufferValues,
) {
    val context = LocalContext.current
    val app = context.applicationContext as FreetiaApp
    val s = app.settings
    val brand = LocalBrand.current
    val nav = LocalNavigator.current
    val toast = LocalBrandToast.current
    val scope = rememberCoroutineScope()
    val player = remember { PlaybackHost.reclaim() ?: PlayerFactory.create(context, buffer) }
    val allowBackground by produceState(false, channel.playlistId) {
        value = app.database.playlistDao().getById(channel.playlistId)?.allowBackgroundPlay == true
    }
    val allowBackgroundNow by rememberUpdatedState(allowBackground)
    val inPip by PipState.active.collectAsState()
    val focus = remember { FocusRequester() }
    val watcher = remember { QualityWatcher() }
    val skip = rememberRefStepSkip(channel.playlistId)
    val session = LocalAppSession.current
    val library = remember { LibraryRepository(app.database, app.settings) }
    val groupNames = remember(groups) { groups.associate { it.id to it.name } }
    // An empty list would only bounce back to All channels, so it is not offered.
    val shownGroupIds = groups.map { it.id }.filter { (listCounts[ChannelScope.Group(it)] ?: 0) > 0 }
    val hasFavourites = (listCounts[ChannelScope.Favourites] ?: 0) > 0

    var overlay by remember { mutableStateOf(Overlay.NONE) }
    var error by remember { mutableStateOf<String?>(null) }
    var buffering by remember { mutableStateOf(true) }
    var height by remember { mutableIntStateOf(0) }
    var bannerTick by remember { mutableIntStateOf(0) }
    var digits by remember { mutableStateOf("") }
    var retries by remember { mutableIntStateOf(0) }
    var variantStepped by remember { mutableStateOf(false) }
    var browse by remember { mutableStateOf<ChannelRef?>(null) }
    var tracks by remember { mutableStateOf(Tracks.EMPTY) }
    var bufferedSeconds by remember { mutableIntStateOf(0) }
    var lockedHeight by remember { mutableStateOf<Int?>(null) }
    var defaultQualityDone by remember { mutableStateOf(false) }
    var captionsOn by remember { mutableStateOf(false) }
    var audioPref by remember { mutableStateOf("") }
    var backLong by remember { mutableStateOf(false) }
    // The arrow whose press started over the video; read only in key callbacks, so it never recomposes.
    var armedKey by remember { mutableIntStateOf(0) }
    // The key whose long press already ran its shortcut; the rest of that press (repeats, release) is swallowed.
    var holdSwallow by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    // Bumped by every tap on the controls, so they stay up while the user is using them.
    var controlsTick by remember { mutableIntStateOf(0) }
    val canRotate = remember { !com.freetia.tv.core.util.DeviceDetector.isTV(context) }

    val osdSeconds by s.osdTimeoutSeconds.flow.collectAsState(s.osdTimeoutSeconds.default)
    val easyMode by s.easyMode.flow.collectAsState(s.easyMode.default)
    val holdOk by s.holdOk.flow.collectAsState(s.holdOk.default)
    val holdLeft by s.holdLeft.flow.collectAsState(s.holdLeft.default)
    val holdRight by s.holdRight.flow.collectAsState(s.holdRight.default)
    val instant by s.channelChangeInstant.flow.collectAsState(s.channelChangeInstant.default)
    val osdDelayMs by s.channelChangeOsdDelayMs.flow.collectAsState(s.channelChangeOsdDelayMs.default)
    val numberTimeoutMs by s.numberEntryTimeoutMs.flow.collectAsState(s.numberEntryTimeoutMs.default)
    val backPrevious by s.backReturnsToPrevious.flow.collectAsState(s.backReturnsToPrevious.default)
    val notify by s.qualityNotifications.flow.collectAsState(s.qualityNotifications.default)
    val autoQuality by s.autoQuality.flow.collectAsState(s.autoQuality.default)
    val lockQuality by s.lockQuality.flow.collectAsState(s.lockQuality.default)
    val aspect by s.aspectRatio.flow.collectAsState(s.aspectRatio.default)
    val colorButtons by s.colorButtons.collectAsState(emptyMap())
    val useSystemCaptions by s.subtitleUseSystemStyle.flow.collectAsState(s.subtitleUseSystemStyle.default)
    val captionSize by s.subtitleSizePercent.flow.collectAsState(s.subtitleSizePercent.default)
    val captionColorName by s.subtitleColor.flow.collectAsState(s.subtitleColor.default)
    val captionBgName by s.subtitleBgColor.flow.collectAsState(s.subtitleBgColor.default)
    val captionBgOpacity by s.subtitleBgOpacity.flow.collectAsState(s.subtitleBgOpacity.default)

    // The banner needs the full row (logo) of the channel being browsed to; stepping itself works on slim rows.
    val browseFull by produceState<ChannelEntity?>(null, browse?.id) {
        value = browse?.let { app.database.channelDao().getById(it.id) }
    }
    val shown = browseFull?.takeIf { it.id == browse?.id } ?: channel

    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) { error = null; retries = 0 }
            }

            override fun onTracksChanged(t: Tracks) {
                tracks = t
                if (!defaultQualityDone && t.videoHeights().isNotEmpty()) {
                    defaultQualityDone = true
                    scope.launch {
                        val want = s.defaultQuality.get().removeSuffix("p").toIntOrNull()
                        if (want != null && want in t.videoHeights()) {
                            player.selectResolution(want)
                            lockedHeight = want
                        }
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }

            override fun onVideoSizeChanged(size: VideoSize) {
                height = size.height
                if (autoQuality && notify && lockedHeight == null) {
                    watcher.onHeight(size.height)?.let { toast.show(it) }
                }
            }

            override fun onPlayerError(e: PlaybackException) {
                val lower = lowerHeight(player.currentTracks.videoHeights(), height)
                when (retryAction(e.errorCode, retries, variantStepped, hasLowerVariant = lower != null)) {
                    RetryAction.RETRY -> {
                        retries++
                        scope.launch {
                            delay(400L * retries)
                            val visible = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                            if (!BackgroundPolicy.mayRetryPlayback(visible, PlaybackHost.isHandedOff)) return@launch
                            // A live stream that fell behind its window can only recover by jumping back to the live edge.
                            if (e.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) player.seekToDefaultPosition()
                            player.prepare()
                        }
                    }
                    RetryAction.NEXT_VARIANT -> {
                        variantStepped = true
                        retries = 0
                        if (lower != null) {
                            player.selectResolution(lower)
                            lockedHeight = lower
                        }
                        player.prepare()
                    }
                    RetryAction.PROTECTED -> error = PROTECTED_MESSAGE
                    RetryAction.GIVE_UP -> {
                        // Error codes are for developers only (BRAND_KIT §8); the stream URL may carry credentials,
                        // so it is never logged.
                        if (BuildConfig.DEBUG) Log.w(TAG, "Playback failed: ${e.errorCodeName}")
                        error = ChannelScopeUi.unavailableMessage(canRotate)
                    }
                }
            }
        }
        PlaybackHost.register(player)
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            com.freetia.tv.ui.diagnostics.DiagnosticsSnapshot.capture(player)
            if (PlaybackHost.unregister(player)) player.release()
        }
    }

    // Home: with background play on, the service takes this same player for audio (one decoder); otherwise it stops.
    // Leaving the player screen while visible is a dispose, not a stop, and just stops the stream.
    LifecycleStartEffect(player) {
        PlaybackHost.onActivityStart(player)
        if (player.currentMediaItem != null && player.playbackState == Player.STATE_IDLE) {
            player.prepare()
            player.playWhenReady = true
        }
        onStopOrDispose {
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) player.stop()
            else PlaybackHost.onActivityStop(context, player, allowBackgroundNow)
        }
    }
    DisposableEffect(allowBackground) {
        PlaybackHost.backgroundAllowed = allowBackground
        onDispose { PlaybackHost.backgroundAllowed = false }
    }
    LaunchedEffect(inPip) { if (inPip) { overlay = Overlay.NONE; bannerTick = 0; digits = "" } }
    LaunchedEffect(overlay, controlsTick) {
        if (overlay != Overlay.CONTROLS) return@LaunchedEffect
        // Paused, the controls stay so the play button is there to tap. Read through snapshotFlow so play/pause
        // does not recompose the whole player screen.
        snapshotFlow { playing }.collectLatest { if (it) { delay(CONTROLS_HIDE_MS); overlay = Overlay.NONE } }
    }
    // The rotate button forces landscape; leaving the player hands orientation back to the sensor.
    DisposableEffect(Unit) {
        onDispose {
            (context as? android.app.Activity)?.requestedOrientation =
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(channel.id) {
        PlayerHistory.visit(channel.id)
        browse = null
        error = null
        retries = 0
        variantStepped = false
        defaultQualityDone = false
        lockedHeight = null
        height = 0
        watcher.reset()
        captionsOn = channel.isCaptionsEnabled
        audioPref = channel.preferredAudioLanguage
        player.selectResolution(null)
        player.setCaptionsEnabled(captionsOn)
        player.setPreferredAudio(audioPreferenceFor(audioPref, s.defaultAudioLanguage.get()))
        player.setMediaItem(
            MediaItem.Builder()
                .setUri(CatchupRequest.take(channel.id) ?: channel.streamUrl)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(channel.name).build())
                .build()
        )
        player.prepare()
        player.playWhenReady = true
        bannerTick++
        // Lock quality pins the resolution once it has settled, not the first one shown: the player starts low on
        // purpose (PlayerFactory fast start) and climbs within a few seconds. Waiting here, after the height reset
        // above, means the wait counts from this channel's first frame; a channel change cancels it.
        if (s.lockQuality.get()) {
            snapshotFlow { height }.first { it > 0 }
            delay(LOCK_SETTLE_MS)
            // Re-read: the user may have turned Lock quality off from the menu during the wait.
            if (lockedHeight == null && height > 0 && s.lockQuality.get()) {
                lockedHeight = height
                player.selectResolution(height)
            }
        }
    }
    LaunchedEffect(bannerTick) { if (bannerTick > 0) { delay(ChannelScopeUi.osdMillis(osdSeconds, easyMode)); bannerTick = 0 } }
    LaunchedEffect(bannerTick > 0) {
        while (bannerTick > 0) {
            bufferedSeconds = ((player.bufferedPosition - player.currentPosition) / 1_000).coerceAtLeast(0).toInt()
            delay(1_000)
        }
    }
    LaunchedEffect(digits) {
        if (digits.isEmpty()) return@LaunchedEffect
        delay(numberTimeoutMs.toLong())
        NumberEntry.resolve(channels, digits)?.let(onChannelChange)
        digits = ""
    }
    LaunchedEffect(browse) {
        val target = browse ?: return@LaunchedEffect
        delay(osdDelayMs.toLong())
        onChannelChange(target)
    }
    LaunchedEffect(overlay) {
        // A press that started over the video but released inside a panel must not open one later.
        armedKey = 0
        if (overlay == Overlay.NONE) runCatching { focus.requestFocus() }
    }

    BackHandler(enabled = overlay != Overlay.NONE) { overlay = Overlay.NONE }

    val epg by remember(shown.id) {
        val now = System.currentTimeMillis()
        app.database.epgDao().observeSchedule(shown.id, shown.epgChannelId.ifBlank { shown.tvgId }, now, now + 6 * 3_600_000L, 2)
    }.collectAsState(emptyList())

    fun step(delta: Int) {
        val n = nextChannel(channels, browse?.id ?: channel.id, delta, skip) ?: return
        if (instant) onChannelChange(n) else { browse = n; bannerTick++ }
    }

    fun goPrevious() {
        channels.firstOrNull { it.id == PlayerHistory.previousId }?.let(onChannelChange)
    }

    fun runHold(action: HoldAction) {
        when (action) {
            HoldAction.TOGGLE_FAVOURITE -> scope.launch {
                val added = library.toggleFavourite(channel.id)
                toast.show(if (added) "Added to Favourites" else "Removed from Favourites")
                if (added) session.onFavouriteAdded()
            }
            // The row change goes through the host, which also retunes and shows "Watching: …".
            HoldAction.NEXT_CHANNEL_LIST -> onScopeChange(ChannelScope.next(listScope, shownGroupIds, languages, hasFavourites))
            HoldAction.CHANNEL_ACTIONS -> overlay = Overlay.MENU
            else -> action.route()?.let { nav.openTopLevel(it) }
        }
    }

    // A held key: the first repeat that reaches the threshold runs the shortcut once. Returns true when it ran.
    fun holdFired(code: Int, event: androidx.compose.ui.input.key.KeyEvent, action: HoldAction): Boolean {
        if (action == HoldAction.NONE || event.type != KeyEventType.KeyDown) return false
        if (!ChannelScopeUi.isHold(event.nativeKeyEvent.repeatCount, easyMode) || holdSwallow == code) return false
        holdSwallow = code
        armedKey = 0
        runHold(action)
        return true
    }

    // Consume KeyDown and KeyUp both, or the host's BackHandler would still pop on the KeyUp of a long press.
    fun handleBack(type: KeyEventType, repeatCount: Int): Boolean {
        if (!backPrevious) return false
        when (type) {
            KeyEventType.KeyDown -> if (repeatCount > 0 && !backLong) { backLong = true; goPrevious() }
            KeyEventType.KeyUp -> { val long = backLong; backLong = false; if (!long) nav.pop() }
        }
        return true
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focus)
            .focusable()
            .semantics {
                contentDescription = "Playing ${shown.name}. Tap for player controls, or swipe right for channels."
            }
            // Touch: a tap toggles the controls (or closes an open panel); a left-to-right swipe opens the channel
            // list and a right-to-left one closes it. Swipes start anywhere, as the screen edge is the system Back.
            .pointerInput(Unit) {
                detectTapGestures { overlay = if (overlay == Overlay.NONE) Overlay.CONTROLS else Overlay.NONE }
            }
            .pointerInput(Unit) {
                val threshold = SWIPE_THRESHOLD_DP.dp.toPx()
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        if (dragged > threshold && overlay != Overlay.MENU) overlay = Overlay.CHANNELS
                        else if (dragged < -threshold && overlay == Overlay.CHANNELS) overlay = Overlay.NONE
                    },
                ) { change, amount -> change.consume(); dragged += amount }
            }
            // A long press that already ran its shortcut owns the rest of that press, so a panel it opened never sees
            // the repeats or the release (Left would close it, OK would click a row).
            .onPreviewKeyEvent { event ->
                val code = event.nativeKeyEvent.keyCode
                if (holdSwallow != code || code == 0) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyUp) holdSwallow = 0
                true
            }
            .onKeyEvent { event ->
                val code = event.nativeKeyEvent.keyCode
                // A remote or keyboard paired to a phone: a key hides the touch controls and still acts.
                // Back closes them itself (BackHandler).
                // Volume keys only change the volume.
                if (overlay == Overlay.CONTROLS && code !in KEYS_KEEPING_CONTROLS) overlay = Overlay.NONE
                if (overlay != Overlay.NONE) return@onKeyEvent false
                if (code == AndroidKeyEvent.KEYCODE_BACK) {
                    return@onKeyEvent handleBack(event.type, event.nativeKeyEvent.repeatCount)
                }
                // Panels open from the side they slide in from (Left = channels; Right = options, as most TV
                // remotes have no Menu key) on the release of a press that started here. Opening on KeyDown let the
                // rest of the press reach the panel: OK's KeyUp clicked the focused row and closed the list at once,
                // and a held Right kept cycling the options panel's first row. An arrow that just closed a panel
                // releases here unarmed, so it can't reopen the other one.
                if (code == AndroidKeyEvent.KEYCODE_DPAD_LEFT || code == AndroidKeyEvent.KEYCODE_DPAD_RIGHT) {
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (event.nativeKeyEvent.repeatCount == 0) armedKey = code
                            holdFired(code, event, if (code == AndroidKeyEvent.KEYCODE_DPAD_LEFT) holdLeft else holdRight)
                        }
                        KeyEventType.KeyUp -> if (armedKey == code) {
                            armedKey = 0
                            overlay = if (code == AndroidKeyEvent.KEYCODE_DPAD_LEFT) Overlay.CHANNELS else Overlay.MENU
                        }
                    }
                    return@onKeyEvent true
                }
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (code) {
                    AndroidKeyEvent.KEYCODE_DPAD_UP, AndroidKeyEvent.KEYCODE_CHANNEL_UP -> { step(+1); true }
                    AndroidKeyEvent.KEYCODE_DPAD_DOWN, AndroidKeyEvent.KEYCODE_CHANNEL_DOWN -> { step(-1); true }
                    AndroidKeyEvent.KEYCODE_MENU -> { overlay = Overlay.MENU; true }
                    AndroidKeyEvent.KEYCODE_DPAD_CENTER, AndroidKeyEvent.KEYCODE_ENTER,
                    AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        if (event.nativeKeyEvent.repeatCount == 0) bannerTick = if (bannerTick > 0) 0 else 1
                        holdFired(code, event, holdOk)
                        true
                    }
                    AndroidKeyEvent.KEYCODE_INFO -> { bannerTick++; true }
                    AndroidKeyEvent.KEYCODE_PROG_RED -> colorKey(ColorButton.RED, colorButtons) { nav.openTopLevel(it) }
                    AndroidKeyEvent.KEYCODE_PROG_GREEN -> colorKey(ColorButton.GREEN, colorButtons) { nav.openTopLevel(it) }
                    AndroidKeyEvent.KEYCODE_PROG_YELLOW -> colorKey(ColorButton.YELLOW, colorButtons) { nav.openTopLevel(it) }
                    AndroidKeyEvent.KEYCODE_PROG_BLUE -> colorKey(ColorButton.BLUE, colorButtons) { nav.openTopLevel(it) }
                    in AndroidKeyEvent.KEYCODE_0..AndroidKeyEvent.KEYCODE_9 -> {
                        digits = NumberEntry.append(digits, code - AndroidKeyEvent.KEYCODE_0); true
                    }
                    else -> false
                }
            }
    ) {
        val ratio = when (aspect) {
            AspectRatioMode.RATIO_16_9 -> 16f / 9f
            AspectRatioMode.RATIO_4_3 -> 4f / 3f
            else -> null
        }
        AndroidView(
            factory = {
                PlayerView(it).apply {
                    useController = false
                    keepScreenOn = true
                }
            },
            update = { view ->
                view.player = player
                view.resizeMode = when (aspect) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    else -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
                view.subtitleView?.apply {
                    if (useSystemCaptions) {
                        setUserDefaultStyle()
                        setUserDefaultTextSize()
                    } else {
                        val alpha = (captionBgOpacity.coerceIn(0f, 1f) * 255).toInt()
                        val bg = (captionColor(captionBgName) and 0x00FFFFFF) or (alpha shl 24)
                        setStyle(CaptionStyleCompat(captionColor(captionColorName), bg, 0, CaptionStyleCompat.EDGE_TYPE_NONE, 0, null))
                        setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * captionSize / 100f)
                    }
                }
            },
            modifier = if (ratio != null) Modifier.align(Alignment.Center).aspectRatio(ratio) else Modifier.fillMaxSize(),
        )

        if (digits.isNotEmpty() && !inPip) {
            Text(
                digits, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = brand.textPrimary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 48.dp, vertical = 27.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(brand.scrim)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }

        // Hidden under a side panel, where it overlapped the panel text.
        error?.takeIf { overlay != Overlay.MENU && overlay != Overlay.CHANNELS }?.let {
            Text(
                it, fontSize = 18.sp, color = brand.textPrimary, textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brand.scrim)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }

        if ((bannerTick > 0 || buffering) && overlay == Overlay.NONE && !inPip) {
            val now = System.currentTimeMillis()
            val current = epg.firstOrNull()?.takeIf { it.start <= now }
            val upcoming = epg.firstOrNull { it.start > now }
            PlayerBanner(
                BannerInfo(
                    channel = shown,
                    now = current?.title,
                    next = upcoming?.title,
                    resolution = if (browse == null && height > 0) "${height}p" else "",
                    buffer = bufferLabel(bufferedSeconds, buffering),
                ),
                Modifier.align(Alignment.BottomCenter),
                // While buffering the banner stays up whatever OK does, so it doesn't offer to hide it.
                canHide = !buffering,
            )
        }

        when (overlay) {
            Overlay.CONTROLS -> {
                val now = System.currentTimeMillis()
                val activity = context as? android.app.Activity
                val landscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
                    android.content.res.Configuration.ORIENTATION_LANDSCAPE
                fun touched(action: () -> Unit) { controlsTick++; action() }
                PlayerControls(
                    infoProvider = { ControlsInfo(
                        channel = shown,
                        now = epg.firstOrNull()?.takeIf { it.start <= now }?.title,
                        playing = playing,
                        buffering = buffering,
                        quality = when {
                            height <= 0 -> ""
                            lockedHeight != null -> "${height}p"
                            lockQuality -> "${height}p · Locking…"
                            else -> "${height}p · Auto"
                        },
                        captionsOn = captionsOn,
                        aspect = aspectLabel(aspect),
                        canRotate = canRotate && activity != null,
                    ) },
                    onBack = { nav.pop() },
                    onPlayPause = { touched { if (player.isPlaying) player.pause() else player.play() } },
                    onPrevious = { touched { step(-1) } },
                    onNext = { touched { step(+1) } },
                    onCaptions = {
                        touched {
                            captionsOn = !captionsOn
                            player.setCaptionsEnabled(captionsOn)
                            val on = captionsOn
                            scope.launch { app.database.channelDao().updateCaptionsEnabled(channel.id, on) }
                            toast.show(if (on) "Captions on" else "Captions off")
                        }
                    },
                    onOptions = { overlay = Overlay.MENU },
                    onChannels = { overlay = Overlay.CHANNELS },
                    onAspect = {
                        touched {
                            val modes = AspectRatioMode.entries
                            val next = modes[(modes.indexOf(aspect) + 1) % modes.size]
                            scope.launch { s.aspectRatio.set(next) }
                            toast.show("Picture: ${aspectLabel(next)}")
                        }
                    },
                    onRotate = {
                        touched {
                            // Flip from the orientation on screen, not the one requested: a phone already held
                            // landscape starts UNSPECIFIED, and asking for landscape again would do nothing.
                            activity?.requestedOrientation =
                                if (landscape) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    },
                )
            }
            Overlay.CHANNELS -> ChannelOverlay(
                channels, channel.id,
                listName = ChannelScopeUi.label(listScope, groupNames),
                onCycleList = { onScopeChange(ChannelScope.next(listScope, shownGroupIds, languages, hasFavourites)) },
                onAllChannels = if (listScope == ChannelScope.Playlist) null else { { onScopeChange(ChannelScope.Playlist) } },
                onPick = { picked ->
                    overlay = Overlay.NONE
                    if (picked.id != channel.id) onChannelChange(picked)
                },
                onOptions = { overlay = Overlay.MENU },
                onClose = { overlay = Overlay.NONE },
                modifier = Modifier.align(Alignment.CenterStart),
            )
            Overlay.MENU -> {
                val options = remember(tracks) { tracks.audioOptions() }
                val defaultAudio by produceState("") { value = s.defaultAudioLanguage.get() }
                val chosen = chooseAudioLanguage(options.map { it.language }, audioPref, defaultAudio)
                PlayerMenu(
                    model = PlayerMenuModel(
                        audio = options,
                        selectedAudio = options.firstOrNull { it.language == chosen } ?: options.firstOrNull(),
                        captionsOn = captionsOn,
                        heights = remember(tracks) { tracks.videoHeights() },
                        selectedHeight = lockedHeight,
                        lockQuality = lockQuality,
                        aspect = aspect,
                    ),
                    onAudio = { opt ->
                        audioPref = opt.language
                        player.setPreferredAudio(opt.language.ifBlank { null })
                        scope.launch { app.database.channelDao().updatePreferredAudio(channel.id, opt.language) }
                    },
                    onCaptions = { on ->
                        captionsOn = on
                        player.setCaptionsEnabled(on)
                        scope.launch { app.database.channelDao().updateCaptionsEnabled(channel.id, on) }
                    },
                    onResolution = { h ->
                        lockedHeight = h
                        player.selectResolution(h)
                        watcher.reset()
                    },
                    onLockQuality = { on ->
                        scope.launch { s.lockQuality.set(on) }
                        val target = if (on) height.takeIf { it > 0 } else null
                        lockedHeight = target
                        player.selectResolution(target)
                        watcher.reset()
                    },
                    onAspect = { mode -> scope.launch { s.aspectRatio.set(mode) } },
                    onSleepTimer = {
                        overlay = Overlay.NONE
                        nav.push(Route.SleepTimer)
                    },
                    lists = ListChoice(
                        choices = ChannelScopeUi.choices(shownGroupIds, languages, hasFavourites),
                        selected = listScope,
                        label = { ChannelScopeUi.choiceLabel(it, groupNames, listCounts) },
                        onSelect = onScopeChange,
                    ),
                    nowNext = nowNextLine(epg),
                    onGuide = {
                        overlay = Overlay.NONE
                        nav.openTopLevel(Route.Epg)
                    },
                    onClose = { overlay = Overlay.NONE },
                    modifier = Modifier.align(Alignment.CenterEnd),
                    extraRows = { PlayerLibraryRows(channel, onClose = { overlay = Overlay.NONE }) },
                )
            }
            Overlay.NONE -> Unit
        }
    }
}

private fun colorKey(button: ColorButton, mapping: Map<ColorButton, ColorAction>, open: (Route) -> Unit): Boolean {
    mapping[button]?.route()?.let(open)
    return true
}

/** "Now: … · Next: …" for the menu header, or null when the guide has nothing for this channel. */
internal fun nowNextLine(epg: List<com.freetia.tv.data.model.EpgProgrammeEntity>, now: Long = System.currentTimeMillis()): String? {
    val current = epg.firstOrNull { it.start <= now }?.title
    val upcoming = epg.firstOrNull { it.start > now }?.title
    return listOfNotNull(current?.let { "Now: $it" }, upcoming?.let { "Next: $it" }).joinToString(" · ").ifEmpty { null }
}
