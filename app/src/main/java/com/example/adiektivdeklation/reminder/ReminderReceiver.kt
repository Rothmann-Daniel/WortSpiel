package com.example.adiektivdeklation.reminder

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.adiektivdeklation.MainActivity
import com.example.adiektivdeklation.R
import com.example.adiektivdeklation.widget.WidgetSummary

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        if (!ReminderScheduler.hasNotificationPermission(context)) return
        ReminderScheduler.ensureChannel(context)

        val summary = WidgetSummary.read(context)
        val remaining = (summary.dailyGoal - summary.answeredToday).coerceAtLeast(0)
        val text = if (remaining == 0) {
            "Цель дня выполнена! Можно закрепить результат или повторить сложные слова."
        } else {
            "Сегодня отвечено ${summary.answeredToday} из ${summary.dailyGoal}. Осталось $remaining — потренируйте склонение прилагательных."
        }

        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, 0, openApp, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Тренажёр прилагательных")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify — nothing to do.
        }
    }

    companion object {
        const val ACTION_REMIND = "com.example.adiektivdeklation.action.DAILY_REMINDER"
        private const val NOTIFICATION_ID = 1001
    }
}
