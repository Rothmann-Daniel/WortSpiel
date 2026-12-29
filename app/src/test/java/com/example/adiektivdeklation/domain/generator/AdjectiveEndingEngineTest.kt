package com.example.adiektivdeklation.domain.generator

import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Number
import org.junit.Assert.assertEquals
import org.junit.Test

class AdjectiveEndingEngineTest {

    @Test
    fun `full reference table all allowed cells`() {
        val genders = listOf(Gender.MASCULINE, Gender.FEMININE, Gender.NEUTER)
        val expected = listOf(
            Triple(Case.NOMINATIVE, ArticleType.DEFINITE, listOf("e", "e", "e", "en")),
            Triple(Case.ACCUSATIVE, ArticleType.DEFINITE, listOf("en", "e", "e", "en")),
            Triple(Case.DATIVE, ArticleType.DEFINITE, listOf("en", "en", "en", "en")),
            Triple(Case.GENITIVE, ArticleType.DEFINITE, listOf("en", "en", "en", "en")),
            Triple(Case.NOMINATIVE, ArticleType.INDEFINITE, listOf("er", "e", "es", "en")),
            Triple(Case.ACCUSATIVE, ArticleType.INDEFINITE, listOf("en", "e", "es", "en")),
            Triple(Case.DATIVE, ArticleType.INDEFINITE, listOf("en", "en", "en", "en")),
            Triple(Case.GENITIVE, ArticleType.INDEFINITE, listOf("en", "en", "en", "en")),
            Triple(Case.NOMINATIVE, ArticleType.NONE, listOf("er", "e", "es", "e")),
            Triple(Case.ACCUSATIVE, ArticleType.NONE, listOf("en", "e", "es", "e")),
            Triple(Case.DATIVE, ArticleType.NONE, listOf("em", "er", "em", "en")),
            Triple(Case.GENITIVE, ArticleType.NONE, listOf("en", "er", "en", "er"))
        )
        for ((case, articleType, cells) in expected) {
            genders.forEachIndexed { i, gender ->
                assertEquals("case=$case article=$articleType gender=$gender", cells[i],
                    AdjectiveEndingEngine.ending(case, gender, Number.SINGULAR, articleType))
            }
            assertEquals("case=$case article=$articleType plural", cells[3],
                AdjectiveEndingEngine.ending(case, Gender.MASCULINE, Number.PLURAL, articleType))
        }
    }

    @Test
    fun `special cases from section 3 4`() {
        assertEquals("dunkle", AdjectiveEndingEngine.decline("dunkel", Case.NOMINATIVE, Gender.FEMININE, Number.SINGULAR, ArticleType.DEFINITE))
        assertEquals("dunklen", AdjectiveEndingEngine.decline("dunkel", Case.DATIVE, Gender.NEUTER, Number.SINGULAR, ArticleType.DEFINITE))
        assertEquals("teure", AdjectiveEndingEngine.decline("teuer", Case.NOMINATIVE, Gender.FEMININE, Number.SINGULAR, ArticleType.DEFINITE))
        assertEquals("saure", AdjectiveEndingEngine.decline("sauer", Case.NOMINATIVE, Gender.FEMININE, Number.SINGULAR, ArticleType.DEFINITE))
        assertEquals("hohe", AdjectiveEndingEngine.decline("hoch", Case.NOMINATIVE, Gender.FEMININE, Number.SINGULAR, ArticleType.DEFINITE))
        assertEquals("hoher", AdjectiveEndingEngine.decline("hoch", Case.NOMINATIVE, Gender.MASCULINE, Number.SINGULAR, ArticleType.NONE))
        assertEquals("hohes", AdjectiveEndingEngine.decline("hoch", Case.NOMINATIVE, Gender.NEUTER, Number.SINGULAR, ArticleType.NONE))
        assertEquals("hohem", AdjectiveEndingEngine.decline("hoch", Case.DATIVE, Gender.MASCULINE, Number.SINGULAR, ArticleType.NONE))
    }

    @Test
    fun `undeclinable adjectives are recognized`() {
        listOf("rosa", "lila", "prima").forEach {
            assertEquals(true, AdjectiveEndingEngine.isUndeclinable(it))
            assertEquals(it, AdjectiveEndingEngine.decline(it, Case.GENITIVE, Gender.MASCULINE, Number.SINGULAR, ArticleType.NONE))
        }
        assertEquals(false, AdjectiveEndingEngine.isUndeclinable("billig"))
    }

    @Test
    fun `weak noun declension and dative plural and genitive`() {
        val student = com.example.adiektivdeklation.domain.model.Noun(
            lemma = "Student", gender = Gender.MASCULINE, plural = "Studenten", genitive = "des Studenten",
            weak = true, category = "person", level = "A1", translationRu = "студент"
        )
        assertEquals("den Studenten", "den " + NounFormEngine.nounForm(student, Case.ACCUSATIVE, Number.SINGULAR))
        assertEquals("dem Studenten", "dem " + NounFormEngine.nounForm(student, Case.DATIVE, Number.SINGULAR))
        assertEquals("des Studenten", "des " + NounFormEngine.nounForm(student, Case.GENITIVE, Number.SINGULAR))
        assertEquals("den Studenten", "den " + NounFormEngine.nounForm(student, Case.DATIVE, Number.PLURAL))
    }

    @Test
    fun `dative plural adds n`() {
        val kind = com.example.adiektivdeklation.domain.model.Noun(
            lemma = "Kind", gender = Gender.NEUTER, plural = "Kinder", genitive = "des Kindes",
            category = "person", level = "A1", translationRu = "ребёнок"
        )
        assertEquals("mit den Kindern", "mit den " + NounFormEngine.nounForm(kind, Case.DATIVE, Number.PLURAL))
    }

    @Test
    fun `genitive masculine and neuter uses dictionary form`() {
        val tag = com.example.adiektivdeklation.domain.model.Noun(
            lemma = "Tag", gender = Gender.MASCULINE, plural = "Tage", genitive = "des Tages",
            category = "time", level = "A1", translationRu = "день"
        )
        val auto = com.example.adiektivdeklation.domain.model.Noun(
            lemma = "Auto", gender = Gender.NEUTER, plural = "Autos", genitive = "des Autos",
            category = "object", level = "A1", translationRu = "автомобиль"
        )
        assertEquals("des Tages", "des " + NounFormEngine.nounForm(tag, Case.GENITIVE, Number.SINGULAR))
        assertEquals("des Autos", "des " + NounFormEngine.nounForm(auto, Case.GENITIVE, Number.SINGULAR))
    }

    @Test
    fun `ein has no plural and plural indefinite uses kein or possessive`() {
        assertEquals("keine", ArticleEngine.makeArticleWord(Case.NOMINATIVE, Gender.MASCULINE, Number.PLURAL, ArticleType.INDEFINITE, "ein").text)
        assertEquals("keine", ArticleEngine.makeArticleWord(Case.ACCUSATIVE, Gender.MASCULINE, Number.PLURAL, ArticleType.INDEFINITE, "ein").text)
        assertEquals("keinen", ArticleEngine.makeArticleWord(Case.DATIVE, Gender.MASCULINE, Number.PLURAL, ArticleType.INDEFINITE, "ein").text)
        assertEquals("keiner", ArticleEngine.makeArticleWord(Case.GENITIVE, Gender.MASCULINE, Number.PLURAL, ArticleType.INDEFINITE, "ein").text)
        assertEquals("meine", ArticleEngine.makeArticleWord(Case.NOMINATIVE, Gender.FEMININE, Number.PLURAL, ArticleType.INDEFINITE, "mein").text)
        assertEquals("ein", ArticleEngine.makeArticleWord(Case.NOMINATIVE, Gender.MASCULINE, Number.SINGULAR, ArticleType.INDEFINITE, "ein").text)
        assertEquals("einen", ArticleEngine.makeArticleWord(Case.ACCUSATIVE, Gender.MASCULINE, Number.SINGULAR, ArticleType.INDEFINITE, "ein").text)
        assertEquals("euer", ArticleEngine.makeArticleWord(Case.NOMINATIVE, Gender.MASCULINE, Number.SINGULAR, ArticleType.INDEFINITE, "euer").text)
        assertEquals("eure", ArticleEngine.makeArticleWord(Case.NOMINATIVE, Gender.FEMININE, Number.SINGULAR, ArticleType.INDEFINITE, "euer").text)
        assertEquals("eurem", ArticleEngine.makeArticleWord(Case.DATIVE, Gender.NEUTER, Number.SINGULAR, ArticleType.INDEFINITE, "euer").text)
    }
}
