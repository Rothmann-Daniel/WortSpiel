package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.ExerciseStat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class Achievement(
    val id: String,
    val titleRu: String,
    val descriptionRu: String,
    val unlocked: Boolean,
    val current: Int,
    val target: Int
) {
    val progressFraction: Float get() = if (target <= 0) 0f else (current.toFloat() / target).coerceIn(0f, 1f)
    val progressLabel: String get() = "$current / $target"
}

/** Calendar-day helpers for daily goals (uses the device time zone). */
object DailyProgress {
    fun startOfDay(now: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    /** Number of answered cards (not "не знаю") since local midnight. */
    fun answeredToday(stats: List<ExerciseStat>, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): Int {
        val start = startOfDay(now, zone)
        return stats.count { !it.isDontKnow && it.timestamp >= start && it.timestamp <= now }
    }

    /** Number of distinct days on which at least [goal] cards were answered. */
    fun goalDaysReached(stats: List<ExerciseStat>, goal: Int, zone: ZoneId = ZoneId.systemDefault()): Int {
        if (goal <= 0) return 0
        return stats.asSequence()
            .filter { !it.isDontKnow }
            .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
            .count { (_, rows) -> rows.size >= goal }
    }

    fun answeredOn(stats: List<ExerciseStat>, date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Int =
        stats.count { !it.isDontKnow && Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() == date }
}

object AchievementEngine {
    fun evaluate(
        stats: List<ExerciseStat>,
        dailyGoal: Int,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Achievement> {
        val answered = stats.filter { !it.isDontKnow }
        val total = answered.size
        val correct = answered.count { it.isCorrect }
        val percent = if (total == 0) 0 else correct * 100 / total

        var run = 0
        var bestStreak = 0
        answered.sortedBy { it.timestamp }.forEach { s ->
            if (s.isCorrect) {
                run++
                if (run > bestStreak) bestStreak = run
            } else run = 0
        }

        val today = DailyProgress.answeredToday(answered, now, zone)
        val goalDays = DailyProgress.goalDaysReached(answered, dailyGoal, zone)
        val correctCases = answered.filter { it.isCorrect }.map { it.case }.toSet()
        val accurate = total >= 20 && percent >= 90

        fun count(id: String, title: String, desc: String, current: Int, target: Int) =
            Achievement(id, title, desc, unlocked = current >= target, current = current.coerceAtMost(target), target = target)

        return listOf(
            count("first", "Первый шаг", "Ответить на первую карточку", total, 1),
            count("ten", "Разминка", "Ответить на 10 карточек", total, 10),
            count("hundred", "Сотня", "Ответить на 100 карточек", total, 100),
            count("five_hundred", "Полтысячи", "Ответить на 500 карточек", total, 500),
            count("streak_5", "Серия из 5", "5 верных ответов подряд", bestStreak, 5),
            count("streak_10", "Серия из 10", "10 верных ответов подряд", bestStreak, 10),
            Achievement(
                id = "accurate_90",
                titleRu = "Снайпер",
                descriptionRu = "Точность ≥ 90% при 20+ ответах",
                unlocked = accurate,
                current = if (accurate) 20 else total.coerceAtMost(19),
                target = 20
            ),
            Achievement(
                id = "daily_goal",
                titleRu = "Цель дня",
                descriptionRu = "Выполнить дневную цель ($dailyGoal карточек)",
                unlocked = today >= dailyGoal,
                current = today.coerceAtMost(dailyGoal),
                target = dailyGoal
            ),
            count("goal_week", "Неделя по плану", "7 дней с выполненной целью", goalDays, 7),
            count("all_cases", "Все падежи", "Верный ответ в каждом из 4 падежей", correctCases.size, Case.entries.size)
        )
    }
}
