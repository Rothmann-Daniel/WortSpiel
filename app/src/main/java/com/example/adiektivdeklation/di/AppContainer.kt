package com.example.adiektivdeklation.di

import android.content.Context
import com.example.adiektivdeklation.data.local.AppDatabase
import com.example.adiektivdeklation.data.repository.RoomDictionaryRepository
import com.example.adiektivdeklation.data.seed.SeedDataLoader
import com.example.adiektivdeklation.domain.repository.DictionaryRepository

class AppContainer(context: Context) {
    val db: AppDatabase = AppDatabase.get(context)
    val seedLoader = SeedDataLoader(context)
    val repository: DictionaryRepository = RoomDictionaryRepository(db, seedLoader)

    companion object {
        @Volatile private var INSTANCE: AppContainer? = null
        fun get(context: Context): AppContainer = INSTANCE ?: synchronized(this) {
            INSTANCE ?: AppContainer(context.applicationContext).also { INSTANCE = it }
        }
    }
}
