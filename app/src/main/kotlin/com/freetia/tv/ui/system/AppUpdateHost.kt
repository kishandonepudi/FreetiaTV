package com.freetia.tv.ui.system

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.freetia.tv.core.update.AppUpdates
import com.freetia.tv.ui.components.BrandDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shows "Update available" as soon as the store has a newer build: when the app resumes, and every
 * [RECHECK_MS] while it stays open. "Later" snoozes that version until the app restarts.
 * While [held] (full-screen video), the offer waits, so a viewer pressing OK for the player overlay can't start an
 * update by accident. It appears the moment they leave the player.
 * In the foss flavor AppUpdates is a no-op, so nothing is ever shown.
 */
@Composable
fun AppUpdateHost(held: Boolean) {
    val activity = LocalContext.current as? Activity ?: return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    var offered by remember { mutableStateOf<Int?>(null) }
    var snoozed by rememberSaveable { mutableStateOf<Int?>(null) }
    var restartSnoozed by rememberSaveable { mutableStateOf(false) }
    val downloaded by AppUpdates.downloaded.collectAsState()

    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Play requires an interrupted immediate update to be resumed on return to the app.
            AppUpdates.resumeIfStalled(activity)
            while (true) {
                val available = AppUpdates.availableVersion(activity)
                offered = available?.takeIf { it != snoozed }
                delay(RECHECK_MS)
            }
        }
    }

    if (held) return
    val version = offered
    when {
        downloaded && !restartSnoozed -> BrandDialog(
            title = "Update ready",
            message = "The new version of Freetia TV has downloaded. Restart now to finish updating.",
            confirmLabel = "Restart now",
            onConfirm = { AppUpdates.install(activity) },
            dismissLabel = "Later",
            onDismiss = { restartSnoozed = true },
            hints = listOf("OK" to "Select", "Back" to "Later"),
        )
        version != null -> BrandDialog(
            title = "Update available",
            message = "A new version of Freetia TV is ready. Update now to get the latest fixes and features.",
            confirmLabel = "Update now",
            onConfirm = {
                offered = null
                scope.launch { AppUpdates.start(activity) }
            },
            dismissLabel = "Later",
            onDismiss = {
                snoozed = version
                offered = null
            },
            hints = listOf("OK" to "Select", "Back" to "Later"),
        )
    }
}

private const val RECHECK_MS = 30 * 60_000L
