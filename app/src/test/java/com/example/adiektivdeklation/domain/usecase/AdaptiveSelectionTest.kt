package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.TestSeed
import com.example.adiektivdeklation.domain.generator.ExerciseGenerator
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.DeclensionFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AdaptiveSelectionTest {
    private val filters = DeclensionFilters()

    @Test
    fun boostedWordIsPreferredButDictionaryIsNotRestricted() {
        val plain = ExerciseGenerator(TestSeed.nouns, TestSeed.adjectives, Random(123))
        val boosted = ExerciseGenerator(TestSeed.nouns, TestSeed.adjectives, Random(123))
        val boostSet = setOf("gut")

        var plainHits = 0
        var boostedHits = 0
        val otherLemmas = mutableSetOf<String>()
        repeat(300) {
            val a = plain.generate(filters)
            val b = boosted.generate(filters, boostAdjectiveLemmas = boostSet, boostNounLemmas = emptySet())
            if (a?.adjectiveLemma?.lowercase() == "gut") plainHits++
            if (b?.adjectiveLemma?.lowercase() == "gut") boostedHits++
            if (b != null && b.adjectiveLemma.lowercase() != "gut") otherLemmas += b.adjectiveLemma
        }
        assertTrue("boosted count $boostedHits should clearly exceed plain $plainHits", boostedHits > plainHits + 50)
        assertTrue("boost must not restrict dictionary, got only ${otherLemmas.size} other adjectives", otherLemmas.size > 20)
        assertTrue("boosted word must stay a minority so other words are still trained", boostedHits < 300)
    }

    @Test
    fun onlyCasesRestrictsGenerationWhenIntersectionNonEmpty() {
        val gen = ExerciseGenerator(TestSeed.nouns, TestSeed.adjectives, Random(5))
        repeat(50) {
            val ex = gen.generate(filters, onlyCases = setOf(Case.DATIVE, Case.GENITIVE))
            assertNotNull(ex)
            assertTrue("expected DATIVE or GENITIVE, got ${ex!!.case}", ex.case in setOf(Case.DATIVE, Case.GENITIVE))
        }
    }

    @Test
    fun onlyCasesWithoutIntersectionFallsBackToFilters() {
        val gen = ExerciseGenerator(TestSeed.nouns, TestSeed.adjectives, Random(5))
        val ex = gen.generate(filters.copy(cases = setOf(Case.NOMINATIVE)), onlyCases = setOf(Case.DATIVE))
        assertNotNull(ex)
        assertEquals(Case.NOMINATIVE, ex!!.case)
    }

    @Test
    fun deckBoostDoesNotBreakNormalGeneration() {
        val d = DeckUseCase(generatorFactory = { ExerciseGenerator(TestSeed.nouns, TestSeed.adjectives, Random(77)) })
        d.setBoost(setOf("gut"), setOf())
        repeat(20) { assertNotNull(d.next(filters)) }
    }

    @Test
    fun deckScopeWithWeakCasesAndWordsRestrictsCards() {
        val d = DeckUseCase(generatorFactory = { ExerciseGenerator(TestSeed.nouns, TestSeed.adjectives, Random(77)) })
        d.setScope(onlyAdjectiveLemmas = setOf("gut"), onlyNounLemmas = setOf("tisch"), onlyCases = setOf(Case.DATIVE))
        repeat(10) {
            val ex = d.next(filters)
            assertNotNull(ex)
            assertEquals("gut", ex!!.adjectiveLemma.lowercase())
            assertEquals("tisch", ex.nounLemma.lowercase())
            assertEquals(Case.DATIVE, ex.case)
        }
    }
}
