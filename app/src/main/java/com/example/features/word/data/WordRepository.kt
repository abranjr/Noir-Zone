package com.example.features.word.data

import android.content.Context
import com.example.core.data.GameStorageRepository
import com.example.core.util.BanglaUtils
import com.example.features.word.domain.WordLevel
import com.example.shared.model.GameConstants
import com.example.shared.model.GameDifficulty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class SavedWordPuzzle(
    val level: WordLevel,
    val isDaily: Boolean,
    val isUnlimited: Boolean,
    val difficulty: GameDifficulty,
    val elapsedSeconds: Int,
)

interface WordRepository {
    suspend fun getAllLevels(): List<WordLevel>
    suspend fun getUnlimitedPool(): List<WordLevel>
    suspend fun getNextUnlimitedLevel(
        recentIds: Set<String>,
        difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    ): WordLevel
    suspend fun getDailyLevel(): WordLevel
    fun observeCompletedIds(): Flow<Set<String>>
    fun observeUnlimitedSolvedCount(): Flow<Int>
    fun observeDailyCompletedToday(): Flow<Boolean>
    fun observeHasSavedPuzzle(): Flow<Boolean>
    suspend fun markLevelCompleted(id: String)
    suspend fun incrementUnlimitedSolved()
    suspend fun markDailyCompletedToday()
    suspend fun saveActivePuzzle(saved: SavedWordPuzzle)
    suspend fun loadSavedPuzzle(): SavedWordPuzzle?
    suspend fun clearSavedPuzzle()
}

class LocalWordRepository(
    private val context: Context,
    private val storage: GameStorageRepository,
) : WordRepository {

    private var cachedLevels: List<WordLevel>? = null
    private var cachedPool: List<WordLevel>? = null

    override suspend fun getAllLevels(): List<WordLevel> = withContext(Dispatchers.IO) {
        cachedLevels?.let { return@withContext it }
        val json = context.assets.open("word_levels.json").bufferedReader().use { it.readText() }
        val parsed = parseWordArray(json, startNumber = 1)
        cachedLevels = parsed
        parsed
    }

    override suspend fun getUnlimitedPool(): List<WordLevel> = withContext(Dispatchers.IO) {
        cachedPool?.let { return@withContext it }
        val classic = getAllLevels()
        val extraJson = context.assets.open("word_unlimited_bank.json").bufferedReader().use { it.readText() }
        val extras = parseWordArray(extraJson, startNumber = classic.size + 1)
        val combined = (classic + extras).distinctBy { it.word }
        cachedPool = combined
        combined
    }

    override suspend fun getNextUnlimitedLevel(
        recentIds: Set<String>,
        difficulty: GameDifficulty,
    ): WordLevel {
        val pool = getUnlimitedPool()
        val filteredByDiff = pool.filter { classifyDifficulty(it.word) == difficulty }.ifEmpty { pool }
        val savedSeen = loadSeenUnlimitedIds()
        var candidates = filteredByDiff.filter { it.id !in savedSeen && it.id !in recentIds }
        if (candidates.isEmpty()) {
            candidates = pool.filter { it.id !in savedSeen && it.id !in recentIds }
        }
        if (candidates.isEmpty()) {
            storage.remove(KEY_UNLIMITED_SEEN_IDS)
            candidates = filteredByDiff.filter { it.id !in recentIds }.ifEmpty { filteredByDiff }
        }
        val chosen = candidates.random()
        val nextSeen = if (savedSeen.size + 1 >= pool.size) setOf(chosen.id) else (savedSeen + chosen.id)
        storage.putString(KEY_UNLIMITED_SEEN_IDS, nextSeen.joinToString(","))
        return chosen
    }

    private fun classifyDifficulty(word: String): GameDifficulty {
        val clusters = BanglaUtils.splitGraphemeClusters(word)
        val hasJuktakkhor = word.contains('\u09CD')
        return when {
            clusters.size <= 3 && !hasJuktakkhor -> GameDifficulty.EASY
            clusters.size >= 5 || (clusters.size >= 4 && hasJuktakkhor) -> GameDifficulty.HARD
            else -> GameDifficulty.MEDIUM
        }
    }

    override suspend fun getDailyLevel(): WordLevel {
        val levels = getAllLevels()
        val idx = BanglaUtils.dailyLevelIndex(levels.size)
        return levels[idx]
    }

    override fun observeCompletedIds(): Flow<Set<String>> {
        return storage.observeString(GameConstants.KEY_WORD_COMPLETED).map { raw ->
            if (raw.isNullOrBlank()) emptySet()
            else raw.split(",").filter { it.isNotBlank() }.toSet()
        }
    }

    override fun observeUnlimitedSolvedCount(): Flow<Int> {
        return storage.observeString(KEY_UNLIMITED_SOLVED_COUNT).map { it?.toIntOrNull() ?: 0 }
    }

    override fun observeDailyCompletedToday(): Flow<Boolean> {
        return storage.observeString(GameConstants.KEY_WORD_DAILY_DATE).map { date ->
            date == BanglaUtils.todayDateKey()
        }
    }

    override fun observeHasSavedPuzzle(): Flow<Boolean> {
        return storage.observeString(KEY_SAVED_PUZZLE).map { !it.isNullOrBlank() }
    }

    override suspend fun markLevelCompleted(id: String) {
        val existing = storage.getString(GameConstants.KEY_WORD_COMPLETED)
            ?.split(",")?.filter { it.isNotBlank() }?.toMutableSet()
            ?: mutableSetOf()
        if (existing.add(id)) {
            storage.putString(GameConstants.KEY_WORD_COMPLETED, existing.joinToString(","))
        }
    }

    override suspend fun incrementUnlimitedSolved() {
        val current = storage.getString(KEY_UNLIMITED_SOLVED_COUNT)?.toIntOrNull() ?: 0
        storage.putString(KEY_UNLIMITED_SOLVED_COUNT, (current + 1).toString())
    }

    override suspend fun markDailyCompletedToday() {
        storage.putString(GameConstants.KEY_WORD_DAILY_DATE, BanglaUtils.todayDateKey())
    }

    override suspend fun saveActivePuzzle(saved: SavedWordPuzzle) {
        val obj = JSONObject().apply {
            put("id", saved.level.id)
            put("levelNumber", saved.level.levelNumber)
            put("word", saved.level.word)
            put("category", saved.level.category)
            put("hint", saved.level.hint)
            put("isDaily", saved.isDaily)
            put("isUnlimited", saved.isUnlimited)
            put("difficulty", saved.difficulty.name)
            put("elapsedSeconds", saved.elapsedSeconds)
        }
        storage.putString(KEY_SAVED_PUZZLE, obj.toString())
    }

    override suspend fun loadSavedPuzzle(): SavedWordPuzzle? {
        val raw = storage.getString(KEY_SAVED_PUZZLE) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            SavedWordPuzzle(
                level = WordLevel(
                    id = o.getString("id"),
                    levelNumber = o.optInt("levelNumber", 1),
                    word = o.getString("word"),
                    category = o.optString("category", ""),
                    hint = o.optString("hint", ""),
                ),
                isDaily = o.optBoolean("isDaily", false),
                isUnlimited = o.optBoolean("isUnlimited", false),
                difficulty = runCatching { GameDifficulty.valueOf(o.optString("difficulty", "MEDIUM")) }
                    .getOrDefault(GameDifficulty.MEDIUM),
                elapsedSeconds = o.optInt("elapsedSeconds", 0),
            )
        }.getOrNull()
    }

    override suspend fun clearSavedPuzzle() {
        storage.remove(KEY_SAVED_PUZZLE)
    }

    private suspend fun loadSeenUnlimitedIds(): Set<String> {
        val raw = storage.getString(KEY_UNLIMITED_SEEN_IDS)
        return if (raw.isNullOrBlank()) emptySet()
        else raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    private fun parseWordArray(json: String, startNumber: Int): List<WordLevel> {
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            WordLevel(
                id = obj.getString("id"),
                levelNumber = startNumber + i,
                word = obj.getString("word"),
                category = obj.getString("category"),
                hint = obj.getString("hint"),
            )
        }
    }

    companion object {
        private const val KEY_UNLIMITED_SEEN_IDS = "word_unlimited_seen_ids"
        private const val KEY_UNLIMITED_SOLVED_COUNT = "word_unlimited_solved_count"
        private const val KEY_SAVED_PUZZLE = "word_saved_puzzle_json"
    }
}
