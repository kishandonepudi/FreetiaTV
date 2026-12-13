package com.freetia.tv.ui.components

import com.freetia.tv.ui.theme.effectiveFontScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HintPolicyTest {
    private val home = listOf("OK" to "Watch", "↑↓" to "Browse", "Hold" to "Actions", "Back ×2" to "Exit")

    @Test
    fun noHintsShown_whenDeviceHasNoRemote() {
        assertTrue(visibleHints(home, isTv = false, easyMode = false).isEmpty())
    }

    @Test
    fun allHintsShown_whenTvWithoutEasyMode() {
        assertEquals(home, visibleHints(home, isTv = true, easyMode = false))
    }

    @Test
    fun exitHintDroppedAndArrowsSpelledOut_whenEasyModeOnTv() {
        assertEquals(
            listOf("OK" to "Watch", "Up/Down" to "Browse", "Hold OK" to "Actions"),
            visibleHints(home, isTv = true, easyMode = true),
        )
    }

    @Test
    fun fontScaleGrowsThirtyPercent_whenEasyModeOn() {
        assertEquals(1.3f, effectiveFontScale(1f, 100, easyMode = true), 0.001f)
        assertEquals(1.0f, effectiveFontScale(1f, 100, easyMode = false), 0.001f)
    }

    @Test
    fun fontScaleStaysCapped_whenEasyModeStacksOnLargestSettings() {
        assertEquals(3f, effectiveFontScale(2f, 150, easyMode = true), 0.001f)
    }
}
