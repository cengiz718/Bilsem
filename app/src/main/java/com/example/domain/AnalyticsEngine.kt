package com.example.domain

import com.example.data.CategoryProgressEntity
import com.example.data.SessionHistoryEntity
import com.example.data.UserStatsEntity
import java.util.Calendar
import java.util.Locale

enum class AreaMasteryStatus(val labelTr: String) {
    WEAK("Destek Gerekli"),
    DEVELOPING("Gelişiyor"),
    STRONG("Güçlü Alan"),
    UNPLAYED("Henüz Çözülmedi")
}

data class CategoryInsight(
    val category: BilsemCategory,
    val solved: Int,
    val correct: Int,
    val accuracyPercent: Int,
    val status: AreaMasteryStatus,
    val recommendedLevel: Int
)

data class DailyActivityPoint(
    val dayLabelTr: String,
    val solvedCount: Int,
    val correctCount: Int
)

data class StudentLevelInfo(
    val level: Int,
    val titleTr: String,
    val totalStars: Int,
    val starsInCurrentLevel: Int,
    val starsPerLevel: Int,
    val progressFraction: Float
)

data class ParentWeeklyReport(
    val studentLevel: StudentLevelInfo,
    val categoryInsights: List<CategoryInsight>,
    val weakAreas: List<CategoryInsight>,
    val strongAreas: List<CategoryInsight>,
    val preAssessmentReadinessPercent: Int,
    val individualAssessmentReadinessPercent: Int,
    val weeklyQuestionsSolved: Int,
    val weeklyCorrectCount: Int,
    val weeklyAccuracyPercent: Int,
    val weeklyTotalMinutes: Int,
    val weeklySessionCount: Int,
    val weeklyTimedExamCount: Int,
    val accuracyDeltaPercent: Int?,
    val dailyActivity: List<DailyActivityPoint>,
    val parentRecommendationTr: String,
    val shareableSummaryTr: String,
    val recentSessions: List<SessionHistoryEntity>
)

object AnalyticsEngine {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun computeStudentLevel(totalStars: Int): StudentLevelInfo {
        val starsPerLevel = 10
        val level = (totalStars / starsPerLevel) + 1
        val starsInLevel = totalStars % starsPerLevel
        val title = when {
            level >= 10 -> "BİLSEM Büyük Ustası"
            level >= 7 -> "Zeka Şampiyonu"
            level >= 5 -> "Analitik Düşünür"
            level >= 3 -> "Zeka Yıldızı"
            level == 2 -> "Dikkat Avcısı"
            else -> "Minik Kaşif"
        }
        return StudentLevelInfo(
            level = level,
            titleTr = title,
            totalStars = totalStars,
            starsInCurrentLevel = starsInLevel,
            starsPerLevel = starsPerLevel,
            progressFraction = starsInLevel.toFloat() / starsPerLevel.toFloat()
        )
    }

    fun buildParentWeeklyReport(
        categoryProgress: Map<String, CategoryProgressEntity>,
        sessions: List<SessionHistoryEntity>,
        userStats: UserStatsEntity,
        nowMs: Long = System.currentTimeMillis()
    ): ParentWeeklyReport {
        val studentLevel = computeStudentLevel(userStats.totalStars)

        val insights = BilsemCategory.entries.map { cat ->
            val prog = categoryProgress[cat.id]
            val solved = prog?.questionsSolved ?: 0
            val correct = prog?.correctAnswers ?: 0
            val accuracy = if (solved > 0) ((correct * 100f) / solved).toInt().coerceIn(0, 100) else 0
            val status = when {
                solved == 0 -> AreaMasteryStatus.UNPLAYED
                accuracy < 65 -> AreaMasteryStatus.WEAK
                accuracy < 82 -> AreaMasteryStatus.DEVELOPING
                else -> AreaMasteryStatus.STRONG
            }
            val recLevel = when {
                accuracy < 55 -> 1
                accuracy < 80 -> 2
                else -> (prog?.unlockedLevel ?: 2).coerceIn(1, 3)
            }
            CategoryInsight(
                category = cat,
                solved = solved,
                correct = correct,
                accuracyPercent = accuracy,
                status = status,
                recommendedLevel = recLevel
            )
        }

        val weakAreas = insights
            .filter { it.status == AreaMasteryStatus.WEAK || it.status == AreaMasteryStatus.DEVELOPING }
            .sortedWith(compareBy<CategoryInsight> { it.accuracyPercent }.thenByDescending { it.solved })

        val strongAreas = insights
            .filter { it.status == AreaMasteryStatus.STRONG }
            .sortedByDescending { it.accuracyPercent }

        val weekStartMs = startOfDayOffset(nowMs, -6)
        val prevWeekStartMs = startOfDayOffset(nowMs, -13)

        val thisWeekSessions = sessions.filter { it.timestampMs >= weekStartMs }
        val prevWeekSessions = sessions.filter { it.timestampMs in prevWeekStartMs until weekStartMs }

        val weeklySolved = thisWeekSessions.sumOf { it.totalQuestions }
        val weeklyCorrect = thisWeekSessions.sumOf { it.correctCount }
        val weeklyAcc = if (weeklySolved > 0) ((weeklyCorrect * 100f) / weeklySolved).toInt() else 0
        val weeklyTotalSecs = thisWeekSessions.sumOf { it.durationSeconds }
        val weeklyMinutes = if (weeklyTotalSecs > 0) ((weeklyTotalSecs + 30) / 60).coerceAtLeast(1) else 0
        val weeklyTimedCount = thisWeekSessions.count { it.isTimedExam }

        val prevSolved = prevWeekSessions.sumOf { it.totalQuestions }
        val prevCorrect = prevWeekSessions.sumOf { it.correctCount }
        val delta = if (weeklySolved > 0 && prevSolved > 0) {
            val prevAcc = ((prevCorrect * 100f) / prevSolved).toInt()
            weeklyAcc - prevAcc
        } else null

        val dailyActivity = (6 downTo 0).map { daysAgo ->
            val dayStart = startOfDayOffset(nowMs, -daysAgo)
            val dayEnd = dayStart + DAY_MS
            val daySessions = thisWeekSessions.filter { it.timestampMs in dayStart until dayEnd }
            DailyActivityPoint(
                dayLabelTr = dayShortLabel(dayStart),
                solvedCount = daySessions.sumOf { it.totalQuestions },
                correctCount = daySessions.sumOf { it.correctCount }
            )
        }

        val topWeak = weakAreas.take(2)
        val unplayedCount = insights.count { it.status == AreaMasteryStatus.UNPLAYED }
        val recommendation = when {
            weeklySolved == 0 ->
                "Bu hafta henüz çalışma kaydı yok. Günde 10 soruluk Kolay seviye bir oyun veya Süreli BİLSEM Denemesi ile başlayabilirsiniz."
            topWeak.isNotEmpty() -> {
                val names = topWeak.joinToString(" ve ") { "${it.category.titleTr} (%${it.accuracyPercent})" }
                "Öğrencimizin bu dönem destek gerektiren alanları: $names. Bu alanlarda günde 10 dakika Kolay-Orta seviye çözümlü tekrar yapması önerilir."
            }
            unplayedCount > 0 ->
                "Çözülen alanlarda başarı çok yüksek (%$weeklyAcc)! Henüz denenmemiş $unplayedCount zeka alanını da keşfederek tüm 10 alanda denge sağlayabilirsiniz."
            else ->
                "Harika ilerleme! Tüm zeka alanlarında %$weeklyAcc başarı sağlandı. Süreli BİLSEM Denemeleri ile hız ve dikkat pratiğine devam edebilirsiniz."
        }

        val shareText = buildString {
            appendLine("Bilsem Zeka - Veli Haftalık Gelişim Raporu")
            appendLine("Seviye: ${studentLevel.level} (${studentLevel.titleTr}) · Toplam Yıldız: ${studentLevel.totalStars}")
            appendLine("Son 7 Gün: $weeklySolved soru, $weeklyCorrect doğru (%$weeklyAcc başarı), $weeklyMinutes dk çalışma, $weeklyTimedCount süreli deneme")
            if (topWeak.isNotEmpty()) {
                appendLine("Destek Gereken Alanlar: ${topWeak.joinToString(", ") { "${it.category.titleTr} (%${it.accuracyPercent})" }}")
            }
            if (strongAreas.isNotEmpty()) {
                appendLine("Güçlü Alanlar: ${strongAreas.take(3).joinToString(", ") { "${it.category.titleTr} (%${it.accuracyPercent})" }}")
            }
            appendLine("Öneri: $recommendation")
        }.trim()

        val preInsights = insights.filter { it.category.belongsToStage(BilsemExamStage.PRE_ASSESSMENT) && it.solved > 0 }
        val indInsights = insights.filter { it.category.belongsToStage(BilsemExamStage.INDIVIDUAL_ASSESSMENT) && it.solved > 0 }
        val preReadiness = if (preInsights.isEmpty()) 0 else preInsights.sumOf { it.accuracyPercent } / preInsights.size
        val indReadiness = if (indInsights.isEmpty()) 0 else indInsights.sumOf { it.accuracyPercent } / indInsights.size

        return ParentWeeklyReport(
            studentLevel = studentLevel,
            categoryInsights = insights,
            weakAreas = weakAreas,
            strongAreas = strongAreas,
            preAssessmentReadinessPercent = preReadiness,
            individualAssessmentReadinessPercent = indReadiness,
            weeklyQuestionsSolved = weeklySolved,
            weeklyCorrectCount = weeklyCorrect,
            weeklyAccuracyPercent = weeklyAcc,
            weeklyTotalMinutes = weeklyMinutes,
            weeklySessionCount = thisWeekSessions.size,
            weeklyTimedExamCount = weeklyTimedCount,
            accuracyDeltaPercent = delta,
            dailyActivity = dailyActivity,
            parentRecommendationTr = recommendation,
            shareableSummaryTr = shareText,
            recentSessions = sessions.take(10)
        )
    }

    private fun startOfDayOffset(nowMs: Long, dayOffset: Int): Long {
        val cal = Calendar.getInstance(Locale("tr", "TR")).apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun dayShortLabel(dayMs: Long): String {
        val cal = Calendar.getInstance(Locale("tr", "TR")).apply { timeInMillis = dayMs }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Pzt"
            Calendar.TUESDAY -> "Sal"
            Calendar.WEDNESDAY -> "Çar"
            Calendar.THURSDAY -> "Per"
            Calendar.FRIDAY -> "Cum"
            Calendar.SATURDAY -> "Cmt"
            Calendar.SUNDAY -> "Paz"
            else -> ""
        }
    }
}
