package com.example.adiektivdeklation.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.adiektivdeklation.data.local.entity.AdjectiveEntity
import com.example.adiektivdeklation.data.local.entity.ExerciseStatEntity
import com.example.adiektivdeklation.data.local.entity.NounEntity
import com.example.adiektivdeklation.data.local.entity.SettingEntity
import com.example.adiektivdeklation.data.local.entity.VerbEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NounDao {
    @Query("SELECT * FROM nouns ORDER BY lemma")
    fun observeAll(): Flow<List<NounEntity>>

    @Query("SELECT * FROM nouns ORDER BY lemma")
    suspend fun getAll(): List<NounEntity>

    @Query("SELECT * FROM nouns WHERE category IN (:categories)")
    suspend fun getByCategories(categories: List<String>): List<NounEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NounEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: NounEntity): Long

    @Update
    suspend fun update(item: NounEntity)

    @Query("DELETE FROM nouns WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE nouns SET isPriority = :priority, updatedAt = :now WHERE id = :id")
    suspend fun setPriority(id: Long, priority: Boolean, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM nouns")
    suspend fun count(): Int
}

@Dao
interface AdjectiveDao {
    @Query("SELECT * FROM adjectives ORDER BY lemma")
    fun observeAll(): Flow<List<AdjectiveEntity>>

    @Query("SELECT * FROM adjectives ORDER BY lemma")
    suspend fun getAll(): List<AdjectiveEntity>

    @Query("SELECT * FROM adjectives WHERE undeclinable = 0 ORDER BY lemma")
    suspend fun getDeclinable(): List<AdjectiveEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AdjectiveEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AdjectiveEntity): Long

    @Update
    suspend fun update(item: AdjectiveEntity)

    @Query("DELETE FROM adjectives WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE adjectives SET isPriority = :priority, updatedAt = :now WHERE id = :id")
    suspend fun setPriority(id: Long, priority: Boolean, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM adjectives")
    suspend fun count(): Int
}

@Dao
interface VerbDao {
    @Query("SELECT * FROM verbs ORDER BY infinitive")
    fun observeAll(): Flow<List<VerbEntity>>

    @Query("SELECT * FROM verbs ORDER BY infinitive")
    suspend fun getAll(): List<VerbEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VerbEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VerbEntity): Long

    @Update
    suspend fun update(item: VerbEntity)

    @Query("DELETE FROM verbs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE verbs SET isPriority = :priority, updatedAt = :now WHERE id = :id")
    suspend fun setPriority(id: Long, priority: Boolean, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM verbs")
    suspend fun count(): Int
}

@Dao
interface StatsDao {
    @Insert
    suspend fun insert(stat: ExerciseStatEntity)

    @Query("SELECT * FROM exercise_stats ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ExerciseStatEntity>>

    @Query("SELECT * FROM exercise_stats ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<ExerciseStatEntity>

    @Query("SELECT COUNT(*) FROM exercise_stats WHERE isDontKnow = 0")
    suspend fun totalAnswered(): Int

    @Query("SELECT COUNT(*) FROM exercise_stats WHERE isCorrect = 1 AND isDontKnow = 0")
    suspend fun totalCorrect(): Int

    @Query("SELECT * FROM exercise_stats WHERE isDontKnow = 0 ORDER BY timestamp DESC")
    suspend fun getAllAnswered(): List<ExerciseStatEntity>

    @Query("DELETE FROM exercise_stats")
    suspend fun clear()
}

@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE key = :key LIMIT 1")
    suspend fun get(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: SettingEntity)
}
