package com.freetia.tv.core.system

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeLauncherTest {
    @Test
    fun launches_whenOptedInOnTvHiddenWithOverlayGrant() {
        assertTrue(WakeLauncher.shouldLaunch(true, true, false, 33, true))
    }

    @Test
    fun doesNothing_whenNotOptedIn() {
        assertFalse(WakeLauncher.shouldLaunch(false, true, false, 33, true))
    }

    @Test
    fun doesNothing_whenNotATv() {
        assertFalse(WakeLauncher.shouldLaunch(true, false, false, 33, true))
    }

    @Test
    fun doesNothing_whenAppAlreadyVisible() {
        assertFalse(WakeLauncher.shouldLaunch(true, true, true, 33, true))
    }

    @Test
    fun doesNothing_whenOverlayNotGrantedOnAndroid10() {
        assertFalse(WakeLauncher.shouldLaunch(true, true, false, 29, false))
    }

    @Test
    fun launches_whenAndroid9WithoutOverlayGrant() {
        assertTrue(WakeLauncher.shouldLaunch(true, true, false, 28, false))
    }
}
