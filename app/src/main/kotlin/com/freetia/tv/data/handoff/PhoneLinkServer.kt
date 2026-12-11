package com.freetia.tv.data.handoff

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URLDecoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicReference

/**
 * Lets the user type a long playlist link on their phone instead of the TV remote (SECURITY_STANDARDS S13).
 *
 * A tiny HTTP server, bound only to the TV's home-network address on a random port, serves one form. It takes a
 * link only with the six-digit code shown on the TV, gives up after [MAX_ATTEMPTS] wrong codes or [LIFETIME_MS], and
 * stops after the first link. It runs only while the dialog is open. Plain HTTP is unavoidable on a LAN (no
 * certificate a phone would trust), so the code, the Host check and the short life are what keep it safe.
 */
class PhoneLinkServer(
    private val address: InetAddress,
    /** Plain-language problem with a link, or null when it is usable. */
    private val validate: (String) -> String?,
    random: SecureRandom = SecureRandom(),
) {
    enum class Outcome { RECEIVED, TOO_MANY_ATTEMPTS, TIMED_OUT }

    val code: String = (random.nextInt(900_000) + 100_000).toString()
    private var attempts = 0

    /**
     * Serves until a link arrives, the code is guessed wrong too often, or time runs out. Cancelling the caller
     * closes the socket within a second. [onReady] gets the address to show; [onLink] the validated, trimmed link.
     */
    suspend fun run(onReady: (String) -> Unit, onLink: (String) -> Unit): Outcome = withContext(Dispatchers.IO) {
        ServerSocket(0, BACKLOG, address).use { server ->
            server.soTimeout = 1_000
            // Written by the IO loop, read by the closer on another thread.
            val client = AtomicReference<Socket?>(null)
            // Blocking socket calls ignore cancellation; closing the sockets is what stops them when the dialog goes.
            val closer = launch {
                try {
                    awaitCancellation()
                } finally {
                    runCatching { server.close() }
                    runCatching { client.get()?.close() }
                }
            }
            try {
                val host = "${address.hostAddress}:${server.localPort}"
                withContext(Dispatchers.Main) { onReady("http://$host/?c=$code") }
                val deadline = System.currentTimeMillis() + LIFETIME_MS
                while (currentCoroutineContext().isActive) {
                    if (System.currentTimeMillis() > deadline) return@use Outcome.TIMED_OUT
                    val socket = try {
                        server.accept()
                    } catch (e: SocketTimeoutException) {
                        continue
                    } catch (e: IOException) {
                        if (server.isClosed) break else continue
                    }
                    client.set(socket)
                    // One slow client must not hold the only handler past the server's own life.
                    val requestDeadline = minOf(System.currentTimeMillis() + REQUEST_BUDGET_MS, deadline)
                    val result = socket.use { handle(it, host, requestDeadline) }
                    client.set(null)
                    when (result) {
                        is Handled.Link -> {
                            withContext(Dispatchers.Main) { onLink(result.url) }
                            return@use Outcome.RECEIVED
                        }
                        Handled.Locked -> return@use Outcome.TOO_MANY_ATTEMPTS
                        Handled.Continue -> Unit
                    }
                }
                currentCoroutineContext().ensureActive()
                Outcome.TIMED_OUT
            } finally {
                closer.cancel()
            }
        }
    }

    private sealed interface Handled {
        data object Continue : Handled
        data object Locked : Handled
        data class Link(val url: String) : Handled
    }

    /** A client that resets mid-reply (a browser preconnect, a port scan) only ends its own request. */
    private fun handle(socket: Socket, host: String, deadline: Long): Handled = try {
        handleRequest(socket, host, deadline)
    } catch (e: IOException) {
        Handled.Continue
    }

    private fun handleRequest(socket: Socket, host: String, deadline: Long): Handled {
        socket.soTimeout = READ_TIMEOUT_MS
        val out = socket.getOutputStream()
        fun reply(status: String, html: String?) {
            val body = (html ?: "").toByteArray(Charsets.UTF_8)
            val head = buildString {
                append("HTTP/1.1 $status\r\n")
                append("Content-Type: text/html; charset=utf-8\r\n")
                append("Content-Length: ${body.size}\r\n")
                append("Cache-Control: no-store\r\n")
                append("Referrer-Policy: no-referrer\r\n")
                append("X-Content-Type-Options: nosniff\r\n")
                append("Content-Security-Policy: default-src 'none'; style-src 'unsafe-inline'; form-action 'self'\r\n")
                append("Connection: close\r\n\r\n")
            }
            out.write(head.toByteArray(Charsets.US_ASCII))
            out.write(body)
            out.flush()
        }

        val request = readRequest(BufferedInputStream(socket.getInputStream()), deadline) ?: run {
            reply("400 Bad Request", null)
            return Handled.Continue
        }
        // A page on another site that resolves its own name to this address (DNS rebinding) sends a different Host.
        if (!request.host.equals(host, ignoreCase = true)) {
            reply("400 Bad Request", null)
            return Handled.Continue
        }
        if (request.path != "/") {
            reply("404 Not Found", null)
            return Handled.Continue
        }
        if (request.method == "GET") {
            val prefill = request.query["c"]?.takeIf { it.matches(CODE_PATTERN) }.orEmpty()
            reply("200 OK", page(null, "", prefill))
            return Handled.Continue
        }
        if (request.method != "POST") {
            reply("405 Method Not Allowed", null)
            return Handled.Continue
        }

        val form = parseForm(request.body)
        val sentCode = form["code"].orEmpty().filter { it.isDigit() }
        val url = form["url"].orEmpty().trim()
        if (!MessageDigest.isEqual(sentCode.toByteArray(), code.toByteArray())) {
            attempts++
            if (attempts >= MAX_ATTEMPTS) {
                reply("403 Forbidden", page("Too many wrong codes. Start again on your TV.", null, null))
                return Handled.Locked
            }
            reply("200 OK", page("That code doesn't match the one on your TV. Check it and try again.", url, ""))
            return Handled.Continue
        }
        validate(url)?.let { problem ->
            reply("200 OK", page(problem, url, sentCode))
            return Handled.Continue
        }
        reply("200 OK", page("Sent. Look at your TV to finish adding the playlist.", null, null))
        return Handled.Link(url)
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        const val LIFETIME_MS = 10 * 60_000L
        private const val BACKLOG = 4
        private const val READ_TIMEOUT_MS = 5_000
        private const val REQUEST_BUDGET_MS = 10_000L
        private const val MAX_HEADER_BYTES = 8_192
        private const val MAX_BODY_BYTES = 8_192
        private val CODE_PATTERN = Regex("\\d{6}")

        /**
         * The TV's IPv4 address on its Wi-Fi or Ethernet network, or null when it has none. A VPN is skipped even when
         * it is the active network, so the form is never reachable from the VPN's side.
         */
        @Suppress("DEPRECATION") // allNetworks: the callback API has no one-shot snapshot.
        fun lanAddress(context: Context): Inet4Address? {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
            return cm.allNetworks.asSequence()
                .filter { net ->
                    val caps = cm.getNetworkCapabilities(net) ?: return@filter false
                    !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
                        (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
                }
                .mapNotNull { cm.getLinkProperties(it) }
                .flatMap { props -> props.linkAddresses.asSequence().map { it.address } }
                .filterIsInstance<Inet4Address>()
                .firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }
        }

        internal data class Request(
            val method: String,
            val path: String,
            val query: Map<String, String>,
            val host: String,
            val body: String,
        )

        /** Reads one bounded request; null when it is malformed, over the caps, or still arriving at [deadline]. */
        internal fun readRequest(input: InputStream, deadline: Long = Long.MAX_VALUE): Request? {
            val head = ByteArrayOutputStream()
            var matched = 0
            val end = byteArrayOf(13, 10, 13, 10)
            while (matched < 4) {
                if (System.currentTimeMillis() > deadline) return null
                val b = input.read()
                if (b < 0) return null
                head.write(b)
                if (head.size() > MAX_HEADER_BYTES) return null
                matched = if (b.toByte() == end[matched]) matched + 1 else if (b == 13) 1 else 0
            }
            val lines = head.toString(Charsets.ISO_8859_1.name()).split("\r\n")
            val parts = lines.first().split(' ')
            if (parts.size != 3 || !parts[2].startsWith("HTTP/1.")) return null
            val headers = lines.drop(1).filter { it.isNotEmpty() }.mapNotNull { line ->
                val i = line.indexOf(':')
                if (i <= 0) null else line.substring(0, i).trim().lowercase() to line.substring(i + 1).trim()
            }.toMap()
            val length = headers["content-length"]?.let { it.toIntOrNull() ?: return null } ?: 0
            if (length < 0 || length > MAX_BODY_BYTES) return null
            val body = ByteArray(length)
            var read = 0
            while (read < length) {
                if (System.currentTimeMillis() > deadline) return null
                val n = input.read(body, read, length - read)
                if (n < 0) return null
                read += n
            }
            val target = parts[1]
            val q = target.indexOf('?')
            return Request(
                method = parts[0],
                path = if (q < 0) target else target.substring(0, q),
                query = if (q < 0) emptyMap() else parseForm(target.substring(q + 1)),
                host = headers["host"].orEmpty(),
                body = String(body, Charsets.UTF_8),
            )
        }

        /** application/x-www-form-urlencoded; a malformed pair is skipped. */
        internal fun parseForm(text: String): Map<String, String> =
            text.split('&').mapNotNull { pair ->
                val i = pair.indexOf('=')
                if (i <= 0) return@mapNotNull null
                runCatching {
                    URLDecoder.decode(pair.substring(0, i), "UTF-8") to URLDecoder.decode(pair.substring(i + 1), "UTF-8")
                }.getOrNull()
            }.toMap()

        internal fun escapeHtml(text: String): String = buildString(text.length) {
            for (c in text) when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(c)
            }
        }

        /** The phone page. A null [url] hides the form (finished or locked). */
        internal fun page(message: String?, url: String?, code: String?): String {
            val note = message?.let { "<p class=\"note\">${escapeHtml(it)}</p>" }.orEmpty()
            val form = if (url == null) "" else """
                <form method="post" action="/">
                  <label>Playlist link
                    <input name="url" type="text" inputmode="url" autocomplete="off" autocapitalize="off"
                      spellcheck="false" placeholder="https://" required value="${escapeHtml(url)}">
                  </label>
                  <label>Code on your TV
                    <input name="code" type="text" inputmode="numeric" maxlength="7" autocomplete="off"
                      required value="${escapeHtml(code.orEmpty())}">
                  </label>
                  <button type="submit">Send to TV</button>
                </form>
            """.trimIndent()
            return """
                <!doctype html>
                <html lang="en"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width,initial-scale=1">
                <title>Freetia TV</title>
                <style>
                  body{margin:0;background:#0B0E14;color:#FFFFFF;font:16px/1.4 Roboto,system-ui,sans-serif}
                  main{max-width:480px;margin:0 auto;padding:28px 20px}
                  h1{font-size:22px;margin:0 0 6px}
                  p{color:#9AA3B2;margin:0 0 20px}
                  .note{color:#FFFFFF;background:#161B26;border-left:3px solid #8B5CF6;padding:10px 12px;border-radius:6px}
                  label{display:block;color:#9AA3B2;font-size:14px;margin-bottom:16px}
                  input{display:block;box-sizing:border-box;width:100%;margin-top:6px;padding:14px;font-size:16px;
                    color:#FFFFFF;background:#1F2633;border:1px solid rgba(154,163,178,.3);border-radius:10px}
                  button{width:100%;padding:14px;font-size:16px;font-weight:600;color:#FFFFFF;border:0;border-radius:24px;
                    background:linear-gradient(135deg,#4C8DFF,#8B5CF6)}
                </style></head><body><main>
                <h1>Send a link to Freetia TV</h1>
                <p>Paste your playlist link here. It goes straight to your TV over your home Wi-Fi.</p>
                $note
                $form
                </main></body></html>
            """.trimIndent()
        }
    }
}
