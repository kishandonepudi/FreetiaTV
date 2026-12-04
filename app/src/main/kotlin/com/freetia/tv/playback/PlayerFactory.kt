package com.freetia.tv.playback

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.freetia.tv.FreetiaApp
import com.freetia.tv.data.settings.BufferMode


// About 1 Mbit/s usable after the 0.7 bandwidth fraction: typically the 480p variant of an HLS ladder.
private const val FAST_START_BITRATE = 1_500_000L

/** The four DefaultLoadControl durations. ExoPlayer requires playback/rebuffer <= min <= max. */
data class BufferValues(val minMs: Int, val maxMs: Int, val playbackMs: Int, val rebufferMs: Int)

fun bufferValues(mode: BufferMode, customMinMs: Int = 10_000, customMaxMs: Int = 30_000): BufferValues {
    val (min, max) = when (mode) {
        BufferMode.LOW_LATENCY -> 2_000 to 5_000
        BufferMode.BALANCED -> 10_000 to 20_000
        BufferMode.STABLE -> 30_000 to 50_000
        BufferMode.CUSTOM -> {
            val lo = customMinMs.coerceAtLeast(1_000)
            lo to customMaxMs.coerceAtLeast(lo)
        }
    }
    return BufferValues(min, max, playbackMs = minOf(1_500, min), rebufferMs = minOf(2_000, min))
}

@UnstableApi
object PlayerFactory {
    fun create(context: Context, buffer: BufferValues = bufferValues(BufferMode.BALANCED)): ExoPlayer {
        val app = context.applicationContext as FreetiaApp
        val dataSource = OkHttpDataSource.Factory(app.httpClient)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(buffer.minMs, buffer.maxMs, buffer.playbackMs, buffer.rebufferMs)
            .build()
        // Fast start: a low first bandwidth guess makes the first segments about 480p, so the picture appears
        // sooner; measured bandwidth then lifts it to the best variant. Every variant stays in the adaptive
        // selection, so the climb needs no buffer flush and the decoder is sized for the top variant from the
        // start (a size cap lifted after the first frame forced both). One meter per player: each player screen
        // starts low, and later channel changes use what it has measured.
        val bandwidthMeter = DefaultBandwidthMeter.Builder(context)
            .setInitialBitrateEstimate(FAST_START_BITRATE)
            .build()
        // Steps up after 5 s of buffer instead of 10 s, so the fast start gives way to full quality sooner. Low-RAM
        // devices (often on weak Wi-Fi) keep the safer default; the drop-down thresholds keep theirs everywhere.
        val minUpMs = if (app.memoryGuard.isLowRamDevice) {
            AdaptiveTrackSelection.DEFAULT_MIN_DURATION_FOR_QUALITY_INCREASE_MS
        } else {
            5_000
        }
        val adaptive = AdaptiveTrackSelection.Factory(
            minUpMs,
            AdaptiveTrackSelection.DEFAULT_MAX_DURATION_FOR_QUALITY_DECREASE_MS,
            AdaptiveTrackSelection.DEFAULT_MIN_DURATION_TO_RETAIN_AFTER_DISCARD_MS,
            AdaptiveTrackSelection.DEFAULT_BANDWIDTH_FRACTION,
        )
        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .setBandwidthMeter(bandwidthMeter)
            .setTrackSelector(DefaultTrackSelector(context, adaptive))
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
    }

    /** Muted, low-resolution player for the channel-list live preview; never takes audio focus. */
    fun createPreview(context: Context): ExoPlayer {
        val app = context.applicationContext as FreetiaApp
        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                // setMaxVideoSize alone is only a preference: for a single-variant stream ExoPlayer would
                // still pick the 1080p track and spin up a full-HD decoder. With these flags such streams
                // select no video track instead, so the preview shows the logo fallback.
                buildUponParameters()
                    .setMaxVideoSize(854, 480)
                    .setExceedVideoConstraintsIfNecessary(false)
                    .setExceedRendererCapabilitiesIfNecessary(false)
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            )
        }
        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(OkHttpDataSource.Factory(app.httpClient)))
            .setTrackSelector(trackSelector)
            .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(2_000, 5_000, 1_000, 1_500).build())
            .build()
            .apply { volume = 0f }
    }
}
