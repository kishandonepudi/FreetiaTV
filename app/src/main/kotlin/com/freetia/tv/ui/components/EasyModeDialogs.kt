package com.freetia.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.freetia.tv.FreetiaApp
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp

/**
 * Easy mode replaces the timed "Back twice" exit, which seniors miss, with a question. "Keep watching" comes
 * first so it takes the initial focus: an accidental OK press never closes the app.
 */
@Composable
fun ExitConfirmDialog(onKeep: () -> Unit, onClose: () -> Unit) {
    BrandDialog(
        title = "Close Freetia TV?",
        onDismiss = onKeep,
        dismissLabel = null,
        hints = emptyList(),
        content = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FocusPill("Keep watching", onKeep, primary = true)
                FocusPill("Close", onClose)
            }
        },
    )
}

/** Asked once on first launch; the same switch lives in Settings > Display. */
@Composable
fun EasyModeOfferDialog(onDone: () -> Unit) {
    val app = LocalContext.current.applicationContext as FreetiaApp
    val scope = rememberCoroutineScope()
    fun answer(on: Boolean) {
        scope.launch {
            if (on) app.settings.easyMode.set(true)
            app.settings.easyModeOffered.set(true)
        }
        onDone()
    }
    BrandDialog(
        title = "Would you like bigger text and simpler controls?",
        message = "You can change this any time in Settings, under Display.",
        onDismiss = { answer(false) },
        dismissLabel = null,
        hints = emptyList(),
        content = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FocusPill("Yes", { answer(true) }, primary = true)
                FocusPill("No", { answer(false) })
            }
        },
    )
}
