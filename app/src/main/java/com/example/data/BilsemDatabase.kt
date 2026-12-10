package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryProgressEntity::class,
        UserStatsEntity::class,
        EarnedBadgeEntity::class,
        SessionHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BilsemDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `session_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `categoryId` TEXT,
                        `isMixedExam` INTEGER NOT NULL,
                        `isTimedExam` INTEGER NOT NULL,
                        `isPastExamMode` INTEGER NOT NULL,
                        `totalQuestions` INTEGER NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `starsEarned` INTEGER NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `categoryBreakdown` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: BilsemDatabase? = null

        fun getInstance(context: Context): BilsemDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BilsemDatabase::class.java,
                    "bilsem_zeka.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
