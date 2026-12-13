package com.freetia.tv.data.lang

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectoryFetcherTest {
    private fun fetcher(code: Int, body: String, url: String = "https://example.test/feeds.json"): DirectoryFetcher {
        val canned = Interceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("x")
                .body(body.toResponseBody()).build()
        }
        return DirectoryFetcher(OkHttpClient.Builder().addInterceptor(canned).build(), url)
    }

    private fun run(f: DirectoryFetcher): Pair<Boolean, Int> = runBlocking {
        var replaced = 0
        val ok = f.downloadInto { replaced++ }
        ok to replaced
    }

    @Test
    fun download_keepsOldTable_whenBodyMalformed() {
        assertEquals(false to 0, run(fetcher(200, """{"not":"an array"}""")))
    }

    @Test
    fun download_keepsOldTable_whenBodyTruncated() {
        assertEquals(false to 0, run(fetcher(200, """[{"channel":"A.in","languages":["tel"]},{"channel":""")))
    }

    @Test
    fun download_keepsOldTable_whenServerAnswersWithError() {
        assertEquals(false to 0, run(fetcher(503, """[{"channel":"A.in","languages":["tel"]}]""")))
    }

    @Test
    fun download_keepsOldTable_whenDirectoryIsEmpty() {
        assertEquals(false to 0, run(fetcher(200, "[]")))
    }

    @Test
    fun download_refusesPlainHttp_whenUrlIsNotHttps() {
        assertEquals(false to 0, run(fetcher(200, """[{"channel":"A.in","languages":["tel"]}]""", "http://example.test/f.json")))
    }

    @Test
    fun download_replacesTableOnce_whenBodyIsGood() {
        val (ok, replaced) = run(fetcher(200, """[{"channel":"A.in","languages":["tel"]}]"""))
        assertTrue(ok)
        assertEquals(1, replaced)
    }

    @Test
    fun download_returnsFalse_whenReplacingFails() {
        val ok = runBlocking { fetcher(200, """[{"channel":"A.in","languages":["tel"]}]""").downloadInto { error("disk full") } }
        assertFalse(ok)
    }

    @Test
    fun parse_capsLanguagesPerChannel_whenFeedListsMany() {
        val out = FeedsParser.parse(java.io.StringReader("""[{"channel":"A.in","languages":["aaa","bbb","ccc","ddd","eee","fff","ggg","hhh","iii","jjj"]}]"""))
        assertEquals(LanguageRules.MAX_PER_CHANNEL, out.getValue("a.in").size)
    }
}
