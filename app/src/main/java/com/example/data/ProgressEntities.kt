package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "category_progress")
data class CategoryProgressEntity(
    @PrimaryKey val categoryId: String,
    val starsEarned: Int = 0,
    val questionsSolved: Int = 0,
    val correctAnswers: Int = 0,
    val bestScoreOutOfMax: Int = 0,
    val unlockedLevel: Int = 1,
    val lastPlayedAt: Long = 0L
)

@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val id: Int = 1,
    val totalStars: Int = 0,
    val totalGamesCompleted: Int = 0,
    val currentStreak: Int = 0,
    val bestMixedExamScore: Int = 0
)

@Entity(tableName = "earned_badges")
data class EarnedBadgeEntity(
    @PrimaryKey val badgeId: String,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "session_history")
data class SessionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val categoryId: String? = null,
    val isMixedExam: Boolean = false,
    val isTimedExam: Boolean = false,
    val isPastExamMode: Boolean = false,
    val totalQuestions: Int = 0,
    val correctCount: Int = 0,
    val starsEarned: Int = 0,
    val durationSeconds: Int = 0,
    val categoryBreakdown: String = ""
)
