package com.example.nz.core

import com.example.core.data.GameStorageRepository
import com.example.core.util.BanglaUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Calendar
import java.util.UUID
import kotlin.random.Random

/**
 * Single authoritative offline-first repository for Noir Zone.
 * Preserves existing player progress, coins, matches, and settings while powering:
 *  - Shared 17-rank / 600-star ladder (Win +1, Loss -1, 3-win streak bonus Bronze..Gold)
 *  - Protection Card (blocks 1 star loss, once per day)
 *  - 3-month Season Reset (Legend -> Grandmaster 1; others -2 ranks; removes Legend exclusives)
 *  - Date rollback protection (moving phone clock backwards never grants new daily/season rewards)
 *  - 127-item offline Store, Mystery Box with honest odds, Daily Free Gift, Lifelines & Profile Photo
 */
class NzRepository(
    private val storage: GameStorageRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val dateKeyProvider: () -> String = { BanglaUtils.todayDateKey() },
) {
    private val mutex = Mutex()
    private val _snapshot = MutableStateFlow(NzSnapshot())
    val snapshot: StateFlow<NzSnapshot> = _snapshot.asStateFlow()

    private val _islandEvents = MutableSharedFlow<DynamicIslandEvent>(extraBufferCapacity = 8)
    val islandEvents: SharedFlow<DynamicIslandEvent> = _islandEvents.asSharedFlow()

    companion object {
        private const val KEY_STATE = "nz_v3_state_json"
        private const val KEY_CLAIMED = "nz_v3_claimed_ids"
        private const val KEY_TX = "nz_v3_transactions_json"
    }

    suspend fun load() = mutex.withLock {
        val raw = storage.getString(KEY_STATE)
        val obj = runCatching { if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw) }.getOrDefault(JSONObject())
        val txList = loadTransactionsLocked()
        var snap = parseSnapshot(obj, txList)

        val now = clockMillis()
        val today = dateKeyProvider()
        val rollback = (snap.highestSeenEpochMs > 0L && now + 60_000L < snap.highestSeenEpochMs) ||
            (snap.highestSeenDateKey.isNotEmpty() && today < snap.highestSeenDateKey)

        if (!rollback) {
            snap = snap.copy(
                highestSeenEpochMs = maxOf(snap.highestSeenEpochMs, now),
                highestSeenDateKey = if (today > snap.highestSeenDateKey) today else snap.highestSeenDateKey,
                clockRollbackDetected = false,
            )
            // Automatic 3-month season reset check (only when clock did NOT roll back)
            val currentSeason = NzRankSystem.currentSeasonId(now)
            if (snap.seasonId > 0 && currentSeason > snap.seasonId) {
                snap = performSeasonResetLocked(snap, currentSeason)
            } else if (snap.seasonId <= 0) {
                snap = snap.copy(seasonId = currentSeason)
            }
        } else {
            snap = snap.copy(clockRollbackDetected = true)
        }

        val normalized = normalizePeriodicStateLocked(snap, obj, allowReset = !rollback)
        writeSnapshotFieldsLocked(obj, normalized)
        storage.putString(KEY_STATE, obj.toString())
        _snapshot.value = normalized
    }

    /**
     * Explicit test/admin helper to check or force a season transition respecting rollback guards.
     */
    suspend fun checkSeasonAdvance(simulatedNowMillis: Long = clockMillis()): Boolean = mutex.withLock {
        var snap = _snapshot.value
        if (snap.highestSeenEpochMs > 0L && simulatedNowMillis + 60_000L < snap.highestSeenEpochMs) {
            _snapshot.value = snap.copy(clockRollbackDetected = true)
            return@withLock false
        }
        val targetSeason = NzRankSystem.currentSeasonId(simulatedNowMillis)
        if (targetSeason <= snap.seasonId) return@withLock false
        snap = performSeasonResetLocked(
            snap.copy(highestSeenEpochMs = simulatedNowMillis, clockRollbackDetected = false),
            targetSeason,
        )
        persistSnapshotLocked(snap)
        true
    }

    private fun performSeasonResetLocked(snap: NzSnapshot, newSeasonId: Int): NzSnapshot {
        val resetPos = NzRankSystem.applySeasonReset(snap.rankStarsTotal)
        // Remove all seasonal Legend exclusives (badge, title, frame, Ludo pieces, Carrom striker, theme, Golden Phoenix avatar)
        val trimmedOwned = snap.ownedStoreItems - NzStoreCatalog.legendExclusiveIds
        val cleanedEquipped = snap.equippedItems.mapValues { (slot, itemId) ->
            if (itemId in NzStoreCatalog.legendExclusiveIds) {
                NzStoreCatalog.defaultEquipped[slot] ?: itemId
            } else {
                itemId
            }
        }
        _islandEvents.tryEmit(
            DynamicIslandEvent(
                glyph = "🏆",
                title = "New Season ${NzRankSystem.seasonLabel(newSeasonId)}",
                subtitle = "Started at ${resetPos.labelEn}",
                accentHex = 0xFFFF9500,
            ),
        )
        return snap.copy(
            seasonId = newSeasonId,
            rankStarsTotal = resetPos.totalStars,
            currentWinStreak = 0,
            legendPrizeActive = false,
            ownedStoreItems = trimmedOwned,
            equippedItems = cleanedEquipped,
        )
    }

    private suspend fun normalizePeriodicStateLocked(
        snap: NzSnapshot,
        obj: JSONObject,
        allowReset: Boolean = true,
    ): NzSnapshot {
        val today = if (allowReset) dateKeyProvider() else snap.highestSeenDateKey.ifEmpty { dateKeyProvider() }
        val week = weekKey()
        val dailyDate = obj.optString("dailyDate", "")
        val weeklyKey = obj.optString("weeklyKey", "")

        var missionsChanged = false
        val dailyProgressMap = obj.optJSONObject("dailyProgress") ?: JSONObject()
        val weeklyProgressMap = obj.optJSONObject("weeklyProgress") ?: JSONObject()
        val specialProgressMap = obj.optJSONObject("specialProgress") ?: JSONObject()
        val claimedIds = loadClaimedIdsLocked()

        val activeDaily = if (dailyDate == today || !allowReset) dailyProgressMap else {
            missionsChanged = true
            JSONObject()
        }
        val activeWeekly = if (weeklyKey == week || !allowReset) weeklyProgressMap else {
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

        // Grant rank-reward avatars automatically if earned
        var owned = snap.ownedStoreItems
        val rankBandOrd = snap.rankPosition.band.ordinal
        NzStoreCatalog.allNatureAvatars.forEach { av ->
            if (av.isRankReward && av.requiredRank != null && rankBandOrd >= av.requiredRank.ordinal) {
                owned = owned + av.id
            }
            if (av.isStreakReward && snap.dailyMissionStreakDays >= 7) {
                owned = owned + av.id
            }
        }
        if (snap.legendPrizeActive) {
            owned = owned + NzStoreCatalog.legendExclusiveIds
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
            ownedStoreItems = owned,
            missions = missionStates,
            achievements = achievements,
            streak = streak,
        )
    }

    suspend fun updateSettings(transform: (NzSettings) -> NzSettings) = mutex.withLock {
        val next = _snapshot.value.copy(settings = transform(_snapshot.value.settings))
        persistSnapshotLocked(next)
    }

    suspend fun setPlayerName(name: String) = mutex.withLock {
        val clean = name.trim().take(20).ifEmpty { "Player One" }
        persistSnapshotLocked(_snapshot.value.copy(playerName = clean))
    }

    suspend fun setProfilePhotoPath(path: String?) = mutex.withLock {
        persistSnapshotLocked(_snapshot.value.copy(profilePhotoPath = path))
    }

    suspend fun markHowToSeen(gameId: GameId) = mutex.withLock {
        val cur = _snapshot.value
        if (gameId in cur.seenHowToGames) return@withLock
        persistSnapshotLocked(cur.copy(seenHowToGames = cur.seenHowToGames + gameId))
    }

    suspend fun updateGameOptions(gameId: GameId, options: GameOptions) = mutex.withLock {
        val cur = _snapshot.value
        val map = cur.gameOptions.toMutableMap().apply { put(gameId, options) }
        persistSnapshotLocked(cur.copy(gameOptions = map, lastPlayedGame = gameId))
    }

    /**
     * Buys a Store item (coins only, zero real money), equips cosmetics immediately if desired,
     * or adds consumable lifelines/protection cards to inventory.
     */
    suspend fun buyStoreItem(itemId: String): Boolean = mutex.withLock {
        val item = NzStoreCatalog.byId[itemId] ?: return@withLock false
        if (item.isLegendExclusive || item.isRankReward || item.isStreakReward) return@withLock false
        val cur = _snapshot.value

        if (!item.isConsumable && item.slot != StoreSlot.MYSTERY_BOX && item.slot != StoreSlot.DAILY_GIFT) {
            if (item.id in cur.ownedStoreItems) {
                return@withLock equipStoreItemLocked(item)
            }
        }
        if (item.price > cur.coins) return@withLock false

        var next = cur
        if (item.isConsumable && item.lifelineKey != null) {
            val newCounts = cur.lifelineCounts.toMutableMap()
            newCounts[item.lifelineKey] = (newCounts[item.lifelineKey] ?: 0) + item.packSize
            next = cur.copy(lifelineCounts = newCounts)
            if (item.price > 0) {
                next = applyCoinDeltaLocked(next, -item.price, "Bought ${item.nameEn}", "কিনেছেন: ${item.nameBn}")
            }
            persistSnapshotLocked(next)
            _islandEvents.tryEmit(DynamicIslandEvent(glyph = item.glyph, title = item.nameEn, subtitle = "+${item.packSize} added", accentHex = item.primaryHex))
            return@withLock true
        }

        // Permanent cosmetic or avatar
        val newOwned = cur.ownedStoreItems + item.id
        val newEquipped = cur.equippedItems.toMutableMap().apply { put(item.slot, item.id) }
        next = cur.copy(
            ownedStoreItems = newOwned,
            equippedItems = newEquipped,
            settings = if (item.slot == StoreSlot.AVATAR) cur.settings.copy(activeAvatarId = item.id) else cur.settings,
        )
        if (item.price > 0) {
            next = applyCoinDeltaLocked(next, -item.price, "Store: ${item.nameEn}", "স্টোর: ${item.nameBn}")
        }
        persistSnapshotLocked(next)
        _islandEvents.tryEmit(DynamicIslandEvent(glyph = item.glyph, title = "Equipped", subtitle = item.nameEn, accentHex = item.primaryHex))
        true
    }

    suspend fun equipStoreItem(itemId: String): Boolean = mutex.withLock {
        val item = NzStoreCatalog.byId[itemId] ?: return@withLock false
        equipStoreItemLocked(item)
    }

    private suspend fun equipStoreItemLocked(item: StoreItem): Boolean {
        val cur = _snapshot.value
        if (item.id !in cur.ownedStoreItems) return false
        val newEquipped = cur.equippedItems.toMutableMap().apply { put(item.slot, item.id) }
        val next = cur.copy(
            equippedItems = newEquipped,
            settings = if (item.slot == StoreSlot.AVATAR) cur.settings.copy(activeAvatarId = item.id) else cur.settings,
        )
        persistSnapshotLocked(next)
        return true
    }

    /**
     * Claims the once-per-day Store Free Gift (anti-rollback protected).
     */
    suspend fun claimDailyFreeGift(): Int = mutex.withLock {
        val cur = _snapshot.value
        if (cur.clockRollbackDetected) return@withLock 0
        val today = dateKeyProvider()
        if (cur.lastDailyGiftDate == today) return@withLock 0
        val claimKey = "daily_gift_$today"
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) return@withLock 0
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        val reward = DailyStreakState.DAILY_FREE_GIFT_COINS
        val next = applyCoinDeltaLocked(
            cur.copy(lastDailyGiftDate = today),
            delta = reward,
            reasonEn = "Daily Free Gift",
            reasonBn = "দৈনিক ফ্রি উপহার",
        )
        persistSnapshotLocked(next)
        _islandEvents.tryEmit(DynamicIslandEvent(glyph = "🎁", title = "Daily Gift", subtitle = "+$reward coins", accentHex = 0xFF34C759))
        reward
    }

    /**
     * Opens a Mystery Box using transparent odds (55% Common, 30% Rare, 12% Epic, 3% Legendary).
     */
    suspend fun openMysteryBox(): MysteryBoxResult? = mutex.withLock {
        val box = NzStoreCatalog.byId["spec_mystery"] ?: return@withLock null
        val cur = _snapshot.value
        if (cur.coins < box.price) return@withLock null

        val roll = Random.nextInt(100)
        val rarity = when {
            roll < 55 -> ItemRarity.COMMON
            roll < 85 -> ItemRarity.RARE
            roll < 97 -> ItemRarity.EPIC
            else -> ItemRarity.LEGENDARY
        }
        val candidates = NzStoreCatalog.allItems.filter {
            it.rarity == rarity &&
                !it.isConsumable &&
                !it.isLegendExclusive &&
                !it.isRankReward &&
                !it.isStreakReward &&
                it.slot != StoreSlot.MYSTERY_BOX &&
                it.slot != StoreSlot.DAILY_GIFT &&
                it.id !in cur.ownedStoreItems
        }

        var next = applyCoinDeltaLocked(cur, -box.price, "Mystery Box", "মিস্ট্রি বক্স")
        val result = if (candidates.isNotEmpty()) {
            val won = candidates.random()
            next = next.copy(ownedStoreItems = next.ownedStoreItems + won.id)
            MysteryBoxResult(won, 0, rarity, alreadyOwned = false)
        } else {
            val fallback = NzStoreCatalog.mysteryBoxOdds.first { it.rarity == rarity }.fallbackCoins
            next = applyCoinDeltaLocked(next, fallback, "Mystery Box Coins", "মিস্ট্রি বক্স কয়েন")
            MysteryBoxResult(null, fallback, rarity, alreadyOwned = true)
        }
        persistSnapshotLocked(next)
        _islandEvents.tryEmit(
            DynamicIslandEvent(
                glyph = result.wonItem?.glyph ?: "🪙",
                title = "${rarity.labelEn} Reward!",
                subtitle = result.wonItem?.nameEn ?: "+${result.coinsFallback} coins",
                accentHex = rarity.colorHex,
            ),
        )
        result
    }

    suspend fun consumeLifeline(key: String): Boolean = mutex.withLock {
        val cur = _snapshot.value
        val count = cur.lifelineCounts[key] ?: 0
        if (count <= 0) return@withLock false
        val map = cur.lifelineCounts.toMutableMap().apply { put(key, count - 1) }
        persistSnapshotLocked(cur.copy(lifelineCounts = map))
        true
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
        val updatedMap = current.gameStats.toMutableMap().apply { put(gameId, stats.copy(levels = updatedLevels)) }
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
        val next = applyCoinDeltaLocked(current, -NzCatalog.SINGLE_HINT_COST, reasonEn, reasonBn)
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

    suspend fun buyOrEquipAvatar(avatarId: String): Boolean = buyStoreItem(avatarId)
    suspend fun buyOrEquipTheme(themeId: String): Boolean = mutex.withLock {
        val def = NzCatalog.themes.firstOrNull { it.id == themeId } ?: return@withLock false
        val cur = _snapshot.value
        if (themeId in cur.ownedThemes || def.price == 0) {
            persistSnapshotLocked(
                cur.copy(
                    ownedThemes = cur.ownedThemes + themeId,
                    settings = cur.settings.copy(activeThemeId = themeId, isDarkMode = !def.isLight),
                ),
            )
            return@withLock true
        }
        if (cur.coins < def.price) return@withLock false
        val next = applyCoinDeltaLocked(
            cur.copy(
                ownedThemes = cur.ownedThemes + themeId,
                settings = cur.settings.copy(activeThemeId = themeId, isDarkMode = !def.isLight),
            ),
            delta = -def.price,
            reasonEn = "Theme: ${def.nameEn}",
            reasonBn = "থিম: ${def.nameBn}",
        )
        persistSnapshotLocked(next)
        true
    }

    /**
     * Records a completed match outcome across any of the 5 games.
     * Applies the exact shared 17-rank star math (+1 win, -1 loss, 3-win bonus Bronze..Gold,
     * daily Protection Card), rank-up rewards, Legend Grand Prize, and mission progress.
     */
    suspend fun recordMatchResult(
        gameId: GameId,
        level: Int,
        won: Boolean,
        starsEarned: Int,
        score: Int,
        coinsReward: Int,
        xpReward: Int,
        quizCorrectDelta: Int = 0,
        quizAnsweredDelta: Int = 0,
        isPerfect: Boolean = false,
        isDailyChallenge: Boolean = false,
    ): Int = mutex.withLock {
        val today = dateKeyProvider()
        val week = weekKey()
        val current = _snapshot.value
        val stats = current.gameStats[gameId] ?: GameStats()
        val safeStars = if (won) starsEarned.coerceIn(1, 3) else 0
        val idx = (level - 1).coerceIn(0, stats.levels.lastIndex)
        val oldLvl = stats.levels[idx]

        val updatedLevels = stats.levels.toMutableList()
        updatedLevels[idx] = oldLvl.copy(
            unlocked = true,
            stars = maxOf(oldLvl.stars, safeStars),
            bestScore = maxOf(oldLvl.bestScore, score),
        )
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

        // Apply exact shared rank rules
        val newStreak = if (won) current.currentWinStreak + 1 else 0
        val bestStreak = maxOf(current.bestWinStreak, newStreak)
        val canProtect = !won && current.protectionCards > 0 && !current.clockRollbackDetected && current.protectionUsedDate != today
        val outcome = NzRankSystem.applyMatchOutcome(
            currentTotalStars = current.rankStarsTotal,
            won = won,
            newWinStreak = newStreak,
            canUseProtectionCard = canProtect,
        )

        val updatedLifelines = if (outcome.protectionSaved) {
            current.lifelineCounts.toMutableMap().apply {
                put("protection_card", (current.protectionCards - 1).coerceAtLeast(0))
            }
        } else {
            current.lifelineCounts
        }

        // Award Legend Grand Prize automatically upon entering Legend!
        var ownedSet = current.ownedStoreItems
        var legendActive = current.legendPrizeActive
        if (outcome.enteredLegend) {
            ownedSet = ownedSet + NzStoreCatalog.legendExclusiveIds
            legendActive = true
        }

        val recent = listOf(
            RecentPlayEntry(
                gameId = gameId,
                level = level,
                won = won,
                stars = safeStars,
                score = score,
                timestamp = clockMillis(),
                starDelta = outcome.starDelta,
                protectionUsed = outcome.protectionSaved,
            ),
        ) + current.recentPlays

        val totalCoinsGain = coinsReward + outcome.rewardCoins

        var next = current.copy(
            xp = current.xp + xpReward.coerceAtLeast(0),
            totalMatches = current.totalMatches + 1,
            totalWins = current.totalWins + if (won) 1 else 0,
            totalPerfects = current.totalPerfects + if (won && isPerfect) 1 else 0,
            rankStarsTotal = outcome.updated.totalStars,
            highestRankStars = maxOf(current.highestRankStars, outcome.updated.totalStars),
            currentWinStreak = newStreak,
            bestWinStreak = bestStreak,
            protectionUsedDate = if (outcome.protectionSaved) today else current.protectionUsedDate,
            lifelineCounts = updatedLifelines,
            ownedStoreItems = ownedSet,
            legendPrizeActive = legendActive,
            lastPlayedGame = gameId,
            gameStats = statsMap,
            recentPlays = recent.take(25),
            lastDailyQuizDate = if (isDailyChallenge && gameId == GameId.QUIZ && won) today else current.lastDailyQuizDate,
            lastDailyWordDate = if (isDailyChallenge && gameId == GameId.WORD && won) today else current.lastDailyWordDate,
        )

        if (totalCoinsGain > 0) {
            next = applyCoinDeltaLocked(
                next,
                delta = totalCoinsGain,
                reasonEn = if (won) "${gameId.titleEn} Victory" else "${gameId.titleEn} Match",
                reasonBn = if (won) "${gameId.titleBn} জয়" else "${gameId.titleBn} ম্যাচ",
            )
        }

        // Emit crisp Dynamic Island event
        when {
            outcome.enteredLegend -> _islandEvents.tryEmit(DynamicIslandEvent(glyph = "👑", title = "LEGEND!", subtitle = "Grand Prize unlocked +${NzRankSystem.LEGEND_GRAND_PRIZE_COINS}", accentHex = 0xFFFFD166))
            outcome.rankedUpBand -> _islandEvents.tryEmit(DynamicIslandEvent(glyph = outcome.updated.band.glyph, title = "Rank Up: ${outcome.updated.labelEn}", subtitle = "+${outcome.rewardCoins} coins", accentHex = outcome.updated.band.colorHex))
            outcome.streakBonusAwarded -> _islandEvents.tryEmit(DynamicIslandEvent(glyph = "🔥", title = "3-Win Streak!", subtitle = "+2 Stars earned", accentHex = 0xFFFF9500))
            outcome.protectionSaved -> _islandEvents.tryEmit(DynamicIslandEvent(glyph = "🛡️", title = "Star Protected!", subtitle = "Card saved your rank", accentHex = 0xFF007AFF))
            outcome.rankedDown -> _islandEvents.tryEmit(DynamicIslandEvent(glyph = "⬇️", title = outcome.updated.labelEn, subtitle = "-1 Star", accentHex = 0xFFFF3B30))
        }

        // Update mission progress (coins only, never stars!)
        val raw = storage.getString(KEY_STATE)
        val obj = runCatching { if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw) }.getOrDefault(JSONObject())
        val dailyObj = if (obj.optString("dailyDate") == today || current.clockRollbackDetected) obj.optJSONObject("dailyProgress") ?: JSONObject() else JSONObject()
        val weeklyObj = if (obj.optString("weeklyKey") == week || current.clockRollbackDetected) obj.optJSONObject("weeklyProgress") ?: JSONObject() else JSONObject()
        val specialObj = obj.optJSONObject("specialProgress") ?: JSONObject()

        fun bump(o: JSONObject, key: String, delta: Int) {
            if (delta > 0) o.put(key, o.optInt(key, 0) + delta)
        }

        bump(dailyObj, "d_play_any", 1)
        if (won) bump(dailyObj, "d_win_1", 1)
        if (gameId == GameId.QUIZ) bump(dailyObj, "d_quiz", quizCorrectDelta)
        if (gameId == GameId.WORD && won) bump(dailyObj, "d_word", 1)
        if (gameId == GameId.LUDO || gameId == GameId.SNAKES || gameId == GameId.CARROM) bump(dailyObj, "d_board", 1)

        bump(weeklyObj, "w_play_10", 1)
        if (won) bump(weeklyObj, "w_win_5", 1)
        if (gameId == GameId.LUDO && won) bump(weeklyObj, "w_ludo_2", 1)

        val distinctWins = statsMap.values.count { it.wins > 0 }
        specialObj.put("s_all_5", distinctWins)
        if (gameId == GameId.QUIZ && won && isPerfect) bump(specialObj, "s_quiz_perf", 1)

        // Track 7-day daily mission streak (unlocks Rainbow & Cherry Blossom avatars)
        val dailyDoneNow = NzCatalog.dailyMissions.count { dailyObj.optInt(it.id, 0) >= it.target }
        if (dailyDoneNow >= 1 && !current.clockRollbackDetected && next.lastDailyMissionStreakDate != today) {
            next = next.copy(
                dailyMissionStreakDays = next.dailyMissionStreakDays + 1,
                lastDailyMissionStreakDate = today,
            )
        }

        obj.put("dailyDate", today)
        obj.put("weeklyKey", week)
        obj.put("dailyProgress", dailyObj)
        obj.put("weeklyProgress", weeklyObj)
        obj.put("specialProgress", specialObj)

        writeSnapshotFieldsLocked(obj, next)
        storage.putString(KEY_STATE, obj.toString())

        val refreshed = normalizePeriodicStateLocked(next, obj, allowReset = !current.clockRollbackDetected)
        _snapshot.value = refreshed
        totalCoinsGain
    }

    suspend fun claimMission(missionId: String): Boolean = mutex.withLock {
        val current = _snapshot.value
        val today = dateKeyProvider()
        val week = weekKey()
        val state = current.missions.firstOrNull { it.def.id == missionId } ?: return@withLock false
        if (!state.isComplete || state.claimed) return@withLock false

        val claimKey = missionClaimKey(state.def, today, week)
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) return@withLock false
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        // Daily missions give COINS ONLY (no stars!)
        val next = applyCoinDeltaLocked(
            current,
            delta = state.def.rewardCoins,
            reasonEn = "Mission: ${state.def.titleEn}",
            reasonBn = "মিশন: ${state.def.titleBn}",
        )
        persistSnapshotLocked(next)
        _islandEvents.tryEmit(DynamicIslandEvent(glyph = "🪙", title = "Mission Complete", subtitle = "+${state.def.rewardCoins} coins", accentHex = 0xFF34C759))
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
        next = applyCoinDeltaLocked(next, state.def.rewardCoins, "Achievement: ${state.def.titleEn}", "অর্জন: ${state.def.titleBn}")
        persistSnapshotLocked(next)
        true
    }

    suspend fun claimDailyLogin(): Int = mutex.withLock {
        val current = _snapshot.value
        if (current.clockRollbackDetected) return@withLock 0
        val today = dateKeyProvider()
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
            reasonEn = "Daily Streak (Day ${dayIdx + 1})",
            reasonBn = "দৈনিক বোনাস (দিন ${BanglaUtils.toBanglaDigits(dayIdx + 1)})",
        )
        persistSnapshotLocked(next)
        reward
    }

    suspend fun claimWeeklyBonus(): Int = mutex.withLock {
        val week = weekKey()
        val current = _snapshot.value
        if (current.clockRollbackDetected || current.streak.weeklyBonusClaimedWeek == week) return@withLock 0
        val weeklyDone = current.missions.count { it.def.period == MissionPeriod.WEEKLY && it.isComplete }
        if (weeklyDone < 2) return@withLock 0

        val claimKey = "weekly_bonus_$week"
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) return@withLock 0
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        val next = applyCoinDeltaLocked(
            current.copy(streak = current.streak.copy(weeklyBonusClaimedWeek = week)),
            delta = DailyStreakState.WEEKLY_BONUS_COINS,
            reasonEn = "Weekly Bonus",
            reasonBn = "সাপ্তাহিক বোনাস",
        )
        persistSnapshotLocked(next)
        DailyStreakState.WEEKLY_BONUS_COINS
    }

    suspend fun claimRewardChest(): Int = mutex.withLock {
        val today = dateKeyProvider()
        val current = _snapshot.value
        if (current.clockRollbackDetected || !current.streak.chestReady || current.streak.chestClaimedDate == today) return@withLock 0

        val claimKey = "chest_$today"
        val claimed = loadClaimedIdsLocked()
        if (claimKey in claimed) return@withLock 0
        claimed.add(claimKey)
        saveClaimedIdsLocked(claimed)

        val next = applyCoinDeltaLocked(
            current.copy(streak = current.streak.copy(chestClaimedDate = today, chestReady = false)),
            delta = DailyStreakState.CHEST_REWARD_COINS,
            reasonEn = "Daily Mission Chest",
            reasonBn = "ডেইলি চেস্ট",
        )
        persistSnapshotLocked(next)
        DailyStreakState.CHEST_REWARD_COINS
    }

    suspend fun startDailySpin(): Pair<Int, Int>? = mutex.withLock {
        val today = dateKeyProvider()
        val current = _snapshot.value
        if (current.clockRollbackDetected || current.streak.lastSpinDate == today) return@withLock null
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

    suspend fun settlePendingSpin(): Int = mutex.withLock {
        val today = dateKeyProvider()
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
            current.copy(pendingSpinReward = 0),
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
        val payload = JSONObject().put("state", stateRaw).put("claimed", claimedRaw).put("tx", txRaw).toString()
        JSONObject()
            .put("app", "NoirZoneV3")
            .put("version", 4)
            .put("exportedAt", clockMillis())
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
            if (incomingState.optInt("coins", currentCoins) < currentCoins) {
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
        val fresh = NzSnapshot(settings = keepSettings, seasonId = NzRankSystem.currentSeasonId(clockMillis()))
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
        val tx = CoinTx(UUID.randomUUID().toString().take(10), delta, reasonEn, reasonBn, clockMillis(), true)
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
        _snapshot.value = normalizePeriodicStateLocked(snap, obj, allowReset = !snap.clockRollbackDetected)
    }

    private fun writeSnapshotFieldsLocked(obj: JSONObject, snap: NzSnapshot) {
        obj.put("playerName", snap.playerName)
        obj.put("profilePhotoPath", snap.profilePhotoPath ?: "")
        obj.put("coins", snap.coins)
        obj.put("xp", snap.xp)
        obj.put("totalMatches", snap.totalMatches)
        obj.put("totalWins", snap.totalWins)
        obj.put("totalPerfects", snap.totalPerfects)
        obj.put("totalCoinsEarned", snap.totalCoinsEarned)
        obj.put("totalCoinsSpent", snap.totalCoinsSpent)
        obj.put("freeHints", snap.freeHints)
        obj.put("rankStarsTotal", snap.rankStarsTotal)
        obj.put("currentWinStreak", snap.currentWinStreak)
        obj.put("bestWinStreak", snap.bestWinStreak)
        obj.put("highestRankStars", snap.highestRankStars)
        obj.put("seasonId", snap.seasonId)
        obj.put("legendPrizeActive", snap.legendPrizeActive)
        obj.put("highestSeenEpochMs", snap.highestSeenEpochMs)
        obj.put("highestSeenDateKey", snap.highestSeenDateKey)
        obj.put("dailyMissionStreakDays", snap.dailyMissionStreakDays)
        obj.put("lastDailyMissionStreakDate", snap.lastDailyMissionStreakDate)
        obj.put("lastDailyGiftDate", snap.lastDailyGiftDate)
        obj.put("protectionUsedDate", snap.protectionUsedDate)
        obj.put("lastPlayedGame", snap.lastPlayedGame.id)
        obj.put("lastDailyQuizDate", snap.lastDailyQuizDate)
        obj.put("lastDailyWordDate", snap.lastDailyWordDate)
        obj.put("pendingSpinReward", snap.pendingSpinReward)

        obj.put(
            "settings",
            JSONObject()
                .put("language", snap.settings.language.code)
                .put("isDarkMode", snap.settings.isDarkMode)
                .put("reduceMotion", snap.settings.reduceMotion)
                .put("sound", snap.settings.soundEnabled)
                .put("music", snap.settings.musicEnabled)
                .put("vibration", snap.settings.vibrationEnabled)
                .put("animations", snap.settings.animationsEnabled)
                .put("quizTimer", snap.settings.quizTimerEnabled)
                .put("themeId", snap.settings.activeThemeId)
                .put("avatarId", snap.settings.activeAvatarId)
                .put("glassTintLevel", snap.settings.glassTintLevel.toDouble())
                .put("glassQualityOverride", snap.settings.glassQualityOverride),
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
        obj.put("ownedStoreItems", JSONArray(snap.ownedStoreItems.toList()))
        obj.put("seenHowTo", JSONArray(snap.seenHowToGames.map { it.id }))

        val eqJson = JSONObject()
        snap.equippedItems.forEach { (slot, id) -> eqJson.put(slot.id, id) }
        obj.put("equippedItems", eqJson)

        val lifeJson = JSONObject()
        snap.lifelineCounts.forEach { (k, v) -> lifeJson.put(k, v) }
        obj.put("lifelineCounts", lifeJson)

        val optJson = JSONObject()
        snap.gameOptions.forEach { (g, opt) ->
            optJson.put(g.id, JSONObject().put("vsAi", opt.vsAi).put("players", opt.playerCount))
        }
        obj.put("gameOptions", optJson)

        val statsJson = JSONObject()
        snap.gameStats.forEach { (game, gs) ->
            val lvls = JSONArray()
            gs.levels.forEach { l ->
                lvls.put(JSONObject().put("level", l.level).put("unlocked", l.unlocked).put("stars", l.stars).put("bestScore", l.bestScore))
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
                    .put("ts", r.timestamp)
                    .put("starDelta", r.starDelta)
                    .put("prot", r.protectionUsed),
            )
        }
        obj.put("recentPlays", recentArr)
    }

    private fun parseSnapshot(obj: JSONObject, txList: List<CoinTx>): NzSnapshot {
        val setObj = obj.optJSONObject("settings")
        val settings = NzSettings(
            language = AppLang.fromCode(setObj?.optString("language")),
            isDarkMode = setObj?.optBoolean("isDarkMode", false) ?: false,
            reduceMotion = setObj?.optBoolean("reduceMotion", false) ?: false,
            soundEnabled = setObj?.optBoolean("sound", true) ?: true,
            musicEnabled = setObj?.optBoolean("music", false) ?: false,
            vibrationEnabled = setObj?.optBoolean("vibration", true) ?: true,
            animationsEnabled = setObj?.optBoolean("animations", true) ?: true,
            quizTimerEnabled = setObj?.optBoolean("quizTimer", true) ?: true,
            activeThemeId = setObj?.optString("themeId", "pearl_daylight") ?: "pearl_daylight",
            activeAvatarId = setObj?.optString("avatarId", "av_leaf") ?: "av_leaf",
            glassTintLevel = (setObj?.optDouble("glassTintLevel", 0.5) ?: 0.5).toFloat().coerceIn(0f, 1f),
            glassQualityOverride = setObj?.optString("glassQualityOverride", "auto") ?: "auto",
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
        val ownedStore = parseStringSet(obj.optJSONArray("ownedStoreItems")) + NzStoreCatalog.defaultOwnedIds
        val seenHowTo = parseStringSet(obj.optJSONArray("seenHowTo")).map { GameId.fromId(it) }.toSet()

        val equipped = NzStoreCatalog.defaultEquipped.toMutableMap()
        obj.optJSONObject("equippedItems")?.let { eq ->
            StoreSlot.entries.forEach { slot ->
                val v = eq.optString(slot.id, "")
                if (v.isNotBlank() && v in ownedStore) equipped[slot] = v
            }
        }

        val lifelines = mutableMapOf(
            "quiz_5050" to 2,
            "quiz_time" to 2,
            "quiz_skip" to 1,
            "word_reveal" to 2,
            "word_hint" to 2,
            "word_shuffle" to 2,
            "word_time" to 2,
            "protection_card" to 1,
        )
        obj.optJSONObject("lifelineCounts")?.let { lo ->
            lifelines.keys.toList().forEach { k ->
                if (lo.has(k)) lifelines[k] = lo.optInt(k, lifelines[k] ?: 0).coerceAtLeast(0)
            }
        }

        val optionsMap = GameId.entries.associateWith { GameOptions() }.toMutableMap()
        obj.optJSONObject("gameOptions")?.let { oo ->
            GameId.entries.forEach { g ->
                oo.optJSONObject(g.id)?.let { go ->
                    optionsMap[g] = GameOptions(
                        vsAi = go.optBoolean("vsAi", true),
                        playerCount = go.optInt("players", 2).coerceIn(2, 4),
                    )
                }
            }
        }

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
                starDelta = ro.optInt("starDelta", 0),
                protectionUsed = ro.optBoolean("prot", false),
            )
        }

        val photoRaw = obj.optString("profilePhotoPath", "").takeIf { it.isNotBlank() }

        return NzSnapshot(
            playerName = obj.optString("playerName", "Player One").ifBlank { "Player One" },
            profilePhotoPath = photoRaw,
            coins = obj.optInt("coins", NzCatalog.INITIAL_COINS),
            xp = obj.optInt("xp", 0),
            totalMatches = obj.optInt("totalMatches", 0),
            totalWins = obj.optInt("totalWins", 0),
            totalPerfects = obj.optInt("totalPerfects", 0),
            totalCoinsEarned = obj.optInt("totalCoinsEarned", 0),
            totalCoinsSpent = obj.optInt("totalCoinsSpent", 0),
            freeHints = obj.optInt("freeHints", 2),
            rankStarsTotal = obj.optInt("rankStarsTotal", 0).coerceIn(0, NzRankSystem.TOTAL_STARS_TO_LEGEND),
            currentWinStreak = obj.optInt("currentWinStreak", 0),
            bestWinStreak = obj.optInt("bestWinStreak", 0),
            highestRankStars = obj.optInt("highestRankStars", 0).coerceIn(0, NzRankSystem.TOTAL_STARS_TO_LEGEND),
            seasonId = obj.optInt("seasonId", NzRankSystem.currentSeasonId(clockMillis())),
            legendPrizeActive = obj.optBoolean("legendPrizeActive", false),
            highestSeenEpochMs = obj.optLong("highestSeenEpochMs", 0L),
            highestSeenDateKey = obj.optString("highestSeenDateKey", ""),
            dailyMissionStreakDays = obj.optInt("dailyMissionStreakDays", 0),
            lastDailyMissionStreakDate = obj.optString("lastDailyMissionStreakDate", ""),
            lastDailyGiftDate = obj.optString("lastDailyGiftDate", ""),
            protectionUsedDate = obj.optString("protectionUsedDate", ""),
            ownedStoreItems = ownedStore,
            equippedItems = equipped,
            lifelineCounts = lifelines,
            lastPlayedGame = GameId.fromId(obj.optString("lastPlayedGame", "ludo")),
            gameOptions = optionsMap,
            seenHowToGames = seenHowTo,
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
        return NzCatalog.achievements.map { def ->
            val prog = when (def.id) {
                "first_win" -> snap.totalWins
                "ludo_champ" -> snap.gameStats[GameId.LUDO]?.wins ?: 0
                "carrom_expert" -> snap.gameStats[GameId.CARROM]?.wins ?: 0
                "snake_climber" -> snap.gameStats[GameId.SNAKES]?.wins ?: 0
                "quiz_master" -> snap.gameStats[GameId.QUIZ]?.totalCorrect ?: 0
                "word_genius" -> snap.gameStats[GameId.WORD]?.completedLevels ?: 0
                "coin_collector" -> snap.totalCoinsEarned
                "streak_master" -> snap.dailyMissionStreakDays
                else -> 0
            }
            AchievementState(def, prog.coerceAtMost(def.target), "ach_${def.id}" in claimed)
        }
    }

    private suspend fun loadClaimedIdsLocked(): MutableSet<String> {
        val raw = storage.getString(KEY_CLAIMED) ?: return mutableSetOf()
        return raw.split(",").filter { it.isNotBlank() }.toMutableSet()
    }

    private suspend fun saveClaimedIdsLocked(set: Set<String>) {
        storage.putString(KEY_CLAIMED, set.toList().takeLast(500).joinToString(","))
    }

    private suspend fun loadTransactionsLocked(): List<CoinTx> {
        val raw = storage.getString(KEY_TX) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CoinTx(o.optString("id"), o.optInt("delta"), o.optString("reasonEn"), o.optString("reasonBn"), o.optLong("ts"), o.optBoolean("ok", true))
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun saveTransactionsLocked(list: List<CoinTx>) {
        val arr = JSONArray()
        list.take(80).forEach { tx ->
            arr.put(JSONObject().put("id", tx.id).put("delta", tx.delta).put("reasonEn", tx.reasonEn).put("reasonBn", tx.reasonBn).put("ts", tx.timestamp).put("ok", tx.success))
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

    private fun weekKey(): String {
        val cal = Calendar.getInstance().apply { timeInMillis = clockMillis() }
        return "${cal.get(Calendar.YEAR)}_W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    private fun sha256(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
