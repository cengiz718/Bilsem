package com.example

import com.example.domain.BilsemCategory
import com.example.domain.PuzzleGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleGeneratorTest {

    @Test
    fun allEightCategoriesAndLevelsProduceThirtyQuestionsWithSolutions() {
        for (category in BilsemCategory.entries) {
            for (level in 1..3) {
                val questions = PuzzleGenerator.generateCategorySession(
                    category = category,
                    level = level,
                    count = 30,
                    seed = 12345L + level
                )
                assertEquals(30, questions.size)
                questions.forEach { q ->
                    assertEquals("Expected 4 options for ${q.id}", 4, q.options.size)
                    assertEquals("Expected 4 distinct options for ${q.id}", 4, q.options.distinct().size)
                    assertTrue("Invalid correctOptionIndex for ${q.id}", q.correctOptionIndex in 0..3)
                    assertTrue("Expected step-by-step solutions for ${q.id}", q.solutionSteps.size >= 2)
                }
            }
        }
    }

    @Test
    fun mixedExamCoversAllEightCategoriesAndHasThirtyQuestions() {
        val exam = PuzzleGenerator.generateMixedExam(count = 30, seed = 999L)
        assertEquals(30, exam.size)
        assertEquals(8, exam.map { it.category }.distinct().size)
        exam.forEach { q ->
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.correctOptionIndex in 0..3)
            assertTrue(q.solutionSteps.size >= 2)
        }
    }

    @Test
    fun studyBankHasTwentyFourSolvedSamplesCoveringAllCategories() {
        val samples = PuzzleGenerator.generateStudyBankSamples()
        assertEquals(24, samples.size)
        assertEquals(8, samples.map { it.category }.distinct().size)
        samples.forEach { q ->
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.solutionSteps.size >= 2)
        }
    }
}
