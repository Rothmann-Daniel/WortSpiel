package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.FlashcardMode
import com.example.adiektivdeklation.domain.model.FlashcardProgress

/**
 * Leitner spaced repetition with fixed intervals 1, 3, 7, 14, 30 days.
 * A forgotten card returns to box 1 (due tomorrow); a remembered card advances
 * one box (capped at 5).
 */
object LeitnerScheduler {
    const val DAY_MS = 24L * 60 * 60 * 1000
    val INTERVALS_DAYS = intArrayOf(1, 3, 7, 14, 30)
    const val MAX_BOX = 5

    fun intervalDays(box: Int): Int = INTERVALS_DAYS[(box - 1).coerceIn(0, MAX_BOX - 1)]

    fun next(
        current: FlashcardProgress?,
        remembered: Boolean,
        now: Long = System.currentTimeMillis()
    ): FlashcardProgress {
        val box = if (remembered) {
            minOf(MAX_BOX, (current?.box ?: 0) + 1)
        } else {
            1
        }
        val delay = intervalDays(box) * DAY_MS
        return FlashcardProgress(
            mode = current?.mode ?: FlashcardMode.NOUN_DE_RU,
            wordId = current?.wordId ?: 0,
            box = box,
            dueAt = now + delay,
            totalReviews = (current?.totalReviews ?: 0) + 1,
            correctReviews = (current?.correctReviews ?: 0) + if (remembered) 1 else 0
        )
    }
}
