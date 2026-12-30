package com.contigo.pareja.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.contigo.pareja.ContigoApplication
import com.contigo.pareja.domain.AnniversaryCalculator
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? ContigoApplication ?: return Result.success()
        val state = app.repository.state.value
        val prefs = state.localPrefs
        val today = LocalDate.now()
        val todayIso = today.toString()

        val dedupStore = applicationContext.getSharedPreferences("contigo_notified_days", Context.MODE_PRIVATE)

        if (prefs.anniversaryNotificationsEnabled) {
            val upcoming = AnniversaryCalculator.evaluateUpcomingDates(state.specialDates, today)
            upcoming.filter { it.shouldNotifyToday }.forEach { event ->
                val sentKey = "anniv_${event.item.id}_$todayIso"
                if (!dedupStore.getBoolean(sentKey, false)) {
                    val whenLabel = when (event.daysRemaining) {
                        0L -> "¡Es hoy!"
                        1L -> "Es mañana"
                        else -> "Faltan ${event.daysRemaining} días"
                    }
                    val extra = if (event.item.giftOrPlanIdea.isNotBlank()) {
                        " Idea guardada: ${event.item.giftOrPlanIdea}"
                    } else {
                        " Tómense un momento para celebrarlo."
                    }
                    NotificationHelper.showNotification(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_ANNIVERSARIES,
                        notificationId = abs(event.item.id.hashCode()) + 100,
                        title = "$whenLabel: ${event.item.title} ♥",
                        body = "${event.item.category.label} — $whenLabel.$extra"
                    )
                    dedupStore.edit().putBoolean(sentKey, true).apply()
                }
            }
        }

        if (prefs.dailyCheckInReminderEnabled) {
            val nowTime = LocalTime.now()
            val targetTime = LocalTime.of(
                prefs.dailyReminderHour.coerceIn(0, 23),
                prefs.dailyReminderMinute.coerceIn(0, 59)
            )
            val alreadyCheckedIn = state.checkIns.any {
                !it.deleted && it.dateIso == todayIso && it.authorRole == prefs.activeRole
            }
            val dailyKey = "daily_$todayIso"
            if (!alreadyCheckedIn && !nowTime.isBefore(targetTime) && !dedupStore.getBoolean(dailyKey, false)) {
                val partnerName = state.profile.nameFor(prefs.activeRole.other())
                NotificationHelper.showNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_DAILY,
                    notificationId = 2001,
                    title = "Un minuto para ustedes hoy 💕",
                    body = "Comparte tu estado de ánimo y algo que agradeces de $partnerName en Contigo."
                )
                dedupStore.edit().putBoolean(dailyKey, true).apply()
            }
        }

        return Result.success()
    }
}
