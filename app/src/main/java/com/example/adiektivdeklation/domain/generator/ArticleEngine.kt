package com.example.adiektivdeklation.domain.generator

import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.ArticleWord
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number

object ArticleEngine {

    private val possessives = listOf("mein", "dein", "sein", "ihr", "unser", "euer")

    fun definiteArticle(case: Case, gender: Gender, number: Number): String = when (number) {
        Number.PLURAL -> when (case) {
            Case.NOMINATIVE -> "die"
            Case.ACCUSATIVE -> "die"
            Case.DATIVE -> "den"
            Case.GENITIVE -> "der"
        }
        Number.SINGULAR -> when (case) {
            Case.NOMINATIVE -> when (gender) {
                Gender.MASCULINE -> "der"
                Gender.FEMININE -> "die"
                Gender.NEUTER -> "das"
            }
            Case.ACCUSATIVE -> when (gender) {
                Gender.MASCULINE -> "den"
                Gender.FEMININE -> "die"
                Gender.NEUTER -> "das"
            }
            Case.DATIVE -> when (gender) {
                Gender.MASCULINE -> "dem"
                Gender.FEMININE -> "der"
                Gender.NEUTER -> "dem"
            }
            Case.GENITIVE -> when (gender) {
                Gender.MASCULINE -> "des"
                Gender.FEMININE -> "der"
                Gender.NEUTER -> "des"
            }
        }
    }

    /**
     * For INDEFINITE type:
     * - Singular: ein-forms OR kein/possessive (mixed declension)
     * - Plural: kein/possessive ONLY (ein has no plural)
     */
    fun indefiniteOrPossessiveArticle(
        case: Case,
        gender: Gender,
        number: Number,
        base: String = "ein" // "ein", "kein", or possessive like "mein"
    ): String {
        if (number == Number.PLURAL) {
            val b = if (base == "ein") "kein" else base
            return declineEinWord(b, case, Gender.MASCULINE, Number.PLURAL)
        }
        return declineEinWord(base, case, gender, Number.SINGULAR)
    }

    fun declineEinWord(base: String, case: Case, gender: Gender, number: Number): String {
        // base: ein, kein, mein, dein, sein, ihr, unser, euer
        val stem = einStem(base)
        val ending = when (number) {
            Number.PLURAL -> when (case) {
                Case.NOMINATIVE -> "e"
                Case.ACCUSATIVE -> "e"
                Case.DATIVE -> "en"
                Case.GENITIVE -> "er"
            }
            Number.SINGULAR -> when (case) {
                Case.NOMINATIVE -> when (gender) {
                    Gender.MASCULINE -> "" // ein/mein
                    Gender.FEMININE -> "e"
                    Gender.NEUTER -> "" // ein/mein
                }
                Case.ACCUSATIVE -> when (gender) {
                    Gender.MASCULINE -> "en"
                    Gender.FEMININE -> "e"
                    Gender.NEUTER -> ""
                }
                Case.DATIVE -> when (gender) {
                    Gender.MASCULINE -> "em"
                    Gender.FEMININE -> "er"
                    Gender.NEUTER -> "em"
                }
                Case.GENITIVE -> when (gender) {
                    Gender.MASCULINE -> "es"
                    Gender.FEMININE -> "er"
                    Gender.NEUTER -> "es"
                }
            }
        }
        // "ein" has no ending in nominative m/n and accusative n; "euer" keeps its e when no ending is added.
        return if (ending.isEmpty()) base else stem + ending
    }

    private fun einStem(base: String): String = when (base) {
        "euer" -> "eur" // euer -> eure/eurem/euren/eurer/eures (drop e before r when ending added)
        else -> base
    }

    fun makeArticleWord(
        case: Case,
        gender: Gender,
        number: Number,
        articleType: ArticleType,
        indefiniteBase: String = "kein" // used for INDEFINITE; "ein" allowed only singular
    ): ArticleWord {
        return when (articleType) {
            ArticleType.DEFINITE -> ArticleWord(
                text = definiteArticle(case, gender, number),
                labelRu = "определённый артикль"
            )
            ArticleType.INDEFINITE -> {
                val base = if (number == Number.PLURAL) {
                    if (indefiniteBase == "ein") "kein" else indefiniteBase
                } else indefiniteBase
                val text = indefiniteOrPossessiveArticle(case, gender, number, base)
                val label = when (base) {
                    "ein" -> "неопределённый артикль ein"
                    "kein" -> "отрицание kein"
                    else -> "притяжательное местоимение $base"
                }
                ArticleWord(text = text, labelRu = label)
            }
            ArticleType.NONE -> ArticleWord(text = "", labelRu = "без артикля")
        }
    }

    fun randomIndefiniteBase(number: Number, seedIndex: Int): String {
        val options = if (number == Number.PLURAL) {
            listOf("kein", "mein", "dein", "sein", "unser")
        } else {
            listOf("ein", "kein", "mein", "dein", "unser")
        }
        return options[seedIndex.mod(options.size)]
    }
}
