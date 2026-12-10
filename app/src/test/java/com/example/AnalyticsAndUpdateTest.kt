package com.example

import com.example.data.AppUpdateChecker
import com.example.data.CategoryProgressEntity
import com.example.data.SessionHistoryEntity
import com.example.data.UserStatsEntity
import com.example.domain.AnalyticsEngine
import com.example.domain.AreaMasteryStatus
import com.example.domain.BilsemCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsAndUpdateTest {

    @Test
    fun studentLevelProgressesWithStars() {
        val lvl1 = AnalyticsEngine.computeStudentLevel(0)
        assertEquals(1, lvl1.level)
        assertEquals(0, lvl1.starsInCurrentLevel)

        val lvl3 = AnalyticsEngine.computeStudentLevel(24)
        assertEquals(3, lvl3.level)
        assertEquals(4, lvl3.starsInCurrentLevel)
    }

    @Test
    fun parentWeeklyReportIdentifiesWeakAndStrongAreasAndWeeklyTotals() {
        val now = 1_700_000_000_000L
        val catProgress = mapOf(
            BilsemCategory.PATTERN.id to CategoryProgressEntity(
                categoryId = BilsemCategory.PATTERN.id,
                questionsSolved = 20,
                correctAnswers = 18
            ),
            BilsemCategory.CUBE_COUNTING.id to CategoryProgressEntity(
                categoryId = BilsemCategory.CUBE_COUNTING.id,
                questionsSolved = 10,
                correctAnswers = 4
            )
        )
        val sessions = listOf(
            SessionHistoryEntity(
                timestampMs = now - 60_000L,
                isMixedExam = true,
                isTimedExam = true,
                totalQuestions = 20,
                correctCount = 15,
                starsEarned = 3,
                durationSeconds = 240
            )
        )
        val report = AnalyticsEngine.buildParentWeeklyReport(
            categoryProgress = catProgress,
            sessions = sessions,
            userStats = UserStatsEntity(totalStars = 15, totalGamesCompleted = 3),
            nowMs = now
        )

        assertEquals(20, report.weeklyQuestionsSolved)
        assertEquals(15, report.weeklyCorrectCount)
        assertEquals(75, report.weeklyAccuracyPercent)
        assertEquals(1, report.weeklyTimedExamCount)
        assertEquals(7, report.dailyActivity.size)
        assertEquals(BilsemCategory.CUBE_COUNTING, report.weakAreas.first().category)
        assertEquals(AreaMasteryStatus.WEAK, report.weakAreas.first().status)
        assertEquals(BilsemCategory.PATTERN, report.strongAreas.first().category)
        assertTrue(report.preAssessmentReadinessPercent in 1..100)
        assertTrue(report.individualAssessmentReadinessPercent in 1..100)
        assertTrue(report.preAssessmentReadinessPercent > report.individualAssessmentReadinessPercent)
        assertTrue(report.shareableSummaryTr.contains("Veli Haftalık Gelişim Raporu"))
    }

    @Test
    fun updateCheckerResolvesGithubReposAndComparesVersions() {
        assertEquals(
            "https://api.github.com/repos/mehmet/bilsem-zeka/releases/latest",
            AppUpdateChecker.resolveEndpointUrl("mehmet/bilsem-zeka")
        )
        assertEquals(
            "https://api.github.com/repos/mehmet/bilsem-zeka/releases/latest",
            AppUpdateChecker.resolveEndpointUrl("https://github.com/mehmet/bilsem-zeka")
        )
        assertTrue(AppUpdateChecker.isNewerVersion("v1.2.0", "1.0"))
        assertTrue(AppUpdateChecker.isNewerVersion("1.0.1", "1.0"))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.0", "1.0"))
    }
}
