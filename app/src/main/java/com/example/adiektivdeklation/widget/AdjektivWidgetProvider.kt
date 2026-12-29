package com.example.adiektivdeklation.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.adiektivdeklation.MainActivity
import com.example.adiektivdeklation.R

/** Offline home-screen widget with today's goal progress and overall accuracy. */
class AdjektivWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val summary = WidgetSummary.read(context)
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, buildViews(context, summary)) }
    }

    companion object {
        private fun buildViews(context: Context, summary: WidgetSummary): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_adjektiv)
            val remaining = (summary.dailyGoal - summary.answeredToday).coerceAtLeast(0)
            views.setTextViewText(
                R.id.widget_goal,
                if (remaining == 0) "Цель дня выполнена: ${summary.answeredToday}/${summary.dailyGoal}"
                else "Сегодня: ${summary.answeredToday}/${summary.dailyGoal}"
            )
            views.setTextViewText(
                R.id.widget_stats,
                "Точность: ${summary.accuracyPercent}% · Серия: ${summary.bestStreak} · Всего: ${summary.totalAnswered}"
            )
            val openApp = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context, 1, openApp, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            return views
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, AdjektivWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val summary = WidgetSummary.read(context)
            ids.forEach { id -> manager.updateAppWidget(id, buildViews(context, summary)) }
        }
    }
}
