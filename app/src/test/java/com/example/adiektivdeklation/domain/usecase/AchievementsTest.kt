package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.ExerciseStat
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AchievementsTest {
    private val zone = ZoneId.of("UTC")
    private fun ts(date: String, hour: Int = 12): Long =
        LocalDate.parse(date).atStartOfDay(zone).plusHours(hour.toLong()).toInstant().toEpochMilli()

    private fun stat(
        at: Long, correct: Boolean = true, dontKnow: Boolean = false,
        case: Case = Case.NOMINATIVE, adjective: String = "gut"
    ) = ExerciseStat(
        timestamp = at, case = case, gender = Gender.MASCULINE, number = Number.SINGULAR,
        articleType = ArticleType.DEFINITE, adjectiveLemma = adjective, nounLemma = "Tisch",
        prompt = "p", correctAnswer = "a", userAnswer = null, isCorrect = correct, isDontKnow = dontKnow
    )

    @Test
    fun answeredTodayCountsOnlyCurrentLocalDayAndNonDontKnow() {
        val now = ts("2026-12-28", 20)
        val stats = listOf(
            stat(ts("2026-12-27", 23)), // yesterday
            stat(ts("2026-12-28", 0)), // today just after midnight
            stat(ts("2026-12-28", 10), correct = false),
            stat(ts("2026-12-28", 11), dontKnow = true), // not counted
            stat(ts("2026-12-29", 1)) // future, outside "today"
        )
        assertEquals(2, DailyProgress.answeredToday(stats, now, zone))
    }

    @Test
    fun goalDaysCountsDistinctDaysReachingGoal() {
        val stats = listOf(
            stat(ts("2026-12-26", 9)), stat(ts("2026-12-26", 10)), stat(ts("2026-12-26", 11)),
            stat(ts("2026-12-27", 9)), stat(ts("2026-12-27", 10)),
            stat(ts("2026-12-28", 9)), stat(ts("2026-12-28", 10), dontKnow = true),
            stat(ts("2026-12-28", 11)), stat(ts("2026-12-28", 12))
        )
        // 26th: 3 answered; 27th: 2; 28th: 3 answered (dontKnow ignored) -> 2 days with goal 3
        assertEquals(2, DailyProgress.goalDaysReached(stats, 3, zone))
    }

    @Test
    fun evaluatesAchievementsFromStats() {
        val now = ts("2026-12-28", 20)
        val today = (0 until 20).map { i ->
            stat(now - (20 - i) * 1000L, correct = i < 19, case = Case.entries[i % 4])
        }
        val stats = today + listOf(
            stat(ts("2026-12-20", 10), correct = true), stat(ts("2026-12-21", 10), correct = true),
            stat(ts("2026-12-22", 10), correct = true)
        )
        val achievements = AchievementEngine.evaluate(stats, dailyGoal = 20, now = now, zone = zone).associateBy { it.id }

        assertTrue(achievements.getValue("first").unlocked)
        assertTrue(achievements.getValue("ten").unlocked)
        assertFalse(achievements.getValue("hundred").unlocked)
        assertTrue(achievements.getValue("streak_10").unlocked)
        assertTrue(achievements.getValue("daily_goal").unlocked)
        assertEquals(20, achievements.getValue("daily_goal").current)
        assertTrue(achievements.getValue("all_cases").unlocked)
        // 22 correct out of 23 = 95% with 20+ answers
        assertTrue(achievements.getValue("accurate_90").unlocked)
        assertEquals(10, achievements.size)
    }

    @Test
    fun emptyStatsProduceLockedAchievements() {
        val achievements = AchievementEngine.evaluate(emptyList(), dailyGoal = 20, now = ts("2026-12-28"), zone = zone)
        assertTrue(achievements.none { it.unlocked })
        assertEquals(0f, achievements.first { it.id == "first" }.progressFraction, 0.0001f)
    }
}
