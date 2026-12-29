package com.example.adiektivdeklation.domain.validator

data class ValidationResult(
    val isCorrect: Boolean,
    val matchedAnswer: String? = null,
    val usedUmlautFallback: Boolean = false,
    val umlautHint: String? = null
)

object AnswerValidator {

    private val umlautMap = mapOf(
        "ae" to "ä",
        "oe" to "ö",
        "ue" to "ü",
        "ss" to "ß"
    )

    fun normalize(input: String): String = input.trim().replace(Regex("\\s+"), " ")

    /**
     * Validates user answer against accepted answers.
     * - trims spaces
     * - case-insensitive comparison for adjective endings (we accept case-insensitive)
     * - accepts umlaut fallback (ae/oe/ue/ss) but marks it as fallback with hint
     */
    fun validate(userInput: String, acceptedAnswers: Set<String>, canonical: String): ValidationResult {
        val normalized = normalize(userInput)
        if (normalized.isEmpty()) return ValidationResult(isCorrect = false)

        val acceptedNormalized = acceptedAnswers.map { normalize(it) }.toSet()
        val canonicalNormalized = normalize(canonical)

        // Exact (case-insensitive)
        val exact = acceptedNormalized.firstOrNull { it.equals(normalized, ignoreCase = true) }
        if (exact != null) {
            return ValidationResult(isCorrect = true, matchedAnswer = exact, usedUmlautFallback = false)
        }

        // Umlaut fallback: convert user's ae/oe/ue/ss to umlauts and compare
        val umlautConverted = convertAsciiUmlauts(normalized)
        if (!umlautConverted.equals(normalized, ignoreCase = true)) {
            val match = acceptedNormalized.firstOrNull { it.equals(umlautConverted, ignoreCase = true) }
            if (match != null) {
                return ValidationResult(
                    isCorrect = true,
                    matchedAnswer = match,
                    usedUmlautFallback = true,
                    umlautHint = "Правильно по смыслу, но пиши с умлаутом: $canonicalNormalized"
                )
            }
        }

        return ValidationResult(isCorrect = false)
    }

    fun convertAsciiUmlauts(input: String): String {
        var s = input
        // Handle SS before ss to be safe; also keep it simple.
        s = s.replace("Ae", "Ä").replace("Oe", "Ö").replace("Ue", "Ü")
        s = s.replace("ae", "ä").replace("oe", "ö").replace("ue", "ü")
        // ss -> ß is ambiguous (masse -> maße) but we only use as fallback hint/acceptance.
        s = s.replace("ss", "ß")
        return s
    }
}
