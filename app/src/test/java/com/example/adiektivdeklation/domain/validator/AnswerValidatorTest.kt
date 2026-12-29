package com.example.adiektivdeklation.domain.validator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerValidatorTest {
    @Test
    fun `trims and ignores case`() {
        val r = AnswerValidator.validate("  BILLIGEN  ", setOf("billigen"), "billigen")
        assertTrue(r.isCorrect)
        assertFalse(r.usedUmlautFallback)
    }

    @Test
    fun `accepts umlaut fallback with hint`() {
        val r = AnswerValidator.validate("teuere", setOf("teure"), "teure")
        assertFalse(r.isCorrect)
        val r2 = AnswerValidator.validate("kuemmer", setOf("kümmer"), "kümmer")
        // fallback conversion of ue -> ü
        assertTrue(r2.isCorrect)
        assertTrue(r2.usedUmlautFallback)
        assertEquals("Правильно по смыслу, но пиши с умлаутом: kümmer", r2.umlautHint)

        val r3 = AnswerValidator.validate("strasse", setOf("Straße"), "Straße")
        assertTrue(r3.isCorrect)
        assertTrue(r3.usedUmlautFallback)
    }
}
