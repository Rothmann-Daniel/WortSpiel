package com.example.adiektivdeklation.domain.generator

import com.example.adiektivdeklation.domain.model.Adjective
import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.ArticleWord
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.DeclensionFilters
import com.example.adiektivdeklation.domain.model.Exercise
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Number
import java.util.UUID
import kotlin.random.Random

data class SentenceTemplate(
    val case: Case,
    val pattern: String, // uses {ARTICLE} {ADJ} {NOUN}
    val translationRu: String,
    val compatibleNounCategories: Set<String>,
    val compatibleAdjCategories: Set<String> = emptySet(), // empty = any
    val number: Number? = null, // null = both
    val requiresWeakNoun: Boolean? = null
)

class ExerciseGenerator(
    private val nouns: List<Noun>,
    private val adjectives: List<Adjective>,
    private val random: Random = Random.Default
) {
    private val templates: List<SentenceTemplate> = defaultTemplates()

    /**
     * Generates an exercise for [filters].
     *
     * [onlyAdjectiveLemmas] / [onlyNounLemmas] restrict the word pool
     * (error-only mode). [boostAdjectiveLemmas] / [boostNounLemmas] make
     * selected words (weak spots and user priority words) more likely to be
     * picked: 60% of generated exercises come from the boosted subset.
     * [onlyCases] optionally narrows the allowed cases (weak cases).
     */
    fun generate(
        filters: DeclensionFilters,
        avoidKey: String? = null,
        onlyAdjectiveLemmas: Set<String>? = null,
        onlyNounLemmas: Set<String>? = null,
        boostAdjectiveLemmas: Set<String> = emptySet(),
        boostNounLemmas: Set<String> = emptySet(),
        onlyCases: Set<Case>? = null
    ): Exercise? {
        val restrictedFilters = if (onlyCases != null) {
            val allowed = filters.cases.intersect(onlyCases)
            if (allowed.isEmpty()) filters else filters.copy(cases = allowed)
        } else filters
        val candidates = buildCandidates(
            restrictedFilters, onlyAdjectiveLemmas, onlyNounLemmas, boostAdjectiveLemmas, boostNounLemmas
        )
        if (candidates.isEmpty()) return null

        val boosted = if (boostAdjectiveLemmas.isEmpty() && boostNounLemmas.isEmpty()) emptyList() else {
            candidates.filter {
                it.adjectiveLemma.lowercase() in boostAdjectiveLemmas || it.nounLemma.lowercase() in boostNounLemmas
            }
        }
        val pool = if (boosted.isNotEmpty() && random.nextInt(100) < 60) boosted else candidates
        val shuffled = pool.shuffled(random)
        return shuffled.firstOrNull { it.key() != avoidKey } ?: shuffled.first()
    }

    private fun buildCandidates(
        filters: DeclensionFilters,
        onlyAdjectiveLemmas: Set<String>?,
        onlyNounLemmas: Set<String>?,
        boostAdjectiveLemmas: Set<String> = emptySet(),
        boostNounLemmas: Set<String> = emptySet()
    ): List<Exercise> {
        val result = mutableListOf<Exercise>()
        val usableAdjectives = adjectives.filter {
            !it.undeclinable && !AdjectiveEndingEngine.isUndeclinable(it.lemma) &&
                (onlyAdjectiveLemmas == null || it.lemma.lowercase() in onlyAdjectiveLemmas)
        }
        val nounSource = if (onlyNounLemmas == null) nouns else nouns.filter { it.lemma.lowercase() in onlyNounLemmas }
        if (usableAdjectives.isEmpty() || nounSource.isEmpty()) return emptyList()

        val cases = filters.cases.ifEmpty { return emptyList() }
        val numbers = filters.numbers.ifEmpty { return emptyList() }
        val genders = filters.genders.ifEmpty { return emptyList() }
        val articleTypes = filters.articleTypes.ifEmpty { return emptyList() }

        // Sample to keep generation fast, but always keep boosted words in the pool.
        val nounPool = buildList {
            addAll(nounSource.filter { it.lemma.lowercase() in boostNounLemmas }.take(40))
            addAll(nounSource.filter { it.lemma.lowercase() !in boostNounLemmas }.shuffled(random).take(120))
        }
        val adjPool = buildList {
            addAll(usableAdjectives.filter { it.lemma.lowercase() in boostAdjectiveLemmas }.take(40))
            addAll(usableAdjectives.filter { it.lemma.lowercase() !in boostAdjectiveLemmas }.shuffled(random).take(80))
        }

        for (case in cases) {
            val caseTemplates = templates.filter { it.case == case }
            for (number in numbers) {
                val numberTemplates = caseTemplates.filter { it.number == null || it.number == number }
                for (articleType in articleTypes) {
                    val genderOptions = if (number == Number.PLURAL) listOf(Gender.MASCULINE) else genders.toList()
                    for (gender in genderOptions) {
                        // For plural, gender is irrelevant for ending but noun has inherent gender; we still pick nouns of any gender.
                        val nounCandidates = nounPool.filter { n ->
                            if (number == Number.PLURAL) n.plural?.isNotBlank() == true
                            else n.gender == gender
                        }
                        for (template in numberTemplates) {
                            val matchingNouns = nounCandidates.filter { n ->
                                template.compatibleNounCategories.isEmpty() || n.category in template.compatibleNounCategories
                            }.take(10)
                            for (noun in matchingNouns) {
                                val matchingAdjs = adjPool.filter { a ->
                                    val fitsTemplate = template.compatibleAdjCategories.isEmpty() || a.categories.any { it in template.compatibleAdjCategories }
                                    val fitsNoun = a.categories.isEmpty() || noun.category in a.categories
                                    fitsTemplate && fitsNoun
                                }.take(6)
                                for (adj in matchingAdjs) {
                                    val ex = buildExercise(case, noun, adj, number, articleType, template)
                                    if (ex != null) result += ex
                                    if (result.size >= 250) return result
                                }
                            }
                        }
                    }
                }
            }
        }
        return result
    }

    private fun buildExercise(
        case: Case,
        noun: Noun,
        adjective: Adjective,
        number: Number,
        articleType: ArticleType,
        template: SentenceTemplate
    ): Exercise? {
        if (number == Number.PLURAL && noun.plural.isNullOrBlank()) return null
        // For singular, noun gender must match selected gender context; caller ensured.
        val gender = noun.gender

        val indefiniteBase = if (articleType == ArticleType.INDEFINITE) {
            if (number == Number.PLURAL) listOf("kein", "mein", "dein", "unser").random(random) else listOf("ein", "kein", "mein", "dein").random(random)
        } else "kein"

        val article = ArticleEngine.makeArticleWord(case, gender, number, articleType, indefiniteBase)
        val adjBase = adjective.irregularStem ?: adjective.baseForm
        val correct = AdjectiveEndingEngine.decline(adjBase, case, gender, number, articleType)
        if (correct.isBlank()) return null

        val nounForm = NounFormEngine.nounForm(noun, case, number)
        val articleText = article.text
        val nounPhrase = buildNounPhrase(articleText, "___ (${adjective.lemma})", nounForm)
        val fullNounPhrase = buildNounPhrase(articleText, correct, nounForm)

        val sentence = template.pattern.replace("{NP}", nounPhrase)
        val answerSentence = template.pattern.replace("{NP}", fullNounPhrase)
        val translation = template.translationRu
            .replace("{ADJ}", RussianAgreement.agreeAdjective(adjective.translationRu, noun.translationRu, number))
            .replace("{NOUN}", RussianAgreement.pluralizeNoun(noun.translationRu, number))

        val rule = buildRule(case, gender, number, articleType, article)

        val accepted = mutableSetOf(correct, correct.lowercase())
        // also accept capitalized first letter? no, inside sentence it's lowercase usually; but validator is case-insensitive.

        val options = buildOptions(adjBase, case, gender, number, articleType, correct)

        return Exercise(
            id = UUID.randomUUID().toString(),
            case = case,
            gender = gender,
            number = number,
            articleType = articleType,
            article = article,
            adjectiveLemma = adjective.lemma,
            adjectiveBase = adjBase,
            nounLemma = noun.lemma,
            nounDisplay = nounForm,
            nounTranslationRu = noun.translationRu,
            sentenceTemplate = template.pattern,
            sentence = sentence,
            correctAnswer = correct,
            acceptedAnswers = accepted,
            ruleRu = rule,
            translationRu = translation,
            options = options
        )
    }

    private fun buildNounPhrase(article: String, adj: String, noun: String): String {
        return if (article.isBlank()) "$adj $noun" else "$article $adj $noun"
    }

    private fun buildRule(case: Case, gender: Gender, number: Number, articleType: ArticleType, article: ArticleWord): String {
        val num = if (number == Number.SINGULAR) "ед. ч." else "мн. ч."
        val genderRu = when (gender) {
            Gender.MASCULINE -> "мужской род"
            Gender.FEMININE -> "женский род"
            Gender.NEUTER -> "средний род"
        }
        val g = if (number == Number.SINGULAR) ", $genderRu" else ""
        val art = when (articleType) {
            ArticleType.DEFINITE -> "определённый артикль"
            ArticleType.INDEFINITE -> article.labelRu
            ArticleType.NONE -> "без артикля"
        }
        val ending = AdjectiveEndingEngine.ending(case, gender, number, articleType)
        return "${case.labelRu} (${case.labelDe}), $num$g, $art → окончание -$ending."
    }

    private fun buildOptions(base: String, case: Case, gender: Gender, number: Number, articleType: ArticleType, correct: String): List<String> {
        val endings = listOf("e", "en", "er", "es", "em")
        val opts = endings.map { AdjectiveEndingEngine.declineWithEnding(base, it) }.distinct().shuffled(random).toMutableList()
        if (correct !in opts) opts[0] = correct
        return opts.shuffled(random).take(4).let { list ->
            if (correct in list) list else (list.take(3) + correct).shuffled(random)
        }
    }

    private fun Exercise.key(): String = "$case|$gender|$number|$articleType|$adjectiveLemma|$nounLemma|$sentenceTemplate"

    companion object {
        fun defaultTemplates(): List<SentenceTemplate> = listOf(
            // NOMINATIVE (10+)
            SentenceTemplate(Case.NOMINATIVE, "Hier ist {NP}.", "Здесь {ADJ} {NOUN}.", setOf("person","object","place","food","animal"), number = Number.SINGULAR),
            SentenceTemplate(Case.NOMINATIVE, "{NP} ist sehr wichtig.", "{ADJ} {NOUN} очень важен/важна/важно.", setOf("person","object","place","idea"), number = Number.SINGULAR),
            SentenceTemplate(Case.NOMINATIVE, "Das ist {NP}.", "Это {ADJ} {NOUN}.", setOf("person","object","food","animal","place"), number = Number.SINGULAR),
            SentenceTemplate(Case.NOMINATIVE, "{NP} steht dort.", "{ADJ} {NOUN} стоит там.", setOf("object","furniture","place")),
            SentenceTemplate(Case.NOMINATIVE, "{NP} liegt auf dem Tisch.", "{ADJ} {NOUN} лежит на столе.", setOf("object","food"), number = Number.SINGULAR),
            SentenceTemplate(Case.NOMINATIVE, "{NP} kommt heute.", "{ADJ} {NOUN} приходит сегодня.", setOf("person"), number = Number.SINGULAR),
            SentenceTemplate(Case.NOMINATIVE, "{NP} gefällt mir.", "{ADJ} {NOUN} мне нравится.", setOf("object","place","food","person")),
            SentenceTemplate(Case.NOMINATIVE, "{NP} kostet viel.", "{ADJ} {NOUN} стоит дорого.", setOf("object","food","place"), number = Number.SINGULAR),
            SentenceTemplate(Case.NOMINATIVE, "{NP} sind hier.", "{ADJ} {NOUN} здесь.", setOf("person","object","food","animal","place"), number = Number.PLURAL),
            SentenceTemplate(Case.NOMINATIVE, "{NP} bleiben zu Hause.", "{ADJ} {NOUN} остаются дома.", setOf("person","animal"), number = Number.PLURAL),
            SentenceTemplate(Case.NOMINATIVE, "{NP} arbeiten zusammen.", "{ADJ} {NOUN} работают вместе.", setOf("person"), number = Number.PLURAL),
            SentenceTemplate(Case.NOMINATIVE, "Wo ist {NP}?", "Где {ADJ} {NOUN}?", setOf("person","object","place","animal"), number = Number.SINGULAR),

            // ACCUSATIVE (10+)
            SentenceTemplate(Case.ACCUSATIVE, "Ich sehe {NP}.", "Я вижу {ADJ} {NOUN}.", setOf("person","object","place","animal","food")),
            SentenceTemplate(Case.ACCUSATIVE, "Wir kaufen {NP}.", "Мы покупаем {ADJ} {NOUN}.", setOf("object","food")),
            SentenceTemplate(Case.ACCUSATIVE, "Er hat {NP}.", "У него есть {ADJ} {NOUN}.", setOf("object","person","animal","place"), number = Number.SINGULAR),
            SentenceTemplate(Case.ACCUSATIVE, "Sie sucht {NP}.", "Она ищет {ADJ} {NOUN}.", setOf("person","object","place")),
            SentenceTemplate(Case.ACCUSATIVE, "Ich finde {NP} gut.", "Мне нравится {ADJ} {NOUN}.", setOf("object","place","food","person","idea")),
            SentenceTemplate(Case.ACCUSATIVE, "Wir brauchen {NP}.", "Нам нужен/нужна/нужно {ADJ} {NOUN}.", setOf("object","person","food","place")),
            SentenceTemplate(Case.ACCUSATIVE, "Er liebt {NP}.", "Он любит {ADJ} {NOUN}.", setOf("person","animal","food","place")),
            SentenceTemplate(Case.ACCUSATIVE, "Ich nehme {NP}.", "Я беру {ADJ} {NOUN}.", setOf("object","food")),
            SentenceTemplate(Case.ACCUSATIVE, "Sie besucht {NP}.", "Она навещает/посещает {ADJ} {NOUN}.", setOf("person","place")),
            SentenceTemplate(Case.ACCUSATIVE, "Wir hören {NP}.", "Мы слышим {ADJ} {NOUN}.", setOf("person","animal","object")),
            SentenceTemplate(Case.ACCUSATIVE, "Ich kenne {NP}.", "Я знаю {ADJ} {NOUN}.", setOf("person","place","object")),
            SentenceTemplate(Case.ACCUSATIVE, "Er öffnet {NP}.", "Он открывает {ADJ} {NOUN}.", setOf("object","place"), number = Number.SINGULAR),

            // DATIVE (10+)
            SentenceTemplate(Case.DATIVE, "Ich helfe {NP}.", "Я помогаю {ADJ} {NOUN}.", setOf("person","animal")),
            SentenceTemplate(Case.DATIVE, "Wir sprechen mit {NP}.", "Мы говорим с {ADJ} {NOUN}.", setOf("person")),
            SentenceTemplate(Case.DATIVE, "Er dankt {NP}.", "Он благодарит {ADJ} {NOUN}.", setOf("person")),
            SentenceTemplate(Case.DATIVE, "Sie geht zu {NP}.", "Она идёт к {ADJ} {NOUN}.", setOf("person","place"), number = Number.SINGULAR),
            SentenceTemplate(Case.DATIVE, "Das gehört {NP}.", "Это принадлежит {ADJ} {NOUN}.", setOf("person")),
            SentenceTemplate(Case.DATIVE, "Wir fahren mit {NP}.", "Мы едем с/на {ADJ} {NOUN}.", setOf("person","object")),
            SentenceTemplate(Case.DATIVE, "Ich komme aus {NP}.", "Я из {ADJ} {NOUN}.", setOf("place"), number = Number.SINGULAR),
            SentenceTemplate(Case.DATIVE, "Er wohnt in {NP}.", "Он живёт в {ADJ} {NOUN}.", setOf("place"), number = Number.SINGULAR),
            SentenceTemplate(Case.DATIVE, "Sie sitzt neben {NP}.", "Она сидит рядом с {ADJ} {NOUN}.", setOf("person","object")),
            SentenceTemplate(Case.DATIVE, "Wir sprechen von {NP}.", "Мы говорим о {ADJ} {NOUN}.", setOf("person","object","place","idea")),
            SentenceTemplate(Case.DATIVE, "Ich bin mit {NP} zufrieden.", "Я доволен {ADJ} {NOUN}.", setOf("person","object","place")),
            SentenceTemplate(Case.DATIVE, "Die Kinder spielen mit {NP}.", "Дети играют с {ADJ} {NOUN}.", setOf("person","animal","object")),

            // GENITIVE (10+)
            SentenceTemplate(Case.GENITIVE, "Das ist das Haus {NP}.", "Это дом {ADJ} {NOUN}.", setOf("person"), number = Number.SINGULAR),
            SentenceTemplate(Case.GENITIVE, "Die Farbe {NP} ist schön.", "Цвет {ADJ} {NOUN} красивый.", setOf("object","animal","place"), number = Number.SINGULAR),
            SentenceTemplate(Case.GENITIVE, "Der Name {NP} ist bekannt.", "Имя {ADJ} {NOUN} известно.", setOf("person","place"), number = Number.SINGULAR),
            SentenceTemplate(Case.GENITIVE, "Wegen {NP} bleiben wir hier.", "Из-за {ADJ} {NOUN} мы остаёмся здесь.", setOf("person","object","place","idea")),
            SentenceTemplate(Case.GENITIVE, "Trotz {NP} geht er spazieren.", "Несмотря на {ADJ} {NOUN}, он идёт гулять.", setOf("object","place","idea"), number = Number.SINGULAR),
            SentenceTemplate(Case.GENITIVE, "Während {NP} schlafen die Kinder.", "Во время {ADJ} {NOUN} дети спят.", setOf("object","idea"), number = Number.SINGULAR),
            SentenceTemplate(Case.GENITIVE, "Die Tür {NP} ist offen.", "Дверь {ADJ} {NOUN} открыта.", setOf("place","object"), number = Number.SINGULAR),
            SentenceTemplate(Case.GENITIVE, "Die Meinung {NP} ist wichtig.", "Мнение {ADJ} {NOUN} важно.", setOf("person"), number = Number.SINGULAR),
            SentenceTemplate(Case.GENITIVE, "Die Arbeit {NP} ist schwer.", "Работа {ADJ} {NOUN} тяжёлая.", setOf("person"), number = Number.SINGULAR),
            SentenceTemplate(Case.GENITIVE, "Die Qualität {NP} ist hoch.", "Качество {ADJ} {NOUN} высокое.", setOf("object","food"), number = Number.SINGULAR),
            SentenceTemplate(Case.GENITIVE, "Die Freunde {NP} kommen morgen.", "Друзья {ADJ} {NOUN} придут завтра.", setOf("person"), number = Number.PLURAL),
            SentenceTemplate(Case.GENITIVE, "Die Geschichten {NP} sind interessant.", "Истории {ADJ} {NOUN} интересные.", setOf("person"), number = Number.PLURAL),
        )
    }
}
