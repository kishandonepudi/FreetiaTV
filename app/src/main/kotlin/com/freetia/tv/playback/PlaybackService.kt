package com.freetia.tv.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.freetia.tv.R
import com.freetia.tv.ui.MainActivity
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Background audio (§3.11). It wraps the player the screen already created, so there is never a second decoder;
 * Media3 posts the mediaPlayback notification and the lock-screen controls from the session.
 */
@UnstableApi
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var mediaForeground = false

    override fun onCreate() {
        super.onCreate()
        val player = PlaybackHost.playerForService()
        if (player == null) {
            // startForegroundService() obliges a notification even if there is nothing left to host.
            showPlaceholderForeground()
            stopSelf()
            return
        }
        val stop = CommandButton.Builder(CommandButton.ICON_STOP)
            .setDisplayName(getString(R.string.playback_stop))
            .setSessionCommand(SessionCommand(ACTION_STOP, Bundle.EMPTY))
            .build()
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCustomLayout(ImmutableList.of(stop))
            .setCallback(SessionCallback())
            .build()
        mediaSession = session
        addSession(session)
    }

    /**
     * The service outlives a return to the app, and by the next Home the screen may have released the old player and
     * built a new one. Without re-pointing the session, Media3 never posts the notification and the app is killed.
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = PlaybackHost.playerForService()
        val session = mediaSession
        val hostable = player != null && session != null && PlaybackHost.canHost(player)
        // Media3 decides on startForeground() later, once its notification controller connects, and the player can go
        // IDLE (an error retry) in between, so meet the obligation now; Media3's startForeground() with its own id
        // replaces this. Skip it while Media3 already holds the foreground for this same player: replacing its
        // notification would drop the Stop control until the next playback event, which plain TS streams never send.
        if (!hostable || session?.player !== player || !mediaForeground) showPlaceholderForeground()
        if (player == null || session == null || !hostable) {
            // Stop only a player still handed off to us; if the screen has taken it back, the user is watching it.
            if (player != null && PlaybackHost.isHandedOff) PlaybackHost.stopFromService()
            stopSelf()
            return START_NOT_STICKY
        }
        if (session.player !== player) session.player = player
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        // Tracked here because getForegroundServiceType() needs API 29 and Fire OS 7 is API 28. Cleared first: if
        // Media3's startForeground() is refused (it catches that above us), the next start must post the placeholder.
        mediaForeground = false
        super.onUpdateNotification(session, startInForegroundRequired)
        mediaForeground = startInForegroundRequired
        // Once Media3 manages the notification, the placeholder must not linger (a no-op while it is still the
        // foreground notification).
        getSystemService(NotificationManager::class.java).cancel(PLACEHOLDER_ID)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            PlaybackHost.stopFromService()
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        PlaybackHost.onServiceDestroyed()
        super.onDestroy()
    }

    private fun showPlaceholderForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(R.string.playback_channel_name), NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_brand_mark)
            .setContentTitle(getString(R.string.app_name))
            .build()
        ServiceCompat.startForeground(this, PLACEHOLDER_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
    }

    /** Only this app and the system (lock screen, Bluetooth) may control the session. */
    private inner class SessionCallback : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            // Media3's own notification controller runs in this app's uid but is not "trusted"; rejecting it means
            // no notification, no startForeground(), and the system kills the app ~30 s after Home.
            val ownApp = controller.uid == android.os.Process.myUid()
            if (!ownApp && !controller.isTrusted) return MediaSession.ConnectionResult.reject()
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(SessionCommand(ACTION_STOP, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_STOP) {
                PlaybackHost.stopFromService()
                stopSelf()
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    private companion object {
        const val ACTION_STOP = "com.freetia.tv.STOP"
        const val CHANNEL_ID = "playback"
        /** Reminders post with their Room row id, so stay far from that range. */
        const val PLACEHOLDER_ID = Int.MAX_VALUE - 1
    }
}
