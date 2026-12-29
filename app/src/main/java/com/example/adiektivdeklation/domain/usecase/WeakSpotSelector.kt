package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.ExerciseStat

data class WeakSpots(
    val adjectiveLemmas: Set<String> = emptySet(),
    val nounLemmas: Set<String> = emptySet(),
    val cases: Set<Case> = emptySet()
) {
    val isEmpty: Boolean get() = adjectiveLemmas.isEmpty() && nounLemmas.isEmpty() && cases.isEmpty()
}

/**
 * Selects weak adjectives, nouns and cases from answered (non-"не знаю") history.
 * A key is weak when it was answered at least [minAttempts] times and the
 * accuracy is at most [maxAccuracyPercent] percent.
 */
object WeakSpotSelector {
    fun select(
        stats: List<ExerciseStat>,
        minAttempts: Int = 2,
        maxAccuracyPercent: Int = 70
    ): WeakSpots {
        val answered = stats.filter { !it.isDontKnow }
        fun <K> weakKeys(selector: (ExerciseStat) -> K): Set<K> =
            answered.groupBy(selector).mapNotNull { (key, rows) ->
                if (rows.size < minAttempts) return@mapNotNull null
                val pct = rows.count { it.isCorrect } * 100 / rows.size
                if (pct <= maxAccuracyPercent) key else null
            }.toSet()

        return WeakSpots(
            adjectiveLemmas = weakKeys { it.adjectiveLemma.lowercase() },
            nounLemmas = weakKeys { it.nounLemma.lowercase() },
            cases = weakKeys { it.case }
        )
    }
}
