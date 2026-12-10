package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryProgressEntity::class,
        UserStatsEntity::class,
        EarnedBadgeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BilsemDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: BilsemDatabase? = null

        fun getInstance(context: Context): BilsemDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BilsemDatabase::class.java,
                    "bilsem_zeka.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
