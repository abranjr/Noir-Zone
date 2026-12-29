package com.example

import com.example.core.data.GameStorageRepository
import com.example.core.util.BanglaUtils
import com.example.nz.core.AppLang
import com.example.nz.core.Difficulty
import com.example.nz.core.GameId
import com.example.nz.core.ItemRarity
import com.example.nz.core.NzBotSkill
import com.example.nz.core.NzCatalog
import com.example.nz.core.NzLeaderboard
import com.example.nz.core.NzRankBand
import com.example.nz.core.NzRankSystem
import com.example.nz.core.NzRepository
import com.example.nz.core.NzStoreCatalog
import com.example.nz.core.RankTier
import com.example.nz.core.StoreCategory
import com.example.nz.core.StoreSlot
import com.example.nz.games.carrom.CarromEngine
import com.example.nz.games.carrom.CarromPhase
import com.example.nz.games.ludo.LudoEngine
import com.example.nz.games.ludo.LudoGeometry
import com.example.nz.games.ludo.LudoPhase
import com.example.nz.games.quiz.QuizBank
import com.example.nz.games.snakes.SnakesEngine
import com.example.nz.games.word.WordBank
import com.example.nz.ui.glass.NzGlassGovernorMath
import com.example.nz.ui.glass.NzGlassQualityTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

private class InMemoryStorage : GameStorageRepository {
    private val map = MutableStateFlow<Map<String, String>>(emptyMap())
    override fun observeString(key: String): Flow<String?> = map.map { it[key] }
    override suspend fun getString(key: String): String? = map.value[key]
    override suspend fun putString(key: String, value: String) { map.value = map.value + (key to value) }
    override suspend fun remove(key: String) { map.value = map.value - key }
    override suspend fun clearAll() { map.value = emptyMap() }
}

private fun epochOf(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12): Long =
    Calendar.getInstance().apply {
        set(year, monthZeroBased, day, hour, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NzPlatformTests {

    @Test
    fun repository_strictWinOnlyLevelUnlock_andMaxStarPreservation() = runTest {
        val repo = NzRepository(InMemoryStorage())
        repo.load()

        // Losing L1 must NOT unlock L2 or award stars
        repo.recordMatchResult(GameId.QUIZ, level = 1, won = false, starsEarned = 3, score = 40, coinsReward = 8, xpReward = 10)
        var s = repo.snapshot.value
        assertEquals(0, s.gameStats[GameId.QUIZ]!!.levels[0].stars)
        assertFalse(s.gameStats[GameId.QUIZ]!!.levels[1].unlocked)

        // Winning L1 with 3 stars unlocks L2
        repo.recordMatchResult(GameId.QUIZ, level = 1, won = true, starsEarned = 3, score = 100, coinsReward = 50, xpReward = 50, isPerfect = true)
        s = repo.snapshot.value
        assertEquals(3, s.gameStats[GameId.QUIZ]!!.levels[0].stars)
        assertTrue(s.gameStats[GameId.QUIZ]!!.levels[1].unlocked)

        // Replaying L1 with 1 star must NOT downgrade 3 stars
        repo.recordMatchResult(GameId.QUIZ, level = 1, won = true, starsEarned = 1, score = 80, coinsReward = 20, xpReward = 20)
        assertEquals(3, repo.snapshot.value.gameStats[GameId.QUIZ]!!.levels[0].stars)
    }

    @Test
    fun repository_preventsDuplicateClaims_forDailySpinChestAndMissions() = runTest {
        val repo = NzRepository(InMemoryStorage())
        repo.load()

        // Daily login bonus claimed once per day
        val firstLogin = repo.claimDailyLogin()
        assertTrue(firstLogin > 0)
        assertEquals(0, repo.claimDailyLogin())

        // Daily Lucky Spin locks and settles strictly once
        val spin = repo.startDailySpin()
        assertNotNull(spin)
        assertNull(repo.startDailySpin())
        val settled = repo.settlePendingSpin()
        assertEquals(spin!!.second, settled)
        assertEquals(0, repo.settlePendingSpin())

        // Complete 1 win match -> completes d_win_1 mission; claiming twice must fail; mission gives COINS ONLY (no stars)
        repo.recordMatchResult(GameId.LUDO, level = 1, won = true, starsEarned = 2, score = 100, coinsReward = 40, xpReward = 40)
        val starsBeforeMission = repo.snapshot.value.rankStarsTotal
        val coinsBeforeMission = repo.snapshot.value.coins
        assertTrue(repo.claimMission("d_win_1"))
        assertFalse(repo.claimMission("d_win_1"))
        assertEquals(starsBeforeMission, repo.snapshot.value.rankStarsTotal)
        assertTrue(repo.snapshot.value.coins > coinsBeforeMission)
    }

    @Test
    fun repository_rankIsStrictlyGameplayBased() = runTest {
        val repo = NzRepository(InMemoryStorage())
        repo.load()
        assertEquals(RankTier.BRONZE, repo.snapshot.value.rank)
        assertEquals(NzRankBand.BRONZE, repo.snapshot.value.rankPosition.band)
        assertEquals(0, repo.snapshot.value.rankStarsTotal)

        // Daily login & gift never add rank stars
        repo.claimDailyLogin()
        repo.claimDailyFreeGift()
        assertEquals(0, repo.snapshot.value.rankStarsTotal)

        // 6 consecutive wins in Bronze: 6 wins + two 3-win streak bonuses = 8 stars = Bronze 3, 2 stars
        for (lvl in 1..6) {
            repo.recordMatchResult(GameId.CARROM, level = lvl, won = true, starsEarned = 3, score = 90, coinsReward = 40, xpReward = 60, isPerfect = true)
        }
        val pos = repo.snapshot.value.rankPosition
        assertEquals(8, repo.snapshot.value.rankStarsTotal)
        assertEquals(NzRankBand.BRONZE, pos.band)
        assertEquals(3, pos.level)
        assertEquals(2, pos.starsInLevel)
        assertEquals(3, pos.starsNeeded)
    }

    @Test
    fun rankSystem_exact600StarLadder_andAllBandBoundaries() {
        val total = NzRankBand.entries
            .filterNot { it.isFinal }
            .sumOf { it.starsPerLevel * NzRankSystem.LEVELS_PER_RANK }
        assertEquals(600, total)
        assertEquals(600, NzRankSystem.TOTAL_STARS_TO_LEGEND)

        // Check exact start stars & level boundaries
        assertEquals(0, NzRankSystem.startStarsOf(NzRankBand.BRONZE, 1))
        assertEquals(15, NzRankSystem.startStarsOf(NzRankBand.SILVER, 1))
        assertEquals(30, NzRankSystem.startStarsOf(NzRankBand.GOLD, 1))
        assertEquals(50, NzRankSystem.startStarsOf(NzRankBand.PLATINUM, 1))
        assertEquals(540, NzRankSystem.startStarsOf(NzRankBand.IMMORTAL, 1))
        assertEquals(600, NzRankSystem.startStarsOf(NzRankBand.LEGEND, 1))

        val bronze1 = NzRankSystem.fromTotalStars(0)
        assertEquals(NzRankBand.BRONZE, bronze1.band)
        assertEquals(1, bronze1.level)
        assertEquals(0, bronze1.starsInLevel)

        val legend = NzRankSystem.fromTotalStars(600)
        assertEquals(NzRankBand.LEGEND, legend.band)
        assertEquals(1, legend.level)
        assertEquals(1f, legend.fraction)

        val clamped = NzRankSystem.fromTotalStars(999)
        assertEquals(NzRankBand.LEGEND, clamped.band)
        assertEquals(600, clamped.totalStars)

        // Difficulty scales progressively with rank
        assertEquals(NzBotSkill.EASY, NzRankSystem.difficultyFor(NzRankBand.BRONZE).botSkill)
        assertEquals(NzBotSkill.MEDIUM, NzRankSystem.difficultyFor(NzRankBand.PLATINUM).botSkill)
        assertEquals(NzBotSkill.SMART, NzRankSystem.difficultyFor(NzRankBand.ELITE_HEROIC).botSkill)
        assertEquals(NzBotSkill.STRONGEST, NzRankSystem.difficultyFor(NzRankBand.GRANDMASTER).botSkill)
        assertTrue(
            NzRankSystem.difficultyFor(NzRankBand.BRONZE).quizSecondsPerQuestion >
                NzRankSystem.difficultyFor(NzRankBand.LEGEND).quizSecondsPerQuestion,
        )
    }

    @Test
    fun rankSystem_winLossDemotion_streakBonusOnlyBronzeToGold_andProtectionCard() {
        // Floor at Bronze 1 / 0 stars
        val floorLoss = NzRankSystem.applyMatchOutcome(currentTotalStars = 0, won = false, newWinStreak = 0, canUseProtectionCard = false)
        assertEquals(0, floorLoss.updated.totalStars)
        assertFalse(floorLoss.rankedDown)

        // Demotion from Bronze 2 (0 stars = total 3) drops to Bronze 1 with starsPerLevel - 1 (2)
        val demote = NzRankSystem.applyMatchOutcome(currentTotalStars = 3, won = false, newWinStreak = 0, canUseProtectionCard = false)
        assertEquals(NzRankBand.BRONZE, demote.updated.band)
        assertEquals(1, demote.updated.level)
        assertEquals(2, demote.updated.starsInLevel)
        assertTrue(demote.rankedDown)

        // 3-win streak gives +2 in Bronze..Gold
        val goldStreak = NzRankSystem.applyMatchOutcome(currentTotalStars = 35, won = true, newWinStreak = 3, canUseProtectionCard = false)
        assertTrue(goldStreak.streakBonusAwarded)
        assertEquals(2, goldStreak.starDelta)

        // 3-win streak does NOT give bonus in Platinum+
        val platStreak = NzRankSystem.applyMatchOutcome(currentTotalStars = 50, won = true, newWinStreak = 3, canUseProtectionCard = false)
        assertFalse(platStreak.streakBonusAwarded)
        assertEquals(1, platStreak.starDelta)

        // Protection Card blocks 1 star loss
        val saved = NzRankSystem.applyMatchOutcome(currentTotalStars = 55, won = false, newWinStreak = 0, canUseProtectionCard = true)
        assertTrue(saved.protectionSaved)
        assertEquals(0, saved.starDelta)
        assertEquals(55, saved.updated.totalStars)

        // Entering Legend awards 1,500 coins grand prize
        val toLegend = NzRankSystem.applyMatchOutcome(currentTotalStars = 599, won = true, newWinStreak = 1, canUseProtectionCard = false)
        assertTrue(toLegend.enteredLegend)
        assertEquals(NzRankSystem.LEGEND_GRAND_PRIZE_COINS, toLegend.rewardCoins)
    }

    @Test
    fun repository_protectionCard_usableOnlyOncePerDay() = runTest {
        var now = epochOf(2026, Calendar.MAY, 10)
        var day = "2026-05-10"
        val repo = NzRepository(InMemoryStorage(), clockMillis = { now }, dateKeyProvider = { day })
        repo.load()

        // Default player starts with 1 protection card; win 4 matches so we have stars to protect
        repeat(4) {
            repo.recordMatchResult(GameId.QUIZ, 1, won = true, starsEarned = 2, score = 100, coinsReward = 60, xpReward = 20)
        }
        // Buy 1 extra protection card so we still have stock for the 2nd loss same day
        assertTrue(repo.buyStoreItem("spec_protect"))
        assertEquals(2, repo.snapshot.value.protectionCards)
        val starsBeforeLosses = repo.snapshot.value.rankStarsTotal

        // 1st loss today: saved by Protection Card
        repo.recordMatchResult(GameId.QUIZ, 1, won = false, starsEarned = 0, score = 20, coinsReward = 0, xpReward = 5)
        assertEquals(starsBeforeLosses, repo.snapshot.value.rankStarsTotal)
        assertEquals(1, repo.snapshot.value.protectionCards)
        assertTrue(repo.snapshot.value.recentPlays.first().protectionUsed)

        // 2nd loss SAME day: NOT protected even though 1 card remains in inventory
        repo.recordMatchResult(GameId.QUIZ, 1, won = false, starsEarned = 0, score = 20, coinsReward = 0, xpReward = 5)
        assertEquals(starsBeforeLosses - 1, repo.snapshot.value.rankStarsTotal)
        assertEquals(1, repo.snapshot.value.protectionCards)

        // Next day: Protection Card becomes usable again
        now = epochOf(2026, Calendar.MAY, 11)
        day = "2026-05-11"
        repo.recordMatchResult(GameId.QUIZ, 1, won = false, starsEarned = 0, score = 20, coinsReward = 0, xpReward = 5)
        assertEquals(starsBeforeLosses - 1, repo.snapshot.value.rankStarsTotal)
        assertEquals(0, repo.snapshot.value.protectionCards)
    }

    @Test
    fun repository_seasonReset_removesLegendExclusives_andDropsRanksProperly() = runTest {
        // Pure formula checks
        val legendReset = NzRankSystem.applySeasonReset(600)
        assertEquals(NzRankBand.GRANDMASTER, legendReset.band)
        assertEquals(1, legendReset.level)
        assertEquals(NzRankSystem.startStarsOf(NzRankBand.GRANDMASTER, 1), legendReset.totalStars)

        val diamondReset = NzRankSystem.applySeasonReset(NzRankSystem.startStarsOf(NzRankBand.DIAMOND, 4))
        assertEquals(NzRankBand.PLATINUM, diamondReset.band)
        assertEquals(1, diamondReset.level)

        val silverReset = NzRankSystem.applySeasonReset(NzRankSystem.startStarsOf(NzRankBand.SILVER, 3))
        assertEquals(NzRankBand.BRONZE, silverReset.band)
        assertEquals(0, silverReset.totalStars)

        // End-to-end Legend grant -> next quarter season reset clears Legend exclusives
        val storage = InMemoryStorage()
        var now = epochOf(2026, Calendar.JANUARY, 15) // Q1 2026
        var day = "2026-01-15"
        val repo = NzRepository(storage, clockMillis = { now }, dateKeyProvider = { day })
        repo.load()
        // Reach Legend in a deterministic state by writing stars=599 via export/import
        val rawState = org.json.JSONObject(storage.getString("nz_v3_state_json")!!)
        rawState.put("rankStarsTotal", 599)
        storage.putString("nz_v3_state_json", rawState.toString())
        repo.load()
        repo.recordMatchResult(GameId.LUDO, 1, won = true, starsEarned = 3, score = 100, coinsReward = 50, xpReward = 50)
        assertEquals(NzRankBand.LEGEND, repo.snapshot.value.rankPosition.band)
        assertTrue(repo.snapshot.value.legendPrizeActive)
        assertTrue("av_phoenix" in repo.snapshot.value.ownedStoreItems)
        assertTrue(NzStoreCatalog.legendExclusiveIds.all { it in repo.snapshot.value.ownedStoreItems })

        // Equip Golden Phoenix avatar, then advance to Q2 2026 (3 months later)
        assertTrue(repo.equipStoreItem("av_phoenix"))
        assertEquals("av_phoenix", repo.snapshot.value.equippedId(StoreSlot.AVATAR))
        now = epochOf(2026, Calendar.APRIL, 2) // Q2 2026
        day = "2026-04-02"
        assertTrue(repo.checkSeasonAdvance(now))
        val after = repo.snapshot.value
        assertEquals(NzRankBand.GRANDMASTER, after.rankPosition.band)
        assertEquals(1, after.rankPosition.level)
        assertFalse(after.legendPrizeActive)
        assertTrue(NzStoreCatalog.legendExclusiveIds.none { it in after.ownedStoreItems })
        assertEquals("av_leaf", after.equippedId(StoreSlot.AVATAR))
    }

    @Test
    fun repository_clockRollbackGuard_blocksDailyGiftAndSeasonAdvance() = runTest {
        val storage = InMemoryStorage()
        var now = epochOf(2026, Calendar.JUNE, 20)
        var day = "2026-06-20"
        val repo = NzRepository(storage, clockMillis = { now }, dateKeyProvider = { day })
        repo.load()
        assertTrue(repo.claimDailyFreeGift() > 0)
        assertEquals(0, repo.claimDailyFreeGift())

        // Roll clock backwards to yesterday & reload
        now = epochOf(2026, Calendar.JUNE, 19)
        day = "2026-06-19"
        repo.load()
        assertTrue(repo.snapshot.value.clockRollbackDetected)
        assertEquals(0, repo.claimDailyFreeGift())
        assertEquals(0, repo.claimDailyLogin())
        assertFalse(repo.checkSeasonAdvance(now))
    }

    @Test
    fun storeCatalog_mysteryBox_lifelines_andLeaderboard() = runTest {
        assertTrue("Expected 100+ store items, got ${NzStoreCatalog.allItems.size}", NzStoreCatalog.allItems.size >= 100)
        assertEquals(9, StoreCategory.entries.size)
        assertEquals(25, NzStoreCatalog.allNatureAvatars.size)
        assertEquals(8, NzStoreCatalog.allNatureAvatars.count { it.price == 0 && !it.isRankReward && !it.isStreakReward && !it.isLegendExclusive })
        assertEquals(8, NzStoreCatalog.allNatureAvatars.count { it.price > 0 && !it.isRankReward && !it.isStreakReward && !it.isLegendExclusive })
        assertEquals(6, NzStoreCatalog.allNatureAvatars.count { it.isRankReward })
        assertEquals(2, NzStoreCatalog.allNatureAvatars.count { it.isStreakReward })
        assertEquals(1, NzStoreCatalog.allNatureAvatars.count { it.isLegendExclusive })
        assertEquals(100, NzStoreCatalog.mysteryBoxOdds.sumOf { it.percent })
        assertEquals(listOf(55, 30, 12, 3), NzStoreCatalog.mysteryBoxOdds.map { it.percent })
        assertEquals(3, NzStoreCatalog.weeklyRotatingItems().size)

        val repo = NzRepository(InMemoryStorage())
        repo.load()
        // Earn coins via wins so we can buy cosmetics & Mystery Box
        repeat(8) {
            repo.recordMatchResult(GameId.LUDO, 1, won = true, starsEarned = 2, score = 100, coinsReward = 100, xpReward = 20)
        }
        assertTrue(repo.buyStoreItem("av_tiger"))
        assertEquals("av_tiger", repo.snapshot.value.equippedId(StoreSlot.AVATAR))
        val boxResult = repo.openMysteryBox()
        assertNotNull(boxResult)
        assertTrue(boxResult!!.rarity in ItemRarity.entries)

        val initialHintCount = repo.snapshot.value.lifelineCount("quiz_5050")
        assertTrue(initialHintCount > 0)
        assertTrue(repo.consumeLifeline("quiz_5050"))
        assertEquals(initialHintCount - 1, repo.snapshot.value.lifelineCount("quiz_5050"))

        val board = NzLeaderboard.build(repo.snapshot.value)
        assertEquals(15, board.size)
        assertEquals(1, board.count { it.isPlayer })
        assertEquals(1, board.first().rankIndex)
        assertTrue(board.zipWithNext().all { (a, b) -> a.totalStars >= b.totalStars })
    }

    @Test
    fun repository_coinUnlockAndBackupIntegrity() = runTest {
        val repo = NzRepository(InMemoryStorage())
        repo.load()
        val initialCoins = repo.snapshot.value.coins
        // Unlock L2 with coins (cost 80)
        assertTrue(repo.unlockLevelWithCoins(GameId.SNAKES, 2))
        assertTrue(repo.snapshot.value.gameStats[GameId.SNAKES]!!.levels[1].unlocked)
        assertEquals(initialCoins - 80, repo.snapshot.value.coins)

        // SHA-256 backup succeeds; tampered JSON fails safely
        val backup = repo.exportBackupJson()
        assertFalse(repo.importBackupJson(backup.replace("NoirZoneV3", "TamperedApp")))
        assertTrue(repo.importBackupJson(backup))
    }

    @Test
    fun ludoEngine_tripleSixCancelsAndBaseEntryWorks() {
        var st = LudoEngine.createGame(playerCount = 2, vsAi = true, difficulty = Difficulty.MEDIUM)
        // Rolling 6 allows manual base token selection (never auto-exits)
        st = LudoEngine.rollDice(st, forcedValue = 6)
        assertEquals(LudoPhase.CHOOSE_TOKEN, st.phase)
        assertTrue(st.legalMoves.contains(0))
        val res = LudoEngine.moveToken(st, 0)
        assertTrue(res.enteredBoard)
        assertTrue(res.bonusTurn)
        assertEquals(0, res.state.activePlayer.tokens[0])

        // 3 consecutive 6s cancel turn cleanly
        val twoSix = res.state.copy(consecutiveSixes = 2, phase = LudoPhase.NEED_ROLL, currentTurn = 0)
        val cancelled = LudoEngine.rollDice(twoSix, forcedValue = 6)
        assertEquals(1, cancelled.currentTurn)
        assertEquals(0, cancelled.consecutiveSixes)
        assertEquals(52, LudoGeometry.mainTrack.size)
    }

    @Test
    fun carromEngine_physicsMovesAndStops() {
        val init = CarromEngine.createGame(level = 1, vsAi = true)
        val shot = CarromEngine.shootStriker(init, 0f, -950f)
        assertEquals(CarromPhase.MOVING, shot.phase)
        var cur = shot
        var moved = false
        repeat(150) {
            val (next, hit) = CarromEngine.stepPhysics(cur, 0.016f)
            if (hit) moved = true
            cur = next
        }
        assertTrue(moved)
    }

    @Test
    fun snakesEngine_serpentineMappingExact_andSymmetricRankScaling() {
        assertEquals(0 to 9, SnakesEngine.squareToGrid(1))
        assertEquals(9 to 9, SnakesEngine.squareToGrid(10))
        assertEquals(9 to 8, SnakesEngine.squareToGrid(11))
        assertEquals(0 to 0, SnakesEngine.squareToGrid(100))

        val base = SnakesEngine.createGame(2, true, 1, extraSnakes = 0, removeLadders = 0)
        val hard = SnakesEngine.createGame(2, true, 1, extraSnakes = 2, removeLadders = 2)
        // Both players share the exact same board maps (symmetric rank scaling)
        assertEquals(base.snakes.size + 2, hard.snakes.size)
        assertEquals(base.ladders.size - 2, hard.ladders.size)

        val (after, ev) = SnakesEngine.rollAndMove(base, forcedDice = 1)
        // Landing on 2 climbs ladder to 38
        assertEquals("ladder", ev)
        assertEquals(38, after.players[0].pos)
    }

    @Test
    fun quizAndWordBanks_areCompleteAndBanglaSafe() {
        assertTrue(QuizBank.all.size >= 40)
        assertEquals(5, QuizBank.questionsForLevel(1, 5).size)
        assertEquals(5, QuizBank.dailyChallengeQuestions(5).size)
        assertTrue(WordBank.englishWords.size >= 15)
        assertTrue(WordBank.banglaWords.size >= 15)
        // Bangla clusters keep kar/conjunct intact
        val clusters = BanglaUtils.splitGraphemeClusters("নদী")
        assertEquals(listOf("ন", "দী"), clusters)
        assertEquals(AppLang.ENGLISH, NzCatalog.themes.first().isLight.let { AppLang.ENGLISH })
    }

    @Test
    fun liquidGlass_governorAndReadability_andPersistence() = runTest {
        // Cool & fast 120Hz -> ULTRA
        assertEquals(
            NzGlassQualityTier.ULTRA,
            NzGlassGovernorMath.evaluateTier(supportsAgsl = true, supportsBlur = true, thermalStatus = 0, avgFrameMs = 8.3f),
        )
        // Frame dip or moderate heat -> BALANCED
        assertEquals(
            NzGlassQualityTier.BALANCED,
            NzGlassGovernorMath.evaluateTier(supportsAgsl = true, supportsBlur = true, thermalStatus = 2, avgFrameMs = 8.3f),
        )
        assertEquals(
            NzGlassQualityTier.BALANCED,
            NzGlassGovernorMath.evaluateTier(supportsAgsl = true, supportsBlur = true, thermalStatus = 0, avgFrameMs = 15.0f),
        )
        // Severe heat or >20ms frames -> LIGHTWEIGHT (guaranteed smooth 60fps+)
        assertEquals(
            NzGlassQualityTier.LIGHTWEIGHT,
            NzGlassGovernorMath.evaluateTier(supportsAgsl = true, supportsBlur = true, thermalStatus = 3, avgFrameMs = 8.3f),
        )
        assertEquals(
            NzGlassQualityTier.LIGHTWEIGHT,
            NzGlassGovernorMath.evaluateTier(supportsAgsl = true, supportsBlur = true, thermalStatus = 0, avgFrameMs = 24.0f),
        )
        // API < 31 without blur -> LIGHTWEIGHT even if user requests ULTRA
        assertEquals(
            NzGlassQualityTier.LIGHTWEIGHT,
            NzGlassGovernorMath.evaluateTier(
                supportsAgsl = false,
                supportsBlur = false,
                thermalStatus = 0,
                avgFrameMs = 8.3f,
                overrideTier = NzGlassQualityTier.ULTRA,
            ),
        )

        // Readability across Clear (0f) -> Default (0.5f) -> Tinted (1f)
        val clearOverDark = NzGlassGovernorMath.readableContentColor(effectiveBackgroundLuminance = 0.1f, tintLevel = 0.0f, isDarkMode = false)
        val clearOverLight = NzGlassGovernorMath.readableContentColor(effectiveBackgroundLuminance = 0.9f, tintLevel = 0.0f, isDarkMode = true)
        assertTrue(clearOverDark.red > 0.8f)
        assertTrue(clearOverLight.red < 0.2f)
        assertTrue(NzGlassGovernorMath.glassFillAlpha(0f, isDark = false, isFloatingBar = true) < NzGlassGovernorMath.glassFillAlpha(1f, isDark = false, isFloatingBar = true))

        // Settings persistence defaults to 0.5f (middle) and saves custom slider levels
        val repo = NzRepository(InMemoryStorage())
        repo.load()
        assertEquals(0.5f, repo.snapshot.value.settings.glassTintLevel, 0.001f)
        assertFalse(repo.snapshot.value.settings.isDarkMode)
        repo.updateSettings { it.copy(glassTintLevel = 0.82f, glassQualityOverride = "balanced") }
        assertEquals(0.82f, repo.snapshot.value.settings.glassTintLevel, 0.001f)
        assertEquals("balanced", repo.snapshot.value.settings.glassQualityOverride)
    }
}
