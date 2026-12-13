package com.freetia.tv.data.lang

/** Languages of the channels in a list, most common first, as the Home rail and the picker show them. */
data class LanguageCount(val code: String, val count: Int) {
    val name: String get() = LanguageRules.nameOf(code)
}

object LanguageStats {
    /** [rows] are `autoLanguage` values with how many channels carry exactly that value. */
    fun fromGroups(rows: List<Pair<String, Int>>): List<LanguageCount> {
        val totals = HashMap<String, Int>()
        for ((value, n) in rows) for (code in LanguageRules.split(value)) totals[code] = (totals[code] ?: 0) + n
        return totals.map { LanguageCount(it.key, it.value) }
            .sortedWith(compareByDescending<LanguageCount> { it.count }.thenBy { it.code })
    }
}

/** One row of the "My languages" picker. [count] 0 = not detected in the user's playlists. */
data class LanguageChoice(val code: String, val name: String, val count: Int)

object LanguageChoices {
    /** Detected languages first (with counts), then the common ones, then any saved choice no list mentions. */
    fun build(detected: List<LanguageCount>, saved: List<String>): List<LanguageChoice> {
        val out = detected.map { LanguageChoice(it.code, it.name, it.count) }.toMutableList()
        val have = out.mapTo(HashSet()) { it.code }
        (LanguageRules.commonCodes + saved).forEach { code ->
            if (have.add(code)) out += LanguageChoice(code, LanguageRules.nameOf(code), 0)
        }
        return out
    }
}
