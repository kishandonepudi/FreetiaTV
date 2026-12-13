package com.freetia.tv.ui.epg

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freetia.tv.data.epg.XmltvChannelInfo
import com.freetia.tv.data.repository.ChannelScope
import com.freetia.tv.ui.FormField
import com.freetia.tv.ui.HintBar
import com.freetia.tv.ui.components.SettingActionRow
import com.freetia.tv.ui.components.SettingChoiceRow
import com.freetia.tv.ui.components.rememberScreenInsets
import com.freetia.tv.ui.player.closeOnKey
import com.freetia.tv.ui.theme.LocalBrand
import kotlinx.coroutines.delay

/** Right-hand guide options, styled like the player menu. Back is handled by the caller. */
@Composable
internal fun EpgOptionsPanel(
    scopes: List<ChannelScope>,
    scope: ChannelScope,
    scopeLabel: (ChannelScope) -> String,
    onScope: (ChannelScope) -> Unit,
    channelName: String?,
    onJumpNow: () -> Unit,
    onRefresh: () -> Unit,
    onGuideLink: () -> Unit,
    onFix: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PanelFrame("Guide options", "↑↓" to "Move", "OK" to "Select", "‹ ›" to "Change", "Back" to "Close", onClose = onClose, modifier = modifier) { first ->
        item {
            SettingChoiceRow("Show", scopes, scope, onScope, modifier = Modifier.focusRequester(first), label = scopeLabel)
        }
        item { SettingActionRow("Jump to now", onJumpNow, showChevron = false) }
        item { SettingActionRow("Refresh guide now", onRefresh, showChevron = false) }
        item { SettingActionRow("Guide link", onGuideLink, subtitle = "Where the guide is downloaded from") }
        item {
            SettingActionRow(
                "Fix guide for this channel", onFix, enabled = channelName != null,
                subtitle = channelName ?: "No channel selected",
            )
        }
    }
}

/**
 * Lists the guide's own channels so a wrong or missing match can be chosen by hand. Results are filtered from a file
 * and capped, so even a 30,000-channel guide never sits in memory.
 */
@Composable
internal fun EpgMatchPicker(
    channelName: String,
    hasList: Boolean?,
    currentId: String?,
    search: suspend (String) -> List<XmltvChannelInfo>,
    onPick: (XmltvChannelInfo) -> Unit,
    onAutomatic: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalBrand.current
    val insets = rememberScreenInsets()
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<XmltvChannelInfo>>(emptyList()) }
    val field = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { field.requestFocus() } }
    LaunchedEffect(query, hasList) {
        if (hasList != true) return@LaunchedEffect
        delay(200)
        results = search(query).distinctBy { it.id }
    }
    Column(
        modifier
            .fillMaxHeight()
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .background(brand.scrimStrong)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(horizontal = insets.horizontal, vertical = insets.vertical),
    ) {
        Text("Fix guide", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = brand.textPrimary)
        Text(channelName, fontSize = 14.sp, color = brand.textMuted, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        FormField(
            label = "Search guide channels",
            value = query,
            onValueChange = { query = it.take(60) },
            placeholder = "Type part of a name",
            isError = false,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { }),
            modifier = Modifier.fillMaxWidth().focusRequester(field),
        )
        Spacer(Modifier.height(8.dp))
        if (hasList == false) {
            Text(
                "The guide's channel list is not saved yet. Choose Refresh guide now, then try again.",
                fontSize = 14.sp, color = brand.textMuted,
            )
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item(key = "auto") {
                    SettingActionRow(
                        "Automatic (default)", onAutomatic, showChevron = false,
                        subtitle = "Match by the channel's guide id or name",
                        value = if (currentId == null) "In use" else null,
                    )
                }
                items(results, key = { it.id }) { c ->
                    SettingActionRow(
                        c.name.ifBlank { c.id }, { onPick(c) }, showChevron = false,
                        subtitle = c.id, value = if (c.id == currentId) "In use" else null,
                    )
                }
                if (results.isEmpty() && hasList == true) {
                    item(key = "none") {
                        Text("No guide channel matches.", fontSize = 14.sp, color = brand.textMuted, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        HintBar("↑↓" to "Move", "OK" to "Choose", "Back" to "Options")
    }
}

@Composable
private fun PanelFrame(
    title: String,
    vararg hints: Pair<String, String>,
    onClose: () -> Unit,
    modifier: Modifier,
    rows: androidx.compose.foundation.lazy.LazyListScope.(FocusRequester) -> Unit,
) {
    val brand = LocalBrand.current
    val insets = rememberScreenInsets()
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    Column(
        modifier
            .fillMaxHeight()
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .background(brand.scrimStrong)
            // Taps on gaps and headings must not fall through to the guide behind.
            .pointerInput(Unit) { detectTapGestures { } }
            .closeOnKey(Key.DirectionLeft, onClose)
            .padding(horizontal = insets.horizontal, vertical = insets.vertical),
    ) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = brand.textPrimary)
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { rows(first) }
        Spacer(Modifier.height(8.dp))
        HintBar(*hints)
    }
}
