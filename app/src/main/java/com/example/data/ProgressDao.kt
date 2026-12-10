package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Query("SELECT * FROM category_progress")
    fun observeCategoryProgress(): Flow<List<CategoryProgressEntity>>

    @Query("SELECT * FROM category_progress WHERE categoryId = :categoryId LIMIT 1")
    suspend fun getCategoryProgress(categoryId: String): CategoryProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryProgress(entity: CategoryProgressEntity)

    @Query("SELECT * FROM user_stats WHERE id = 1")
    fun observeUserStats(): Flow<UserStatsEntity?>

    @Query("SELECT * FROM user_stats WHERE id = 1")
    suspend fun getUserStats(): UserStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserStats(stats: UserStatsEntity)

    @Query("SELECT * FROM earned_badges ORDER BY unlockedAt ASC")
    fun observeBadges(): Flow<List<EarnedBadgeEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBadge(badge: EarnedBadgeEntity): Long

    @Insert
    suspend fun insertSessionHistory(session: SessionHistoryEntity)

    @Query("SELECT * FROM session_history ORDER BY timestampMs DESC LIMIT 120")
    fun observeRecentSessions(): Flow<List<SessionHistoryEntity>>

    @Query("SELECT * FROM session_history ORDER BY timestampMs DESC LIMIT 200")
    suspend fun getAllSessionsOnce(): List<SessionHistoryEntity>

    @Query("SELECT * FROM category_progress")
    suspend fun getAllCategoryProgressOnce(): List<CategoryProgressEntity>

    @Query("SELECT * FROM earned_badges ORDER BY unlockedAt ASC")
    suspend fun getAllBadgesOnce(): List<EarnedBadgeEntity>

    @Query("SELECT COUNT(*) FROM session_history WHERE timestampMs >= :sinceMs")
    suspend fun countSessionsSince(sinceMs: Long): Int
}
