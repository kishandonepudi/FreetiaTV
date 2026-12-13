package com.freetia.tv.data.lang

import com.freetia.tv.data.sync.CappedInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Downloads and parses the directory. [replace] runs only after the whole body parsed, so a non-2xx answer, a
 * truncated or malformed body, or an oversized one leaves the stored table untouched. Only a plain GET is sent.
 */
class DirectoryFetcher(http: OkHttpClient, private val url: String = FEEDS_URL) {
    // Own client copy so this call timeout never touches the shared streaming client; https to http is never followed.
    private val client = http.newBuilder().callTimeout(120, TimeUnit.SECONDS).followSslRedirects(false).build()

    suspend fun downloadInto(replace: suspend (Map<String, Set<String>>) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val parsed = try {
            if (!url.startsWith("https://")) throw IOException("HTTPS only")
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body ?: throw IOException("Empty response")
                if (body.contentLength() > MAX_BYTES) throw IOException("Directory too large")
                CappedInputStream(body.byteStream(), MAX_BYTES).bufferedReader(Charsets.UTF_8).use(FeedsParser::parse)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext false
        }
        if (parsed.isEmpty()) return@withContext false
        try {
            replace(parsed)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    companion object {
        const val FEEDS_URL = "https://iptv-org.github.io/api/feeds.json"
        const val MAX_BYTES = 30L * 1024 * 1024
    }
}
