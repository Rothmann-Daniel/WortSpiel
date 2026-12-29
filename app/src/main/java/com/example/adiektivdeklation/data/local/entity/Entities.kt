package com.example.adiektivdeklation.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "nouns", indices = [Index(value = ["lemma", "gender"], unique = true)])
data class NounEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lemma: String,
    val gender: String,
    val plural: String?,
    val genitive: String?,
    val weak: Boolean = false,
    val category: String,
    val level: String,
    val translationRu: String,
    val isUserCreated: Boolean = false,
    val isPriority: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "adjectives", indices = [Index(value = ["lemma"], unique = true)])
data class AdjectiveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lemma: String,
    val translationRu: String,
    val baseForm: String,
    val irregularStem: String? = null,
    val undeclinable: Boolean = false,
    val categories: String, // comma-separated
    val level: String = "A1",
    val isUserCreated: Boolean = false,
    val isPriority: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "verbs", indices = [Index(value = ["infinitive", "perfekt"], unique = true)])
data class VerbEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val infinitive: String,
    val translationRu: String,
    val praesens3: String?,
    val perfekt: String,
    val praeteritum: String,
    val auxiliary: String,
    val separablePrefix: String? = null,
    val reflexive: Boolean = false,
    val government: String? = null,
    val level: String = "A1",
    val isUserCreated: Boolean = false,
    val isPriority: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exercise_stats")
data class ExerciseStatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val caseName: String,
    val gender: String,
    val number: String,
    val articleType: String,
    val adjectiveLemma: String,
    val nounLemma: String,
    val prompt: String,
    val correctAnswer: String,
    val userAnswer: String?,
    val isCorrect: Boolean,
    val isDontKnow: Boolean
)

@Entity(tableName = "settings", indices = [Index(value = ["key"], unique = true)])
data class SettingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    val value: String
)
