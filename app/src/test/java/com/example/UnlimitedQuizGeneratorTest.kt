package com.example

import com.example.features.quiz.domain.QuizCategory
import com.example.features.quiz.domain.UnlimitedQuizGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class UnlimitedQuizGeneratorTest {

    @Test
    fun generatesValidQuestionsAcrossAllCategories() {
        val random = Random(42)
        QuizCategory.entries.forEach { category ->
            repeat(40) {
                val q = UnlimitedQuizGenerator.nextQuestion(category, random)
                assertEquals(category, q.category)
                assertTrue(q.question.isNotBlank())
                assertEquals(4, q.options.size)
                assertEquals(4, q.options.toSet().size) // All 4 options distinct!
                assertTrue(q.answerIndex in 0..3)
            }
        }
    }

    @Test
    fun mixedModeGeneratesUniqueIds() {
        val random = Random(7)
        val ids = (0 until 100).map { UnlimitedQuizGenerator.nextQuestion(null, random).id }
        assertEquals(100, ids.toSet().size)
    }

    @Test
    fun generatesAcrossAllDifficultyLevelsWithClues() {
        val random = Random(99)
        com.example.shared.model.GameDifficulty.entries.forEach { diff ->
            QuizCategory.entries.forEach { category ->
                val q = UnlimitedQuizGenerator.nextQuestion(category, random, difficulty = diff)
                assertEquals(4, q.options.size)
                assertTrue(q.answerIndex in 0..3)
                assertTrue(q.clueBn.isNotBlank())
                assertTrue(q.clueEn.isNotBlank())
            }
        }
    }
}
