package com.freetia.tv.core.update

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Foss/sideload builds aren't distributed through Play, so there are no in-app updates. Same API as the store flavor's. */
@Suppress("UNUSED_PARAMETER", "RedundantSuspendModifier")
object AppUpdates {
    val downloaded: StateFlow<Boolean> = MutableStateFlow(false)

    suspend fun availableVersion(activity: Activity): Int? = null

    suspend fun start(activity: Activity): Boolean = false

    suspend fun resumeIfStalled(activity: Activity) = Unit

    fun install(context: Context) = Unit
}
