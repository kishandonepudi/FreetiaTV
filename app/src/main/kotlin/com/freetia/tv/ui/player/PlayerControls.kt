package com.freetia.tv.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freetia.tv.data.model.ChannelEntity
import com.freetia.tv.ui.components.FocusSurface
import com.freetia.tv.ui.components.rememberScreenInsets
import com.freetia.tv.ui.theme.LocalBrand

/** What the touch controls show; built by the player each recomposition. */
data class ControlsInfo(
    val channel: ChannelEntity,
    val now: String?,
    val playing: Boolean,
    val buffering: Boolean,
    /** "720p · Auto", or "" before the first frame. */
    val quality: String,
    val captionsOn: Boolean,
    val aspect: String,
    /** Only phones and tablets offer the rotate button; a TV has one orientation. */
    val canRotate: Boolean,
)

/**
 * Touch controls over the video (tap to show, auto-hides). Player options live behind the gear; the channel list
 * opens from the list button or a left-to-right swipe, so a tap never covers the picture with the whole list.
 */
@Composable
fun PlayerControls(
    // A provider, so play/pause and buffering changes recompose only the controls, not the player screen.
    infoProvider: () -> ControlsInfo,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onCaptions: () -> Unit,
    onOptions: () -> Unit,
    onChannels: () -> Unit,
    onAspect: () -> Unit,
    onRotate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalBrand.current
    val insets = rememberScreenInsets()
    val info = infoProvider()
    Box(modifier.fillMaxSize()) {
        // Top bar: back, channel, captions and options. Text sits on a solid scrim (muted text needs 4.5:1 over
        // bright video, BRAND_KIT §3); only the strip below it fades out.
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(brand.scrimStrong)
                    .padding(horizontal = insets.horizontal, vertical = insets.vertical),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ControlButton(Icons.AutoMirrored.Filled.ArrowBack, "Back to channels", onBack)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${info.channel.number}  ${info.channel.name}",
                        fontSize = 18.sp, fontWeight = FontWeight.Bold, color = brand.textPrimary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    info.now?.let {
                        Text(
                            it, fontSize = 13.sp, color = brand.textMuted,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                ControlButton(
                    if (info.captionsOn) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionOff,
                    if (info.captionsOn) "Turn captions off" else "Turn captions on",
                    onCaptions,
                )
                Spacer(Modifier.width(8.dp))
                ControlButton(Icons.Filled.Settings, "Player options: quality, audio, captions", onOptions)
            }
            Box(
                Modifier.fillMaxWidth().height(FADE)
                    .background(Brush.verticalGradient(listOf(brand.scrimStrong, Color.Transparent))),
            )
        }

        // Centre: previous channel, play or pause, next channel.
        Row(
            Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ControlButton(Icons.Filled.SkipPrevious, "Previous channel", onPrevious, size = 56.dp)
            if (info.buffering) {
                Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = brand.blue, modifier = Modifier.size(48.dp))
                }
            } else {
                ControlButton(
                    if (info.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    if (info.playing) "Pause" else "Play",
                    onPlayPause, size = 72.dp,
                )
            }
            ControlButton(Icons.Filled.SkipNext, "Next channel", onNext, size = 56.dp)
        }

        // Bottom bar: live and quality on the left, channel list, aspect and rotate on the right.
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Box(
                Modifier.fillMaxWidth().height(FADE)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, brand.scrimStrong))),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(brand.scrimStrong)
                    .padding(horizontal = insets.horizontal, vertical = insets.vertical),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.clip(RoundedCornerShape(4.dp)).background(brand.liveRed)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(brand.textPrimary))
                    Spacer(Modifier.width(4.dp))
                    Text("LIVE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = brand.textPrimary)
                }
                if (info.quality.isNotEmpty()) {
                    Spacer(Modifier.width(12.dp))
                    Text(info.quality, fontSize = 13.sp, color = brand.textPrimary, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                ControlButton(Icons.Filled.AspectRatio, "Picture size: ${info.aspect}", onAspect)
                if (info.canRotate) {
                    Spacer(Modifier.width(8.dp))
                    ControlButton(Icons.Filled.ScreenRotation, "Rotate screen", onRotate)
                }
                Spacer(Modifier.width(8.dp))
                FocusSurface(
                    onClick = onChannels,
                    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Channel list" },
                ) { focused ->
                    Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.AutoMirrored.Filled.List, contentDescription = null,
                            tint = if (focused) brand.ink else brand.textPrimary,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Channels", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            color = if (focused) brand.ink else brand.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

private val FADE = 32.dp

@Composable
private fun ControlButton(icon: ImageVector, label: String, onClick: () -> Unit, size: Dp = 48.dp) {
    val brand = LocalBrand.current
    FocusSurface(
        onClick = onClick,
        shape = CircleShape,
        unfocusedColor = brand.scrim,
        modifier = Modifier.size(size).semantics { contentDescription = label },
    ) { focused ->
        Icon(
            icon, contentDescription = null, tint = if (focused) brand.ink else brand.textPrimary,
            modifier = Modifier.align(Alignment.Center).size(size * 0.55f),
        )
    }
}
