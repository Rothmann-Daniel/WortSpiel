package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.ExerciseStat
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsCalculatorTest {
    private fun stat(correct: Boolean, dontKnow: Boolean = false, case: Case = Case.NOMINATIVE) = ExerciseStat(
        timestamp = 1L, case = case, gender = Gender.MASCULINE, number = Number.SINGULAR,
        articleType = ArticleType.DEFINITE, adjectiveLemma = "gut", nounLemma = "Mann",
        prompt = "test", correctAnswer = "gute", userAnswer = "gute", isCorrect = correct, isDontKnow = dontKnow
    )

    @Test
    fun `computes accuracy streaks and breakdown`() {
        // Newest first
        val stats = listOf(
            stat(true, case = Case.DATIVE),
            stat(false, case = Case.NOMINATIVE),
            stat(true, case = Case.NOMINATIVE),
            stat(true, case = Case.NOMINATIVE),
            stat(true, case = Case.GENITIVE)
        )
        val s = StatsCalculator().compute(stats)
        assertEquals(5, s.totalAnswered)
        assertEquals(4, s.totalCorrect)
        assertEquals(80, s.successPercent)
        assertEquals(1, s.currentStreak)
        assertEquals(3, s.bestStreak)
        assertEquals(2, s.byCase.first { it.label == "Nominativ (именительный)" }.correct)
    }
}
