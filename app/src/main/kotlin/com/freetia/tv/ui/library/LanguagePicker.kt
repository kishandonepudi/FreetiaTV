package com.freetia.tv.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.freetia.tv.FreetiaApp
import com.freetia.tv.data.lang.LanguageChoices
import com.freetia.tv.data.lang.LanguageStats
import com.freetia.tv.data.settings.ChannelSort
import com.freetia.tv.data.settings.SettingsRepository
import com.freetia.tv.ui.nav.LocalAppSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.freetia.tv.data.lang.LanguageChoice
import com.freetia.tv.data.lang.LanguageOrder
import com.freetia.tv.ui.components.BrandDialog
import com.freetia.tv.ui.components.SettingActionRow

/**
 * Multi-select, ordered: the first language picked is shown first on Home. OK on a row adds it at the end of the
 * order or removes it; the number on the right is its place.
 */
@Composable
fun LanguagePickerDialog(
    choices: List<LanguageChoice>,
    initial: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    title: String = "My languages",
    message: String? = "Pick the languages you watch, in the order you want them. They are listed first.",
) {
    val picked = remember { mutableStateListOf<String>().apply { addAll(initial) } }
    val first = remember { FocusRequester() }
    BrandDialog(
        title = title,
        message = message,
        onDismiss = onDismiss,
        confirmLabel = "Save",
        onConfirm = { onSave(picked.toList()) },
        dismissLabel = "Not now",
        initialFocus = first,
        hints = listOf("OK" to "Pick", "Back" to "Close"),
    ) {
        LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(choices, key = { it.code }) { choice ->
                val place = picked.indexOf(choice.code)
                SettingActionRow(
                    choice.name,
                    onClick = {
                        if (place >= 0) picked.remove(choice.code)
                        else if (picked.size < MAX_PICKED) picked.add(choice.code)
                    },
                    subtitle = if (choice.count > 0) "${choice.count} channels" else null,
                    value = if (place >= 0) "#${place + 1}" else null,
                    showChevron = false,
                    modifier = if (choice === choices.first()) Modifier.focusRequester(first) else Modifier,
                )
            }
        }
    }
}

private const val MAX_PICKED = 12

/** Saving a choice also turns language sorting on, so picking languages visibly does something; none turns it off. */
suspend fun SettingsRepository.saveMyLanguages(codes: List<String>) {
    preferredLanguages.set(LanguageOrder.encodePreferred(codes))
    channelSort.set(if (codes.isEmpty()) ChannelSort.NUMBER else ChannelSort.LANGUAGE)
}

/**
 * Offers "My languages" once, after a playlist with at least two detected languages has loaded. [blocked] is true
 * while another dialog is open, and a pending startup question always goes first, so dialogs never stack.
 */
@Composable
fun LanguageOfferHost(playlistId: Long?, blocked: Boolean) {
    val app = LocalContext.current.applicationContext as FreetiaApp
    val session = LocalAppSession.current
    val startupOffer by session.startupOffer.collectAsState()
    // Defaults that mean "don't ask" until the stored values are read, so nothing flashes on a cold start.
    val offered by app.settings.languagesOffered.flow.collectAsState(initial = true)
    val preferred by app.settings.preferredLanguages.flow.collectAsState(initial = "-")
    val childSafe by app.settings.childSafeMode.flow.collectAsState(initial = true)
    val hideDead by app.settings.hideDeadStreams.flow.collectAsState(initial = false)
    val groups by remember(playlistId, childSafe, hideDead) {
        if (playlistId == null) flowOf(emptyList()) else app.database.channelDao().observeLanguageGroups(playlistId, childSafe, hideDead)
    }.collectAsState(initial = emptyList())
    val detected = remember(groups) { LanguageStats.fromGroups(groups.map { it.languages to it.n }) }
    var show by remember { mutableStateOf(false) }
    val ready = !offered && preferred.isEmpty() && startupOffer == null && !blocked && detected.size >= 2
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        // Detection writes in batches; wait for the counts to settle before asking.
        delay(2_000)
        app.settings.languagesOffered.set(true)
        show = true
    }
    if (show) {
        val scope = rememberCoroutineScope()
        LanguagePickerDialog(
            choices = remember(detected) { LanguageChoices.build(detected, emptyList()) },
            initial = emptyList(),
            title = "Which languages do you watch?",
            onSave = { codes -> show = false; scope.launch { app.settings.saveMyLanguages(codes) } },
            onDismiss = { show = false },
        )
    }
}
