package com.freetia.tv.data.handoff

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneLinkServerTest {
    private fun read(raw: String) = PhoneLinkServer.readRequest(raw.byteInputStream(Charsets.ISO_8859_1))

    @Test
    fun parsesPostBodyAndHost_whenRequestIsWellFormed() {
        val body = "url=https%3A%2F%2Fexample.com%2Flist.m3u%3Ftoken%3Da%2Bb&code=123456"
        val r = read("POST / HTTP/1.1\r\nHost: 192.168.1.5:4000\r\nContent-Length: ${body.length}\r\n\r\n$body")!!
        assertEquals("POST", r.method)
        assertEquals("/", r.path)
        assertEquals("192.168.1.5:4000", r.host)
        val form = PhoneLinkServer.parseForm(r.body)
        assertEquals("https://example.com/list.m3u?token=a+b", form["url"])
        assertEquals("123456", form["code"])
    }

    @Test
    fun readsQueryCode_whenGetCarriesIt() {
        val r = read("GET /?c=654321 HTTP/1.1\r\nHost: h\r\n\r\n")!!
        assertEquals("/", r.path)
        assertEquals("654321", r.query["c"])
    }

    @Test
    fun rejects_whenBodyIsOverTheCap() {
        assertNull(read("POST / HTTP/1.1\r\nHost: h\r\nContent-Length: 999999\r\n\r\n"))
    }

    @Test
    fun rejects_whenHeadersNeverEnd() {
        assertNull(read("GET / HTTP/1.1\r\n" + "X: y\r\n".repeat(3_000)))
    }

    @Test
    fun rejects_whenRequestLineIsNotHttp() {
        assertNull(read("HELLO\r\n\r\n"))
    }

    @Test
    fun skipsMalformedPair_whenFormHasBadEscape() {
        assertEquals(mapOf("b" to "2"), PhoneLinkServer.parseForm("a=%ZZ&b=2&=3"))
    }

    @Test
    fun escapesMarkup_whenLinkIsEchoedIntoPage() {
        val html = PhoneLinkServer.page("Bad <link>", "\"><script>x</script>", "")
        assertFalse(html.contains("<script>x"))
        assertTrue(html.contains("&quot;&gt;&lt;script&gt;"))
        assertTrue(html.contains("Bad &lt;link&gt;"))
    }

    @Test
    fun hidesForm_whenFinished() {
        assertFalse(PhoneLinkServer.page("Sent.", null, null).contains("<form"))
    }
}
