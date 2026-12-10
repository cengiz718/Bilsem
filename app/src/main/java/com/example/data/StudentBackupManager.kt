package com.example.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class RestoreSummary(
    val restoredCategories: Int,
    val restoredBadges: Int,
    val restoredSessions: Int
)

object StudentBackupManager {

    private const val AUTO_BACKUP_FILE = "auto_backup_latest.json"

    suspend fun autoSaveSnapshot(context: Context, db: BilsemDatabase) = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJson(db)
            File(context.filesDir, AUTO_BACKUP_FILE).writeText(json)
        }.onFailure { err ->
            CrashAndErrorLogger.logError(context, "StudentBackup", "Otomatik yedekleme hatası", err)
        }
    }

    fun getLastAutoBackupTimestamp(context: Context): Long? {
        val file = File(context.filesDir, AUTO_BACKUP_FILE)
        return if (file.exists() && file.length() > 0L) file.lastModified() else null
    }

    suspend fun restoreLatestAutoBackup(context: Context, db: BilsemDatabase): RestoreSummary? =
        withContext(Dispatchers.IO) {
            val file = File(context.filesDir, AUTO_BACKUP_FILE)
            if (!file.exists()) return@withContext null
            restoreFromJson(context, db, file.readText())
        }

    suspend fun buildBackupJson(db: BilsemDatabase): String = withContext(Dispatchers.IO) {
        val dao = db.progressDao()
        val stats = dao.getUserStats() ?: UserStatsEntity()
        val cats = dao.getAllCategoryProgressOnce()
        val badges = dao.getAllBadgesOnce()
        val sessions = dao.getAllSessionsOnce()

        val root = JSONObject().apply {
            put("schemaVersion", 2)
            put("exportedAtMs", System.currentTimeMillis())
            put(
                "userStats",
                JSONObject().apply {
                    put("totalStars", stats.totalStars)
                    put("totalGamesCompleted", stats.totalGamesCompleted)
                    put("currentStreak", stats.currentStreak)
                    put("bestMixedExamScore", stats.bestMixedExamScore)
                }
            )
            put(
                "categoryProgress",
                JSONArray().apply {
                    cats.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("categoryId", c.categoryId)
                                put("starsEarned", c.starsEarned)
                                put("questionsSolved", c.questionsSolved)
                                put("correctAnswers", c.correctAnswers)
                                put("bestScoreOutOfMax", c.bestScoreOutOfMax)
                                put("unlockedLevel", c.unlockedLevel)
                                put("lastPlayedAt", c.lastPlayedAt)
                            }
                        )
                    }
                }
            )
            put(
                "earnedBadges",
                JSONArray().apply {
                    badges.forEach { b ->
                        put(
                            JSONObject().apply {
                                put("badgeId", b.badgeId)
                                put("unlockedAt", b.unlockedAt)
                            }
                        )
                    }
                }
            )
            put(
                "sessionHistory",
                JSONArray().apply {
                    sessions.forEach { s ->
                        put(
                            JSONObject().apply {
                                put("timestampMs", s.timestampMs)
                                put("categoryId", s.categoryId ?: JSONObject.NULL)
                                put("isMixedExam", s.isMixedExam)
                                put("isTimedExam", s.isTimedExam)
                                put("isPastExamMode", s.isPastExamMode)
                                put("totalQuestions", s.totalQuestions)
                                put("correctCount", s.correctCount)
                                put("starsEarned", s.starsEarned)
                                put("durationSeconds", s.durationSeconds)
                                put("categoryBreakdown", s.categoryBreakdown)
                            }
                        )
                    }
                }
            )
        }
        root.toString(2)
    }

    suspend fun restoreFromJson(
        context: Context,
        db: BilsemDatabase,
        rawJson: String
    ): RestoreSummary = withContext(Dispatchers.IO) {
        val root = JSONObject(rawJson)
        val dao = db.progressDao()

        var catCount = 0
        var badgeCount = 0
        var sessionCount = 0

        db.withTransaction {
            val statsObj = root.optJSONObject("userStats")
            if (statsObj != null) {
                val existing = dao.getUserStats() ?: UserStatsEntity()
                dao.upsertUserStats(
                    existing.copy(
                        totalStars = maxOf(existing.totalStars, statsObj.optInt("totalStars", 0)),
                        totalGamesCompleted = maxOf(existing.totalGamesCompleted, statsObj.optInt("totalGamesCompleted", 0)),
                        currentStreak = maxOf(existing.currentStreak, statsObj.optInt("currentStreak", 0)),
                        bestMixedExamScore = maxOf(existing.bestMixedExamScore, statsObj.optInt("bestMixedExamScore", 0))
                    )
                )
            }

            val catsArr = root.optJSONArray("categoryProgress")
            if (catsArr != null) {
                for (i in 0 until catsArr.length()) {
                    val o = catsArr.optJSONObject(i) ?: continue
                    val catId = o.optString("categoryId", "")
                    if (catId.isBlank()) continue
                    val prev = dao.getCategoryProgress(catId) ?: CategoryProgressEntity(categoryId = catId)
                    dao.upsertCategoryProgress(
                        prev.copy(
                            starsEarned = maxOf(prev.starsEarned, o.optInt("starsEarned", 0)),
                            questionsSolved = maxOf(prev.questionsSolved, o.optInt("questionsSolved", 0)),
                            correctAnswers = maxOf(prev.correctAnswers, o.optInt("correctAnswers", 0)),
                            bestScoreOutOfMax = maxOf(prev.bestScoreOutOfMax, o.optInt("bestScoreOutOfMax", 0)),
                            unlockedLevel = maxOf(prev.unlockedLevel, o.optInt("unlockedLevel", 1)).coerceIn(1, 3),
                            lastPlayedAt = maxOf(prev.lastPlayedAt, o.optLong("lastPlayedAt", 0L))
                        )
                    )
                    catCount++
                }
            }

            val badgeArr = root.optJSONArray("earnedBadges")
            if (badgeArr != null) {
                for (i in 0 until badgeArr.length()) {
                    val o = badgeArr.optJSONObject(i) ?: continue
                    val bid = o.optString("badgeId", "")
                    if (bid.isBlank()) continue
                    val inserted = dao.insertBadge(
                        EarnedBadgeEntity(
                            badgeId = bid,
                            unlockedAt = o.optLong("unlockedAt", System.currentTimeMillis())
                        )
                    )
                    if (inserted != -1L) badgeCount++
                }
            }

            val existingTimestamps = dao.getAllSessionsOnce().map { it.timestampMs }.toHashSet()
            val sessArr = root.optJSONArray("sessionHistory")
            if (sessArr != null) {
                for (i in 0 until sessArr.length()) {
                    val o = sessArr.optJSONObject(i) ?: continue
                    val ts = o.optLong("timestampMs", 0L)
                    if (ts <= 0L || ts in existingTimestamps) continue
                    val catId = if (o.isNull("categoryId")) null else o.optString("categoryId").ifBlank { null }
                    dao.insertSessionHistory(
                        SessionHistoryEntity(
                            timestampMs = ts,
                            categoryId = catId,
                            isMixedExam = o.optBoolean("isMixedExam", false),
                            isTimedExam = o.optBoolean("isTimedExam", false),
                            isPastExamMode = o.optBoolean("isPastExamMode", false),
                            totalQuestions = o.optInt("totalQuestions", 0),
                            correctCount = o.optInt("correctCount", 0),
                            starsEarned = o.optInt("starsEarned", 0),
                            durationSeconds = o.optInt("durationSeconds", 1),
                            categoryBreakdown = o.optString("categoryBreakdown", "")
                        )
                    )
                    existingTimestamps.add(ts)
                    sessionCount++
                }
            }
        }
        autoSaveSnapshot(context, db)
        RestoreSummary(catCount, badgeCount, sessionCount)
    }
}
