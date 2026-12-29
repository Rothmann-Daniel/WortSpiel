package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.TestSeed
import com.example.adiektivdeklation.domain.generator.ExerciseGenerator
import com.example.adiektivdeklation.domain.model.DeclensionFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DeckUseCaseTest {
    private val filters = DeclensionFilters()
    private fun deck() = DeckUseCase(generatorFactory = { ExerciseGenerator(TestSeed.nouns, TestSeed.adjectives, Random(9)) })

    @Test
    fun dontKnowIsNotAnErrorButRequeuesCard() {
        val d = deck()
        assertNotNull(d.next(filters))
        val first = d.current!!
        val result = d.dontKnow(filters)
        assertTrue(result.isDontKnow)
        assertFalse(result.isCorrect)
        assertEquals(1, d.retryCount)

        val second = d.next(filters)
        assertNotNull(second)
        assertEquals(first, second)
        assertEquals(0, d.retryCount)
    }

    @Test
    fun correctAndWrongAnswersAreChecked() {
        val d = deck()
        d.next(filters)
        val correct = d.check(d.current!!.correctAnswer)
        assertTrue(correct.isCorrect)
        assertFalse(correct.isDontKnow)
        val wrong = d.check("XXXXXXXX")
        assertFalse(wrong.isCorrect)
        assertFalse(wrong.isDontKnow)
    }

    @Test
    fun scopeRestrictsGeneratedExercises() {
        val d = deck()
        d.setScope(onlyAdjectiveLemmas = setOf("gut"))
        repeat(10) {
            val ex = d.next(filters)
            assertNotNull(ex)
            assertEquals("gut", ex!!.adjectiveLemma.lowercase())
        }
        d.setScope()
        assertNotNull(d.next(filters))
    }
}
