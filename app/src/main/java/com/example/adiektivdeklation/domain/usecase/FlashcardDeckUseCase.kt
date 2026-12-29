package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.generator.AdjectiveEndingEngine
import com.example.adiektivdeklation.domain.model.Adjective
import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.Flashcard
import com.example.adiektivdeklation.domain.model.FlashcardMode
import com.example.adiektivdeklation.domain.model.FlashcardProgress
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Number
import com.example.adiektivdeklation.domain.model.Verb

class FlashcardDeckUseCase(
    private val nouns: List<Noun>,
    private val adjectives: List<Adjective>,
    private val verbs: List<Verb>,
    private val progress: Map<String, FlashcardProgress>
) {
    fun dueCards(mode: FlashcardMode, now: Long = System.currentTimeMillis(), limit: Int = 20): List<Flashcard> {
        val all = buildCards(mode)
        val due = all.filter { card ->
            val p = progress[progressKey(mode, card.wordId)]
            p == null || p.dueAt <= now
        }
        // Prefer priority words, then new cards, then stable pseudo-random order
        val sorted = due.sortedWith(
            compareByDescending<Flashcard> { it.isPriority }
                .thenByDescending { it.progress == null }
                .thenBy { (it.wordId * 31 + mode.ordinal * 17).toInt() }
        )
        return sorted.take(limit)
    }

    fun buildCards(mode: FlashcardMode): List<Flashcard> = when (mode) {
        FlashcardMode.NOUN_DE_RU -> nouns.map { n ->
            Flashcard(
                mode, n.id,
                front = "${article(n.gender)} ${n.lemma}",
                back = n.translationRu,
                hint = listOfNotNull(n.plural?.let { "Plural: $it" }, n.genitive?.let { "Genitiv: $it" }).joinToString(" · "),
                progress = progress[progressKey(mode, n.id)],
                isPriority = n.isPriority
            )
        }
        FlashcardMode.NOUN_RU_DE -> nouns.map { n ->
            Flashcard(
                mode, n.id,
                front = n.translationRu,
                back = "${article(n.gender)} ${n.lemma}",
                hint = n.plural?.let { "Plural: $it" } ?: "",
                progress = progress[progressKey(mode, n.id)],
                isPriority = n.isPriority
            )
        }
        FlashcardMode.ADJECTIVE_DECLENSION -> adjectives
            .filter { !it.undeclinable && !AdjectiveEndingEngine.isUndeclinable(it.lemma) }
            .map { a ->
                val seed = (a.id * 2654435761L).toInt()
                val case = Case.entries[Math.floorMod(seed, 4)]
                val gender = Gender.entries[Math.floorMod(seed / 4, 3)]
                val number = Number.entries[Math.floorMod(seed / 12, 2)]
                val articleType = ArticleType.entries[Math.floorMod(seed / 24, 3)]
                val base = a.irregularStem ?: a.baseForm
                val form = AdjectiveEndingEngine.decline(base, case, gender, number, articleType)
                val context = "${case.labelRu}, ${if (number == Number.SINGULAR) gender.labelRu else "мн. ч."}, ${articleType.labelRu}"
                Flashcard(
                    mode, a.id,
                    front = "${a.lemma} (${a.translationRu}) — $context",
                    back = form,
                    hint = "Окончание: -${AdjectiveEndingEngine.ending(case, gender, number, articleType)}",
                    progress = progress[progressKey(mode, a.id)],
                    isPriority = a.isPriority
                )
            }
        FlashcardMode.VERB_FORMS -> verbs.map { v ->
            val forms = listOfNotNull(
                v.praesens3?.let { "er/sie/es: $it" },
                "Perfekt: ${v.perfekt}",
                "Präteritum: ${v.praeteritum}",
                "вспомогательный: ${v.auxiliary}",
                v.separablePrefix?.let { "отделяемая приставка: $it" }
            ).joinToString(" · ")
            Flashcard(
                mode, v.id,
                front = "${v.infinitive} (${v.translationRu})",
                back = forms,
                progress = progress[progressKey(mode, v.id)],
                isPriority = v.isPriority
            )
        }
    }

    companion object {
        fun progressKey(mode: FlashcardMode, wordId: Long): String = "${mode.name}|$wordId"
        private fun article(gender: Gender): String = when (gender) {
            Gender.MASCULINE -> "der"
            Gender.FEMININE -> "die"
            Gender.NEUTER -> "das"
        }
    }
}
