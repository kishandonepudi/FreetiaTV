package com.freetia.tv.data.lang

import java.io.IOException
import java.io.Reader

/**
 * Reads the directory's feeds list: a JSON array of objects, of which only `channel` and `languages` matter.
 * A small purpose-built tokenizer rather than a JSON library: the app has none, and this one never builds a tree,
 * so the body is never held in memory. Unknown fields are skipped, and malformed input throws [IOException] so the
 * caller keeps the table it already has.
 */
object FeedsParser {
    const val MAX_ENTRIES = 60_000
    private const val MAX_ID = 128
    private const val MAX_LANGUAGES = 8
    private const val MAX_DEPTH = 16
    private const val MAX_STRING = 4_096

    /** Channel id (lower-case) to its ISO 639-3 codes; feeds of one channel are merged. */
    fun parse(input: Reader): Map<String, Set<String>> {
        val s = Scanner(input)
        val out = LinkedHashMap<String, LinkedHashSet<String>>()
        s.expect('[')
        if (s.consumeIf(']')) return out
        do {
            if (s.peek() == '{') readFeed(s, out) else s.skipValue(0)
        } while (s.nextInContainer(']'))
        return out
    }

    private fun readFeed(s: Scanner, out: MutableMap<String, LinkedHashSet<String>>) {
        s.expect('{')
        var channel: String? = null
        var languages: List<String> = emptyList()
        if (!s.consumeIf('}')) {
            do {
                val name = s.string()
                s.expect(':')
                when {
                    name == "channel" && s.peek() == '"' -> channel = s.string()
                    name == "languages" && s.peek() == '[' -> languages = s.stringArray()
                    else -> s.skipValue(1)
                }
            } while (s.nextInContainer('}'))
        }
        val id = channel?.trim()?.lowercase(java.util.Locale.ROOT)?.takeIf { it.isNotEmpty() && it.length <= MAX_ID } ?: return
        val codes = languages.mapNotNull(LanguageRules::cleanDirectoryCode)
        if (codes.isEmpty()) return
        if (out.size >= MAX_ENTRIES && id !in out) throw IOException("Directory too large")
        val set = out.getOrPut(id) { LinkedHashSet() }
        for (c in codes) if (set.size < LanguageRules.MAX_PER_CHANNEL) set += c
    }

    private class Scanner(private val reader: Reader) {
        private var ahead = -2

        private fun read(): Int = if (ahead != -2) ahead.also { ahead = -2 } else reader.read()

        fun peek(): Char {
            skipBlanks()
            if (ahead == -1) throw IOException("Unexpected end")
            return ahead.toChar()
        }

        private fun skipBlanks() {
            while (true) {
                if (ahead == -2) ahead = reader.read()
                if (ahead == -1 || !ahead.toChar().isWhitespace()) return
                ahead = -2
            }
        }

        fun expect(c: Char) {
            if (peek() != c) throw IOException("Malformed directory")
            ahead = -2
        }

        fun consumeIf(c: Char): Boolean {
            if (peek() != c) return false
            ahead = -2
            return true
        }

        /** After a value: true when another one follows a comma, false at [close]. */
        fun nextInContainer(close: Char): Boolean {
            val c = peek()
            ahead = -2
            return when (c) {
                ',' -> true
                close -> false
                else -> throw IOException("Malformed directory")
            }
        }

        fun string(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                val c = read()
                if (c < 0) throw IOException("Unexpected end")
                when (c.toChar()) {
                    '"' -> return sb.toString()
                    '\\' -> sb.append(escape())
                    else -> sb.append(c.toChar())
                }
                if (sb.length > MAX_STRING) throw IOException("Malformed directory")
            }
        }

        private fun escape(): Char = when (val e = read().toChar()) {
            'n' -> '\n'
            't' -> '\t'
            'r' -> '\r'
            'b' -> '\b'
            'f' -> '\u000C'
            'u' -> {
                var v = 0
                repeat(4) { v = v * 16 + (Character.digit(read(), 16).takeIf { d -> d >= 0 } ?: throw IOException("Malformed directory")) }
                v.toChar()
            }
            else -> e
        }

        fun stringArray(): List<String> {
            expect('[')
            val list = ArrayList<String>(4)
            if (consumeIf(']')) return list
            do {
                // Keep reading past the cap so the array still ends where it should, but keep nothing more.
                if (peek() == '"') { val v = string(); if (list.size < MAX_LANGUAGES) list += v } else skipValue(2)
            } while (nextInContainer(']'))
            return list
        }

        fun skipValue(depth: Int) {
            if (depth > MAX_DEPTH) throw IOException("Malformed directory")
            when (peek()) {
                '"' -> string()
                '[' -> {
                    ahead = -2
                    if (!consumeIf(']')) do { skipValue(depth + 1) } while (nextInContainer(']'))
                }
                '{' -> {
                    ahead = -2
                    if (!consumeIf('}')) do {
                        string()
                        expect(':')
                        skipValue(depth + 1)
                    } while (nextInContainer('}'))
                }
                else -> skipLiteral()
            }
        }

        // Numbers, true, false and null end at a delimiter, which stays unread for the caller.
        private fun skipLiteral() {
            var count = 0
            while (true) {
                skipPendingNoBlank()
                val c = ahead
                if (c < 0 || c.toChar() in ",]}" || c.toChar().isWhitespace()) break
                ahead = -2
                if (++count > 64) throw IOException("Malformed directory")
            }
            if (count == 0) throw IOException("Malformed directory")
        }

        private fun skipPendingNoBlank() { if (ahead == -2) ahead = reader.read() }
    }
}
