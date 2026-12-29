package com.example.adiektivdeklation

import com.example.adiektivdeklation.domain.model.Adjective
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Verb
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable data class SeedNoun(val lemma: String, val gender: String, val plural: String?, val genitive: String?, val weak: Boolean, val category: String, val level: String, val translationRu: String)
@Serializable data class SeedAdj(val lemma: String, val translationRu: String, val baseForm: String, val irregularStem: String? = null, val undeclinable: Boolean = false, val categories: List<String> = emptyList(), val level: String = "A1")
@Serializable data class SeedVerb(
    val infinitive: String, val translationRu: String, val praesens3: String, val perfekt: String,
    val praeteritum: String, val auxiliary: String, val separablePrefix: String? = null,
    val reflexive: Boolean = false, val government: String? = null, val level: String = "A1"
)

object TestSeed {
    private val json = Json { ignoreUnknownKeys = true }

    val nouns: List<Noun> by lazy {
        json.decodeFromString<List<SeedNoun>>(File("src/main/assets/seed/nouns.json").readText()).mapIndexed { i, s ->
            Noun(id = i + 1L, lemma = s.lemma, gender = Gender.valueOf(s.gender), plural = s.plural,
                genitive = s.genitive, weak = s.weak, category = s.category, level = s.level, translationRu = s.translationRu)
        }
    }
    val adjectives: List<Adjective> by lazy {
        json.decodeFromString<List<SeedAdj>>(File("src/main/assets/seed/adjectives.json").readText()).mapIndexed { i, s ->
            Adjective(id = i + 1L, lemma = s.lemma, translationRu = s.translationRu, baseForm = s.baseForm,
                irregularStem = s.irregularStem, undeclinable = s.undeclinable, categories = s.categories, level = s.level)
        }
    }
    val verbs: List<Verb> by lazy {
        json.decodeFromString<List<SeedVerb>>(File("src/main/assets/seed/verbs.json").readText()).mapIndexed { i, s ->
            Verb(id = i + 1L, infinitive = s.infinitive, translationRu = s.translationRu, praesens3 = s.praesens3,
                perfekt = s.perfekt, praeteritum = s.praeteritum, auxiliary = s.auxiliary,
                separablePrefix = s.separablePrefix, reflexive = s.reflexive, government = s.government, level = s.level)
        }
    }
}
