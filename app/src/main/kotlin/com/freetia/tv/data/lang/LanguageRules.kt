package com.freetia.tv.data.lang

import java.util.Locale

/**
 * Works out which languages a channel carries from its playlist tags, its name and group, and the public channel
 * directory. Everything is pure so it can be unit tested without a database or network.
 */
object LanguageRules {

    private class Lang(val code: String, val name: String, val aliases: List<String>, val keywords: List<String>)

    // Codes are ISO 639-3. Aliases are the 2-letter and bibliographic 3-letter forms playlists use in tvg-language.
    private val LANGS = listOf(
        Lang("tel", "Telugu", listOf("te"), listOf("telugu")),
        Lang("tam", "Tamil", listOf("ta"), listOf("tamil")),
        Lang("hin", "Hindi", listOf("hi"), listOf("hindi")),
        Lang("kan", "Kannada", listOf("kn"), listOf("kannada")),
        Lang("mal", "Malayalam", listOf("ml"), listOf("malayalam")),
        Lang("mar", "Marathi", listOf("mr"), listOf("marathi")),
        Lang("ben", "Bengali", listOf("bn", "bangla"), listOf("bengali", "bangla")),
        Lang("pan", "Punjabi", listOf("pa", "panjabi"), listOf("punjabi", "panjabi")),
        Lang("guj", "Gujarati", listOf("gu"), listOf("gujarati")),
        // iptv-org uses the macrolanguage code "ori"; "ory" is what some playlists send.
        Lang("ori", "Odia", listOf("or", "ory", "oriya"), listOf("odia", "oriya")),
        Lang("urd", "Urdu", listOf("ur"), listOf("urdu")),
        Lang("asm", "Assamese", listOf("as"), listOf("assamese")),
        Lang("bho", "Bhojpuri", emptyList(), listOf("bhojpuri")),
        Lang("nep", "Nepali", listOf("ne"), listOf("nepali")),
        Lang("sin", "Sinhala", listOf("si", "sinhalese"), listOf("sinhala", "sinhalese")),
        Lang("eng", "English", listOf("en"), listOf("english")),
        Lang("spa", "Spanish", listOf("es"), listOf("spanish")),
        Lang("fra", "French", listOf("fr", "fre"), listOf("french")),
        Lang("deu", "German", listOf("de", "ger"), listOf("german")),
        Lang("por", "Portuguese", listOf("pt"), listOf("portuguese")),
        Lang("ita", "Italian", listOf("it"), listOf("italian")),
        Lang("rus", "Russian", listOf("ru"), listOf("russian")),
        Lang("ara", "Arabic", listOf("ar"), listOf("arabic")),
        Lang("tur", "Turkish", listOf("tr"), listOf("turkish")),
        Lang("fas", "Persian", listOf("fa", "per", "farsi"), listOf("persian", "farsi")),
        Lang("zho", "Chinese", listOf("zh", "chi", "cmn"), listOf("chinese", "mandarin", "cantonese")),
        Lang("jpn", "Japanese", listOf("ja"), listOf("japanese")),
        Lang("kor", "Korean", listOf("ko"), listOf("korean")),
        Lang("tha", "Thai", listOf("th"), listOf("thai")),
        Lang("vie", "Vietnamese", listOf("vi"), listOf("vietnamese")),
    )

    private val byAlias: Map<String, String> = buildMap {
        for (l in LANGS) {
            put(l.code, l.code)
            put(l.name.lowercase(Locale.ROOT), l.code)
            l.aliases.forEach { put(it, l.code) }
        }
    }

    private val byName: Map<String, String> = LANGS.associate { it.code to it.name }

    private val byKeyword: Map<String, String> = buildMap {
        for (l in LANGS) l.keywords.forEach { put(it, l.code) }
    }

    // Letter/digit lookarounds, not \b: "Tamil" must match, "TamilNadu" and "Hindustan" must not.
    private val KEYWORDS = Regex(
        "(?<![\\p{L}\\p{N}])(" + byKeyword.keys.joinToString("|") + ")(?![\\p{L}\\p{N}])",
    )
    private val SPLIT = Regex("[;,|/&\\s]+")
    private val CODE3 = Regex("[a-z]{3}")
    private val NOT_A_LANGUAGE = setOf("und", "mul", "zxx", "mis")

    /** Codes of the built-in languages, for pickers that list a few common ones before anything is detected. */
    val commonCodes: List<String> = LANGS.map { it.code }

    /** ISO 639-3 codes from a tvg-language value ("Telugu", "te", "tel;eng"); unknown words are dropped. */
    fun normalize(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.lowercase(Locale.ROOT).split(SPLIT).mapNotNull { byAlias[it] }.distinct()
    }

    /** Languages named in a channel's name or group-title, as whole words only. */
    fun detect(name: String, groupTitle: String): List<String> {
        val text = "$groupTitle | $name".lowercase(Locale.ROOT)
        return KEYWORDS.findAll(text).mapNotNull { byKeyword[it.groupValues[1]] }.distinct().toList()
    }

    /** The directory's channel id for a playlist tvg-id: lower case, without a "@feed" suffix. Blank = no lookup. */
    fun directoryKey(tvgId: String): String = tvgId.substringBefore('@').trim().lowercase(Locale.ROOT)

    /** Accepts a 3-letter code from the directory, which may name languages this app has no keywords for. */
    fun cleanDirectoryCode(raw: String): String? {
        val code = raw.trim().lowercase(Locale.ROOT)
        if (!CODE3.matches(code) || code in NOT_A_LANGUAGE) return null
        return byAlias[code] ?: code
    }

    /**
     * Playlist tags first, then the directory, then words in the name. Words only count when nothing better is
     * known, because a channel called "English Premier League" may well be commentary in another language.
     */
    fun resolve(tvgLanguage: String, name: String, groupTitle: String, directory: String?): String {
        val result = LinkedHashSet<String>()
        result += normalize(tvgLanguage)
        directory?.split(';')?.filter { it.isNotEmpty() }?.let { result += it }
        if (result.isEmpty()) result += detect(name, groupTitle)
        return result.take(MAX_PER_CHANNEL).joinToString(";")
    }

    fun split(autoLanguage: String): List<String> = if (autoLanguage.isEmpty()) emptyList() else autoLanguage.split(';')

    fun nameOf(code: String): String {
        byName[code]?.let { return it }
        val name = Locale(code).displayLanguage
        return if (name.isBlank() || name.equals(code, ignoreCase = true)) code.uppercase(Locale.ROOT) else name
    }

    const val MAX_PER_CHANNEL = 4
}
