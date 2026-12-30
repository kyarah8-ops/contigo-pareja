package com.contigo.pareja

import android.app.Application
import com.contigo.pareja.data.ContigoRepository
import com.contigo.pareja.notifications.NotificationHelper
import com.contigo.pareja.notifications.ReminderScheduler

class ContigoApplication : Application() {

    val repository: ContigoRepository by lazy {
        ContigoRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        ReminderScheduler.schedulePeriodicChecks(this)
    }
}
