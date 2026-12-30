package com.contigo.pareja.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val PERIODIC_WORK_NAME = "contigo_periodic_reminders"
    private const val IMMEDIATE_WORK_NAME = "contigo_immediate_reminder_check"

    fun schedulePeriodicChecks(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val periodic = PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS).build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodic
        )
    }

    fun triggerImmediateCheck(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val immediate = OneTimeWorkRequestBuilder<ReminderWorker>().build()
        workManager.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            immediate
        )
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            NotificationHelper.ensureChannels(context)
            ReminderScheduler.schedulePeriodicChecks(context)
            ReminderScheduler.triggerImmediateCheck(context)
        }
    }
}
