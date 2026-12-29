package com.example.adiektivdeklation.domain.model

data class Noun(
    val id: Long = 0,
    val lemma: String,
    val gender: Gender,
    val plural: String?,
    val genitive: String?, // full form like "des Tages" or ending/signature; null if not applicable
    val weak: Boolean = false,
    val category: String,
    val level: String,
    val translationRu: String,
    val isUserCreated: Boolean = false,
    val isPriority: Boolean = false
)

data class Adjective(
    val id: Long = 0,
    val lemma: String,
    val translationRu: String,
    val baseForm: String = lemma, // stem/base used for declension (usually lemma)
    val irregularStem: String? = null, // e.g. "hoch" -> "hoh"
    val undeclinable: Boolean = false,
    val categories: List<String>,
    val level: String = "A1",
    val isUserCreated: Boolean = false,
    val isPriority: Boolean = false
)

data class Verb(
    val id: Long = 0,
    val infinitive: String,
    val translationRu: String,
    val praesens3: String?, // er/sie/es form
    val perfekt: String, // full perfekt form e.g. "ist gegangen"
    val praeteritum: String,
    val auxiliary: String, // haben / sein / haben/sein
    val separablePrefix: String? = null,
    val reflexive: Boolean = false,
    val government: String? = null, // e.g. "auf + Akkusativ"
    val level: String = "A1",
    val isUserCreated: Boolean = false,
    val isPriority: Boolean = false
)
