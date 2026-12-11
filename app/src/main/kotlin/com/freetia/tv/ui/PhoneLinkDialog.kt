package com.freetia.tv.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.freetia.tv.data.backup.SyncCode
import com.freetia.tv.data.handoff.PhoneLinkServer
import com.freetia.tv.ui.components.BrandDialog
import com.freetia.tv.ui.theme.LocalBrand

/**
 * Shows a QR code and a short address that open a form on the user's phone; the link typed there lands in [onLink].
 * The server lives exactly as long as this dialog.
 */
@Composable
fun PhoneLinkDialog(onLink: (String) -> Unit, onDismiss: () -> Unit) {
    val brand = LocalBrand.current
    val context = LocalContext.current
    val server = remember {
        PhoneLinkServer.lanAddress(context)?.let { PhoneLinkServer(it, ::playlistUrlError) }
    }
    var address by remember { mutableStateOf<String?>(null) }
    var ended by remember { mutableStateOf<String?>(null) }

    if (server != null) {
        LaunchedEffect(server) {
            val outcome = runCatching {
                server.run(onReady = { address = it }, onLink = onLink)
            }.getOrElse { if (it is kotlinx.coroutines.CancellationException) throw it else null }
            ended = when (outcome) {
                PhoneLinkServer.Outcome.RECEIVED -> null
                PhoneLinkServer.Outcome.TOO_MANY_ATTEMPTS -> "Too many wrong codes. Close this and try again."
                PhoneLinkServer.Outcome.TIMED_OUT -> "This timed out. Close this and try again."
                null -> "Couldn't start. Check the TV is on your home Wi-Fi, then try again."
            }
        }
    }

    val message = when {
        server == null -> "Connect your TV to Wi-Fi or a network cable first. Your phone must be on the same network."
        ended != null -> ended
        address == null -> "Starting…"
        else -> "Scan this with your phone's camera, paste your playlist link, then choose Send to TV. " +
            "Your phone must be on the same Wi-Fi as this TV."
    }
    val matrix = remember(address) { address?.let { SyncCode.qrMatrix(it) } }
    val shown = address?.takeIf { ended == null }

    BrandDialog(
        title = "Send a link from your phone",
        message = message,
        confirmLabel = "Cancel",
        onConfirm = onDismiss,
        dismissLabel = null,
        onDismiss = onDismiss,
        hints = listOf("OK" to "Close", "Back" to "Close"),
    ) {
        if (shown != null && server != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (matrix != null) {
                    Canvas(
                        Modifier
                            .size(180.dp)
                            .background(Color.White)
                            .semantics { contentDescription = "QR code that opens the link form on your phone" },
                    ) {
                        val n = matrix.width
                        val cell = size.width / n
                        for (y in 0 until matrix.height) for (x in 0 until n) {
                            if (matrix[x, y]) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.6f, cell + 0.6f))
                        }
                    }
                    Spacer(Modifier.width(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("No camera? Open this on your phone:", fontSize = 13.sp, lineHeight = 1.3.em, color = brand.textMuted)
                    Text(shown.substringBefore("/?"), fontSize = 16.sp, color = brand.textPrimary, lineHeight = 1.3.em)
                    Spacer(Modifier.size(8.dp))
                    Text("Code", fontSize = 13.sp, lineHeight = 1.3.em, color = brand.textMuted)
                    Text(
                        server.code.chunked(3).joinToString(" "),
                        fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = brand.textPrimary,
                    )
                }
            }
        }
    }
}
