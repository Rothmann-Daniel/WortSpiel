package com.example.adiektivdeklation.domain.model

enum class Case(val labelRu: String, val labelDe: String) {
    NOMINATIVE("Именительный", "Nominativ"),
    ACCUSATIVE("Винительный", "Akkusativ"),
    DATIVE("Дательный", "Dativ"),
    GENITIVE("Родительный", "Genitiv")
}

enum class Gender(val labelRu: String, val labelDe: String, val shortDe: String) {
    MASCULINE("мужской род", "Maskulin", "m"),
    FEMININE("женский род", "Feminin", "f"),
    NEUTER("средний род", "Neutrum", "n")
}

enum class Number(val labelRu: String, val labelDe: String) {
    SINGULAR("единственное число", "Singular"),
    PLURAL("множественное число", "Plural")
}

enum class ArticleType(val labelRu: String) {
    DEFINITE("определённый артикль (der/die/das)"),
    INDEFINITE("ein / kein / mein (смешанное)"),
    NONE("без артикля (сильное)")
}

enum class AnswerMode { INPUT, CHOICE }
