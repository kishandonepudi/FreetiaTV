package com.freetia.tv.ui.components

/** Easy mode shows at most this many hints, so the bar stays readable at a glance. */
internal const val EASY_MAX_HINTS = 3

private val PLAIN_KEYS = mapOf("←→" to "Left/Right", "↑↓" to "Up/Down", "Hold OK" to "Hold OK", "Hold" to "Hold OK")

/**
 * Which remote-key hints to draw. Touch devices have no such keys, so they get none (screens that matter pass
 * touch wording separately). Easy mode drops the Back/exit chatter, spells arrows out and keeps the first few.
 */
internal fun visibleHints(hints: List<Pair<String, String>>, isTv: Boolean, easyMode: Boolean): List<Pair<String, String>> {
    if (!isTv) return emptyList()
    if (!easyMode) return hints
    return hints
        .filterNot { it.first.startsWith("Back") && it.second.startsWith("Exit") }
        .take(EASY_MAX_HINTS)
        .map { (key, action) -> (PLAIN_KEYS[key] ?: key) to action }
}
