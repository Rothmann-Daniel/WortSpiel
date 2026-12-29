package com.example.adiektivdeklation.domain.generator

import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Number

object NounFormEngine {

    /**
     * Returns the noun form to display in the exercise context.
     * - Nominative/Accusative singular: lemma
     * - Dative plural: plural form + "n" if needed (or already ends with n/s)
     * - Genitive singular masculine/neuter: uses noun.genitive if provided (full form like "des Tages")
     *   but the article is already rendered separately in our template, so we return the noun's genitive noun part.
     * - Weak masculine nouns: add -(e)n in Akk/Dat/Gen singular (and plural follows plural form)
     */
    fun nounForm(noun: Noun, case: Case, number: Number): String {
        return when (number) {
            Number.SINGULAR -> singularForm(noun, case)
            Number.PLURAL -> pluralForm(noun, case)
        }
    }

    private fun singularForm(noun: Noun, case: Case): String {
        if (noun.weak) {
            return when (case) {
                Case.NOMINATIVE -> noun.lemma
                Case.ACCUSATIVE, Case.DATIVE, Case.GENITIVE -> weakForm(noun.lemma)
            }
        }
        return when (case) {
            Case.GENITIVE -> genitiveSingularNoun(noun)
            else -> noun.lemma
        }
    }

    private fun pluralForm(noun: Noun, case: Case): String {
        val plural = noun.plural?.takeIf { it.isNotBlank() } ?: pluralFallback(noun.lemma)
        return when (case) {
            Case.DATIVE -> dativePlural(plural)
            else -> plural
        }
    }

    fun genitiveSingularNoun(noun: Noun): String {
        // If genitive field stores full "des Tages", extract noun part.
        val g = noun.genitive?.trim().orEmpty()
        if (g.isNotEmpty()) {
            // If it starts with des/der, strip the article
            val parts = g.split(" ", limit = 2)
            if (parts.size == 2 && parts[0].lowercase() in setOf("des", "der")) return parts[1]
            return g
        }
        // Fallback: no change (better to be explicit in data; this avoids wrong guesses)
        return noun.lemma
    }

    fun weakForm(lemma: String): String {
        val l = lemma.trim()
        return when (l) {
            "Herr" -> "Herrn"
            "Bär" -> "Bären"
            "Name" -> "Namen"
            "Bauer" -> "Bauern"
            else -> weakFormByRule(l)
        }
    }

    private fun weakFormByRule(l: String): String {
        return when {
            l.endsWith("e") -> l + "n" // der Junge -> den Jungen
            l.endsWith("ent") || l.endsWith("ant") || l.endsWith("ist") || l.endsWith("at") ||
                l.endsWith("graph") || l.endsWith("nom") || l.endsWith("soph") || l.endsWith("arch") -> l + "en"
            l.endsWith("r") || l.endsWith("el") -> l + "n" // der Nachbar -> den Nachbarn? actually Nachbarn
            else -> l + "en"
        }
    }

    fun dativePlural(plural: String): String {
        val p = plural.trim()
        return when {
            p.endsWith("n") || p.endsWith("s") -> p
            else -> p + "n" // Kinder -> Kindern, Tage -> Tagen
        }
    }

    fun pluralFallback(lemma: String): String {
        // Should not be used for real data; fallback only.
        return lemma + "e"
    }
}
