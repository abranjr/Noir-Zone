package com.example.shared.repository

import com.example.core.data.GameStorageRepository
import com.example.core.util.BanglaUtils
import com.example.shared.model.AchievementCatalog
import com.example.shared.model.CoinTransaction
import com.example.shared.model.DailyLoginState
import com.example.shared.model.DailyMission
import com.example.shared.model.GameConstants
import com.example.shared.model.GameHistoryEntry
import com.example.shared.model.PlayerStatsSnapshot
import com.example.shared.model.SpecialEventState
import com.example.shared.model.StoreCatalog
import com.example.shared.model.TxStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Calendar

/**
 * Unified offline repository for Noir Zone's economy, transaction ledger, store,
 * daily login rewards, daily missions, achievements, lucky spin, special events,
 * player profile, statistics, history, and checksum-validated local backup/restore.
 */
class HubRepository(
    private val storage: GameStorageRepository,
    private val walletRepository: WalletRepository,
) {
    private val _snapshot = MutableStateFlow(PlayerStatsSnapshot())
    val snapshot: Flow<PlayerStatsSnapshot> = _snapshot.asStateFlow()
    private val spinMutex = Mutex()

    suspend fun refresh() {
        val today = BanglaUtils.todayDateKey()
        val statsObj = runCatching {
            JSONObject(storage.getString(GameConstants.KEY_STATS_JSON) ?: "{}")
        }.getOrDefault(JSONObject())

        val streak = storage.getString(GameConstants.KEY_DAILY_STREAK)?.toIntOrNull() ?: 0
        val lastLoginDate = storage.getString(GameConstants.KEY_DAILY_LAST_DATE) ?: ""
        val owned = parseCsv(storage.getString(GameConstants.KEY_OWNED_ITEMS))
        val equipped = parseCsv(storage.getString(GameConstants.KEY_EQUIPPED_ITEMS))
        val claimedAch = parseCsv(storage.getString(GameConstants.KEY_ACHIEVEMENTS_CLAIMED))
        val freeQuiz = storage.getString(GameConstants.KEY_FREE_QUIZ_HINTS)?.toIntOrNull() ?: 0
        val freeWord = storage.getString(GameConstants.KEY_FREE_WORD_HINTS)?.toIntOrNull() ?: 0
        val lastSpin = storage.getString(GameConstants.KEY_SPIN_LAST_DATE) ?: ""
        val playerName = storage.getString(GameConstants.KEY_PLAYER_NAME)?.takeIf { it.isNotBlank() } ?: "খেলোয়াড়"
        val history = loadHistory()
        val txs = loadTransactions()
        val missions = loadOrCreateDailyMissions(today)

        val ludoShortCount = parseCsv(storage.getString("ludo_short_completed_levels")).size
        val quizLvlCount = parseCsv(storage.getString(GameConstants.KEY_QUIZ_LEVELS_COMPLETED)).size
        val wordLvlCount = parseCsv(storage.getString(GameConstants.KEY_WORD_COMPLETED)).size
        val totalLevels = ludoShortCount + quizLvlCount + wordLvlCount

        val totalGames = statsObj.optInt("totalGames", 0)
        val totalWins = statsObj.optInt("totalWins", 0)
        val ludoWins = statsObj.optInt("ludoWins", 0)
        val quizCorrect = statsObj.optInt("quizCorrect", 0)
        val wordSolved = statsObj.optInt("wordSolved", wordLvlCount)

        val unlockedAch = buildSet {
            if (totalWins >= 1) add("first_win")
            if (quizCorrect >= 20) add("quiz_master")
            if (ludoWins >= 3) add("ludo_champ")
            if (wordSolved >= 10) add("puzzle_expert")
            if (totalGames >= 10) add("games_10")
            if (totalLevels >= 15) add("levels_15")
            if (streak >= 7) add("streak_7")
            if (owned.isNotEmpty()) add("shopper")
        }

        val weekKey = currentWeekKey()
        val claimedEvents = parseCsv(storage.getString(GameConstants.KEY_EVENTS_CLAIMED))
        val events = listOf(
            SpecialEventState(
                id = "ev_quiz_$weekKey",
                titleBn = "সাপ্তাহিক কুইজ চ্যালেঞ্জ",
                titleEn = "Weekly Quiz Sprint",
                descBn = "এই সপ্তাহে ১০টি কুইজ প্রশ্নের সঠিক উত্তর দিন",
                descEn = "Answer 10 Quiz questions correctly this week",
                durationBn = "চলমান সপ্তাহ",
                durationEn = "This week",
                target = 10,
                progress = quizCorrect.coerceAtMost(10),
                reward = 80,
                claimed = "ev_quiz_$weekKey" in claimedEvents,
            ),
            SpecialEventState(
                id = "ev_word_$weekKey",
                titleBn = "শব্দ ধাঁধা উৎসব",
                titleEn = "Word Puzzle Fest",
                descBn = "মোট ৫টি বাংলা শব্দ ধাঁধা সমাধান করুন",
                descEn = "Solve 5 Bangla Word Puzzles",
                durationBn = "চলমান সপ্তাহ",
                durationEn = "This week",
                target = 5,
                progress = wordSolved.coerceAtMost(5),
                reward = 75,
                claimed = "ev_word_$weekKey" in claimedEvents,
            ),
            SpecialEventState(
                id = "ev_ludo_$weekKey",
                titleBn = "লুডু চ্যাম্পিয়নস কাপ",
                titleEn = "Ludo Champions Cup",
                descBn = "যেকোনো ২টি লুডু খেলায় জয়ী হন",
                descEn = "Win any 2 Ludo matches",
                durationBn = "চলমান সপ্তাহ",
                durationEn = "This week",
                target = 2,
                progress = ludoWins.coerceAtMost(2),
                reward = 100,
                claimed = "ev_ludo_$weekKey" in claimedEvents,
            ),
        )

        _snapshot.value = PlayerStatsSnapshot(
            playerName = playerName,
            totalGamesPlayed = totalGames,
            totalWins = totalWins,
            totalLosses = statsObj.optInt("totalLosses", 0),
            totalCoinsEarned = statsObj.optInt("totalCoinsEarned", 0),
            ludoMatches = statsObj.optInt("ludoMatches", 0),
            ludoWins = ludoWins,
            quizAnswered = statsObj.optInt("quizAnswered", 0),
            quizCorrect = quizCorrect,
            wordSolved = wordSolved,
            carromMatches = statsObj.optInt("carromMatches", 0),
            carromWins = statsObj.optInt("carromWins", 0),
            snakesMatches = statsObj.optInt("snakesMatches", 0),
            snakesWins = statsObj.optInt("snakesWins", 0),
            freeQuizHints = freeQuiz,
            freeWordHints = freeWord,
            dailyLogin = DailyLoginState(
                streakDay = streak.coerceIn(0, 7),
                lastClaimDate = lastLoginDate,
                claimedToday = lastLoginDate == today,
            ),
            lastSpinDate = lastSpin,
            ownedItemIds = owned,
            equippedItemIds = equipped,
            unlockedAchievementIds = unlockedAch,
            claimedAchievementIds = claimedAch,
            history = history,
            transactions = txs,
            missions = missions,
            events = events,
        )
    }

    suspend fun grantRewardOnce(
        idempotencyKey: String,
        amount: Int,
        sourceBn: String,
        sourceEn: String,
    ): Boolean {
        if (amount <= 0) return false
        val claimed = parseCsv(storage.getString(GameConstants.KEY_CLAIMED_REWARD_IDS)).toMutableSet()
        if (idempotencyKey in claimed) return false
        claimed.add(idempotencyKey)
        storage.putString(GameConstants.KEY_CLAIMED_REWARD_IDS, claimed.toList().takeLast(300).joinToString(","))
        walletRepository.addCoins(amount)
        recordEarnedCoinsStat(amount)
        recordTransaction(CoinTransaction(idempotencyKey, amount, sourceBn, sourceEn, TxStatus.SUCCESS, System.currentTimeMillis()))
        refresh()
        return true
    }

    suspend fun earnCoins(amount: Int, sourceBn: String, sourceEn: String) {
        if (amount <= 0) return
        walletRepository.addCoins(amount)
        recordEarnedCoinsStat(amount)
        val id = "earn_${System.currentTimeMillis()}_${(100..999).random()}"
        recordTransaction(CoinTransaction(id, amount, sourceBn, sourceEn, TxStatus.SUCCESS, System.currentTimeMillis()))
        refresh()
    }

    suspend fun spendCoins(amount: Int, sourceBn: String, sourceEn: String): Boolean {
        if (amount <= 0) return true
        val ok = walletRepository.spendCoins(amount)
        val id = "spend_${System.currentTimeMillis()}_${(100..999).random()}"
        recordTransaction(
            CoinTransaction(
                id = id,
                amount = -amount,
                sourceBn = sourceBn,
                sourceEn = sourceEn,
                status = if (ok) TxStatus.SUCCESS else TxStatus.FAILED,
                timestamp = System.currentTimeMillis(),
            ),
        )
        refresh()
        return ok
    }

    suspend fun consumeFreeQuizHint(): Boolean {
        val current = storage.getString(GameConstants.KEY_FREE_QUIZ_HINTS)?.toIntOrNull() ?: 0
        if (current <= 0) return false
        storage.putString(GameConstants.KEY_FREE_QUIZ_HINTS, (current - 1).toString())
        refresh()
        return true
    }

    suspend fun consumeFreeWordHint(): Boolean {
        val current = storage.getString(GameConstants.KEY_FREE_WORD_HINTS)?.toIntOrNull() ?: 0
        if (current <= 0) return false
        storage.putString(GameConstants.KEY_FREE_WORD_HINTS, (current - 1).toString())
        refresh()
        return true
    }

    suspend fun purchaseStoreItem(itemId: String): Boolean {
        val item = StoreCatalog.items.firstOrNull { it.id == itemId } ?: return false
        val isConsumablePack = itemId == "quiz_hint_pack" || itemId == "word_hint_pack"
        val owned = parseCsv(storage.getString(GameConstants.KEY_OWNED_ITEMS)).toMutableSet()
        if (!isConsumablePack && itemId in owned) return false

        val paid = spendCoins(item.price, "স্টোর: ${item.titleBn}", "Store: ${item.titleEn}")
        if (!paid) return false

        owned.add(itemId)
        storage.putString(GameConstants.KEY_OWNED_ITEMS, owned.joinToString(","))

        when (itemId) {
            "quiz_hint_pack" -> {
                val prev = storage.getString(GameConstants.KEY_FREE_QUIZ_HINTS)?.toIntOrNull() ?: 0
                storage.putString(GameConstants.KEY_FREE_QUIZ_HINTS, (prev + 3).toString())
            }
            "word_hint_pack" -> {
                val prev = storage.getString(GameConstants.KEY_FREE_WORD_HINTS)?.toIntOrNull() ?: 0
                storage.putString(GameConstants.KEY_FREE_WORD_HINTS, (prev + 3).toString())
            }
            else -> {
                val equipped = parseCsv(storage.getString(GameConstants.KEY_EQUIPPED_ITEMS)).toMutableSet()
                equipped.add(itemId)
                storage.putString(GameConstants.KEY_EQUIPPED_ITEMS, equipped.joinToString(","))
            }
        }
        refresh()
        return true
    }

    suspend fun toggleEquipItem(itemId: String) {
        val owned = parseCsv(storage.getString(GameConstants.KEY_OWNED_ITEMS))
        if (itemId !in owned) return
        val equipped = parseCsv(storage.getString(GameConstants.KEY_EQUIPPED_ITEMS)).toMutableSet()
        if (!equipped.remove(itemId)) equipped.add(itemId)
        storage.putString(GameConstants.KEY_EQUIPPED_ITEMS, equipped.joinToString(","))
        refresh()
    }

    suspend fun claimDailyLoginReward(): Int {
        val today = BanglaUtils.todayDateKey()
        val last = storage.getString(GameConstants.KEY_DAILY_LAST_DATE) ?: ""
        if (last == today) return 0

        val prevStreak = storage.getString(GameConstants.KEY_DAILY_STREAK)?.toIntOrNull() ?: 0
        // Gentle rule: preserve up to same cycle progression without harsh reset on occasional missed day
        val nextDay = if (prevStreak in 1..6) prevStreak + 1 else 1
        val reward = DailyLoginState.rewardsByDay.getOrElse(nextDay - 1) { 25 }

        storage.putString(GameConstants.KEY_DAILY_STREAK, nextDay.toString())
        storage.putString(GameConstants.KEY_DAILY_LAST_DATE, today)
        grantRewardOnce(
            idempotencyKey = "daily_login_$today",
            amount = reward,
            sourceBn = "ডেইলি লগইন (দিন ${BanglaUtils.toBanglaDigits(nextDay)})",
            sourceEn = "Daily Login (Day $nextDay)",
        )
        return reward
    }

    suspend fun claimMission(missionId: String): Boolean {
        val today = BanglaUtils.todayDateKey()
        val missions = loadOrCreateDailyMissions(today).toMutableList()
        val idx = missions.indexOfFirst { it.id == missionId }
        if (idx == -1) return false
        val m = missions[idx]
        if (m.claimed || m.progress < m.target) return false
        missions[idx] = m.copy(claimed = true)
        saveDailyMissions(today, missions)
        return grantRewardOnce(
            idempotencyKey = "mission_${today}_${m.id}",
            amount = m.reward,
            sourceBn = "মিশন: ${m.titleBn}",
            sourceEn = "Mission: ${m.titleEn}",
        )
    }

    suspend fun claimAchievement(achId: String): Boolean {
        val def = AchievementCatalog.all.firstOrNull { it.id == achId } ?: return false
        refresh()
        val snap = _snapshot.value
        if (achId !in snap.unlockedAchievementIds || achId in snap.claimedAchievementIds) return false
        val claimed = snap.claimedAchievementIds.toMutableSet().apply { add(achId) }
        storage.putString(GameConstants.KEY_ACHIEVEMENTS_CLAIMED, claimed.joinToString(","))
        return grantRewardOnce(
            idempotencyKey = "ach_$achId",
            amount = def.reward,
            sourceBn = "অর্জন: ${def.titleBn}",
            sourceEn = "Achievement: ${def.titleEn}",
        )
    }

    suspend fun claimEvent(eventId: String): Boolean {
        refresh()
        val ev = _snapshot.value.events.firstOrNull { it.id == eventId } ?: return false
        if (ev.claimed || ev.progress < ev.target) return false
        val claimed = parseCsv(storage.getString(GameConstants.KEY_EVENTS_CLAIMED)).toMutableSet()
        claimed.add(eventId)
        storage.putString(GameConstants.KEY_EVENTS_CLAIMED, claimed.joinToString(","))
        return grantRewardOnce(
            idempotencyKey = "event_$eventId",
            amount = ev.reward,
            sourceBn = "ইভেন্ট: ${ev.titleBn}",
            sourceEn = "Event: ${ev.titleEn}",
        )
    }

    suspend fun startDailySpin(wheelRewards: List<Int>): Pair<Int, Int>? = spinMutex.withLock {
        if (wheelRewards.isEmpty()) return@withLock null
        val today = BanglaUtils.todayDateKey()
        if (storage.getString(GameConstants.KEY_SPIN_LAST_DATE) == today) return@withLock null
        settlePendingSpinUnlocked()
        val index = wheelRewards.indices.random()
        val reward = wheelRewards[index]
        val pending = JSONObject().apply {
            put("date", today)
            put("index", index)
            put("reward", reward)
        }
        storage.putString(GameConstants.KEY_SPIN_LAST_DATE, today)
        storage.putString(GameConstants.KEY_PENDING_SPIN_JSON, pending.toString())
        refresh()
        index to reward
    }

    suspend fun settlePendingSpin(): Int = spinMutex.withLock {
        settlePendingSpinUnlocked()
    }

    private suspend fun settlePendingSpinUnlocked(): Int {
        val raw = storage.getString(GameConstants.KEY_PENDING_SPIN_JSON)
        if (raw.isNullOrBlank()) return 0
        // Clear pending marker before granting so concurrent/repeated calls never double-grant.
        storage.putString(GameConstants.KEY_PENDING_SPIN_JSON, "")
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return 0
        val date = obj.optString("date", "").ifBlank { return 0 }
        val reward = obj.optInt("reward", 0)
        if (reward <= 0) return 0
        val granted = grantRewardOnce(
            idempotencyKey = "spin_$date",
            amount = reward,
            sourceBn = "লাকি স্পিন পুরস্কার",
            sourceEn = "Lucky Spin Reward",
        )
        return if (granted) reward else 0
    }

    suspend fun performDailySpin(wheelRewards: List<Int>): Pair<Int, Int>? {
        val result = startDailySpin(wheelRewards) ?: return null
        settlePendingSpin()
        return result
    }

    suspend fun recordGameResult(
        game: String,
        won: Boolean,
        scoreValue: Int,
        summaryBn: String,
        summaryEn: String,
        quizAnsweredDelta: Int = 0,
        quizCorrectDelta: Int = 0,
        wordSolvedDelta: Int = 0,
        levelsDelta: Int = 0,
    ) {
        val statsObj = runCatching {
            JSONObject(storage.getString(GameConstants.KEY_STATS_JSON) ?: "{}")
        }.getOrDefault(JSONObject())
        statsObj.put("totalGames", statsObj.optInt("totalGames", 0) + 1)
        if (won) statsObj.put("totalWins", statsObj.optInt("totalWins", 0) + 1)
        else statsObj.put("totalLosses", statsObj.optInt("totalLosses", 0) + 1)
        when (game) {
            "LUDO" -> {
                statsObj.put("ludoMatches", statsObj.optInt("ludoMatches", 0) + 1)
                if (won) statsObj.put("ludoWins", statsObj.optInt("ludoWins", 0) + 1)
            }
            "QUIZ" -> {
                statsObj.put("quizAnswered", statsObj.optInt("quizAnswered", 0) + quizAnsweredDelta)
                statsObj.put("quizCorrect", statsObj.optInt("quizCorrect", 0) + quizCorrectDelta)
            }
            "WORD" -> {
                statsObj.put("wordSolved", statsObj.optInt("wordSolved", 0) + wordSolvedDelta)
            }
            "CARROM" -> {
                statsObj.put("carromMatches", statsObj.optInt("carromMatches", 0) + 1)
                if (won) statsObj.put("carromWins", statsObj.optInt("carromWins", 0) + 1)
            }
            "SNAKES" -> {
                statsObj.put("snakesMatches", statsObj.optInt("snakesMatches", 0) + 1)
                if (won) statsObj.put("snakesWins", statsObj.optInt("snakesWins", 0) + 1)
            }
        }
        storage.putString(GameConstants.KEY_STATS_JSON, statsObj.toString())

        // Update daily missions progress
        val today = BanglaUtils.todayDateKey()
        val missions = loadOrCreateDailyMissions(today).map { m ->
            val add = when (m.id) {
                "m_quiz" -> if (game == "QUIZ") 1 else 0
                "m_word" -> if (game == "WORD" && won) 1 else 0
                "m_ludo" -> if (game == "LUDO" && won) 1 else 0
                "m_lvl" -> levelsDelta
                else -> 0
            }
            if (add > 0) m.copy(progress = (m.progress + add).coerceAtMost(m.target)) else m
        }
        saveDailyMissions(today, missions)

        // Append deduplicated game history
        val history = loadHistory().toMutableList()
        val entry = GameHistoryEntry(
            id = "hist_${System.currentTimeMillis()}_${(10..99).random()}",
            game = game,
            summaryBn = summaryBn,
            summaryEn = summaryEn,
            scoreValue = scoreValue,
            won = won,
            dateKey = today,
            timestamp = System.currentTimeMillis(),
        )
        history.add(0, entry)
        saveHistory(history.take(60))
        refresh()
    }

    suspend fun exportBackupJson(): String {
        val keys = listOf(
            GameConstants.KEY_COINS, GameConstants.KEY_PLAYER_NAME, GameConstants.KEY_LANGUAGE,
            GameConstants.KEY_SOUND, GameConstants.KEY_MUSIC, GameConstants.KEY_VIBRATION,
            GameConstants.KEY_ANIMATIONS, GameConstants.KEY_GAMES_WON, GameConstants.KEY_WORD_COMPLETED,
            GameConstants.KEY_WORD_DAILY_DATE, "ludo_short_completed_levels",
            GameConstants.KEY_QUIZ_LEVELS_COMPLETED, GameConstants.KEY_OWNED_ITEMS,
            GameConstants.KEY_EQUIPPED_ITEMS, GameConstants.KEY_DAILY_STREAK,
            GameConstants.KEY_DAILY_LAST_DATE, GameConstants.KEY_ACHIEVEMENTS_CLAIMED,
            GameConstants.KEY_STATS_JSON, GameConstants.KEY_TRANSACTIONS, GameConstants.KEY_HISTORY_JSON,
            GameConstants.KEY_FREE_QUIZ_HINTS, GameConstants.KEY_FREE_WORD_HINTS,
            GameConstants.KEY_EVENTS_CLAIMED,
        )
        val dataObj = JSONObject()
        keys.forEach { k ->
            storage.getString(k)?.let { dataObj.put(k, it) }
        }
        val payload = dataObj.toString()
        val wrapper = JSONObject().apply {
            put("app", "NoirZone")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("checksum", sha256(payload))
            put("data", payload)
        }
        return wrapper.toString()
    }

    suspend fun importBackupJson(rawJson: String): Boolean {
        return try {
            val wrapper = JSONObject(rawJson)
            if (wrapper.optString("app") != "NoirZone") return false
            val payload = wrapper.getString("data")
            val expected = wrapper.getString("checksum")
            if (sha256(payload) != expected) return false
            val dataObj = JSONObject(payload)
            // Never allow backup to silently downgrade coins below existing unless higher/equal or empty
            val incomingCoins = dataObj.optString(GameConstants.KEY_COINS).toIntOrNull()
            val currentCoins = walletRepository.getCoins()
            dataObj.keys().forEach { key ->
                val value = dataObj.getString(key)
                if (key == GameConstants.KEY_COINS && incomingCoins != null && incomingCoins < currentCoins) {
                    return@forEach
                }
                storage.putString(key, value)
            }
            refresh()
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun recordEarnedCoinsStat(amount: Int) {
        val statsObj = runCatching {
            JSONObject(storage.getString(GameConstants.KEY_STATS_JSON) ?: "{}")
        }.getOrDefault(JSONObject())
        statsObj.put("totalCoinsEarned", statsObj.optInt("totalCoinsEarned", 0) + amount)
        storage.putString(GameConstants.KEY_STATS_JSON, statsObj.toString())
    }

    private suspend fun recordTransaction(tx: CoinTransaction) {
        val list = loadTransactions().toMutableList()
        if (list.any { it.id == tx.id }) return
        list.add(0, tx)
        val arr = JSONArray()
        list.take(80).forEach {
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("amount", it.amount)
                    put("sourceBn", it.sourceBn)
                    put("sourceEn", it.sourceEn)
                    put("status", it.status.name)
                    put("timestamp", it.timestamp)
                },
            )
        }
        storage.putString(GameConstants.KEY_TRANSACTIONS, arr.toString())
    }

    private suspend fun loadTransactions(): List<CoinTransaction> {
        val raw = storage.getString(GameConstants.KEY_TRANSACTIONS) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                CoinTransaction(
                    id = o.getString("id"),
                    amount = o.getInt("amount"),
                    sourceBn = o.optString("sourceBn", ""),
                    sourceEn = o.optString("sourceEn", ""),
                    status = runCatching { TxStatus.valueOf(o.optString("status", "SUCCESS")) }.getOrDefault(TxStatus.SUCCESS),
                    timestamp = o.optLong("timestamp", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun loadOrCreateDailyMissions(today: String): List<DailyMission> {
        val savedDate = storage.getString(GameConstants.KEY_DAILY_MISSIONS_DATE)
        if (savedDate == today) {
            val raw = storage.getString(GameConstants.KEY_DAILY_MISSIONS_JSON)
            if (!raw.isNullOrBlank()) {
                val parsed = runCatching {
                    val arr = JSONArray(raw)
                    (0 until arr.length()).map { i ->
                        val o = arr.getJSONObject(i)
                        DailyMission(
                            id = o.getString("id"),
                            titleBn = o.getString("titleBn"),
                            titleEn = o.getString("titleEn"),
                            target = o.getInt("target"),
                            progress = o.getInt("progress"),
                            reward = o.getInt("reward"),
                            claimed = o.getBoolean("claimed"),
                        )
                    }
                }.getOrNull()
                if (parsed != null) return parsed
            }
        }
        val fresh = listOf(
            DailyMission("m_quiz", "২টি কুইজ গেম খেলুন", "Complete 2 Quiz games", 2, 0, 40, false),
            DailyMission("m_word", "১টি শব্দ ধাঁধা সমাধান করুন", "Solve 1 Word Puzzle", 1, 0, 30, false),
            DailyMission("m_ludo", "১টি লুডু ম্যাচ জিতুন", "Win 1 Ludo match", 1, 0, 50, false),
            DailyMission("m_lvl", "২টি লেভেল সম্পন্ন করুন", "Complete 2 levels", 2, 0, 45, false),
        )
        saveDailyMissions(today, fresh)
        return fresh
    }

    private suspend fun saveDailyMissions(today: String, missions: List<DailyMission>) {
        val arr = JSONArray()
        missions.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("titleBn", m.titleBn)
                    put("titleEn", m.titleEn)
                    put("target", m.target)
                    put("progress", m.progress)
                    put("reward", m.reward)
                    put("claimed", m.claimed)
                },
            )
        }
        storage.putString(GameConstants.KEY_DAILY_MISSIONS_DATE, today)
        storage.putString(GameConstants.KEY_DAILY_MISSIONS_JSON, arr.toString())
    }

    private suspend fun loadHistory(): List<GameHistoryEntry> {
        val raw = storage.getString(GameConstants.KEY_HISTORY_JSON) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                GameHistoryEntry(
                    id = o.getString("id"),
                    game = o.getString("game"),
                    summaryBn = o.optString("summaryBn", ""),
                    summaryEn = o.optString("summaryEn", ""),
                    scoreValue = o.optInt("scoreValue", 0),
                    won = o.optBoolean("won", false),
                    dateKey = o.optString("dateKey", ""),
                    timestamp = o.optLong("timestamp", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun saveHistory(entries: List<GameHistoryEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("game", e.game)
                    put("summaryBn", e.summaryBn)
                    put("summaryEn", e.summaryEn)
                    put("scoreValue", e.scoreValue)
                    put("won", e.won)
                    put("dateKey", e.dateKey)
                    put("timestamp", e.timestamp)
                },
            )
        }
        storage.putString(GameConstants.KEY_HISTORY_JSON, arr.toString())
    }

    private fun parseCsv(raw: String?): Set<String> {
        return if (raw.isNullOrBlank()) emptySet()
        else raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    private fun currentWeekKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}_W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
