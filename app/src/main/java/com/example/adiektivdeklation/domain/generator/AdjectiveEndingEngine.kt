package com.example.adiektivdeklation.domain.generator

import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number

/**
 * Source of truth for adjective endings.
 * Table (m / f / n / Plural):
 * Nominativ: der e/e/e/en | ein er/e/es/en | none er/e/es/e
 * Akkusativ: der en/e/e/en | ein en/e/es/en | none en/e/es/e
 * Dativ:     der en/en/en/en | ein en/en/en/en | none em/er/em/en
 * Genitiv:   der en/en/en/en | ein en/en/en/en | none en/er/en/er
 */
object AdjectiveEndingEngine {

    fun ending(
        case: Case,
        gender: Gender,
        number: Number,
        articleType: ArticleType
    ): String {
        return when (number) {
            Number.PLURAL -> pluralEnding(case, articleType)
            Number.SINGULAR -> singularEnding(case, gender, articleType)
        }
    }

    private fun singularEnding(case: Case, gender: Gender, articleType: ArticleType): String {
        return when (articleType) {
            ArticleType.DEFINITE -> when (case) {
                Case.NOMINATIVE -> when (gender) {
                    Gender.MASCULINE -> "e"
                    Gender.FEMININE -> "e"
                    Gender.NEUTER -> "e"
                }
                Case.ACCUSATIVE -> when (gender) {
                    Gender.MASCULINE -> "en"
                    Gender.FEMININE -> "e"
                    Gender.NEUTER -> "e"
                }
                Case.DATIVE -> "en"
                Case.GENITIVE -> "en"
            }

            ArticleType.INDEFINITE -> when (case) {
                Case.NOMINATIVE -> when (gender) {
                    Gender.MASCULINE -> "er"
                    Gender.FEMININE -> "e"
                    Gender.NEUTER -> "es"
                }
                Case.ACCUSATIVE -> when (gender) {
                    Gender.MASCULINE -> "en"
                    Gender.FEMININE -> "e"
                    Gender.NEUTER -> "es"
                }
                Case.DATIVE -> "en"
                Case.GENITIVE -> "en"
            }

            ArticleType.NONE -> when (case) {
                Case.NOMINATIVE -> when (gender) {
                    Gender.MASCULINE -> "er"
                    Gender.FEMININE -> "e"
                    Gender.NEUTER -> "es"
                }
                Case.ACCUSATIVE -> when (gender) {
                    Gender.MASCULINE -> "en"
                    Gender.FEMININE -> "e"
                    Gender.NEUTER -> "es"
                }
                Case.DATIVE -> when (gender) {
                    Gender.MASCULINE -> "em"
                    Gender.FEMININE -> "er"
                    Gender.NEUTER -> "em"
                }
                Case.GENITIVE -> when (gender) {
                    Gender.MASCULINE -> "en"
                    Gender.FEMININE -> "er"
                    Gender.NEUTER -> "en"
                }
            }
        }
    }

    private fun pluralEnding(case: Case, articleType: ArticleType): String {
        return when (articleType) {
            ArticleType.DEFINITE -> when (case) {
                Case.NOMINATIVE -> "en"
                Case.ACCUSATIVE -> "en"
                Case.DATIVE -> "en"
                Case.GENITIVE -> "en"
            }
            ArticleType.INDEFINITE -> when (case) {
                // Plural with ein does not exist; generator uses kein/mein (mixed) -> same as mixed plural
                Case.NOMINATIVE -> "en"
                Case.ACCUSATIVE -> "en"
                Case.DATIVE -> "en"
                Case.GENITIVE -> "en"
            }
            ArticleType.NONE -> when (case) {
                Case.NOMINATIVE -> "e"
                Case.ACCUSATIVE -> "e"
                Case.DATIVE -> "en"
                Case.GENITIVE -> "er"
            }
        }
    }

    /**
     * Computes the declined adjective form from its lemma/base.
     * Handles special cases:
     * - hoch -> hoh + ending
     * - adjectives ending in -el: dunkel -> dunkl- + ending? Standard: dunkle/dunkler/dunkles...
     *   The e before l is dropped when ending is added (dunkel + e => dunkle).
     * - adjectives ending in -er (after consonant/diphthong like teuer, sauer): teuer -> teure
     *   (drop the e before r when ending added).
     * - undeclinable adjectives return lemma as-is.
     */
    fun decline(lemma: String, case: Case, gender: Gender, number: Number, articleType: ArticleType): String {
        val ending = ending(case, gender, number, articleType)
        return declineWithEnding(lemma, ending)
    }

    fun declineWithEnding(lemma: String, ending: String): String {
        val normalized = lemma.trim()
        if (normalized.isEmpty()) return normalized
        if (isUndeclinable(normalized)) return normalized

        val stem = stemForDeclension(normalized)
        return stem + ending
    }

    fun stemForDeclension(lemma: String): String {
        val l = lemma.trim()
        return when {
            l == "hoch" -> "hoh"
            l.endsWith("el") && l.length > 2 -> l.dropLast(2) + "l" // dunkel -> dunkl
            l.endsWith("er") && shouldDropEBeforeEr(l) -> l.dropLast(2) + "r" // teuer -> teur, sauer -> saur
            else -> l
        }
    }

    private fun shouldDropEBeforeEr(lemma: String): Boolean {
        // For adjectives ending in -er with a preceding diphthong (eu/au), the e before r is dropped:
        // teuer -> teur+e = teure, sauer -> saur+e = saure.
        // Also common: trocken -> trockn? (sometimes) but better be conservative.
        val lower = lemma.lowercase()
        // Only the standard adjectives from §3.4 drop the e before r.
        return lower in setOf("teuer", "sauer")
    }

    fun isUndeclinable(lemma: String): Boolean {
        val l = lemma.trim().lowercase()
        // Common undeclinable color/loan adjectives
        val fixed = setOf(
            "rosa", "lila", "prima", "super", "extra", "klasse", "orange", "beige",
            "türkis", "pink", "oliv", "weinrot", "hellblau", "dunkelblau", "kostenlos"
        )
        if (l in fixed) return true
        // adjectives ending in -a are often undeclinable (prima, rosa, lila, extra) but not all; keep safe.
        if (l.endsWith("a") && l.length <= 6) return true
        // Cities/colors as adjectives sometimes; be conservative
        return false
    }
}
