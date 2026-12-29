package com.example.adiektivdeklation.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.adiektivdeklation.data.local.dao.AdjectiveDao
import com.example.adiektivdeklation.data.local.dao.FlashcardProgressDao
import com.example.adiektivdeklation.data.local.dao.NounDao
import com.example.adiektivdeklation.data.local.dao.SettingsDao
import com.example.adiektivdeklation.data.local.dao.StatsDao
import com.example.adiektivdeklation.data.local.dao.VerbDao
import com.example.adiektivdeklation.data.local.entity.AdjectiveEntity
import com.example.adiektivdeklation.data.local.entity.ExerciseStatEntity
import com.example.adiektivdeklation.data.local.entity.FlashcardProgressEntity
import com.example.adiektivdeklation.data.local.entity.NounEntity
import com.example.adiektivdeklation.data.local.entity.SettingEntity
import com.example.adiektivdeklation.data.local.entity.VerbEntity

@Database(
    entities = [
        NounEntity::class,
        AdjectiveEntity::class,
        VerbEntity::class,
        ExerciseStatEntity::class,
        SettingEntity::class,
        FlashcardProgressEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun nounDao(): NounDao
    abstract fun adjectiveDao(): AdjectiveDao
    abstract fun verbDao(): VerbDao
    abstract fun statsDao(): StatsDao
    abstract fun settingsDao(): SettingsDao
    abstract fun flashcardProgressDao(): FlashcardProgressDao

    companion object {
        /**
         * Adds flashcard Leitner progress without touching user words or statistics.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `flashcard_progress` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `mode` TEXT NOT NULL, `wordId` INTEGER NOT NULL, `box` INTEGER NOT NULL, `dueAt` INTEGER NOT NULL, `totalReviews` INTEGER NOT NULL, `correctReviews` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_flashcard_progress_mode_wordId` ON `flashcard_progress` (`mode`, `wordId`)"
                )
            }
        }

        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "adjektivtrainer.db"
                )
                    .createFromAsset("database/adjektivtrainer.db")
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
