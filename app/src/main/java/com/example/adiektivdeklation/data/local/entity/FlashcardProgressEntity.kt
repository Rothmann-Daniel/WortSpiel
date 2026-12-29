package com.example.adiektivdeklation.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "flashcard_progress",
    indices = [Index(value = ["mode", "wordId"], unique = true)]
)
data class FlashcardProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val wordId: Long,
    val box: Int = 1, // 1..5, intervals 1, 3, 7, 14, 30 days
    val dueAt: Long = System.currentTimeMillis(),
    val totalReviews: Int = 0,
    val correctReviews: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)
