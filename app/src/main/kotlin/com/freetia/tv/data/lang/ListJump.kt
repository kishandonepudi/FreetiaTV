package com.freetia.tv.data.lang

/** Where a TV-remote jump lands in a long channel list; pure so the key handling in the list stays thin. */
object ListJump {
    /** First section start after [current], or null when [current] is already in the last section. [starts] ascending. */
    fun nextStart(starts: IntArray, current: Int): Int? = starts.firstOrNull { it > current }

    /** Start of the current section, or of the one before when already on a start; null at the very top. */
    fun previousStart(starts: IntArray, current: Int): Int? {
        val own = starts.lastOrNull { it <= current } ?: return null
        return if (own < current) own else starts.lastOrNull { it < current }
    }

    fun byRows(current: Int, delta: Int, size: Int): Int = (current + delta).coerceIn(0, (size - 1).coerceAtLeast(0))

    /** The channel with number [typed], else the one with the next higher number; null when typed is past the last. */
    fun indexForNumber(numbers: IntArray, typed: Int): Int? {
        var best = -1
        for (i in numbers.indices) {
            val n = numbers[i]
            if (n == typed) return i
            if (n > typed && (best < 0 || n < numbers[best])) best = i
        }
        return if (best < 0) null else best
    }
}
