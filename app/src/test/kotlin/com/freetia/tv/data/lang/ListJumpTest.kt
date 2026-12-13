package com.freetia.tv.data.lang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListJumpTest {
    private val starts = intArrayOf(0, 10, 30)

    @Test
    fun findsNextSection_whenNotInLastSection() {
        assertEquals(10, ListJump.nextStart(starts, 3))
        assertEquals(30, ListJump.nextStart(starts, 10))
    }

    @Test
    fun returnsNull_whenAlreadyInLastSection() {
        assertNull(ListJump.nextStart(starts, 35))
    }

    @Test
    fun goesToOwnStartThenPrevious_whenMovingUp() {
        assertEquals(10, ListJump.previousStart(starts, 15))
        assertEquals(0, ListJump.previousStart(starts, 10))
        assertNull(ListJump.previousStart(starts, 0))
    }

    @Test
    fun clampsToList_whenMovingByRows() {
        assertEquals(0, ListJump.byRows(3, -10, 50))
        assertEquals(49, ListJump.byRows(45, 10, 50))
        assertEquals(13, ListJump.byRows(3, 10, 50))
    }

    @Test
    fun picksExactOrNextHigherNumber_whenTypingDigits() {
        val numbers = intArrayOf(5, 2, 9, 12)
        assertEquals(2, ListJump.indexForNumber(numbers, 9))
        assertEquals(0, ListJump.indexForNumber(numbers, 3))
        assertNull(ListJump.indexForNumber(numbers, 13))
    }
}
