package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.TestSeed
import com.example.adiektivdeklation.domain.model.FlashcardMode
import com.example.adiektivdeklation.domain.model.FlashcardProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashcardDeckUseCaseTest {
    private val now = 1_700_000_000_000L

    @Test
    fun buildsCardsForEveryMode() {
        val deck = FlashcardDeckUseCase(TestSeed.nouns, TestSeed.adjectives, TestSeed.verbs, emptyMap())
        FlashcardMode.entries.forEach { mode ->
            val cards = deck.buildCards(mode)
            assertTrue("no cards for $mode", cards.isNotEmpty())
            assertTrue("empty front for $mode", cards.all { it.front.isNotBlank() })
            assertTrue("empty back for $mode", cards.all { it.back.isNotBlank() })
        }
        assertEquals(TestSeed.nouns.size, deck.buildCards(FlashcardMode.NOUN_DE_RU).size)
        assertEquals(TestSeed.nouns.size, deck.buildCards(FlashcardMode.NOUN_RU_DE).size)
        assertEquals(TestSeed.verbs.size, deck.buildCards(FlashcardMode.VERB_FORMS).size)
    }

    @Test
    fun dueCardsRespectScheduleAndLimit() {
        val deck = FlashcardDeckUseCase(TestSeed.nouns, TestSeed.adjectives, TestSeed.verbs, emptyMap())
        val all = deck.dueCards(FlashcardMode.NOUN_DE_RU, now)
        assertEquals(20, all.size) // limited to 20 per session

        val firstId = all.first().wordId
        val progress = mapOf(
            FlashcardDeckUseCase.progressKey(FlashcardMode.NOUN_DE_RU, firstId) to
                FlashcardProgress(FlashcardMode.NOUN_DE_RU, firstId, box = 3, dueAt = now + 86400_000L)
        )
        val withPostponed = FlashcardDeckUseCase(TestSeed.nouns, TestSeed.adjectives, TestSeed.verbs, progress)
        assertFalse(withPostponed.dueCards(FlashcardMode.NOUN_DE_RU, now).any { it.wordId == firstId })
    }

    @Test
    fun priorityWordsComeFirstInDueQueue() {
        val target = TestSeed.nouns.last()
        val nouns = TestSeed.nouns.map { if (it.id == target.id) it.copy(isPriority = true) else it }
        val deck = FlashcardDeckUseCase(nouns, TestSeed.adjectives, TestSeed.verbs, emptyMap())
        val due = deck.dueCards(FlashcardMode.NOUN_DE_RU, now, limit = 5)
        assertTrue(due.isNotEmpty())
        assertEquals(target.id, due.first().wordId)
        assertTrue(due.first().isPriority)
        assertTrue(due.drop(1).none { it.isPriority })
    }

    @Test
    fun adjectiveDeclensionCardsMatchEndingEngine() {
        val deck = FlashcardDeckUseCase(TestSeed.nouns, TestSeed.adjectives, TestSeed.verbs, emptyMap())
        val cards = deck.buildCards(FlashcardMode.ADJECTIVE_DECLENSION)
        assertTrue(cards.size >= 150)
        cards.forEach { card ->
            assertTrue("back must not be empty", card.back.isNotBlank())
            assertTrue("hint mentions ending", card.hint.startsWith("Окончание: -"))
            val ending = card.hint.removePrefix("Окончание: -")
            assertTrue("card back ${card.back} must end with $ending", card.back.endsWith(ending))
            assertTrue("declined form must be accepted by validator",
                com.example.adiektivdeklation.domain.validator.AnswerValidator.validate(card.back, setOf(card.back), card.back).isCorrect)
        }
    }
}
