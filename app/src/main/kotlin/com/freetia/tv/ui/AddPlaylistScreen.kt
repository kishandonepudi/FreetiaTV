package com.freetia.tv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.freetia.tv.R
import com.freetia.tv.ui.theme.LocalBrand
import kotlinx.coroutines.launch
import java.net.URI

// Long enough for token-bearing provider links, short enough to keep a pasted blob out of the database.
internal const val MAX_PLAYLIST_URL_LENGTH = 2048
private const val MAX_PLAYLIST_NAME_LENGTH = 60

/** Returns plain-language guidance when [raw] is not a usable http(s) playlist link, or null when it is. */
internal fun playlistUrlError(raw: String): String? {
    val url = raw.trim()
    if (url.isEmpty()) return "Enter the playlist link. It starts with http:// or https://"
    if (url.length > MAX_PLAYLIST_URL_LENGTH) return "This link is too long. Check it and try again."
    val uri = runCatching { URI(url) }.getOrNull()
    val scheme = uri?.scheme?.lowercase()
    val host = uri?.host ?: uri?.rawAuthority
    if ((scheme != "http" && scheme != "https") || host.isNullOrBlank()) {
        return "Check the link. It should start with http:// or https://"
    }
    return null
}

/**
 * Host and last path segment only. Providers put tokens in the query string and often a username and password in
 * the middle of the path (`/live/user/pass/…`), and none of that may sit on screen.
 */
internal fun recentLinkLabel(url: String): String {
    val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return "Saved link"
    val host = uri.host?.removePrefix("www.") ?: return "Saved link"
    val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotEmpty() }
    if (segments.isEmpty()) return host
    // Only a short file name is safe to show; a bare segment may be a token, a password or a short-link slug.
    val last = segments.last().takeIf { '.' in it && it.length <= 24 }
        ?: return "$host/…"
    return if (segments.size == 1) "$host/$last" else "$host/…/$last"
}

/**
 * Cleans what the user typed into the link field. The field starts with "https://", so a pasted
 * full link would otherwise read "https://https://…"; some keyboards also add a space after each dot.
 */
internal fun cleanTypedUrl(raw: String): String {
    val noSpaces = raw.filterNot(Char::isWhitespace)
    val doubled = Regex("^https?://(?=https?://)", RegexOption.IGNORE_CASE)
    return noSpaces.replace(doubled, "").take(MAX_PLAYLIST_URL_LENGTH)
}

/** What a shortcut key does to the link typed so far. */
internal fun applyShortcut(url: String, key: String): String = when (key) {
    SHORTCUT_HTTPS -> if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
    SHORTCUT_DELETE -> url.dropLast(1)
    SHORTCUT_CLEAR -> ""
    else -> url + key
}.take(MAX_PLAYLIST_URL_LENGTH)

internal const val SHORTCUT_HTTPS = "https://"
internal const val SHORTCUT_DELETE = "⌫"
internal const val SHORTCUT_CLEAR = "Clear"
private val SHORTCUTS = listOf(SHORTCUT_HTTPS, "www.", ".com/", "/", ".m3u", ".m3u8", "?", "=", SHORTCUT_DELETE, SHORTCUT_CLEAR)

internal fun defaultPlaylistName(url: String): String =
    runCatching { URI(url.trim()).host }.getOrNull()
        ?.removePrefix("www.")
        ?.takeIf { it.isNotBlank() }
        ?: "My playlist"

/**
 * TV-first form for adding a playlist link; [onAdd] receives a validated, trimmed URL, a non-blank name and whether
 * the playlist refreshes each time the app opens.
 */
@Composable
fun AddPlaylistScreen(onAdd: (name: String, url: String, autoUpdate: Boolean) -> Unit, onCancel: () -> Unit) {
    val brand = LocalBrand.current
    var url by rememberSaveable { mutableStateOf(SHORTCUT_HTTPS) }
    var name by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    // On by default: providers rotate channels often, and the 10-minute sync floor keeps repeat opens cheap.
    // Off on low-RAM devices (M8): a playlist download at start competes with cold start and the first channel.
    val lowRam = (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.freetia.tv.FreetiaApp)
        .memoryGuard.isLowRamDevice
    var autoUpdate by rememberSaveable { mutableStateOf(!lowRam) }
    // A quick double OK must not insert the playlist twice before the screen leaves.
    var submitted by remember { mutableStateOf(false) }
    val urlFocus = remember { FocusRequester() }
    val toggleFocus = remember { FocusRequester() }
    val addFocus = remember { FocusRequester() }
    val firstShortcutFocus = remember { FocusRequester() }
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as com.freetia.tv.FreetiaApp
    var recents by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) {
        recents = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.playlistUrlStore.recentLinks() }
    }
    var phoneDialog by rememberSaveable { mutableStateOf(false) }
    var focusAddAfterPhone by remember { mutableStateOf(false) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val setUrl = { value: String ->
        url = value
        error = null
    }

    val submit = {
        val problem = playlistUrlError(url)
        error = problem
        if (problem != null) {
            urlFocus.requestFocus()
        } else if (!submitted) {
            submitted = true
            val cleanUrl = url.trim()
            onAdd(name.trim().ifEmpty { defaultPlaylistName(cleanUrl) }, cleanUrl, autoUpdate)
        }
    }

    val screenInsets = com.freetia.tv.ui.components.rememberScreenInsets()
    Column(
        Modifier
            .fillMaxSize()
            .background(brand.ink)
            .padding(horizontal = screenInsets.horizontal, vertical = screenInsets.vertical)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(R.drawable.ic_brand_mark), contentDescription = "Freetia",
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text("Add playlist", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = brand.textPrimary)
        }
        Spacer(Modifier.height(16.dp))

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(vertical = 8.dp)) {
                Text(
                    "Type the M3U or M3U8 link from your TV provider, then choose Add. Long link? Send it from your phone instead.",
                    fontSize = 15.sp, lineHeight = 1.3.em, color = brand.textMuted,
                )
                Spacer(Modifier.height(16.dp))
                PillButton("Send a link from my phone", onClick = { phoneDialog = true }, primary = true)
                Spacer(Modifier.height(20.dp))
                FormField(
                    label = "Playlist link",
                    value = url,
                    onValueChange = {
                        // The IME re-sends the current text when it reconnects; only a real edit clears the error.
                        val typed = cleanTypedUrl(it)
                        if (typed != url) {
                            url = typed
                            error = null
                        }
                    },
                    placeholder = "https://",
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                    modifier = Modifier.focusRequester(urlFocus),
                    // Geometric search from the wide field would land on a middle shortcut.
                    down = firstShortcutFocus,
                )
                error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, fontSize = 13.sp, lineHeight = 1.3.em, color = brand.error)
                }
                Spacer(Modifier.height(10.dp))
                // Common link pieces in one press each, so the on-screen keyboard is needed only for the unique part.
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SHORTCUTS.forEachIndexed { i, key ->
                        PillButton(
                            key, onClick = { setUrl(applyShortcut(url, key)) },
                            modifier = if (i == 0) Modifier.focusRequester(firstShortcutFocus) else Modifier,
                        )
                    }
                    if (clipboard.hasText()) {
                        PillButton("Paste", onClick = {
                            clipboard.getText()?.text?.trim()?.take(MAX_PLAYLIST_URL_LENGTH)?.let(setUrl)
                        })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tip: on your phone, make a short link with any link-shortening website, then type the short " +
                        "link here. Freetia follows it to your playlist.",
                    fontSize = 13.sp, lineHeight = 1.3.em, color = brand.textMuted,
                )
                if (recents.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text("Recent links", fontSize = 13.sp, lineHeight = 1.3.em, color = brand.textMuted)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recents.forEach { link ->
                            PillButton(recentLinkLabel(link), onClick = { setUrl(link) })
                        }
                        PillButton("Forget recent links", onClick = {
                            recents = emptyList()
                            app.appScope.launch(kotlinx.coroutines.Dispatchers.IO) { app.playlistUrlStore.forgetRecentLinks() }
                        })
                    }
                }
                Spacer(Modifier.height(16.dp))
                FormField(
                    label = "Name (optional)",
                    value = name,
                    onValueChange = { name = it.take(MAX_PLAYLIST_NAME_LENGTH) },
                    placeholder = if (playlistUrlError(url) == null) defaultPlaylistName(url) else "My playlist",
                    isError = false,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    down = toggleFocus,
                )
                Spacer(Modifier.height(16.dp))
                com.freetia.tv.ui.components.SettingToggleRow(
                    "Refresh when the app opens", autoUpdate, { autoUpdate = it },
                    subtitle = if (autoUpdate) "Gets new and changed channels each time you start Freetia"
                    else "Only updates when you choose Refresh in Playlists",
                    // Geometric search from the wide row picks Cancel, the button nearest its centre.
                    modifier = Modifier.focusRequester(toggleFocus).focusProperties { down = addFocus },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "You can add more playlists later and switch between them from Playlists on the home screen.",
                    fontSize = 13.sp, lineHeight = 1.3.em, color = brand.textMuted,
                )
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillButton("Add", onClick = submit, primary = true, modifier = Modifier.focusRequester(addFocus))
                    PillButton("Cancel", onClick = onCancel)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HintBar("OK" to "Type or select", "↑↓" to "Move", "Back" to "Cancel")
    }

    if (phoneDialog) {
        PhoneLinkDialog(
            onLink = {
                setUrl(it)
                phoneDialog = false
                focusAddAfterPhone = true
            },
            onDismiss = { phoneDialog = false },
        )
    }

    LaunchedEffect(focusAddAfterPhone) {
        if (focusAddAfterPhone) {
            // The dialog must be gone before the Add button can take focus.
            withFrameNanos { }
            runCatching { addFocus.requestFocus() }
            focusAddAfterPhone = false
        }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { urlFocus.requestFocus() }
    }
}

@Composable
internal fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isError: Boolean,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    down: FocusRequester? = null,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
) {
    val brand = LocalBrand.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    // The legacy text field opens the IME whenever it gains focus, and an open IME on TV captures every arrow
    // key. So the D-pad lands on this wrapper; OK (or a tap) hands focus to the text field, which opens the
    // keyboard, and leaving the text field makes it unfocusable again.
    val wrapperInteraction = remember { MutableInteractionSource() }
    val fieldInteraction = remember { MutableInteractionSource() }
    val wrapperFocused by wrapperInteraction.collectIsFocusedAsState()
    val fieldFocused by fieldInteraction.collectIsFocusedAsState()
    val focused = wrapperFocused || fieldFocused
    var editing by remember { mutableStateOf(false) }
    // §6 white focus pill while browsing; editing keeps the dark fill so the blue cursor stays readable.
    val pill = wrapperFocused && !editing
    var hadFieldFocus by remember { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    LaunchedEffect(editing) {
        if (editing) {
            // enabled only takes effect after recomposition.
            withFrameNanos { }
            runCatching { field.requestFocus() }
        }
    }
    // 1.02 rather than 1.03: these fields are wide, and the larger scale pushes them past the column edge.
    val scale by animateFloatAsState(if (focused) 1.02f else 1f, tween(150), label = "fieldScale")
    val shape = RoundedCornerShape(10.dp)
    Column {
        Text(label, fontSize = 13.sp, color = brand.textMuted)
        Spacer(Modifier.height(6.dp))
        // A separate node: on the text field's own node the wrapper's focus would count as the field's and
        // open the keyboard anyway.
        Box(
            modifier
                .focusProperties { if (down != null) this.down = down }
                .clickable(interactionSource = wrapperInteraction, indication = null) { editing = true }
                .fillMaxWidth()
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .background(if (pill) Color.White else brand.surfaceVariant, shape)
                .border(
                    width = if (focused || isError) brand.focusBorderWidth else 1.dp,
                    color = when {
                        focused -> Color.White
                        isError -> brand.error
                        else -> brand.hairline
                    },
                    shape = shape,
                )
                .semantics { contentDescription = label },
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                visualTransformation = visualTransformation,
                textStyle = TextStyle(
                    fontSize = 16.sp, lineHeight = 1.3.em, color = if (pill) brand.ink else brand.textPrimary,
                ),
                cursorBrush = SolidColor(brand.blue),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = fieldInteraction,
                // Disabled until OK: the text field's own focusable ignores focusProperties { canFocus }.
                enabled = editing,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(field)
                    .onFocusChanged {
                        if (it.isFocused) {
                            hadFieldFocus = true
                        } else if (hadFieldFocus) {
                            hadFieldFocus = false
                            editing = false
                        }
                    }
                    // The text field treats ↑↓ as cursor moves; on a remote they must move between controls.
                    // OK reopens the keyboard after Back closed it.
                    .onPreviewKeyEvent { e ->
                        when (e.key) {
                            Key.DirectionDown, Key.DirectionUp -> {
                                if (e.type == KeyEventType.KeyDown) {
                                    if (e.key == Key.DirectionDown && down != null) {
                                        down.requestFocus()
                                    } else {
                                        focusManager.moveFocus(
                                            if (e.key == Key.DirectionDown) FocusDirection.Down else FocusDirection.Up
                                        )
                                    }
                                }
                                true
                            }
                            Key.DirectionCenter -> {
                                if (e.type == KeyEventType.KeyUp) keyboard?.show()
                                true
                            }
                            else -> false
                        }
                    },
                decorationBox = { inner ->
                    Box(
                        Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                placeholder, fontSize = 16.sp, color = if (pill) brand.inkMuted else brand.textMuted,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
        }
    }
}

/** Brand pill button (§6 focus state): white pill with ink text when focused. */
@Composable
internal fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false) =
    com.freetia.tv.ui.components.FocusPill(text, onClick, modifier, primary = primary)
