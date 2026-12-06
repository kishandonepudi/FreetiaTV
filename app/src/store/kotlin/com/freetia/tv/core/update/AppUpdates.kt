package com.freetia.tv.core.update

import android.app.Activity
import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.cancellation.CancellationException

/**
 * Google Play in-app updates for the store flavor. Every call fails soft, because the same store APK also ships on
 * Amazon Fire TV, where Play isn't installed. One manager and at most one install listener live for the whole process.
 */
object AppUpdates {
    private const val REQUEST_CODE = 4127

    private val _downloaded = MutableStateFlow(false)
    /** True once a flexible update has downloaded; the UI asks the user before [install] restarts the app. */
    val downloaded: StateFlow<Boolean> = _downloaded.asStateFlow()

    @Volatile private var manager: AppUpdateManager? = null
    @Volatile private var listening = false

    private val listener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADED -> { _downloaded.value = true; stopListening() }
            InstallStatus.FAILED, InstallStatus.CANCELED, InstallStatus.INSTALLED -> stopListening()
            else -> Unit
        }
    }

    /** The newer versionCode Play offers this install, or null. */
    suspend fun availableVersion(activity: Activity): Int? = soft {
        val info = manager(activity).requestAppUpdateInfo()
        info.availableVersionCode().takeIf { info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE }
    }

    /** Starts Play's update flow: immediate (full screen, then restart) where allowed, otherwise a flexible download. */
    suspend fun start(activity: Activity): Boolean = soft {
        val manager = manager(activity)
        val info = manager.requestAppUpdateInfo()
        if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) return@soft false
        val type = when {
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
            else -> return@soft false
        }
        val started = manager.startUpdateFlowForResult(info, activity, AppUpdateOptions.newBuilder(type).build(), REQUEST_CODE)
        // Listen only once the flow is really under way, so a failed start leaves nothing registered.
        if (started && type == AppUpdateType.FLEXIBLE) startListening(manager)
        started
    } ?: false

    /** Resumes an immediate update the user left part-way; flags a finished flexible download for the UI. */
    suspend fun resumeIfStalled(activity: Activity) {
        soft {
            val manager = manager(activity)
            val info = manager.requestAppUpdateInfo()
            when {
                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS ->
                    manager.startUpdateFlowForResult(
                        info, activity, AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build(), REQUEST_CODE,
                    )
                info.installStatus() == InstallStatus.DOWNLOADED -> _downloaded.value = true
                else -> Unit
            }
        }
    }

    /** Installs a downloaded flexible update. The app restarts, so call this only after the user agrees. */
    fun install(context: Context) {
        soft { manager(context).completeUpdate() }
    }

    private fun manager(context: Context): AppUpdateManager =
        manager ?: synchronized(this) {
            manager ?: AppUpdateManagerFactory.create(context.applicationContext).also { manager = it }
        }

    @Synchronized private fun startListening(manager: AppUpdateManager) {
        if (listening) return
        manager.registerListener(listener)
        listening = true
    }

    @Synchronized private fun stopListening() {
        if (!listening) return
        manager?.unregisterListener(listener)
        listening = false
    }

    private inline fun <T> soft(block: () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
