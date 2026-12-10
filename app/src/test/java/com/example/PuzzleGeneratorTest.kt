package com.example

import com.example.domain.BilsemCategory
import com.example.domain.DifficultyLevel
import com.example.domain.PuzzleGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleGeneratorTest {

    @Test
    fun bankSizeIsAtLeastOneHundredThousandQuestions() {
        assertEquals(10, BilsemCategory.entries.size)
        assertTrue(PuzzleGenerator.TOTAL_QUESTION_BANK_SIZE >= 100_000)
        assertEquals(120_000, PuzzleGenerator.TOTAL_QUESTION_BANK_SIZE)
    }

    @Test
    fun allTenCategoriesAndThreeDifficultiesProduceValidSolvedQuestions() {
        for (category in BilsemCategory.entries) {
            for (level in 1..3) {
                val questions = PuzzleGenerator.generateCategorySession(
                    category = category,
                    level = level,
                    count = 20,
                    seed = 12345L + level
                )
                assertEquals(20, questions.size)
                questions.forEach { q ->
                    assertEquals("Expected 4 options for ${q.id}", 4, q.options.size)
                    assertEquals("Expected 4 distinct options for ${q.id}", 4, q.options.distinct().size)
                    assertTrue("Invalid correctOptionIndex for ${q.id}", q.correctOptionIndex in 0..3)
                    assertTrue("Expected step-by-step solutions for ${q.id}", q.solutionSteps.size >= 2)
                    assertEquals(DifficultyLevel.fromInt(level), q.difficulty)
                }
            }
        }
    }

    @Test
    fun mixedExamSupportsPastExamAndDifficultyFiltering() {
        val mixedExam = PuzzleGenerator.generateMixedExam(
            difficultyFilter = DifficultyLevel.MEDIUM,
            pastExamOnly = false,
            count = 50,
            seed = 999L
        )
        assertEquals(50, mixedExam.size)
        assertEquals(10, mixedExam.map { it.category }.distinct().size)
        assertTrue(mixedExam.all { it.difficulty == DifficultyLevel.MEDIUM })

        val pastExam = PuzzleGenerator.generateMixedExam(
            difficultyFilter = null,
            pastExamOnly = true,
            count = 30,
            seed = 777L
        )
        assertEquals(30, pastExam.size)
        pastExam.forEach { q ->
            assertNotNull("Expected past-exam tag for ${q.id}", q.examStyleTag)
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.solutionSteps.size >= 2)
        }
    }

    @Test
    fun studyBankPaginationCoversAllCategoriesDifficultiesAndPastYears() {
        val (allPage, allTotal) = PuzzleGenerator.getStudyBankPage(
            category = null,
            difficulty = null,
            pastExamOnly = false,
            pageIndex = 0,
            pageSize = 20
        )
        assertEquals(120_000, allTotal)
        assertEquals(20, allPage.size)

        val (_, hardTotal) = PuzzleGenerator.getStudyBankPage(
            category = null,
            difficulty = DifficultyLevel.HARD,
            pastExamOnly = false,
            pageIndex = 0,
            pageSize = 20
        )
        assertEquals(40_000, hardTotal)

        val (pastPage, pastTotal) = PuzzleGenerator.getStudyBankPage(
            category = null,
            difficulty = null,
            pastExamOnly = true,
            pageIndex = 5,
            pageSize = 20
        )
        assertEquals(15_000, pastTotal)
        assertEquals(20, pastPage.size)
        assertTrue(pastPage.all { it.examStyleTag != null })

        // Verify deterministic access across extreme indices in the 120k bank
        val first = PuzzleGenerator.generateQuestionAt(0)
        val middle = PuzzleGenerator.generateQuestionAt(60_000)
        val last = PuzzleGenerator.generateQuestionAt(119_999)
        listOf(first, middle, last).forEach { q ->
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.correctOptionIndex in 0..3)
            assertTrue(q.solutionSteps.size >= 2)
        }
    }

    @Test
    fun stageBasedExamsFilterCategoriesProperly() {
        val preExam = PuzzleGenerator.generateExamByStage(
            stage = com.example.domain.BilsemExamStage.PRE_ASSESSMENT,
            difficultyFilter = null,
            pastExamOnly = false,
            count = 30,
            seed = 101L
        )
        assertEquals(30, preExam.size)
        assertTrue(preExam.all { it.category.belongsToStage(com.example.domain.BilsemExamStage.PRE_ASSESSMENT) })

        val indExam = PuzzleGenerator.generateExamByStage(
            stage = com.example.domain.BilsemExamStage.INDIVIDUAL_ASSESSMENT,
            difficultyFilter = null,
            pastExamOnly = false,
            count = 30,
            seed = 202L
        )
        assertEquals(30, indExam.size)
        assertTrue(indExam.all { it.category.belongsToStage(com.example.domain.BilsemExamStage.INDIVIDUAL_ASSESSMENT) })
    }
}
