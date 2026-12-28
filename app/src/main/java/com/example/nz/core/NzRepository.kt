package com.example.nz.core

import com.example.core.data.GameStorageRepository
import com.example.core.util.BanglaUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Calendar
import java.util.UUID

/**
 * Single authoritative offline-first repository for NOIR ZONE v3.
 * Handles persistent player progress, secure coin ledger, idempotent reward claims,
 * independent 10-level progression per game, mission tracking, achievements,
 * daily streak, reward chest, daily lucky spin, cosmetics shop, and SHA-256 backup.
 */
class NzRepository(
    private val storage: GameStorageRepository,
) {
    private val mutex = Mutex()
    private val _snapshot = MutableStateFlow(NzSnapshot())
    val snapshot: StateFlow<NzSnapshot> = _snapshot.asStateFlow()

    companion object {
        private const val KEY_STATE = "nz_v3_state_json"
        private const val KEY_CLAIMED = "nz_v3_claimed_ids"
        private const val KEY_TX = "nz_v3_transactions_json"
    }

    suspend fun load() = mutex.withLock {
        val raw = storage.getString(KEY_STATE)
        val obj = runCatching { if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw) }.getOrDefault(JSONObject())
        val txList = loadTransactionsLocked()
        val snap = parseSnapshot(obj, txList)
        val normalized = normalizePeriodicStateLocked(snap, obj)
        _snapshot.value = normalized
    }

    private suspend fun normalizePeriodicStateLocked(snap: NzSnapshot, obj: JSONObject): NzSnapshot {
        val today = todayKey()
        val week = weekKey()
        val dailyDate = obj.optString("dailyDate", "")
        val weeklyKey = obj.optString("weeklyKey", "")

        var missionsChanged = false
        val dailyProgressMap = obj.optJSONObject("dailyProgress") ?: JSONObject()
        val weeklyProgressMap = obj.optJSONObject("weeklyProgress") ?: JSONObject()
        val specialProgressMap = obj.optJSONObject("specialProgress") ?: JSONObject()
        val claimedIds = loadClaimedIdsLocked()

        val activeDaily = if (dailyDate == today) dailyProgressMap else {
            missionsChanged = true
            JSONObject()
        }
        val activeWeekly = if (weeklyKey == week) weeklyProgressMap else {
            missionsChanged = true
            JSONObject()
        }

        val missionStates = NzCatalog.allMissions.map { def ->
            val pObj = when (def.period) {
                MissionPeriod.DAILY -> activeDaily
                MissionPeriod.WEEKLY -> activeWeekly
                MissionPeriod.SPECIAL -> specialProgressMap
            }
            val claimKey = missionClaimKey(def, today, week)
            MissionState(
                def = def,
                progress = pObj.optInt(def.id, 0).coerceAtMost(def.target),
                claimed = claimKey in claimedIds,
            )
        }

        val dailyCompletedCount = missionStates.count { it.def.period == MissionPeriod.DAILY && it.isComplete }
        val streak = snap.streak.copy(
            claimedToday = snap.streak.lastClaimDate == today,
            chestReady = dailyCompletedCount >= 2 && snap.streak.chestClaimedDate != today,
        ).also {
            it.spinClaimedTodayFlag = snap.streak.lastSpinDate == today
        }

        val achievements = computeAchievements(snap.copy(streak = streak), claimedIds)

        if (missionsChanged) {
            obj.put("dailyDate", today)
            obj.put("weeklyKey", week)
            obj.put("dailyProgress", activeDaily)
            obj.put("weeklyProgress", activeWeekly)
            storage.putString(KEY_STATE, obj.toString())
        }

        return snap.copy(
            missions = missionStates,
            achievements = achievements,
            streak = streak,
        )
    }

    suspend fun updateSettings(transform: (NzSettings) -> NzSettings) = mutex.withLock {
        val current = _snapshot.value
        val next = current.copy(settings = transform(current.settings))
        persistSnapshotLocked(next)
    }

    suspend fun setPlayerName(name: String) = mutex.withLock {
        val clean = name.trim().take(20).ifEmpty { "Player One" }
        persistSnapshotLocked(_snapshot.value.copy(playerName = clean))
    }

    suspend fun unlockLevelWithCoins(gameId: GameId, level: Int): Boolean = mutex.withLock {
        val current = _snapshot.value
        val stats = current.gameStats[gameId] ?: GameStats()
        val idx = level - 1
        if (idx !in stats.levels.indices) return@withLock false
        val target = stats.levels[idx]
        if (target.unlocked) return@withLock true
        if (level > 1 && !stats.levels[idx - 1].unlocked) return@withLock false
        if (current.coins < target.unlockCost) return@withLock false

        val updatedLevels = stats.levels.toMutableList()
        updatedLevels[idx] = target.copy(unlocked = true)
        val updatedMap = current.gameStats.toMutableMap().apply {
            put(gameId, stats.copy(levels = updatedLevels))
        }
        val next = applyCoinDeltaLocked(
            current.copy(gameStats = updatedMap),
            delta = -target.unlockCost,
            reasonEn = "Unlocked ${gameId.titleEn} L$level",
            reasonBn = "${gameId.titleBn} লেভেল ${BanglaUtils.toBanglaDigits(level)} আনলক",
        )
        persistSnapshotLocked(next)
        true
    }

    suspend fun spendHint(reasonEn: String, reasonBn: String): Boolean = mutex.withLock {
        val current = _snapshot.value
        if (current.freeHints > 0) {
            persistSnapshotLocked(current.copy(freeHints = current.freeHints - 1))
            return@withLock true
        }
        if (current.coins < NzCatalog.SINGLE_HINT_COST) return@withLock false
        val next = applyCoinDeltaLocked(
            current,
            delta = -NzCatalog.SINGLE_HINT_COST,
            reasonEn = reasonEn,
            reasonBn = reasonBn,
        )
        persistSnapshotLocked(next)
        true
    }

    suspend fun buyHintPack(): Boolean = mutex.withLock {
        val current = _snapshot.value
        if (current.coins < NzCatalog.HINT_PACK_PRICE) return@withLock false
        val next = applyCoinDeltaLocked(
            current.copy(freeHints = current.freeHints + NzCatalog.HINT_PACK_COUNT),
            delta = -NzCatalog.HINT_PACK_PRICE,
            reasonEn = "Hint Pack (×${NzCatalog.HINT_PACK_COUNT})",
            reasonBn = "হিন্ট প্যাক (×${BanglaUtils.toBanglaDigits(NzCatalog.HINT_PACK_COUNT)})",
        )
        persistSnapshotLocked(next)
        true
    }

    suspend fun buyOrEquipAvatar(avatarId: String): Boolean = mutex.withLock {
        val def = NzCatalog.avatars.firstOrNull { it.id == avatarId } ?: return@withLock false
        val current = _snapshot.value
        if (avatarId in current.ownedAvatars) {
            persistSnapshotLocked(current.copy(settings = current.settings.copy(activeAvatarId = avatarId)))
            return@withLock true
        }
        if (current.coins < def.price) return@withLock false
        val next = applyCoinDeltaLocked(
            current.copy(
                ownedAvatars = current.ownedAvatars + avatarId,
                settings = current.settings.copy(activeAvatarId = avatarId),
            ),
            delta = -def.price,
            reasonEn = "Avatar: ${def.nameEn}",
            reasonBn = "অ্যাভাটার: ${def.nameBn}",
        )
        persistSnapshotLocked(next)
        true
    }

    suspend fun buyOrEquipTheme(themeId: String): Boolean = mutex.withLock {
        val def = NzCatalog.themes.firstOrNull { it.id == themeId } ?: return@withLock false
        val current = _snapshot.value
        if (themeId in current.ownedThemes) {
            persistSnapshotLocked(current.copy(settings = current.settings.copy(activeThemeId = themeId)))
            return@withLock true
        }
        if (current.coins < def.price) return@withLock false
        val next = applyCoinDeltaLocked(
            current.copy(
                ownedThemes = current.ownedThemes + themeId,
                settings = current.settings.copy(activeThemeId = themeId),
            ),
            delta = -def.price,
            reasonEn = "Theme: ${def.nameEn}",
            reasonBn = "থিম: ${def.nameBn}",
        )
        persistSnapshotLocked(next)
        true
    }

    /**
     * Records a verified match/level outcome across all 5 games.
     * Unlocks the next level strictly on win (won == true).
     */
    suspend fun recordMatchResult(
        gameId: GameId,
        level: Int,
        won: Boolean,
        starsEarned: Int, // 0..3 (forced 0 if !won)
        score: Int,
        coinsReward: Int,
        xpReward: Int,
        quizCorrectDelta: Int = 0,
        quizAnsweredDelta: Int = 0,
        isPerfect: Boolean = false,
        isDailyChallenge: Boolean = false,
    ): Int = mutex.withLock {
        val today = todayKey()
        val week = weekKey()
        val current = _snapshot.value
        val stats = current.gameStats[gameId] ?: GameStats()
        val safeStars = if (won) starsEarned.coerceIn(1, 3) else 0
        val idx = (level - 1).coerceIn(0, stats.levels.lastIndex)
        val oldLvl = stats.levels[idx]
        val wasFirstClear = won && oldLvl.stars == 0

        val updatedLevels = stats.levels.toMutableList()
        updatedLevels[idx] = oldLvl.copy(
            unlocked = true,
            stars = maxOf(oldLvl.stars, safeStars),
            bestScore = maxOf(oldLvl.bestScore, score),
        )
        // Strict progression rule: ONLY unlock next level on a genuine win!
        if (won && idx + 1 < updatedLevels.size) {
            updatedLevels[idx + 1] = updatedLevels[idx + 1].copy(unlocked = true)
        }

        val updatedStats = stats.copy(
            played = stats.played + 1,
            wins = stats.wins + if (won) 1 else 0,
            bestScore = maxOf(stats.bestScore, score),
            totalCorrect = stats.totalCorrect + quizCorrectDelta,
            totalAnswered = stats.totalAnswered + quizAnsweredDelta,
            levels = updatedLevels,
        )
        val statsMap = current.gameStats.toMutableMap().apply { put(gameId, updatedStats) }

        val recent = listOf(
            RecentPlayEntry(gameId, level, won, safeStars, score, System.currentTimeMillis()),
        ) + current.recentPlays

        val actualCoins = if (isDailyChallenge) {
            val dailyKey = "daily_challenge_${gameId.id}_$today"
            val claimed = loadClaimedIdsLocked()
            if (dailyKey in claimed) coinsReward / 3 else {
                claimed.add(dailyKey)
                saveClaimedIdsLocked(claimed)
                coinsReward
            }
        } else {
            coinsReward
        }

        var next = current.copy(
            xp = current.xp + xpReward.coerceAtLeast(0),
            totalMatches = current.totalMatches + 1,
            totalWins = current.totalWins + if (won) 1 else 0,
            totalPerfects = current.totalPerfects + if (won && isPerfect) 1 else 0,
            gameStats = statsMap,
            recentPlays = recent.take(10),
            lastDailyQuizDate = if (isDailyChallenge && gameId == GameId.QUIZ && won) today else current.lastDailyQuizDate,
            lastDailyWordDate = if (isDailyChallenge && gameId == GameId.WORD && won) today else current.lastDailyWordDate,
        )

        if (actualCoins > 0) {
            next = applyCoinDeltaLocked(
                next,
                delta = actualCoins,
                reasonEn = if (won) "${gameId.titleEn} L$level Victory" else "${gameId.titleEn} Match Reward",
                reasonBn = if (won) "${gameId.titleBn} লেভেল ${BanglaUtils.toBanglaDigits(level)} জয়" else "${gameId.titleBn} ম্যাচ পুরস্কার",
            )
        }

        // Update mission progress safely in persisted JSON
        val raw = storage.getString(KEY_STATE)
        val obj = runCatching { if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw) }.getOrDefault(JSONObject())
        val dailyObj = if (obj.optString("dailyDate") == today) obj.optJSONObject("dailyProgress") ?: JSONObject() else JSONObject()
        val weeklyObj = if (obj.optString("weeklyKey") == week) obj.optJSONObject("weeklyProgress") ?: JSONObject() else JSONObject()
        val specialObj = obj.optJSONObject("specialProgress") ?: JSONObject()

        fun bump(o: JSONObject, key: String, delta: Int) {
            if (delta > 0) o.put(key, o.optInt(key, 0) + delta)
        }

        bump(dailyObj, "d_play_any", 1)
        if (won) bump(dailyObj, "d_win_1", 1)
        if (gameId == GameId.QUIZ) bump(dailyObj, "d_quiz", quizCorrectDelta)
        if (gameId == GameId.WORD && won) bump(dailyObj, "d_word", 1)
        if (won && wasFirstClear) bump(dailyObj, "d_level", 1)

        bump(weeklyObj, "w_play_10", 1)
        if (won) bump(weeklyObj, "w_win_5", 1)
        if (won && wasFirstClear) bump(weeklyObj, "w_levels_6", 1)
        if (gameId == GameId.LUDO && won) bump(weeklyObj, "w_ludo_2", 1)

        if (won && safeStars == 3) {
            val totalThreeStars = statsMap.values.sumOf { gs -> gs.levels.count { it.stars == 3 } }
            specialObj.put("s_perfect", totalThreeStars)
        }
        val distinctWins = statsMap.values.count { it.wins > 0 }
        specialObj.put("s_all_5", distinctWins)
        if (gameId == GameId.QUIZ && won && isPerfect) {
            bump(specialObj, "s_quiz_perf", 1)
        }

        obj.put("dailyDate", today)
        obj.put("weeklyKey", week)
        obj.put("dailyProgress", dailyObj)
        obj.put("weeklyProgress", weeklyObj)
        obj.put("specialProgress", specialObj)

        writeSnapshotFieldsLocked(obj, next)
        storage.putString(KEY_STATE, obj.toString())

        val refreshed = normalizePeriodicStateLocked(next, obj)
        _snapshot.value = refreshed
        actualCoins
    }

    suspend fun claimMission(missionId: String): Boolean = mutex.withLock {
        val today = todayKey()
        val week = weekKey()
        val current = _snapshot.value
        val state = current.missions.firstOrNull { it.def.id == missionId } ?: return@withLock false
        if (!state.isComplete || state.claimed) return@withLock false

        val claimKey = missionClaimKey(state.def, today, week)
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) return@withLock false
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        var next = current.copy(xp = current.xp + state.def.rewardXp)
        next = applyCoinDeltaLocked(
            next,
            delta = state.def.rewardCoins,
            reasonEn = "Mission: ${state.def.titleEn}",
            reasonBn = "মিশন: ${state.def.titleBn}",
        )
        persistSnapshotLocked(next)
        true
    }

    suspend fun claimAchievement(achId: String): Boolean = mutex.withLock {
        val current = _snapshot.value
        val state = current.achievements.firstOrNull { it.def.id == achId } ?: return@withLock false
        if (!state.isUnlocked || state.claimed) return@withLock false

        val claimKey = "ach_$achId"
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) return@withLock false
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        var next = current.copy(xp = current.xp + state.def.rewardXp)
        next = applyCoinDeltaLocked(
            next,
            delta = state.def.rewardCoins,
            reasonEn = "Achievement: ${state.def.titleEn}",
            reasonBn = "অর্জন: ${state.def.titleBn}",
        )
        persistSnapshotLocked(next)
        true
    }

    suspend fun claimDailyLogin(): Int = mutex.withLock {
        val today = todayKey()
        val current = _snapshot.value
        if (current.streak.lastClaimDate == today) return@withLock 0

        val claimKey = "login_$today"
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) return@withLock 0
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        val dayIdx = current.streak.cycleDay.coerceIn(0, 6)
        val reward = DailyStreakState.cycleRewards[dayIdx]
        val nextStreak = current.streak.copy(
            streakDays = current.streak.streakDays + 1,
            cycleDay = (dayIdx + 1) % 7,
            lastClaimDate = today,
            claimedToday = true,
        )
        val next = applyCoinDeltaLocked(
            current.copy(xp = current.xp + 25, streak = nextStreak),
            delta = reward,
            reasonEn = "Daily Reward (Day ${dayIdx + 1})",
            reasonBn = "ডেইলি রিওয়ার্ড (দিন ${BanglaUtils.toBanglaDigits(dayIdx + 1)})",
        )
        persistSnapshotLocked(next)
        reward
    }

    suspend fun claimWeeklyBonus(): Int = mutex.withLock {
        val week = weekKey()
        val current = _snapshot.value
        if (current.streak.weeklyBonusClaimedWeek == week) return@withLock 0
        val weeklyDone = current.missions.count { it.def.period == MissionPeriod.WEEKLY && it.isComplete }
        if (weeklyDone < 2) return@withLock 0

        val claimKey = "weekly_bonus_$week"
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) return@withLock 0
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        val reward = DailyStreakState.WEEKLY_BONUS_COINS
        val next = applyCoinDeltaLocked(
            current.copy(
                xp = current.xp + 60,
                streak = current.streak.copy(weeklyBonusClaimedWeek = week),
            ),
            delta = reward,
            reasonEn = "Weekly Bonus",
            reasonBn = "সাপ্তাহিক বোনাস",
        )
        persistSnapshotLocked(next)
        reward
    }

    suspend fun claimRewardChest(): Int = mutex.withLock {
        val today = todayKey()
        val current = _snapshot.value
        if (!current.streak.chestReady || current.streak.chestClaimedDate == today) return@withLock 0

        val claimKey = "chest_$today"
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) return@withLock 0
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        val reward = DailyStreakState.CHEST_REWARD_COINS
        val next = applyCoinDeltaLocked(
            current.copy(
                xp = current.xp + 40,
                streak = current.streak.copy(chestClaimedDate = today, chestReady = false),
            ),
            delta = reward,
            reasonEn = "Daily Mission Chest",
            reasonBn = "ডেইলি রিওয়ার্ড চেস্ট",
        )
        persistSnapshotLocked(next)
        reward
    }

    /**
     * Starts today's single Lucky Spin and locks pending payout before wheel animates.
     */
    suspend fun startDailySpin(): Pair<Int, Int>? = mutex.withLock {
        val today = todayKey()
        val current = _snapshot.value
        if (current.streak.lastSpinDate == today) return@withLock null
        val rewards = NzCatalog.spinWheelRewards
        val idx = rewards.indices.random()
        val prize = rewards[idx]

        val next = current.copy(
            streak = current.streak.copy(lastSpinDate = today).also { it.spinClaimedTodayFlag = true },
            pendingSpinReward = prize,
        )
        persistSnapshotLocked(next)
        idx to prize
    }

    /**
     * Settles pending spin reward exactly once after wheel settles.
     */
    suspend fun settlePendingSpin(): Int = mutex.withLock {
        val today = todayKey()
        val current = _snapshot.value
        val prize = current.pendingSpinReward
        if (prize <= 0) return@withLock 0
        val claimKey = "spin_$today"
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) {
            persistSnapshotLocked(current.copy(pendingSpinReward = 0))
            return@withLock 0
        }
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        val next = applyCoinDeltaLocked(
            current.copy(pendingSpinReward = 0, xp = current.xp + 15),
            delta = prize,
            reasonEn = "Lucky Spin",
            reasonBn = "লাকি স্পিন",
        )
        persistSnapshotLocked(next)
        prize
    }

    suspend fun exportBackupJson(): String = mutex.withLock {
        val stateRaw = storage.getString(KEY_STATE) ?: "{}"
        val claimedRaw = storage.getString(KEY_CLAIMED) ?: ""
        val txRaw = storage.getString(KEY_TX) ?: "[]"
        val payload = JSONObject()
            .put("state", stateRaw)
            .put("claimed", claimedRaw)
            .put("tx", txRaw)
            .toString()
        JSONObject()
            .put("app", "NoirZoneV3")
            .put("version", 3)
            .put("exportedAt", System.currentTimeMillis())
            .put("checksum", sha256(payload))
            .put("data", payload)
            .toString()
    }

    suspend fun importBackupJson(rawJson: String): Boolean = mutex.withLock {
        val ok = runCatching {
            val wrapper = JSONObject(rawJson)
            if (wrapper.optString("app") != "NoirZoneV3") return@runCatching false
            val data = wrapper.getString("data")
            if (sha256(data) != wrapper.getString("checksum")) return@runCatching false
            val inner = JSONObject(data)
            val incomingState = JSONObject(inner.getString("state"))
            val currentCoins = _snapshot.value.coins
            val incomingCoins = incomingState.optInt("coins", currentCoins)
            if (incomingCoins < currentCoins) {
                incomingState.put("coins", currentCoins)
            }
            storage.putString(KEY_STATE, incomingState.toString())
            storage.putString(KEY_CLAIMED, inner.optString("claimed", ""))
            storage.putString(KEY_TX, inner.optString("tx", "[]"))
            true
        }.getOrDefault(false)
        if (ok) {
            val raw = storage.getString(KEY_STATE)
            val obj = runCatching { if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw) }.getOrDefault(JSONObject())
            _snapshot.value = normalizePeriodicStateLocked(parseSnapshot(obj, loadTransactionsLocked()), obj)
        }
        ok
    }

    suspend fun resetAllData() = mutex.withLock {
        val keepSettings = _snapshot.value.settings
        storage.clearAll()
        val fresh = NzSnapshot(settings = keepSettings)
        val obj = JSONObject()
        writeSnapshotFieldsLocked(obj, fresh)
        storage.putString(KEY_STATE, obj.toString())
        _snapshot.value = normalizePeriodicStateLocked(fresh, obj)
    }

    private suspend fun applyCoinDeltaLocked(
        snap: NzSnapshot,
        delta: Int,
        reasonEn: String,
        reasonBn: String,
    ): NzSnapshot {
        val newCoins = (snap.coins + delta).coerceAtLeast(0)
        val tx = CoinTx(
            id = UUID.randomUUID().toString().take(10),
            delta = delta,
            reasonEn = reasonEn,
            reasonBn = reasonBn,
            timestamp = System.currentTimeMillis(),
            success = true,
        )
        val txs = (listOf(tx) + snap.transactions).take(80)
        saveTransactionsLocked(txs)
        return snap.copy(
            coins = newCoins,
            totalCoinsEarned = snap.totalCoinsEarned + if (delta > 0) delta else 0,
            totalCoinsSpent = snap.totalCoinsSpent + if (delta < 0) -delta else 0,
            transactions = txs,
        )
    }

    private suspend fun persistSnapshotLocked(snap: NzSnapshot) {
        val raw = storage.getString(KEY_STATE)
        val obj = runCatching { if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw) }.getOrDefault(JSONObject())
        writeSnapshotFieldsLocked(obj, snap)
        storage.putString(KEY_STATE, obj.toString())
        _snapshot.value = normalizePeriodicStateLocked(snap, obj)
    }

    private fun writeSnapshotFieldsLocked(obj: JSONObject, snap: NzSnapshot) {
        obj.put("playerName", snap.playerName)
        obj.put("coins", snap.coins)
        obj.put("xp", snap.xp)
        obj.put("totalMatches", snap.totalMatches)
        obj.put("totalWins", snap.totalWins)
        obj.put("totalPerfects", snap.totalPerfects)
        obj.put("totalCoinsEarned", snap.totalCoinsEarned)
        obj.put("totalCoinsSpent", snap.totalCoinsSpent)
        obj.put("freeHints", snap.freeHints)
        obj.put("lastDailyQuizDate", snap.lastDailyQuizDate)
        obj.put("lastDailyWordDate", snap.lastDailyWordDate)
        obj.put("pendingSpinReward", snap.pendingSpinReward)

        obj.put(
            "settings",
            JSONObject()
                .put("language", snap.settings.language.code)
                .put("sound", snap.settings.soundEnabled)
                .put("music", snap.settings.musicEnabled)
                .put("vibration", snap.settings.vibrationEnabled)
                .put("animations", snap.settings.animationsEnabled)
                .put("quizTimer", snap.settings.quizTimerEnabled)
                .put("themeId", snap.settings.activeThemeId)
                .put("avatarId", snap.settings.activeAvatarId),
        )
        obj.put(
            "streak",
            JSONObject()
                .put("streakDays", snap.streak.streakDays)
                .put("cycleDay", snap.streak.cycleDay)
                .put("lastClaimDate", snap.streak.lastClaimDate)
                .put("weeklyBonusClaimedWeek", snap.streak.weeklyBonusClaimedWeek)
                .put("chestClaimedDate", snap.streak.chestClaimedDate)
                .put("lastSpinDate", snap.streak.lastSpinDate),
        )
        obj.put("ownedAvatars", JSONArray(snap.ownedAvatars.toList()))
        obj.put("ownedThemes", JSONArray(snap.ownedThemes.toList()))

        val statsJson = JSONObject()
        snap.gameStats.forEach { (game, gs) ->
            val lvls = JSONArray()
            gs.levels.forEach { l ->
                lvls.put(
                    JSONObject()
                        .put("level", l.level)
                        .put("unlocked", l.unlocked)
                        .put("stars", l.stars)
                        .put("bestScore", l.bestScore),
                )
            }
            statsJson.put(
                game.id,
                JSONObject()
                    .put("played", gs.played)
                    .put("wins", gs.wins)
                    .put("bestScore", gs.bestScore)
                    .put("totalCorrect", gs.totalCorrect)
                    .put("totalAnswered", gs.totalAnswered)
                    .put("levels", lvls),
            )
        }
        obj.put("gameStats", statsJson)

        val recentArr = JSONArray()
        snap.recentPlays.forEach { r ->
            recentArr.put(
                JSONObject()
                    .put("game", r.gameId.id)
                    .put("level", r.level)
                    .put("won", r.won)
                    .put("stars", r.stars)
                    .put("score", r.score)
                    .put("ts", r.timestamp),
            )
        }
        obj.put("recentPlays", recentArr)
    }

    private fun parseSnapshot(obj: JSONObject, txList: List<CoinTx>): NzSnapshot {
        val setObj = obj.optJSONObject("settings")
        val settings = NzSettings(
            language = AppLang.fromCode(setObj?.optString("language")),
            soundEnabled = setObj?.optBoolean("sound", true) ?: true,
            musicEnabled = setObj?.optBoolean("music", false) ?: false,
            vibrationEnabled = setObj?.optBoolean("vibration", true) ?: true,
            animationsEnabled = setObj?.optBoolean("animations", true) ?: true,
            quizTimerEnabled = setObj?.optBoolean("quizTimer", true) ?: true,
            activeThemeId = setObj?.optString("themeId", "noir_obsidian") ?: "noir_obsidian",
            activeAvatarId = setObj?.optString("avatarId", "av_spark") ?: "av_spark",
        )

        val stObj = obj.optJSONObject("streak")
        val streak = DailyStreakState(
            streakDays = stObj?.optInt("streakDays", 0) ?: 0,
            cycleDay = stObj?.optInt("cycleDay", 0) ?: 0,
            lastClaimDate = stObj?.optString("lastClaimDate", "") ?: "",
            weeklyBonusClaimedWeek = stObj?.optString("weeklyBonusClaimedWeek", "") ?: "",
            chestClaimedDate = stObj?.optString("chestClaimedDate", "") ?: "",
            lastSpinDate = stObj?.optString("lastSpinDate", "") ?: "",
        )

        val ownedAvatars = parseStringSet(obj.optJSONArray("ownedAvatars")) + "av_spark"
        val ownedThemes = parseStringSet(obj.optJSONArray("ownedThemes")) + setOf("noir_obsidian", "pearl_daylight")

        val statsObj = obj.optJSONObject("gameStats") ?: JSONObject()
        val gameStats = GameId.entries.associateWith { game ->
            val go = statsObj.optJSONObject(game.id)
            val savedLvls = go?.optJSONArray("levels")
            val levels = (1..game.totalLevels).map { num ->
                val lo = savedLvls?.optJSONObject(num - 1)
                LevelState(
                    level = num,
                    unlocked = if (num == 1) true else (lo?.optBoolean("unlocked", false) ?: false),
                    stars = (lo?.optInt("stars", 0) ?: 0).coerceIn(0, 3),
                    bestScore = lo?.optInt("bestScore", 0) ?: 0,
                    unlockCost = 40 + num * 20,
                )
            }
            GameStats(
                played = go?.optInt("played", 0) ?: 0,
                wins = go?.optInt("wins", 0) ?: 0,
                bestScore = go?.optInt("bestScore", 0) ?: 0,
                totalCorrect = go?.optInt("totalCorrect", 0) ?: 0,
                totalAnswered = go?.optInt("totalAnswered", 0) ?: 0,
                levels = levels,
            )
        }

        val recentArr = obj.optJSONArray("recentPlays") ?: JSONArray()
        val recentPlays = (0 until recentArr.length()).mapNotNull { i ->
            val ro = recentArr.optJSONObject(i) ?: return@mapNotNull null
            RecentPlayEntry(
                gameId = GameId.fromId(ro.optString("game")),
                level = ro.optInt("level", 1),
                won = ro.optBoolean("won", false),
                stars = ro.optInt("stars", 0),
                score = ro.optInt("score", 0),
                timestamp = ro.optLong("ts", 0L),
            )
        }

        return NzSnapshot(
            playerName = obj.optString("playerName", "Player One").ifBlank { "Player One" },
            coins = obj.optInt("coins", NzCatalog.INITIAL_COINS),
            xp = obj.optInt("xp", 0),
            totalMatches = obj.optInt("totalMatches", 0),
            totalWins = obj.optInt("totalWins", 0),
            totalPerfects = obj.optInt("totalPerfects", 0),
            totalCoinsEarned = obj.optInt("totalCoinsEarned", 0),
            totalCoinsSpent = obj.optInt("totalCoinsSpent", 0),
            freeHints = obj.optInt("freeHints", 2),
            settings = settings,
            streak = streak,
            gameStats = gameStats,
            ownedAvatars = ownedAvatars,
            ownedThemes = ownedThemes,
            recentPlays = recentPlays,
            transactions = txList,
            lastDailyQuizDate = obj.optString("lastDailyQuizDate", ""),
            lastDailyWordDate = obj.optString("lastDailyWordDate", ""),
            pendingSpinReward = obj.optInt("pendingSpinReward", 0),
        )
    }

    private fun computeAchievements(snap: NzSnapshot, claimed: Set<String>): List<AchievementState> {
        val threeStars = snap.gameStats.values.sumOf { gs -> gs.levels.count { it.stars == 3 } }
        return NzCatalog.achievements.map { def ->
            val prog = when (def.id) {
                "first_win" -> snap.totalWins
                "ludo_champ" -> snap.gameStats[GameId.LUDO]?.wins ?: 0
                "carrom_expert" -> snap.gameStats[GameId.CARROM]?.wins ?: 0
                "snake_climber" -> snap.gameStats[GameId.SNAKES]?.wins ?: 0
                "quiz_master" -> snap.gameStats[GameId.QUIZ]?.totalCorrect ?: 0
                "word_genius" -> snap.gameStats[GameId.WORD]?.completedLevels ?: 0
                "perfect_player" -> threeStars
                "coin_collector" -> snap.totalCoinsEarned
                "streak_master" -> snap.streak.streakDays
                else -> 0
            }
            AchievementState(
                def = def,
                progress = prog.coerceAtMost(def.target),
                claimed = "ach_${def.id}" in claimed,
            )
        }
    }

    private suspend fun loadClaimedIdsLocked(): MutableSet<String> {
        val raw = storage.getString(KEY_CLAIMED) ?: return mutableSetOf()
        return raw.split(",").filter { it.isNotBlank() }.toMutableSet()
    }

    private suspend fun saveClaimedIdsLocked(set: Set<String>) {
        storage.putString(KEY_CLAIMED, set.toList().takeLast(400).joinToString(","))
    }

    private suspend fun loadTransactionsLocked(): List<CoinTx> {
        val raw = storage.getString(KEY_TX) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CoinTx(
                    id = o.optString("id"),
                    delta = o.optInt("delta"),
                    reasonEn = o.optString("reasonEn"),
                    reasonBn = o.optString("reasonBn"),
                    timestamp = o.optLong("ts"),
                    success = o.optBoolean("ok", true),
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun saveTransactionsLocked(list: List<CoinTx>) {
        val arr = JSONArray()
        list.take(80).forEach { tx ->
            arr.put(
                JSONObject()
                    .put("id", tx.id)
                    .put("delta", tx.delta)
                    .put("reasonEn", tx.reasonEn)
                    .put("reasonBn", tx.reasonBn)
                    .put("ts", tx.timestamp)
                    .put("ok", tx.success),
            )
        }
        storage.putString(KEY_TX, arr.toString())
    }

    private fun parseStringSet(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }.toSet()
    }

    private fun missionClaimKey(def: MissionDef, today: String, week: String): String = when (def.period) {
        MissionPeriod.DAILY -> "m_d_${def.id}_$today"
        MissionPeriod.WEEKLY -> "m_w_${def.id}_$week"
        MissionPeriod.SPECIAL -> "m_s_${def.id}"
    }

    private fun todayKey(): String = BanglaUtils.todayDateKey()

    private fun weekKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}_W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    private fun sha256(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
