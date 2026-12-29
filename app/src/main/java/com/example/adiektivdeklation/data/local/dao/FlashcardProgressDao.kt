package com.example.adiektivdeklation.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.adiektivdeklation.data.local.entity.FlashcardProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardProgressDao {
    @Query("SELECT * FROM flashcard_progress")
    fun observeAll(): Flow<List<FlashcardProgressEntity>>

    @Query("SELECT * FROM flashcard_progress")
    suspend fun getAll(): List<FlashcardProgressEntity>

    @Query("SELECT * FROM flashcard_progress WHERE mode = :mode AND wordId = :wordId LIMIT 1")
    suspend fun get(mode: String, wordId: Long): FlashcardProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FlashcardProgressEntity)

    @Query("DELETE FROM flashcard_progress")
    suspend fun clear()
}
