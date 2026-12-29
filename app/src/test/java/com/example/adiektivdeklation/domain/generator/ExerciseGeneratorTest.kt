package com.example.adiektivdeklation.domain.generator

import com.example.adiektivdeklation.domain.model.AnswerMode
import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.DeclensionFilters
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number
import com.example.adiektivdeklation.domain.validator.AnswerValidator
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

@Serializable data class TestNoun(val lemma: String, val gender: String, val plural: String?, val genitive: String?, val weak: Boolean, val category: String, val level: String, val translationRu: String)
@Serializable data class TestAdj(val lemma: String, val translationRu: String, val baseForm: String, val irregularStem: String? = null, val undeclinable: Boolean = false, val categories: List<String> = emptyList(), val level: String = "A1")
@Serializable data class TestVerb(
    val infinitive: String, val translationRu: String, val praesens3: String, val perfekt: String,
    val praeteritum: String, val auxiliary: String, val separablePrefix: String? = null,
    val reflexive: Boolean = false, val government: String? = null, val level: String = "A1"
)

class ExerciseGeneratorTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val nouns by lazy {
        val text = File("src/main/assets/seed/nouns.json").readText()
        json.decodeFromString<List<TestNoun>>(text).map {
            com.example.adiektivdeklation.domain.model.Noun(
                lemma = it.lemma, gender = Gender.valueOf(it.gender), plural = it.plural, genitive = it.genitive,
                weak = it.weak, category = it.category, level = it.level, translationRu = it.translationRu
            )
        }
    }
    private val adjectives by lazy {
        val text = File("src/main/assets/seed/adjectives.json").readText()
        json.decodeFromString<List<TestAdj>>(text).map {
            com.example.adiektivdeklation.domain.model.Adjective(
                lemma = it.lemma, translationRu = it.translationRu, baseForm = it.baseForm,
                irregularStem = it.irregularStem, undeclinable = it.undeclinable, categories = it.categories, level = it.level
            )
        }
    }

    @Test
    fun `shipped dictionary meets volume targets and is internally consistent`() {
        assertTrue("nouns ${nouns.size} outside 500..800", nouns.size in 500..800)
        val verbs = json.decodeFromString<List<TestVerb>>(File("src/main/assets/seed/verbs.json").readText())
        assertTrue("verbs ${verbs.size} below 2000", verbs.size >= 2000)
        assertTrue("all verbs have three forms and auxiliary", verbs.all {
            it.praesens3.isNotBlank() && it.perfekt.isNotBlank() && it.praeteritum.isNotBlank() &&
                it.auxiliary in setOf("haben", "sein", "haben/sein")
        })
        assertTrue("adjectives below 150", adjectives.size >= 150)
        assertTrue("all adjectives have semantic categories", adjectives.all { it.categories.isNotEmpty() })
        assertTrue("all masculine and neuter nouns have genitive", nouns.all {
            it.gender == Gender.FEMININE || !it.genitive.isNullOrBlank()
        })
        assertTrue("all nouns have translation", nouns.all { it.translationRu.isNotBlank() })
        assertTrue("all adjectives have translation", adjectives.all { it.translationRu.isNotBlank() })
    }

    @Test
    fun `at least 10 templates for every case`() {
        Case.entries.forEach { c ->
            val count = ExerciseGenerator.defaultTemplates().count { it.case == c }
            assertTrue("case $c has $count templates", count >= 10)
        }
    }

    @Test
    fun `generate 200 sentences all grammatically consistent by reference table`() {
        val filters = DeclensionFilters(answerMode = AnswerMode.INPUT)
        val gen = ExerciseGenerator(nouns, adjectives, Random(42))
        val seen = mutableSetOf<String>()
        var count = 0
        var attempts = 0
        while (count < 200 && attempts < 2000) {
            attempts++
            val ex = gen.generate(filters, avoidKey = seen.lastOrNull()) ?: continue
            val key = "${ex.case}|${ex.gender}|${ex.number}|${ex.articleType}|${ex.adjectiveLemma}|${ex.nounLemma}|${ex.sentenceTemplate}"
            if (!seen.add(key)) continue
            count++
            val expectedEnding = AdjectiveEndingEngine.ending(ex.case, ex.gender, ex.number, ex.articleType)
            assertEquals("${ex.sentence} -> ${ex.correctAnswer}",
                AdjectiveEndingEngine.declineWithEnding(ex.adjectiveBase, expectedEnding), ex.correctAnswer)
            assertTrue("answer must be accepted by validator", AnswerValidator.validate(ex.correctAnswer, ex.acceptedAnswers, ex.correctAnswer).isCorrect)
            assertTrue("blank present", ex.sentence.contains("___"))
            assertFalse("no ein in plural", ex.number == Number.PLURAL && ex.article.text.lowercase().startsWith("ein"))
            assertTrue("translation not empty", ex.translationRu.isNotBlank())
            assertTrue("rule not empty", ex.ruleRu.isNotBlank())
            assertTrue("noun not blank", ex.nounDisplay.isNotBlank())
            val tpl = ExerciseGenerator.defaultTemplates().first { it.case == ex.case && it.pattern == ex.sentenceTemplate }
            val noun = nouns.first { it.lemma == ex.nounLemma }
            val adj = adjectives.first { it.lemma == ex.adjectiveLemma }
            assertTrue("semantic noun category ${noun.category} for ${ex.sentence}",
                tpl.compatibleNounCategories.isEmpty() || noun.category in tpl.compatibleNounCategories)
            assertTrue("semantic adjective-noun compatibility: ${adj.lemma} + ${noun.lemma}",
                adj.categories.isEmpty() || noun.category in adj.categories)
        }
        assertEquals(200, count)
    }

    @Test
    fun `no impossible filter combination returns null or valid card`() {
        val cases = listOf(Case.NOMINATIVE, Case.ACCUSATIVE, Case.DATIVE, Case.GENITIVE)
        val articles = listOf(ArticleType.DEFINITE, ArticleType.INDEFINITE, ArticleType.NONE)
        val numbers = listOf(Number.SINGULAR, Number.PLURAL)
        val genders = listOf(Gender.MASCULINE, Gender.FEMININE, Gender.NEUTER)
        val gen = ExerciseGenerator(nouns, adjectives, Random(7))
        for (c in cases) for (a in articles) for (n in numbers) for (g in genders) {
            val f = DeclensionFilters(setOf(c), setOf(a), setOf(n), setOf(g))
            val ex = gen.generate(f)
            assertNotNull("empty for $c $a $n $g", ex)
            assertEquals(c, ex!!.case)
            assertEquals(a, ex.articleType)
            assertEquals(n, ex.number)
            if (n == Number.SINGULAR) assertEquals(g, ex.gender)
            assertFalse("ein in plural: ${ex.sentence}", n == Number.PLURAL && ex.article.text.lowercase().startsWith("ein"))
        }
    }

    @Test
    fun `filters never allow empty selection`() {
        val f = DeclensionFilters()
        assertFalse(f.copy(cases = emptySet()).hasPossibleCombination())
        assertFalse(f.copy(articleTypes = emptySet()).hasPossibleCombination())
        assertFalse(f.copy(numbers = emptySet()).hasPossibleCombination())
        assertFalse(f.copy(genders = emptySet()).hasPossibleCombination())
        assertTrue(f.hasPossibleCombination())
    }

    @Test
    fun `next card generation is well under 300 ms with full dictionary`() {
        val gen = ExerciseGenerator(nouns, adjectives, Random(11))
        val filters = DeclensionFilters()
        // warm-up
        gen.generate(filters)
        val start = System.nanoTime()
        repeat(20) { assertNotNull(gen.generate(filters)) }
        val avgMs = (System.nanoTime() - start) / 1_000_000.0 / 20
        assertTrue("average generation time $avgMs ms exceeds 300 ms", avgMs < 300)
    }
}
