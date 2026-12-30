package com.contigo.pareja.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.contigo.pareja.MainActivity
import com.contigo.pareja.R

object NotificationHelper {

    const val CHANNEL_ANNIVERSARIES = "contigo_anniversaries"
    const val CHANNEL_DAILY = "contigo_daily_checkin"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val anniversaryChannel = NotificationChannel(
                CHANNEL_ANNIVERSARIES,
                "Aniversarios y fechas especiales",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Recordatorios de aniversarios, cumpleaños e hitos importantes en pareja."
            }
            val dailyChannel = NotificationChannel(
                CHANNEL_DAILY,
                "Check-in diario de pareja",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Aviso amable para compartir cómo te sientes y agradecer hoy."
            }
            manager.createNotificationChannel(anniversaryChannel)
            manager.createNotificationChannel(dailyChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_heart)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (channelId == CHANNEL_ANNIVERSARIES) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun sendTestReminder(context: Context, coupleTitle: String) {
        showNotification(
            context = context,
            channelId = CHANNEL_ANNIVERSARIES,
            notificationId = 9001,
            title = "Contigo • Recordatorios activos ♥",
            body = "Las alertas de aniversario y conexión para $coupleTitle están funcionando correctamente."
        )
    }
}
