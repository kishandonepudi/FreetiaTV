package com.freetia.tv.core.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.freetia.tv.FreetiaApp
import com.freetia.tv.core.util.DeviceDetector
import com.freetia.tv.ui.MainActivity
import kotlinx.coroutines.launch

/**
 * Many TVs never reboot, they only sleep, so BOOT_COMPLETED alone misses most "turn on the TV" moments. This opens
 * the app when the screen comes on. A runtime receiver is used because ACTION_SCREEN_ON cannot be declared in the
 * manifest, and it adds no exported component, service or wake lock.
 */
object WakeLauncher {

    /**
     * Android 10+ drops activity starts from the background unless the app may draw over other apps; without that
     * grant we do nothing rather than fire launches that vanish.
     */
    fun shouldLaunch(optedIn: Boolean, isTv: Boolean, appVisible: Boolean, sdk: Int, canDrawOverlays: Boolean): Boolean =
        optedIn && isTv && !appVisible && (sdk < 29 || canDrawOverlays)

    fun register(app: FreetiaApp) {
        if (!DeviceDetector.isTV(app)) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != Intent.ACTION_SCREEN_ON) return
                app.appScope.launch {
                    val optedIn = app.settings.autoStartOnTv.get()
                    val visible = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                    val overlay = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(app)
                    if (!shouldLaunch(optedIn, true, visible, Build.VERSION.SDK_INT, overlay)) return@launch
                    val launch = Intent(app, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    runCatching { app.startActivity(launch) }
                }
            }
        }
        ContextCompat.registerReceiver(app, receiver, IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_NOT_EXPORTED)
    }
}
