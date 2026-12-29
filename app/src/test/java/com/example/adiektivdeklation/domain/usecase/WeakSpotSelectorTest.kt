package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.ExerciseStat
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeakSpotSelectorTest {
    private fun stat(lemma: String, correct: Boolean, isDontKnow: Boolean = false, case: Case = Case.NOMINATIVE) = ExerciseStat(
        timestamp = 0, case = case, gender = Gender.MASCULINE, number = Number.SINGULAR,
        articleType = ArticleType.DEFINITE, adjectiveLemma = lemma, nounLemma = "Tisch",
        prompt = "p", correctAnswer = "a", userAnswer = null, isCorrect = correct, isDontKnow = isDontKnow
    )

    @Test
    fun ignoresDontKnowAndRequiresMinAttempts() {
        val weak = WeakSpotSelector.select(listOf(
            stat("gut", false, isDontKnow = true),
            stat("gut", false, isDontKnow = true),
            stat("alt", true),
            stat("neu", false)
        ))
        assertTrue("only single weak word is below minAttempts", weak.adjectiveLemmas.isEmpty())
        assertEquals(setOf(Case.NOMINATIVE), weak.cases) // 1 correct / 3 answered = 33%
    }

    @Test
    fun selectsWeakWordsAndCasesByAccuracy() {
        val weak = WeakSpotSelector.select(listOf(
            stat("gut", false, case = Case.DATIVE),
            stat("gut", false, case = Case.DATIVE),
            stat("alt", true, case = Case.DATIVE),
            stat("alt", true, case = Case.DATIVE),
            stat("alt", true, case = Case.GENITIVE),
            stat("neu", false, case = Case.GENITIVE),
            stat("neu", true, case = Case.GENITIVE),
            stat("neu", false, case = Case.GENITIVE),
            stat("neu", true, case = Case.GENITIVE),
            stat("neu", true, case = Case.GENITIVE)
        ))
        assertEquals(setOf("gut", "neu"), weak.adjectiveLemmas)
        assertEquals(setOf(Case.DATIVE, Case.GENITIVE), weak.cases)
    }
}
