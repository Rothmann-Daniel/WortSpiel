package com.example.adiektivdeklation.domain.generator

import com.example.adiektivdeklation.domain.model.Number

/**
 * Best-effort agreement of Russian translations shown in exercise feedback.
 * All adjective translations in the shipped dictionary are masculine singular
 * single words (e.g. "прочный"), so they must agree with the noun's Russian
 * gender and number: "прочный яблоня" -> "прочная яблоня".
 *
 * Deliberately conservative: ambiguous multi-word phrases, annotations like
 * "(жен.)", and irregular masculine/neuter plurals are left untouched.
 */
object RussianAgreement {

    private enum class RuGender { MASCULINE, FEMININE, NEUTER }

    fun agreeAdjective(adjRu: String, nounRu: String, number: Number): String {
        val adj = adjRu.substringBefore('/').trim()
        if (adj.isEmpty() || ' ' in adj || '(' in adj) return adj
        if (!adj.endsWith("ый") && !adj.endsWith("ий") && !adj.endsWith("ой")) return adj

        val target = if (number == Number.PLURAL) {
            return when {
                adj.endsWith("ий") -> adj.dropLast(2) + "ие"
                adj.endsWith("ый") -> adj.dropLast(2) + "ые"
                else -> adj.dropLast(2) + "ые"
            }
        } else {
            genderOf(nounRu) ?: return adj
        }

        return when (target) {
            RuGender.MASCULINE -> adj
            RuGender.FEMININE -> adj.dropLast(2) + "ая"
            RuGender.NEUTER -> when {
                adj.endsWith("ий") -> adj.dropLast(2) + "ее"
                else -> adj.dropLast(2) + "ое"
            }
        }
    }

    /**
     * Pluralizes only the highly regular Russian feminine -а/-я nouns;
     * all other nouns are returned unchanged to avoid incorrect forms.
     */
    fun pluralizeNoun(nounRu: String, number: Number): String {
        if (number != Number.PLURAL) return nounRu
        val noun = singleWordNoun(nounRu) ?: return nounRu
        return when {
            noun.endsWith("а") -> {
                val stem = noun.dropLast(1)
                if (stem.lastOrNull() in setOf('г', 'к', 'х', 'ж', 'ч', 'ш', 'щ')) stem + "и" else stem + "ы"
            }
            noun.endsWith("я") && !noun.endsWith("мя") -> noun.dropLast(1) + "и"
            else -> nounRu
        }
    }

    private fun singleWordNoun(nounRu: String): String? {
        val n = nounRu.substringBefore('(').trim()
        if (n.isEmpty() || ' ' in n || '/' in n) return null
        return n
    }

    private fun genderOf(nounRu: String): RuGender? {
        if ('(' in nounRu) {
            return if (nounRu.contains("(жен.)")) RuGender.FEMININE else null
        }
        val noun = singleWordNoun(nounRu) ?: return null
        return when {
            noun.endsWith("мя") -> RuGender.NEUTER
            noun.endsWith("а") || noun.endsWith("я") -> RuGender.FEMININE
            noun.endsWith("о") || noun.endsWith("е") -> RuGender.NEUTER
            else -> RuGender.MASCULINE
        }
    }
}
