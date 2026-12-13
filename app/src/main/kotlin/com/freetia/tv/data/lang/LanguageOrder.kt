package com.freetia.tv.data.lang

/**
 * One ordering of languages for the whole app: the user's preferred languages in their order, then every other
 * language by how many channels carry it, then channels with no known language. Home, the player's Up/Down and the
 * paged SQL list all use it, so they never disagree about which channel comes next.
 */
class LanguageOrder private constructor(
    /** Every language in rank order (preferred first). Capped at 16 so the SQL ORDER BY stays cheap on a TV. */
    val ranked: List<String>,
    private val counts: Map<String, Int>,
) {
    private val rankOf: Map<String, Int> = ranked.withIndex().associate { it.value to it.index }

    /** Channels carrying [code], for section headers. */
    fun countOf(code: String): Int = counts[code] ?: 0

    /** Rank of the best-ranked language of a channel; [UNKNOWN] when it has none. */
    fun rank(autoLanguage: String): Int {
        if (autoLanguage.isEmpty()) return UNKNOWN
        var best = UNKNOWN
        for (code in autoLanguage.split(';')) {
            val r = rankOf[code] ?: continue
            if (r < best) best = r
        }
        return best
    }

    /** The language a channel is listed under, "" when unknown. */
    fun sectionOf(autoLanguage: String): String {
        val r = rank(autoLanguage)
        return if (r == UNKNOWN) "" else ranked[r]
    }

    /** Stable sort: rank, then channel number. Input order (name) breaks remaining ties. */
    fun <T> sort(items: List<T>, autoLanguage: (T) -> String, number: (T) -> Int): List<T> {
        val ranks = IntArray(items.size) { rank(autoLanguage(items[it])) }
        return items.indices.sortedWith(compareBy<Int>({ ranks[it] }, { number(items[it]) })).map { items[it] }
    }

    companion object {
        const val UNKNOWN = Int.MAX_VALUE
        const val MAX_RANKED = 16

        fun of(preferred: List<String>, autoLanguages: Sequence<String>): LanguageOrder =
            of(preferred, count(autoLanguages))

        fun count(autoLanguages: Sequence<String>): Map<String, Int> {
            val counts = HashMap<String, Int>()
            for (value in autoLanguages) {
                if (value.isEmpty()) continue
                for (code in value.split(';')) counts[code] = (counts[code] ?: 0) + 1
            }
            return counts
        }

        fun of(preferred: List<String>, counts: Map<String, Int>): LanguageOrder {
            val first = preferred.distinct()
            val rest = counts.entries
                .filter { it.key !in first }
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .map { it.key }
            return LanguageOrder((first + rest).take(MAX_RANKED), counts)
        }

        fun parsePreferred(stored: String): List<String> =
            stored.split(';').map { it.trim() }.filter { it.length == 3 }.distinct().take(12)

        fun encodePreferred(codes: List<String>): String = codes.distinct().take(12).joinToString(";")
    }
}
