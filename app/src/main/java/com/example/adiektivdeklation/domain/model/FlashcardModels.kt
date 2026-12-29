package com.example.adiektivdeklation.domain.model

enum class FlashcardMode(val labelRu: String) {
    NOUN_DE_RU("Существительное: DE → RU"),
    NOUN_RU_DE("Существительное: RU → DE"),
    ADJECTIVE_DECLENSION("Прилагательное: склонение"),
    VERB_FORMS("Глагол: 3 формы")
}

data class FlashcardProgress(
    val mode: FlashcardMode,
    val wordId: Long,
    val box: Int = 1,
    val dueAt: Long = 0,
    val totalReviews: Int = 0,
    val correctReviews: Int = 0
)

data class Flashcard(
    val mode: FlashcardMode,
    val wordId: Long,
    val front: String,
    val back: String,
    val hint: String = "",
    val progress: FlashcardProgress? = null,
    val isPriority: Boolean = false
)
