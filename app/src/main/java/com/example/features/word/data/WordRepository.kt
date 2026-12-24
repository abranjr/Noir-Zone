package com.example.features.word.data

import android.content.Context
import com.example.core.data.GameStorageRepository
import com.example.core.util.BanglaUtils
import com.example.features.word.domain.WordLevel
import com.example.shared.model.GameConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray

interface WordRepository {
    suspend fun getAllLevels(): List<WordLevel>
    suspend fun getUnlimitedPool(): List<WordLevel>
    suspend fun getNextUnlimitedLevel(recentIds: Set<String>): WordLevel
    suspend fun getDailyLevel(): WordLevel
    fun observeCompletedIds(): Flow<Set<String>>
    fun observeUnlimitedSolvedCount(): Flow<Int>
    fun observeDailyCompletedToday(): Flow<Boolean>
    suspend fun markLevelCompleted(id: String)
    suspend fun incrementUnlimitedSolved()
    suspend fun markDailyCompletedToday()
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
        // Deduplicate by Bangla word string so the player gets a clean massive bank of unique words
        val combined = (classic + extras).distinctBy { it.word }
        cachedPool = combined
        combined
    }

    override suspend fun getNextUnlimitedLevel(recentIds: Set<String>): WordLevel {
        val pool = getUnlimitedPool()
        val savedSeen = loadSeenUnlimitedIds()
        var candidates = pool.filter { it.id !in savedSeen && it.id !in recentIds }
        // Once all 200 words have been played, reset the cycle smoothly so play stays truly endless!
        if (candidates.isEmpty()) {
            storage.remove(KEY_UNLIMITED_SEEN_IDS)
            candidates = pool.filter { it.id !in recentIds }.ifEmpty { pool }
        }
        val chosen = candidates.random()
        val nextSeen = if (savedSeen.size + 1 >= pool.size) setOf(chosen.id) else (savedSeen + chosen.id)
        storage.putString(KEY_UNLIMITED_SEEN_IDS, nextSeen.joinToString(","))
        return chosen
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
    }
}
