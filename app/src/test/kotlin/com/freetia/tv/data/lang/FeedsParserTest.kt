package com.freetia.tv.data.lang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.io.StringReader

class FeedsParserTest {
    private fun parse(json: String) = FeedsParser.parse(StringReader(json))

    @Test
    fun readsChannelAndLanguages_whenFeedIsWellFormed() {
        val out = parse("""[{"channel":"ZeeTelugu.in","feed":"SD","languages":["tel"]}]""")
        assertEquals(mapOf("zeetelugu.in" to setOf("tel")), out)
    }

    @Test
    fun mergesFeedsOfOneChannel_whenChannelRepeats() {
        val out = parse("""[{"channel":"A.in","languages":["tel"]},{"channel":"B.in","languages":["hin"]},{"channel":"a.in","languages":["eng","tel"]}]""")
        assertEquals(setOf("tel", "eng"), out["a.in"])
        assertEquals(2, out.size)
    }

    @Test
    fun skipsUnknownFieldsAndOddValues_whenObjectsCarryExtras() {
        val out = parse(
            """[ {"id":"x","broadcast_area":["c/IN",{"a":[1,2,null]}],"timezones":null,"is_main":true,"n":-1.5e3,
            "channel":"C.in","languages":["tam", 5, null],"format":"576i"}, 7, "str", null, {"channel":null,"languages":["eng"]} ]""",
        )
        assertEquals(mapOf("c.in" to setOf("tam")), out)
    }

    @Test
    fun ignoresFeedWithoutLanguages_whenArrayIsEmptyOrMissing() {
        assertTrue(parse("""[{"channel":"A.in","languages":[]},{"channel":"B.in"}]""").isEmpty())
    }

    @Test
    fun decodesEscapes_whenChannelIdHasUnicode() {
        assertEquals(setOf("kor"), parse("""[{"channel":"AB.kr","languages":["kor"]}]""")["ab.kr"])
    }

    @Test
    fun throws_whenInputIsTruncated() {
        try {
            parse("""[{"channel":"A.in","languages":["tel"]},{"channel":"B""")
            fail("expected IOException")
        } catch (_: IOException) {
        }
    }

    @Test
    fun throws_whenTopLevelIsNotAnArray() {
        try {
            parse("""{"channel":"A.in"}""")
            fail("expected IOException")
        } catch (_: IOException) {
        }
    }

    @Test
    fun throws_whenNestingIsAbsurdlyDeep() {
        try {
            parse("""[{"x":""" + "[".repeat(100) + "]".repeat(100) + "}]")
            fail("expected IOException")
        } catch (_: IOException) {
        }
    }
}
