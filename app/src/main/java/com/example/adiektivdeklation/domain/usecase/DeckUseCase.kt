package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.generator.ExerciseGenerator
import com.example.adiektivdeklation.domain.model.AnswerResult
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.DeclensionFilters
import com.example.adiektivdeklation.domain.model.Exercise
import com.example.adiektivdeklation.domain.validator.AnswerValidator
import kotlin.random.Random

class DeckUseCase(
    private val generatorFactory: () -> ExerciseGenerator,
    private val validator: AnswerValidator = AnswerValidator,
    private val random: Random = Random.Default
) {
    var current: Exercise? = null
        private set
    var lastResult: AnswerResult? = null
        private set
    private var recentKeys = ArrayDeque<String>()
    private val retryQueue = ArrayDeque<Exercise>()
    private var retryFilters: DeclensionFilters? = null
    private var onlyAdjectiveLemmas: Set<String>? = null
    private var onlyNounLemmas: Set<String>? = null
    private var onlyCases: Set<Case>? = null
    private var boostAdjectiveLemmas: Set<String> = emptySet()
    private var boostNounLemmas: Set<String> = emptySet()

    /**
     * Restricts generation to weak words (error-only mode), or clears the scope
     * when all sets are null/empty.
     */
    fun setScope(
        onlyAdjectiveLemmas: Set<String>? = null,
        onlyNounLemmas: Set<String>? = null,
        onlyCases: Set<Case>? = null
    ) {
        this.onlyAdjectiveLemmas = onlyAdjectiveLemmas?.takeIf { it.isNotEmpty() }
        this.onlyNounLemmas = onlyNounLemmas?.takeIf { it.isNotEmpty() }
        this.onlyCases = onlyCases?.takeIf { it.isNotEmpty() }
        retryQueue.clear()
        retryFilters = null
    }

    /**
     * Sets words (weak spots / user priority) that are preferred in normal
     * mode. Unlike [setScope], these never restrict the dictionary.
     */
    fun setBoost(adjectiveLemmas: Set<String>, nounLemmas: Set<String>) {
        boostAdjectiveLemmas = adjectiveLemmas.map { it.lowercase() }.toSet()
        boostNounLemmas = nounLemmas.map { it.lowercase() }.toSet()
    }

    fun restore(exercise: Exercise, result: AnswerResult? = null) {
        current = exercise
        lastResult = result
        recentKeys.addLast(keyOf(exercise))
    }

    fun next(filters: DeclensionFilters): Exercise? {
        if (retryFilters == filters && retryQueue.isNotEmpty()) {
            val retry = retryQueue.removeFirst()
            current = retry
            lastResult = null
            recentKeys.addLast(keyOf(retry))
            return retry
        }
        retryQueue.clear()
        retryFilters = null

        val generator = generatorFactory()
        var ex: Exercise? = null
        repeat(12) {
            val candidate = generator.generate(
                filters,
                avoidKey = current?.let { keyOf(it) },
                onlyAdjectiveLemmas = onlyAdjectiveLemmas,
                onlyNounLemmas = onlyNounLemmas,
                boostAdjectiveLemmas = boostAdjectiveLemmas,
                boostNounLemmas = boostNounLemmas,
                onlyCases = onlyCases
            )
            if (candidate != null && keyOf(candidate) !in recentKeys) {
                ex = candidate
                return@repeat
            }
            if (candidate != null) ex = candidate
        }
        current = ex
        lastResult = null
        if (ex != null) {
            recentKeys.addLast(keyOf(ex))
            while (recentKeys.size > 15) recentKeys.removeFirst()
        }
        return ex
    }

    fun check(answer: String): AnswerResult {
        val ex = current ?: error("No current exercise")
        val res = validator.validate(answer, ex.acceptedAnswers, ex.correctAnswer)
        lastResult = AnswerResult(
            isCorrect = res.isCorrect,
            isDontKnow = false,
            userAnswer = answer.trim(),
            correctAnswer = ex.correctAnswer,
            acceptedAnswers = ex.acceptedAnswers,
            ruleRu = ex.ruleRu,
            translationRu = ex.translationRu,
            usedUmlautFallback = res.usedUmlautFallback,
            umlautHint = res.umlautHint
        )
        return lastResult!!
    }

    /** "Не знаю" is not an error, but the card is queued to reappear later. */
    fun dontKnow(filters: DeclensionFilters): AnswerResult {
        val ex = current ?: error("No current exercise")
        val key = keyOf(ex)
        if (retryQueue.none { keyOf(it) == key } && retryQueue.size < 10) {
            retryQueue.addLast(ex)
            retryFilters = filters
        }
        lastResult = AnswerResult(
            isCorrect = false,
            isDontKnow = true,
            userAnswer = "",
            correctAnswer = ex.correctAnswer,
            acceptedAnswers = ex.acceptedAnswers,
            ruleRu = ex.ruleRu,
            translationRu = ex.translationRu
        )
        return lastResult!!
    }

    val retryCount: Int get() = retryQueue.size

    private fun keyOf(ex: Exercise) = "${ex.case}|${ex.gender}|${ex.number}|${ex.articleType}|${ex.adjectiveLemma}|${ex.nounLemma}|${ex.sentenceTemplate}"
}
