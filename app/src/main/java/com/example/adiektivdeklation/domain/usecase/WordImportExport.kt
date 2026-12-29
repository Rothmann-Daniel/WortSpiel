package com.example.adiektivdeklation.domain.usecase

import com.example.adiektivdeklation.domain.model.Adjective
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Verb
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class ImportFormat { CSV, JSON }

data class WordImportResult(
    val nouns: List<Noun> = emptyList(),
    val adjectives: List<Adjective> = emptyList(),
    val verbs: List<Verb> = emptyList(),
    val errors: List<String> = emptyList()
) {
    val validCount: Int get() = nouns.size + adjectives.size + verbs.size
}

/**
 * Offline CSV/JSON import and export of dictionary entries with row-level
 * validation. Used by in-app word management; build-time expansion uses
 * scripts/import_dictionary.py.
 */
object WordImportExport {
    private const val CSV_HEADER = "type,lemma,translationRu,gender,plural,genitive,weak,category,level," +
        "baseForm,irregularStem,undeclinable,categories,praesens3,perfekt,praeteritum,auxiliary," +
        "separablePrefix,reflexive,government"

    private val KNOWN_CATEGORIES = setOf("person", "food", "object", "place", "furniture", "animal", "idea", "time")
    private val KNOWN_LEVELS = setOf("A1", "A2", "B1", "B2")

    fun parse(text: String, format: ImportFormat, existingKeys: Set<String> = emptySet()): WordImportResult {
        val rows = when (format) {
            ImportFormat.CSV -> parseCsv(text)
            ImportFormat.JSON -> parseJson(text)
        }
        val nouns = mutableListOf<Noun>()
        val adjectives = mutableListOf<Adjective>()
        val verbs = mutableListOf<Verb>()
        val errors = mutableListOf<String>()
        val seen = existingKeys.toMutableSet()

        rows.forEachIndexed { index, row ->
            val line = index + 1
            fun err(msg: String) { errors += "Строка $line: $msg" }
            fun field(key: String): String = row[key.lowercase()]?.trim().orEmpty()

            val typeRaw = field("type").lowercase()
            val lemma = field("lemma")
            val translation = field("translationRu")
            if (typeRaw !in setOf("noun", "adjective", "verb", "сущ", "прил", "глаг")) {
                err("неизвестный тип '${field("type")}' (ожидается noun/adjective/verb)")
                return@forEachIndexed
            }
            if (lemma.isEmpty()) { err("пустое слово"); return@forEachIndexed }
            if (translation.isEmpty()) { err("пустой перевод"); return@forEachIndexed }
            val level = field("level").ifEmpty { "A1" }.uppercase()
            if (level !in KNOWN_LEVELS) { err("недопустимый уровень '$level'"); return@forEachIndexed }

            when (typeRaw) {
                "noun", "сущ" -> {
                    val genderRaw = field("gender").lowercase()
                    val gender = when (genderRaw) {
                        "masculine", "m", "der" -> Gender.MASCULINE
                        "feminine", "f", "die" -> Gender.FEMININE
                        "neuter", "n", "das" -> Gender.NEUTER
                        else -> null
                    }
                    if (gender == null) { err("недопустимый род '${field("gender")}'"); return@forEachIndexed }
                    val key = "noun|${lemma.lowercase()}|${gender.name}"
                    if (!seen.add(key)) { err("дубликат существительного '$lemma' ($gender)"); return@forEachIndexed }
                    val category = field("category").ifEmpty { "object" }.lowercase()
                    if (category !in KNOWN_CATEGORIES) { err("недопустимая категория '$category'"); return@forEachIndexed }
                    nouns += Noun(
                        lemma = lemma, gender = gender,
                        plural = field("plural").ifEmpty { null },
                        genitive = field("genitive").ifEmpty { null },
                        weak = parseBool(field("weak")),
                        category = category, level = level, translationRu = translation,
                        isUserCreated = true
                    )
                }
                "adjective", "прил" -> {
                    val key = "adjective|${lemma.lowercase()}"
                    if (!seen.add(key)) { err("дубликат прилагательного '$lemma'"); return@forEachIndexed }
                    val cats = field("categories").split(",", ";", " ").filter { it.isNotBlank() }.map { it.lowercase() }
                    val badCat = cats.firstOrNull { it !in KNOWN_CATEGORIES }
                    if (badCat != null) { err("недопустимая категория '$badCat'"); return@forEachIndexed }
                    adjectives += Adjective(
                        lemma = lemma, translationRu = translation,
                        baseForm = field("baseForm").ifEmpty { lemma },
                        irregularStem = field("irregularStem").ifEmpty { null },
                        undeclinable = parseBool(field("undeclinable")),
                        categories = cats, level = level, isUserCreated = true
                    )
                }
                "verb", "глаг" -> {
                    val pres3 = field("praesens3")
                    val perfekt = field("perfekt")
                    val praeteritum = field("praeteritum")
                    if (pres3.isEmpty() || perfekt.isEmpty() || praeteritum.isEmpty()) {
                        err("глагол должен иметь 3 формы (praesens3, perfekt, praeteritum)")
                        return@forEachIndexed
                    }
                    val auxRaw = field("auxiliary").lowercase()
                    val auxiliary = if (auxRaw.isEmpty()) {
                        when (perfekt.substringBefore(' ').lowercase()) {
                            "ist" -> "sein"
                            "hat" -> "haben"
                            else -> null
                        }
                    } else when (auxRaw) {
                        "haben", "sein", "haben/sein" -> auxRaw
                        else -> null
                    }
                    if (auxiliary == null) { err("недопустимый вспомогательный глагол '${field("auxiliary")}'"); return@forEachIndexed }
                    val key = "verb|${lemma.lowercase()}|${perfekt.lowercase()}"
                    if (!seen.add(key)) { err("дубликат глагола '$lemma'"); return@forEachIndexed }
                    verbs += Verb(
                        infinitive = lemma, translationRu = translation,
                        praesens3 = pres3, perfekt = perfekt, praeteritum = praeteritum,
                        auxiliary = auxiliary,
                        separablePrefix = field("separablePrefix").ifEmpty { null },
                        reflexive = parseBool(field("reflexive")),
                        government = field("government").ifEmpty { null },
                        level = level, isUserCreated = true
                    )
                }
            }
        }
        return WordImportResult(nouns, adjectives, verbs, errors)
    }

    fun toCsv(nouns: List<Noun>, adjectives: List<Adjective>, verbs: List<Verb>): String {
        val lines = mutableListOf(CSV_HEADER)
        fun esc(value: String?): String {
            val s = value.orEmpty()
            return if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"${s.replace("\"", "\"\"")}\"" else s
        }
        nouns.forEach { n ->
            lines += listOf("noun", n.lemma, n.translationRu, n.gender.name, n.plural, n.genitive,
                n.weak.toString(), n.category, n.level).joinToString(",") { esc(it) }
        }
        adjectives.forEach { a ->
            lines += listOf("adjective", a.lemma, a.translationRu, "", null, null, null, null, a.level,
                a.baseForm, a.irregularStem, a.undeclinable.toString(), a.categories.joinToString(","))
                .joinToString(",") { esc(it) }
        }
        verbs.forEach { v ->
            lines += listOf("verb", v.infinitive, v.translationRu, "", null, null, null, null, v.level,
                null, null, null, null, v.praesens3, v.perfekt, v.praeteritum, v.auxiliary,
                v.separablePrefix, v.reflexive.toString(), v.government).joinToString(",") { esc(it) }
        }
        return lines.joinToString("\n") + "\n"
    }

    fun toJson(nouns: List<Noun>, adjectives: List<Adjective>, verbs: List<Verb>): String {
        val json = Json { prettyPrint = true }
        val array = buildJsonArray {
            nouns.forEach { n ->
                add(buildJsonObject {
                    put("type", "noun"); put("lemma", n.lemma); put("translationRu", n.translationRu)
                    put("gender", n.gender.name); put("plural", n.plural); put("genitive", n.genitive)
                    put("weak", n.weak); put("category", n.category); put("level", n.level)
                })
            }
            adjectives.forEach { a ->
                add(buildJsonObject {
                    put("type", "adjective"); put("lemma", a.lemma); put("translationRu", a.translationRu)
                    put("baseForm", a.baseForm); put("irregularStem", a.irregularStem)
                    put("undeclinable", a.undeclinable); put("categories", a.categories.joinToString(","))
                    put("level", a.level)
                })
            }
            verbs.forEach { v ->
                add(buildJsonObject {
                    put("type", "verb"); put("lemma", v.infinitive); put("translationRu", v.translationRu)
                    put("praesens3", v.praesens3); put("perfekt", v.perfekt); put("praeteritum", v.praeteritum)
                    put("auxiliary", v.auxiliary); put("separablePrefix", v.separablePrefix)
                    put("reflexive", v.reflexive); put("government", v.government); put("level", v.level)
                })
            }
        }
        return json.encodeToString(JsonArray.serializer(), array)
    }

    private fun parseBool(s: String): Boolean = s.lowercase() in setOf("true", "1", "yes", "да")

    private fun parseJson(text: String): List<Map<String, String>> {
        val json = Json { ignoreUnknownKeys = true; isLenient = true }
        val element = json.parseToJsonElement(text)
        val array = element as? JsonArray ?: error("JSON должен содержать массив объектов")
        return array.mapIndexed { i, item ->
            val obj = item as? JsonObject ?: error("Элемент $i не является объектом")
            obj.entries.associate { (k, v) -> k.lowercase() to stringOf(v) }
        }
    }

    private fun stringOf(e: JsonElement): String = when (e) {
        is JsonPrimitive -> if (e.isString) e.content else e.toString()
        is JsonArray -> e.joinToString(",") { stringOf(it) }
        is JsonObject -> e.entries.joinToString(",") { stringOf(it.value) }
    }

    /** RFC 4180-style CSV parser supporting quoted fields and CRLF. */
    private fun parseCsv(text: String): List<Map<String, String>> {
        val clean = text.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        val current = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < clean.length) {
            val c = clean[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < clean.length && clean[i + 1] == '"') { field.append('"'); i++ }
                        else inQuotes = false
                    } else field.append(c)
                }
                c == '"' -> inQuotes = true
                c == ',' -> { current += field.toString(); field.clear() }
                c == '\n' || c == '\r' -> {
                    if (c == '\r' && i + 1 < clean.length && clean[i + 1] == '\n') i++
                    current += field.toString(); field.clear()
                    if (current.any { it.isNotBlank() }) rows += current.toList()
                    current.clear()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || current.isNotEmpty()) {
            current += field.toString()
            if (current.any { it.isNotBlank() }) rows += current.toList()
        }
        if (rows.isEmpty()) return emptyList()
        val header = rows.first().map { it.trim().lowercase() }
        return rows.drop(1).map { row ->
            header.mapIndexedNotNull { idx, key ->
                if (key.isEmpty() || idx >= row.size) null else key to row[idx].trim()
            }.toMap()
        }
    }
}
