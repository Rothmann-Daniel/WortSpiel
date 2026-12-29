package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.Gender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordImportExportTest {
    private val sampleCsv = """
        type,lemma,translationRu,gender,plural,genitive,weak,category,level,praesens3,perfekt,praeteritum,auxiliary,categories
        noun,Tisch,стол,MASCULINE,Tische,des Tisches,false,object,A1,,,,,
        adjective,teuer,дорогой,,,,,,,,,,,object
        verb,gehen,идти,,,,,,A1,geht,ist gegangen,ging,sein,
    """.trimIndent()

    @Test
    fun parsesValidCsvRows() {
        val result = WordImportExport.parse(sampleCsv, ImportFormat.CSV)
        assertEquals("errors: ${result.errors}", 0, result.errors.size)
        assertEquals(1, result.nouns.size)
        assertEquals(1, result.adjectives.size)
        assertEquals(1, result.verbs.size)
        assertEquals(Gender.MASCULINE, result.nouns[0].gender)
        assertEquals("Tische", result.nouns[0].plural)
        assertEquals("des Tisches", result.nouns[0].genitive)
        assertEquals(listOf("object"), result.adjectives[0].categories)
        assertEquals("geht", result.verbs[0].praesens3)
        assertEquals("sein", result.verbs[0].auxiliary)
        assertTrue(result.nouns[0].isUserCreated)
    }

    @Test
    fun csvRoundTripPreservesFields() {
        val first = WordImportExport.parse(sampleCsv, ImportFormat.CSV)
        val csv = WordImportExport.toCsv(first.nouns, first.adjectives, first.verbs)
        val second = WordImportExport.parse(csv, ImportFormat.CSV)
        assertEquals(0, second.errors.size)
        assertEquals(first.nouns.single().lemma, second.nouns.single().lemma)
        assertEquals(first.adjectives.single().lemma, second.adjectives.single().lemma)
        assertEquals(first.verbs.single().perfekt, second.verbs.single().perfekt)
    }

    @Test
    fun jsonRoundTripPreservesFields() {
        val first = WordImportExport.parse(sampleCsv, ImportFormat.CSV)
        val json = WordImportExport.toJson(first.nouns, first.adjectives, first.verbs)
        val second = WordImportExport.parse(json, ImportFormat.JSON)
        assertEquals(0, second.errors.size)
        assertEquals(3, second.validCount)
        assertEquals("des Tisches", second.nouns.single().genitive)
        assertEquals("ist gegangen", second.verbs.single().perfekt)
    }

    @Test
    fun reportsValidationErrorsWithoutSilentImport() {
        val bad = """
            type,lemma,translationRu,gender,plural,genitive,weak,category,level,praesens3,perfekt,praeteritum,auxiliary,categories
            noun,Haus,дом,INVALID,Häuser,des Hauses,false,object,A1,,,,,
            noun,,пусто,MASCULINE,,,false,object,A1,,,,,
            verb,machen,делать,,,,,,A1,,hat gemacht,machte,haben,
            verb,springen,прыгать,,,,,,A1,springt,ist gesprungen,sprang,koennen,
            adjective,schnell,быстрый,,,,,,XX,,,,,
        """.trimIndent()
        val result = WordImportExport.parse(bad, ImportFormat.CSV)
        assertEquals("errors: ${result.errors}, valid: ${result.validCount}", 0, result.validCount)
        assertEquals("errors: ${result.errors}", 5, result.errors.size)
        assertTrue(result.errors.any { it.contains("недопустимый род") })
        assertTrue(result.errors.any { it.contains("пустое слово") })
        assertTrue(result.errors.any { it.contains("3 формы") })
        assertTrue(result.errors.any { it.contains("недопустимый auxiliary") || it.contains("вспомогательный") })
        assertTrue(result.errors.any { it.contains("недопустимый уровень") })
    }

    @Test
    fun detectsDuplicatesIncludingExistingWords() {
        val result = WordImportExport.parse(sampleCsv, ImportFormat.CSV, existingKeys = setOf("noun|tisch|MASCULINE"))
        assertEquals(2, result.validCount)
        assertEquals(1, result.errors.size)
        assertTrue(result.errors.single().contains("дубликат"))
    }

    @Test
    fun handlesBomAndQuotedFields() {
        val csv = "\uFEFFtype,lemma,translationRu,gender,category\n" +
            "noun,\"Buch, das\",книга,NEUTER,object\n"
        val result = WordImportExport.parse(csv, ImportFormat.CSV)
        assertEquals(0, result.errors.size)
        assertEquals("Buch, das", result.nouns.single().lemma)
    }
}
