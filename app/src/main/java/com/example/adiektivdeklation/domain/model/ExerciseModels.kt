package com.example.adiektivdeklation.domain.model

data class DeclensionFilters(
    val cases: Set<Case> = setOf(Case.NOMINATIVE, Case.ACCUSATIVE, Case.DATIVE, Case.GENITIVE),
    val articleTypes: Set<ArticleType> = setOf(ArticleType.DEFINITE, ArticleType.INDEFINITE, ArticleType.NONE),
    val numbers: Set<Number> = setOf(Number.SINGULAR, Number.PLURAL),
    val genders: Set<Gender> = setOf(Gender.MASCULINE, Gender.FEMININE, Gender.NEUTER),
    val answerMode: AnswerMode = AnswerMode.INPUT
) : java.io.Serializable {
    fun isValid(): Boolean = cases.isNotEmpty() && articleTypes.isNotEmpty() && numbers.isNotEmpty() && genders.isNotEmpty()

    /** Returns true if this filter combination can produce at least one exercise. */
    fun hasPossibleCombination(): Boolean {
        if (!isValid()) return false
        // Any case is possible. Check number/article constraints.
        val singularPossible = Number.SINGULAR in numbers
        val pluralPossible = Number.PLURAL in numbers && articleTypes.any { it != ArticleType.INDEFINITE /* ein */ || true }
        // INDEFINITE is allowed in plural only as kein/mein - but article type alone doesn't encode that;
        // generator will use kein/mein for plural+INDEFINITE. So plural is always possible if selected.
        return singularPossible || pluralPossible
    }
}

data class ArticleWord(
    val text: String, // e.g. "dem", "einem", "kein", "meine", "" for none
    val labelRu: String // explanation like "определённый артикль"
) : java.io.Serializable

data class Exercise(
    val id: String,
    val case: Case,
    val gender: Gender,
    val number: Number,
    val articleType: ArticleType,
    val article: ArticleWord,
    val adjectiveLemma: String,
    val adjectiveBase: String,
    val nounLemma: String,
    val nounDisplay: String, // the form shown after adjective (may change in dative plural / weak n-decl)
    val nounTranslationRu: String,
    val sentenceTemplate: String, // contains ___ placeholder and {ARTICLE} {ADJ} {NOUN}
    val sentence: String, // rendered with blank
    val correctAnswer: String,
    val acceptedAnswers: Set<String>,
    val ruleRu: String,
    val translationRu: String,
    val options: List<String> = emptyList()
) : java.io.Serializable

data class AnswerResult(
    val isCorrect: Boolean,
    val isDontKnow: Boolean = false,
    val userAnswer: String,
    val correctAnswer: String,
    val acceptedAnswers: Set<String>,
    val ruleRu: String,
    val translationRu: String,
    val usedUmlautFallback: Boolean = false,
    val umlautHint: String? = null
) : java.io.Serializable

data class ExerciseStat(
    val id: Long = 0,
    val timestamp: Long,
    val case: Case,
    val gender: Gender,
    val number: Number,
    val articleType: ArticleType,
    val adjectiveLemma: String,
    val nounLemma: String,
    val prompt: String,
    val correctAnswer: String,
    val userAnswer: String?,
    val isCorrect: Boolean,
    val isDontKnow: Boolean
)
