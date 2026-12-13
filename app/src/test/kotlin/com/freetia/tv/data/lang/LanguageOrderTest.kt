package com.freetia.tv.data.lang

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageOrderTest {
    private data class Ch(val n: Int, val lang: String)

    private fun sorted(preferred: List<String>, items: List<Ch>): List<Int> {
        val order = LanguageOrder.of(preferred, items.asSequence().map { it.lang })
        return order.sort(items, { it.lang }, { it.n }).map { it.n }
    }

    @Test
    fun putsPreferredFirstThenBySizeThenUnknown_whenSorting() {
        val items = listOf(
            Ch(1, "eng"), Ch(2, ""), Ch(3, "hin"), Ch(4, "tel"), Ch(5, "hin"), Ch(6, "eng"), Ch(7, "hin"), Ch(8, "tam"),
        )
        // tel preferred, then hin (3), eng (2), tam (1), then unknown.
        assertEquals(listOf(4, 3, 5, 7, 1, 6, 8, 2), sorted(listOf("tel"), items))
    }

    @Test
    fun followsPreferredOrder_whenSeveralPreferred() {
        val items = listOf(Ch(1, "tel"), Ch(2, "tam"), Ch(3, "tel"))
        assertEquals(listOf(2, 1, 3), sorted(listOf("tam", "tel"), items))
    }

    @Test
    fun usesBestRankedLanguage_whenChannelHasSeveral() {
        val items = listOf(Ch(1, "hin"), Ch(2, "hin;tel"))
        assertEquals(listOf(2, 1), sorted(listOf("tel"), items))
    }

    @Test
    fun ordersByChannelNumber_whenSameLanguage() {
        assertEquals(listOf(1, 2, 3), sorted(emptyList(), listOf(Ch(3, "tel"), Ch(1, "tel"), Ch(2, "tel"))))
    }

    @Test
    fun namesSection_whenChannelIsUnknownOrKnown() {
        val order = LanguageOrder.of(listOf("tel"), mapOf("tel" to 2, "hin" to 5))
        assertEquals("tel", order.sectionOf("hin;tel"))
        assertEquals("", order.sectionOf(""))
        assertEquals(5, order.countOf("hin"))
    }

    @Test
    fun capsRankedLanguages_whenManyAreDetected() {
        val counts = (0 until 40).associate { "a${'a' + it % 20}${'a' + it / 20}".take(3) to 40 - it }
        assertEquals(LanguageOrder.MAX_RANKED, LanguageOrder.of(emptyList(), counts).ranked.size)
    }

    @Test
    fun roundTripsPreferred_whenEncodedAndParsed() {
        assertEquals(listOf("tel", "eng"), LanguageOrder.parsePreferred(LanguageOrder.encodePreferred(listOf("tel", "eng", "tel"))))
        assertEquals(emptyList<String>(), LanguageOrder.parsePreferred("xx;;"))
    }
}
