package com.example.adiektivdeklation.widget

import android.content.Context

/** Today's progress snapshot shared with the home-screen widget and reminder. */
data class WidgetSummary(
    val answeredToday: Int = 0,
    val dailyGoal: Int = 20,
    val bestStreak: Int = 0,
    val accuracyPercent: Int = 0,
    val totalAnswered: Int = 0
) {
    companion object {
        private const val PREFS = "widget_summary"

        fun save(context: Context, summary: WidgetSummary) {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt("answeredToday", summary.answeredToday)
                .putInt("dailyGoal", summary.dailyGoal)
                .putInt("bestStreak", summary.bestStreak)
                .putInt("accuracyPercent", summary.accuracyPercent)
                .putInt("totalAnswered", summary.totalAnswered)
                .apply()
        }

        fun read(context: Context): WidgetSummary {
            val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return WidgetSummary(
                answeredToday = p.getInt("answeredToday", 0),
                dailyGoal = p.getInt("dailyGoal", 20),
                bestStreak = p.getInt("bestStreak", 0),
                accuracyPercent = p.getInt("accuracyPercent", 0),
                totalAnswered = p.getInt("totalAnswered", 0)
            )
        }
    }
}
