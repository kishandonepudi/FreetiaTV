package com.freetia.tv.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.freetia.tv.BuildConfig
import com.freetia.tv.core.util.DeviceDetector
import com.freetia.tv.data.epg.ReminderScheduler
import com.freetia.tv.work.AutoStartWorker

/** Hands boot to AutoStartWorker, which returns early unless AUTO_START_ON_TV is on (default off). */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            if (BuildConfig.DEBUG) Log.d("BootReceiver", "Device boot detected")

            // Only TVs ever auto-start (store policy), so phones skip the job entirely.
            if (DeviceDetector.isTV(context)) {
                val request = OneTimeWorkRequestBuilder<AutoStartWorker>().apply {
                    // Expedited jobs skip the usual boot-time queue delay. Below API 31 they need a foreground
                    // notification, which we do not want, so older TVs use the normal queue.
                    if (Build.VERSION.SDK_INT >= 31) {
                        setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    }
                }.build()
                WorkManager.getInstance(context).enqueue(request)
            }
            ReminderScheduler.rescheduleAll(context)
        }
    }
}
