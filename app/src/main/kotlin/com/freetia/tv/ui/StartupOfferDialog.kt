package com.freetia.tv.ui

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.freetia.tv.FreetiaApp
import com.freetia.tv.core.system.AutoStartAdvisor
import com.freetia.tv.core.system.AutoStartStatus
import com.freetia.tv.ui.components.BrandDialog
import com.freetia.tv.ui.nav.AppSession
import com.freetia.tv.ui.nav.Navigator
import com.freetia.tv.ui.nav.Route
import kotlinx.coroutines.launch

/**
 * Mounted once by the nav host, so only one startup question is ever on screen: a new offer replaces the pending
 * one in [AppSession] and this shows whichever is current.
 */
@Composable
fun StartupOfferDialog(nav: Navigator, session: AppSession) {
    val offer by session.startupOffer.collectAsState()
    val current = offer ?: return
    val app = LocalContext.current.applicationContext as FreetiaApp
    val scope = rememberCoroutineScope()

    if (current.autoStartOnTv) {
        BrandDialog(
            title = "Open Freetia TV when the TV turns on?",
            message = "Your channels will be ready as soon as you switch on.",
            confirmLabel = "Yes, open it",
            dismissLabel = "Not now",
            onConfirm = {
                session.dismissStartupOffer()
                scope.launch {
                    app.settings.autoStartOnTv.set(true)
                    // Setup opens by itself the first time; a later opt-in after it was seen needs the nudge here.
                    val seen = app.settings.autoStartSetupShown.get()
                    if (seen && AutoStartAdvisor.launchLikelyBlocked(Build.VERSION.SDK_INT, AutoStartStatus.get(app))) {
                        nav.push(Route.AutoStartSetup)
                    }
                }
            },
            onDismiss = { session.dismissStartupOffer() },
        )
        return
    }

    BrandDialog(
        title = "Open ${current.label} when Freetia TV starts?",
        message = "You can change this any time in Settings > Startup.",
        confirmLabel = "Yes, open this at start",
        dismissLabel = "Not now",
        onConfirm = { session.acceptStartupOffer() },
        onDismiss = { session.dismissStartupOffer() },
    )
}
