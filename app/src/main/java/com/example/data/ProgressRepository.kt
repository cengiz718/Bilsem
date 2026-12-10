package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProgressRepository(private val dao: ProgressDao) {

    val categoryProgressMap: Flow<Map<String, CategoryProgressEntity>> =
        dao.observeCategoryProgress().map { list ->
            list.associateBy { it.categoryId }
        }

    val userStats: Flow<UserStatsEntity> =
        dao.observeUserStats().map { it ?: UserStatsEntity() }

    val earnedBadgeIds: Flow<Set<String>> =
        dao.observeBadges().map { list -> list.map { it.badgeId }.toSet() }

    val recentSessions: Flow<List<SessionHistoryEntity>> =
        dao.observeRecentSessions()

    suspend fun recordSessionResult(
        categoryId: String?,
        isMixedExam: Boolean,
        isTimedExam: Boolean,
        isPastExamMode: Boolean,
        totalQuestions: Int,
        correctCount: Int,
        starsEarnedThisRound: Int,
        levelPlayed: Int,
        durationSeconds: Int,
        perCategoryStats: Map<String, Pair<Int, Int>>
    ): List<String> {
        val newlyUnlocked = mutableListOf<String>()
        val now = System.currentTimeMillis()

        val currentStats = dao.getUserStats() ?: UserStatsEntity()
        val updatedTotalStars = currentStats.totalStars + starsEarnedThisRound
        val updatedGames = currentStats.totalGamesCompleted + 1
        val updatedStreak = if (correctCount >= (totalQuestions + 1) / 2) {
            currentStats.currentStreak + 1
        } else {
            0
        }
        val updatedBestMixed = if (isMixedExam) {
            maxOf(currentStats.bestMixedExamScore, correctCount)
        } else {
            currentStats.bestMixedExamScore
        }

        dao.upsertUserStats(
            currentStats.copy(
                totalStars = updatedTotalStars,
                totalGamesCompleted = updatedGames,
                currentStreak = updatedStreak,
                bestMixedExamScore = updatedBestMixed
            )
        )

        if (categoryId != null) {
            val prev = dao.getCategoryProgress(categoryId) ?: CategoryProgressEntity(categoryId = categoryId)
            val shouldUnlockNext = correctCount >= (totalQuestions * 2) / 3 && levelPlayed >= prev.unlockedLevel
            val nextLevel = if (shouldUnlockNext) (prev.unlockedLevel + 1).coerceAtMost(3) else prev.unlockedLevel
            dao.upsertCategoryProgress(
                prev.copy(
                    starsEarned = prev.starsEarned + starsEarnedThisRound,
                    questionsSolved = prev.questionsSolved + totalQuestions,
                    correctAnswers = prev.correctAnswers + correctCount,
                    bestScoreOutOfMax = maxOf(prev.bestScoreOutOfMax, correctCount),
                    unlockedLevel = nextLevel,
                    lastPlayedAt = now
                )
            )
        } else {
            perCategoryStats.forEach { (catId, counts) ->
                val (solved, correct) = counts
                if (solved > 0) {
                    val prev = dao.getCategoryProgress(catId) ?: CategoryProgressEntity(categoryId = catId)
                    dao.upsertCategoryProgress(
                        prev.copy(
                            questionsSolved = prev.questionsSolved + solved,
                            correctAnswers = prev.correctAnswers + correct,
                            lastPlayedAt = now
                        )
                    )
                }
            }
        }

        val breakdownString = perCategoryStats.entries.joinToString(",") { (catId, pair) ->
            "$catId:${pair.second}/${pair.first}"
        }
        dao.insertSessionHistory(
            SessionHistoryEntity(
                timestampMs = now,
                categoryId = categoryId,
                isMixedExam = isMixedExam,
                isTimedExam = isTimedExam,
                isPastExamMode = isPastExamMode,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                starsEarned = starsEarnedThisRound,
                durationSeconds = durationSeconds.coerceAtLeast(1),
                categoryBreakdown = breakdownString
            )
        )

        suspend fun unlock(id: String) {
            val insertedId = dao.insertBadge(EarnedBadgeEntity(badgeId = id))
            if (insertedId != -1L) {
                newlyUnlocked.add(id)
            }
        }

        if (updatedGames >= 1) unlock("first_step")
        if (updatedTotalStars >= 10) unlock("star_collector_10")
        if (updatedTotalStars >= 30) unlock("star_master_30")
        if (correctCount == totalQuestions && totalQuestions >= 5) unlock("perfect_round")
        if (updatedStreak >= 3) unlock("streak_3")
        if (isMixedExam && correctCount >= 8) unlock("bilsem_champion")
        if (isTimedExam && correctCount * 10 >= totalQuestions * 6) unlock("timed_hero")

        val sevenDaysAgo = now - 7L * 24L * 60L * 60L * 1000L
        if (dao.countSessionsSince(sevenDaysAgo) >= 5) unlock("weekly_consistent")

        when (categoryId) {
            "pattern" -> if (correctCount >= 4) unlock("pattern_master")
            "matrix" -> if (correctCount >= 4) unlock("matrix_genius")
            "odd_one_out" -> if (correctCount >= 4) unlock("sharp_eye")
            "shadow" -> if (correctCount >= 4) unlock("shadow_detective")
            "symmetry" -> if (correctCount >= 4) unlock("mirror_wizard")
            "memory" -> if (correctCount >= 4) unlock("memory_hero")
            "part_whole" -> if (correctCount >= 4) unlock("part_whole_master")
            "coding" -> if (correctCount >= 4) unlock("coding_wizard")
            "rotation" -> if (correctCount >= 4) unlock("rotation_master")
            "cube_counting" -> if (correctCount >= 4) unlock("cube_counter")
        }

        return newlyUnlocked
    }
}
