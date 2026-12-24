package com.example.features.quiz.data

import android.content.Context
import com.example.core.data.GameStorageRepository
import com.example.features.quiz.domain.QuizCategory
import com.example.features.quiz.domain.QuizQuestion
import com.example.features.quiz.domain.UnlimitedQuizGenerator
import com.example.shared.model.GameConstants
import com.example.shared.model.GameDifficulty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class SavedQuizRound(
    val category: QuizCategory,
    val difficulty: GameDifficulty,
    val levelNumber: Int?,
    val questions: List<QuizQuestion>,
    val currentIndex: Int,
    val correctCount: Int,
    val answeredCount: Int,
)

interface QuizRepository {
    suspend fun getQuestionsForCategory(
        category: QuizCategory,
        limit: Int = 10,
        difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    ): List<QuizQuestion>

    suspend fun getNextUnlimitedQuestion(
        category: QuizCategory?,
        recentIds: Set<String>,
        difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    ): QuizQuestion

    fun observeBestScores(): Flow<Map<QuizCategory, Int>>
    fun observeBestUnlimitedStreak(): Flow<Int>
    fun observeCompletedLevels(): Flow<Set<Int>>
    fun observeHasSavedRound(): Flow<Boolean>
    suspend fun recordScore(category: QuizCategory, score: Int)
    suspend fun recordUnlimitedStreak(streak: Int)
    suspend fun markLevelCompleted(levelNumber: Int)
    suspend fun saveRound(round: SavedQuizRound)
    suspend fun loadSavedRound(): SavedQuizRound?
    suspend fun clearSavedRound()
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

    override suspend fun getQuestionsForCategory(
        category: QuizCategory,
        limit: Int,
        difficulty: GameDifficulty,
    ): List<QuizQuestion> {
        val curated = loadAll()
            .filter { it.category == category }
            .shuffled()
            .toMutableList()

        // Blend difficulty-scaled procedural questions so HARD/EASY feel noticeably distinct
        val curatedTarget = when (difficulty) {
            GameDifficulty.EASY -> (limit * 0.7).toInt().coerceAtLeast(1)
            GameDifficulty.MEDIUM -> (limit * 0.6).toInt().coerceAtLeast(1)
            GameDifficulty.HARD -> (limit * 0.4).toInt().coerceAtLeast(1)
        }
        val chosen = curated.take(curatedTarget).toMutableList()
        val seenText = chosen.map { it.question }.toMutableSet()
        var attempts = 0
        while (chosen.size < limit && attempts < 40) {
            val gen = UnlimitedQuizGenerator.nextQuestion(category, difficulty = difficulty)
            if (seenText.add(gen.question)) {
                chosen.add(gen)
            }
            attempts++
        }
        return chosen.shuffled().take(limit)
    }

    override suspend fun getNextUnlimitedQuestion(
        category: QuizCategory?,
        recentIds: Set<String>,
        difficulty: GameDifficulty,
    ): QuizQuestion {
        val pool = loadAll().let { list ->
            if (category == null) list else list.filter { it.category == category }
        }
        val unseen = pool.filter { it.id !in recentIds }
        val curatedChance = when (difficulty) {
            GameDifficulty.EASY -> 0.50
            GameDifficulty.MEDIUM -> 0.40
            GameDifficulty.HARD -> 0.25
        }
        return if (unseen.isNotEmpty() && Math.random() < curatedChance) {
            unseen.random()
        } else {
            var candidate = UnlimitedQuizGenerator.nextQuestion(category, difficulty = difficulty)
            var tries = 0
            while (candidate.question in recentIds && tries < 6) {
                candidate = UnlimitedQuizGenerator.nextQuestion(category, difficulty = difficulty)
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

    override fun observeCompletedLevels(): Flow<Set<Int>> {
        return storage.observeString(GameConstants.KEY_QUIZ_LEVELS_COMPLETED).map { raw ->
            if (raw.isNullOrBlank()) emptySet()
            else raw.split(",").mapNotNull { it.toIntOrNull() }.toSet()
        }
    }

    override fun observeHasSavedRound(): Flow<Boolean> {
        return storage.observeString(KEY_SAVED_ROUND).map { !it.isNullOrBlank() }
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

    override suspend fun markLevelCompleted(levelNumber: Int) {
        val raw = storage.getString(GameConstants.KEY_QUIZ_LEVELS_COMPLETED)
        val set = if (raw.isNullOrBlank()) mutableSetOf()
        else raw.split(",").mapNotNull { it.toIntOrNull() }.toMutableSet()
        if (set.add(levelNumber)) {
            storage.putString(GameConstants.KEY_QUIZ_LEVELS_COMPLETED, set.sorted().joinToString(","))
        }
    }

    override suspend fun saveRound(round: SavedQuizRound) {
        val qArr = JSONArray()
        round.questions.forEach { q ->
            val opts = JSONArray().apply { q.options.forEach { put(it) } }
            qArr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("category", q.category.name)
                    put("question", q.question)
                    put("options", opts)
                    put("answerIndex", q.answerIndex)
                    put("clueBn", q.clueBn)
                    put("clueEn", q.clueEn)
                },
            )
        }
        val root = JSONObject().apply {
            put("category", round.category.name)
            put("difficulty", round.difficulty.name)
            if (round.levelNumber != null) put("levelNumber", round.levelNumber)
            put("currentIndex", round.currentIndex)
            put("correctCount", round.correctCount)
            put("answeredCount", round.answeredCount)
            put("questions", qArr)
        }
        storage.putString(KEY_SAVED_ROUND, root.toString())
    }

    override suspend fun loadSavedRound(): SavedQuizRound? {
        val raw = storage.getString(KEY_SAVED_ROUND) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val qArr = root.getJSONArray("questions")
            val questions = (0 until qArr.length()).map { i ->
                val o = qArr.getJSONObject(i)
                val optsArr = o.getJSONArray("options")
                QuizQuestion(
                    id = o.getString("id"),
                    category = QuizCategory.valueOf(o.getString("category")),
                    question = o.getString("question"),
                    options = (0 until optsArr.length()).map { j -> optsArr.getString(j) },
                    answerIndex = o.getInt("answerIndex"),
                    clueBn = o.optString("clueBn", ""),
                    clueEn = o.optString("clueEn", ""),
                )
            }
            SavedQuizRound(
                category = QuizCategory.valueOf(root.getString("category")),
                difficulty = runCatching {
                    GameDifficulty.valueOf(root.optString("difficulty", "MEDIUM"))
                }.getOrDefault(GameDifficulty.MEDIUM),
                levelNumber = if (root.has("levelNumber")) root.getInt("levelNumber") else null,
                questions = questions,
                currentIndex = root.getInt("currentIndex"),
                correctCount = root.getInt("correctCount"),
                answeredCount = root.getInt("answeredCount"),
            )
        }.getOrNull()
    }

    override suspend fun clearSavedRound() {
        storage.remove(KEY_SAVED_ROUND)
    }

    companion object {
        private const val KEY_UNLIMITED_BEST_STREAK = "quiz_unlimited_best_streak"
        private const val KEY_SAVED_ROUND = "quiz_saved_round_json"
    }
}
