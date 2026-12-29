package com.example.adiektivdeklation.data.repository

import com.example.adiektivdeklation.data.local.entity.AdjectiveEntity
import com.example.adiektivdeklation.data.local.entity.ExerciseStatEntity
import com.example.adiektivdeklation.data.local.entity.FlashcardProgressEntity
import com.example.adiektivdeklation.data.local.entity.NounEntity
import com.example.adiektivdeklation.data.local.entity.VerbEntity
import com.example.adiektivdeklation.domain.model.Adjective
import com.example.adiektivdeklation.domain.model.ArticleType
import com.example.adiektivdeklation.domain.model.Case
import com.example.adiektivdeklation.domain.model.ExerciseStat
import com.example.adiektivdeklation.domain.model.FlashcardMode
import com.example.adiektivdeklation.domain.model.FlashcardProgress
import com.example.adiektivdeklation.domain.model.Gender
import com.example.adiektivdeklation.domain.model.Noun
import com.example.adiektivdeklation.domain.model.Number
import com.example.adiektivdeklation.domain.model.Verb

fun NounEntity.toDomain() = Noun(
    id = id,
    lemma = lemma,
    gender = Gender.valueOf(gender),
    plural = plural,
    genitive = genitive,
    weak = weak,
    category = category,
    level = level,
    translationRu = translationRu,
    isUserCreated = isUserCreated,
    isPriority = isPriority
)

fun Noun.toEntity() = NounEntity(
    id = id,
    lemma = lemma,
    gender = gender.name,
    plural = plural,
    genitive = genitive,
    weak = weak,
    category = category,
    level = level,
    translationRu = translationRu,
    isUserCreated = isUserCreated,
    isPriority = isPriority
)

fun AdjectiveEntity.toDomain() = Adjective(
    id = id,
    lemma = lemma,
    translationRu = translationRu,
    baseForm = baseForm,
    irregularStem = irregularStem,
    undeclinable = undeclinable,
    categories = categories.split(',').map { it.trim() }.filter { it.isNotEmpty() },
    level = level,
    isUserCreated = isUserCreated,
    isPriority = isPriority
)

fun Adjective.toEntity() = AdjectiveEntity(
    id = id,
    lemma = lemma,
    translationRu = translationRu,
    baseForm = baseForm,
    irregularStem = irregularStem,
    undeclinable = undeclinable,
    categories = categories.joinToString(","),
    level = level,
    isUserCreated = isUserCreated,
    isPriority = isPriority
)

fun VerbEntity.toDomain() = Verb(
    id = id,
    infinitive = infinitive,
    translationRu = translationRu,
    praesens3 = praesens3,
    perfekt = perfekt,
    praeteritum = praeteritum,
    auxiliary = auxiliary,
    separablePrefix = separablePrefix,
    reflexive = reflexive,
    government = government,
    level = level,
    isUserCreated = isUserCreated,
    isPriority = isPriority
)

fun Verb.toEntity() = VerbEntity(
    id = id,
    infinitive = infinitive,
    translationRu = translationRu,
    praesens3 = praesens3,
    perfekt = perfekt,
    praeteritum = praeteritum,
    auxiliary = auxiliary,
    separablePrefix = separablePrefix,
    reflexive = reflexive,
    government = government,
    level = level,
    isUserCreated = isUserCreated,
    isPriority = isPriority
)

fun ExerciseStatEntity.toDomain() = ExerciseStat(
    id = id,
    timestamp = timestamp,
    case = Case.valueOf(caseName),
    gender = Gender.valueOf(gender),
    number = Number.valueOf(number),
    articleType = ArticleType.valueOf(articleType),
    adjectiveLemma = adjectiveLemma,
    nounLemma = nounLemma,
    prompt = prompt,
    correctAnswer = correctAnswer,
    userAnswer = userAnswer,
    isCorrect = isCorrect,
    isDontKnow = isDontKnow
)

fun FlashcardProgressEntity.toDomain() = FlashcardProgress(
    mode = FlashcardMode.valueOf(mode),
    wordId = wordId,
    box = box,
    dueAt = dueAt,
    totalReviews = totalReviews,
    correctReviews = correctReviews
)

fun FlashcardProgress.toEntity() = FlashcardProgressEntity(
    mode = mode.name,
    wordId = wordId,
    box = box,
    dueAt = dueAt,
    totalReviews = totalReviews,
    correctReviews = correctReviews,
    updatedAt = System.currentTimeMillis()
)

fun ExerciseStat.toEntity() = ExerciseStatEntity(
    id = id,
    timestamp = timestamp,
    caseName = case.name,
    gender = gender.name,
    number = number.name,
    articleType = articleType.name,
    adjectiveLemma = adjectiveLemma,
    nounLemma = nounLemma,
    prompt = prompt,
    correctAnswer = correctAnswer,
    userAnswer = userAnswer,
    isCorrect = isCorrect,
    isDontKnow = isDontKnow
)
