package com.example.adiektivdeklation.data.seed

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class NounSeed(
    val id: Long = 0,
    val lemma: String,
    val gender: String,
    val plural: String? = null,
    val genitive: String? = null,
    val weak: Boolean = false,
    val category: String,
    val level: String,
    val translationRu: String
)

@Serializable
data class AdjectiveSeed(
    val id: Long = 0,
    val lemma: String,
    val translationRu: String,
    val baseForm: String,
    val irregularStem: String? = null,
    val undeclinable: Boolean = false,
    val categories: List<String> = emptyList(),
    val level: String = "A1"
)

@Serializable
data class VerbSeed(
    val id: Long = 0,
    val infinitive: String,
    val translationRu: String,
    val praesens3: String? = null,
    val perfekt: String,
    val praeteritum: String,
    val auxiliary: String,
    val separablePrefix: String? = null,
    val reflexive: Boolean = false,
    val government: String? = null,
    val level: String = "A1"
)

class SeedDataLoader(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadNouns(): List<NounSeed> = load("seed/nouns.json")
    fun loadAdjectives(): List<AdjectiveSeed> = load("seed/adjectives.json")
    fun loadVerbs(): List<VerbSeed> = load("seed/verbs.json")

    private inline fun <reified T> load(assetPath: String): List<T> {
        val text = context.assets.open(assetPath).bufferedReader().use { it.readText() }
        return json.decodeFromString(text)
    }
}
