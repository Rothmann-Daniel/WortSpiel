package com.example.adiektivdeklation.domain.repository

import com.example.adiektivdeklation.domain.model.Adjective
import com.example.adiektivdeklation.domain.model.ExerciseStat
import com.example.adiektivdeklation.domain.model.FlashcardProgress
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Verb
import kotlinx.coroutines.flow.Flow

interface DictionaryRepository {
    suspend fun ensureSeeded()
    fun observeNouns(): Flow<List<Noun>>
    fun observeAdjectives(): Flow<List<Adjective>>
    fun observeVerbs(): Flow<List<Verb>>
    suspend fun getNouns(): List<Noun>
    suspend fun getAdjectives(): List<Adjective>
    suspend fun getVerbs(): List<Verb>
    suspend fun getUserWords(): Triple<List<Noun>, List<Adjective>, List<Verb>>
    suspend fun existingWordKeys(): Set<String>

    suspend fun insertUserNoun(item: Noun)
    suspend fun insertUserAdjective(item: Adjective)
    suspend fun insertUserVerb(item: Verb)
    suspend fun updateNoun(item: Noun)
    suspend fun updateAdjective(item: Adjective)
    suspend fun updateVerb(item: Verb)
    suspend fun deleteNoun(id: Long)
    suspend fun deleteAdjective(id: Long)
    suspend fun deleteVerb(id: Long)
    suspend fun setPriority(kind: String, id: Long, priority: Boolean)

    suspend fun getFlashcardProgress(): Map<String, FlashcardProgress>
    suspend fun saveFlashcardProgress(progress: FlashcardProgress)
    suspend fun clearFlashcardProgress()

    suspend fun recordStat(stat: ExerciseStat)
    suspend fun getRecentStatsSnapshot(limit: Int): List<ExerciseStat>
    fun observeRecentStats(limit: Int): Flow<List<ExerciseStat>>
    suspend fun getAllStats(): List<ExerciseStat>
    suspend fun clearStats()
    suspend fun getSetting(key: String): String?
    suspend fun putSetting(key: String, value: String)
}
