package com.freetia.tv.core.system

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the player does when the activity stops (Home, screen off, PiP closed). */
data class StopAction(val stopPlayback: Boolean, val keepAudio: Boolean, val disableVideo: Boolean)

/** Pure rules for Home handling (§3.11) so they can be tested without a device. */
object BackgroundPolicy {
    /**
     * Home keeps audio only when the playlist allows background play and something is playing. Video is always
     * dropped in the background (the TV rule, and it frees the decoder on phones); PiP keeps the activity
     * visible, so it never reaches this decision.
     */
    fun onActivityStop(backgroundAllowed: Boolean, playing: Boolean): StopAction =
        if (backgroundAllowed && playing) StopAction(stopPlayback = false, keepAudio = true, disableVideo = true)
        else StopAction(stopPlayback = true, keepAudio = false, disableVideo = false)

    /**
     * Media3 only calls startForeground() while playWhenReady is set and the player is READY or BUFFERING. A stream
     * that gave up sits in IDLE with playWhenReady still set; starting the service for it crashes the app ~5 s later.
     */
    fun canHostInBackground(playWhenReady: Boolean, readyOrBuffering: Boolean): Boolean = playWhenReady && readyOrBuffering

    /**
     * A delayed error retry may re-prepare the player only while the screen is visible or the service holds it.
     * Otherwise a retry landing after Home would decode in the background with no foreground service or notification.
     */
    fun mayRetryPlayback(visible: Boolean, handedOffToService: Boolean): Boolean = visible || handedOffToService

    /** PiP is phone/tablet only, needs background play on for the playlist, and only while playing. */
    fun shouldEnterPip(isTv: Boolean, pipSupported: Boolean, backgroundAllowed: Boolean, playing: Boolean): Boolean =
        !isTv && pipSupported && backgroundAllowed && playing
}

/** True while the activity is in a picture-in-picture window; the player hides its overlays then. */
object PipState {
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active

    fun set(inPip: Boolean) { _active.value = inPip }
}
