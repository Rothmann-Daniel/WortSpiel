package com.example.adiektivdeklation.domain.generator

import com.example.adiektivdeklation.domain.model.Number
import org.junit.Assert.assertEquals
import org.junit.Test

class RussianAgreementTest {
    @Test
    fun `agrees adjective with Russian noun gender`() {
        assertEquals("прочная", RussianAgreement.agreeAdjective("прочный", "яблоня", Number.SINGULAR))
        assertEquals("тихая", RussianAgreement.agreeAdjective("тихий", "улица", Number.SINGULAR))
        assertEquals("плохая", RussianAgreement.agreeAdjective("плохой", "погода", Number.SINGULAR))
        assertEquals("белый", RussianAgreement.agreeAdjective("белый", "дом", Number.SINGULAR))
        assertEquals("белое", RussianAgreement.agreeAdjective("белый", "окно", Number.SINGULAR))
        assertEquals("синее", RussianAgreement.agreeAdjective("синий", "море", Number.SINGULAR))
        assertEquals("дружелюбная", RussianAgreement.agreeAdjective("дружелюбный", "врач (жен.)", Number.SINGULAR))
    }

    @Test
    fun `agrees adjective in plural and pluralizes regular feminine nouns`() {
        assertEquals("белые", RussianAgreement.agreeAdjective("белый", "дома", Number.PLURAL))
        assertEquals("тихие", RussianAgreement.agreeAdjective("тихий", "улицы", Number.PLURAL))
        assertEquals("книги", RussianAgreement.pluralizeNoun("книга", Number.PLURAL))
        assertEquals("руки", RussianAgreement.pluralizeNoun("рука", Number.PLURAL))
        assertEquals("кухни", RussianAgreement.pluralizeNoun("кухня", Number.PLURAL))
        assertEquals("дом", RussianAgreement.pluralizeNoun("дом", Number.PLURAL))
        assertEquals("книга", RussianAgreement.pluralizeNoun("книга", Number.SINGULAR))
    }

    @Test
    fun `leaves non-simple phrases untouched`() {
        assertEquals("не имеющий ценности", RussianAgreement.agreeAdjective("не имеющий ценности", "дом", Number.SINGULAR))
        assertEquals("комната отдыха", RussianAgreement.pluralizeNoun("комната отдыха", Number.PLURAL))
    }
}
