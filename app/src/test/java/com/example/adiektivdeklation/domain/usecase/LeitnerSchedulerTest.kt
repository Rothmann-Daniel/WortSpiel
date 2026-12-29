package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.FlashcardMode
import com.example.adiektivdeklation.domain.model.FlashcardProgress
import org.junit.Assert.assertEquals
import org.junit.Test

class LeitnerSchedulerTest {
    private val now = 1_700_000_000_000L

    @Test
    fun intervalsFollowLeitnerSchedule() {
        assertEquals(listOf(1, 3, 7, 14, 30), LeitnerScheduler.INTERVALS_DAYS.toList())
        assertEquals(1, LeitnerScheduler.intervalDays(1))
        assertEquals(30, LeitnerScheduler.intervalDays(5))
        assertEquals(30, LeitnerScheduler.intervalDays(99))
    }

    @Test
    fun rememberedCardAdvancesBoxAndCounters() {
        val first = LeitnerScheduler.next(null, true, now)
        assertEquals(1, first.box)
        assertEquals(now + LeitnerScheduler.DAY_MS, first.dueAt)
        assertEquals(1, first.totalReviews)
        assertEquals(1, first.correctReviews)

        val second = LeitnerScheduler.next(first.copy(mode = FlashcardMode.VERB_FORMS, wordId = 42), true, now)
        assertEquals(FlashcardMode.VERB_FORMS, second.mode)
        assertEquals(42L, second.wordId)
        assertEquals(2, second.box)
        assertEquals(now + 3 * LeitnerScheduler.DAY_MS, second.dueAt)
        assertEquals(2, second.totalReviews)
        assertEquals(2, second.correctReviews)
    }

    @Test
    fun forgottenCardReturnsToBoxOne() {
        val previous = FlashcardProgress(
            mode = FlashcardMode.NOUN_DE_RU, wordId = 7, box = 5,
            dueAt = now - 1000, totalReviews = 10, correctReviews = 9
        )
        val next = LeitnerScheduler.next(previous, false, now)
        assertEquals(1, next.box)
        assertEquals(now + LeitnerScheduler.DAY_MS, next.dueAt)
        assertEquals(11, next.totalReviews)
        assertEquals(9, next.correctReviews)
    }

    @Test
    fun boxNeverExceedsFive() {
        val box5 = FlashcardProgress(FlashcardMode.ADJECTIVE_DECLENSION, 3, box = 5, dueAt = now)
        val next = LeitnerScheduler.next(box5, true, now)
        assertEquals(5, next.box)
        assertEquals(now + 30 * LeitnerScheduler.DAY_MS, next.dueAt)
    }
}
