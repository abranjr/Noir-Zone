package com.example.features.quiz.data

import android.content.Context
import com.example.core.data.GameStorageRepository
import com.example.features.quiz.domain.QuizCategory
import com.example.features.quiz.domain.QuizQuestion
import com.example.features.quiz.domain.UnlimitedQuizGenerator
import com.example.shared.model.GameConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray

interface QuizRepository {
    suspend fun getQuestionsForCategory(category: QuizCategory, limit: Int = 10): List<QuizQuestion>
    suspend fun getNextUnlimitedQuestion(category: QuizCategory?, recentIds: Set<String>): QuizQuestion
    fun observeBestScores(): Flow<Map<QuizCategory, Int>>
    fun observeBestUnlimitedStreak(): Flow<Int>
    suspend fun recordScore(category: QuizCategory, score: Int)
    suspend fun recordUnlimitedStreak(streak: Int)
}

class LocalQuizRepository(
    private val context: Context,
    private val storage: GameStorageRepository,
) : QuizRepository {

    private var cachedQuestions: List<QuizQuestion>? = null

    private suspend fun loadAll(): List<QuizQuestion> = withContext(Dispatchers.IO) {
        cachedQuestions?.let { return@withContext it }
        val json = context.assets.open("quiz_questions.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(json)
        val parsed = (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optionsArr = obj.getJSONArray("options")
            val options = (0 until optionsArr.length()).map { j -> optionsArr.getString(j) }
            QuizQuestion(
                id = obj.getString("id"),
                category = QuizCategory.valueOf(obj.getString("category")),
                question = obj.getString("question"),
                options = options,
                answerIndex = obj.getInt("answerIndex"),
            )
        }
        cachedQuestions = parsed
        parsed
    }

    override suspend fun getQuestionsForCategory(category: QuizCategory, limit: Int): List<QuizQuestion> {
        return loadAll()
            .filter { it.category == category }
            .shuffled()
            .take(limit)
    }

    override suspend fun getNextUnlimitedQuestion(
        category: QuizCategory?,
        recentIds: Set<String>,
    ): QuizQuestion {
        val pool = loadAll().let { list ->
            if (category == null) list else list.filter { it.category == category }
        }
        val unseen = pool.filter { it.id !in recentIds }
        // Blend 45% curated bank questions (when unseen exist) with fresh procedural questions for endless variety
        return if (unseen.isNotEmpty() && Math.random() < 0.45) {
            unseen.random()
        } else {
            // Generate a fresh procedural question avoiding immediate duplicate text/id
            var candidate = UnlimitedQuizGenerator.nextQuestion(category)
            var tries = 0
            while (candidate.question in recentIds && tries < 6) {
                candidate = UnlimitedQuizGenerator.nextQuestion(category)
                tries++
            }
            candidate
        }
    }

    override fun observeBestScores(): Flow<Map<QuizCategory, Int>> {
        val flows = QuizCategory.entries.map { cat ->
            storage.observeString("${GameConstants.KEY_QUIZ_BEST_PREFIX}${cat.name}")
        }
        return combine(flows) { values ->
            QuizCategory.entries.mapIndexed { idx, cat ->
                cat to (values[idx]?.toIntOrNull() ?: 0)
            }.toMap()
        }
    }

    override fun observeBestUnlimitedStreak(): Flow<Int> {
        return storage.observeString(KEY_UNLIMITED_BEST_STREAK)
            .map { it?.toIntOrNull() ?: 0 }
    }

    override suspend fun recordScore(category: QuizCategory, score: Int) {
        val key = "${GameConstants.KEY_QUIZ_BEST_PREFIX}${category.name}"
        val prev = storage.getString(key)?.toIntOrNull() ?: 0
        if (score > prev) {
            storage.putString(key, score.toString())
        }
    }

    override suspend fun recordUnlimitedStreak(streak: Int) {
        val prev = storage.getString(KEY_UNLIMITED_BEST_STREAK)?.toIntOrNull() ?: 0
        if (streak > prev) {
            storage.putString(KEY_UNLIMITED_BEST_STREAK, streak.toString())
        }
    }

    companion object {
        private const val KEY_UNLIMITED_BEST_STREAK = "quiz_unlimited_best_streak"
    }
}
