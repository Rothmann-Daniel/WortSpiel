package com.example.adiektivdeklation.data.repository

import com.example.adiektivdeklation.data.local.AppDatabase
import com.example.adiektivdeklation.data.local.entity.AdjectiveEntity
import com.example.adiektivdeklation.data.local.entity.NounEntity
import com.example.adiektivdeklation.data.local.entity.SettingEntity
import com.example.adiektivdeklation.data.local.entity.VerbEntity
import com.example.adiektivdeklation.data.seed.SeedDataLoader
import com.example.adiektivdeklation.domain.model.Adjective
import com.example.adiektivdeklation.domain.model.ExerciseStat
import com.example.adiektivdeklation.domain.model.FlashcardMode
import com.example.adiektivdeklation.domain.model.FlashcardProgress
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Verb
import com.example.adiektivdeklation.domain.repository.DictionaryRepository
import com.example.adiektivdeklation.domain.usecase.FlashcardDeckUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomDictionaryRepository(
    private val db: AppDatabase,
    private val seedLoader: SeedDataLoader
) : DictionaryRepository {

    override suspend fun ensureSeeded() {
        if (db.settingsDao().get(KEY_SEEDED) == "true") return
        if (db.nounDao().count() == 0) {
            db.nounDao().insertAll(seedLoader.loadNouns().map { s ->
                NounEntity(
                    lemma = s.lemma,
                    gender = s.gender,
                    plural = s.plural,
                    genitive = s.genitive,
                    weak = s.weak,
                    category = s.category,
                    level = s.level,
                    translationRu = s.translationRu
                )
            })
        }
        if (db.adjectiveDao().count() == 0) {
            db.adjectiveDao().insertAll(seedLoader.loadAdjectives().map { s ->
                AdjectiveEntity(
                    lemma = s.lemma,
                    translationRu = s.translationRu,
                    baseForm = s.baseForm,
                    irregularStem = s.irregularStem,
                    undeclinable = s.undeclinable,
                    categories = s.categories.joinToString(","),
                    level = s.level
                )
            })
        }
        if (db.verbDao().count() == 0) {
            db.verbDao().insertAll(seedLoader.loadVerbs().map { s ->
                VerbEntity(
                    infinitive = s.infinitive,
                    translationRu = s.translationRu,
                    praesens3 = s.praesens3,
                    perfekt = s.perfekt,
                    praeteritum = s.praeteritum,
                    auxiliary = s.auxiliary,
                    separablePrefix = s.separablePrefix,
                    reflexive = s.reflexive,
                    government = s.government,
                    level = s.level
                )
            })
        }
        db.settingsDao().put(SettingEntity(key = KEY_SEEDED, value = "true"))
    }

    override fun observeNouns(): Flow<List<Noun>> = db.nounDao().observeAll().map { list -> list.map { it.toDomain() } }
    override fun observeAdjectives(): Flow<List<Adjective>> = db.adjectiveDao().observeAll().map { list -> list.map { it.toDomain() } }
    override fun observeVerbs(): Flow<List<Verb>> = db.verbDao().observeAll().map { list -> list.map { it.toDomain() } }
    override suspend fun getNouns(): List<Noun> = db.nounDao().getAll().map { it.toDomain() }
    override suspend fun getAdjectives(): List<Adjective> = db.adjectiveDao().getAll().map { it.toDomain() }
    override suspend fun getVerbs(): List<Verb> = db.verbDao().getAll().map { it.toDomain() }

    override suspend fun getUserWords(): Triple<List<Noun>, List<Adjective>, List<Verb>> = Triple(
        getNouns().filter { it.isUserCreated },
        getAdjectives().filter { it.isUserCreated },
        getVerbs().filter { it.isUserCreated }
    )

    override suspend fun existingWordKeys(): Set<String> = buildSet {
        getNouns().forEach { add("noun|${it.lemma.lowercase()}|${it.gender.name}") }
        getAdjectives().forEach { add("adjective|${it.lemma.lowercase()}") }
        getVerbs().forEach { add("verb|${it.infinitive.lowercase()}|${it.perfekt.lowercase()}") }
    }

    override suspend fun insertUserNoun(item: Noun) {
        db.nounDao().insert(item.copy(id = 0, isUserCreated = true).toEntity())
    }

    override suspend fun insertUserAdjective(item: Adjective) {
        db.adjectiveDao().insert(item.copy(id = 0, isUserCreated = true).toEntity())
    }

    override suspend fun insertUserVerb(item: Verb) {
        db.verbDao().insert(item.copy(id = 0, isUserCreated = true).toEntity())
    }

    override suspend fun updateNoun(item: Noun) {
        db.nounDao().update(item.toEntity())
    }

    override suspend fun updateAdjective(item: Adjective) {
        db.adjectiveDao().update(item.toEntity())
    }

    override suspend fun updateVerb(item: Verb) {
        db.verbDao().update(item.toEntity())
    }

    override suspend fun deleteNoun(id: Long) = db.nounDao().deleteById(id)
    override suspend fun deleteAdjective(id: Long) = db.adjectiveDao().deleteById(id)
    override suspend fun deleteVerb(id: Long) = db.verbDao().deleteById(id)

    override suspend fun setPriority(kind: String, id: Long, priority: Boolean) {
        when (kind) {
            "noun" -> db.nounDao().setPriority(id, priority)
            "adjective" -> db.adjectiveDao().setPriority(id, priority)
            "verb" -> db.verbDao().setPriority(id, priority)
        }
    }

    override suspend fun getFlashcardProgress(): Map<String, FlashcardProgress> =
        db.flashcardProgressDao().getAll().associate { FlashcardDeckUseCase.progressKey(FlashcardMode.valueOf(it.mode), it.wordId) to it.toDomain() }

    override suspend fun saveFlashcardProgress(progress: FlashcardProgress) =
        db.flashcardProgressDao().upsert(progress.toEntity())

    override suspend fun clearFlashcardProgress() = db.flashcardProgressDao().clear()

    override suspend fun recordStat(stat: ExerciseStat) {
        db.statsDao().insert(stat.toEntity())
    }

    override suspend fun getRecentStatsSnapshot(limit: Int): List<ExerciseStat> = db.statsDao().getRecent(limit).map { it.toDomain() }
    override fun observeRecentStats(limit: Int): Flow<List<ExerciseStat>> =
        db.statsDao().observeRecent(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun getAllStats(): List<ExerciseStat> = db.statsDao().getAllAnswered().map { it.toDomain() }
    override suspend fun clearStats() = db.statsDao().clear()
    override suspend fun getSetting(key: String): String? = db.settingsDao().get(key)
    override suspend fun putSetting(key: String, value: String) = db.settingsDao().put(SettingEntity(key = key, value = value))

    companion object { private const val KEY_SEEDED = "seeded_v1" }
}
