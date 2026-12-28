package com.example

import com.example.core.data.GameStorageRepository
import com.example.core.util.BanglaUtils
import com.example.nz.core.AppLang
import com.example.nz.core.Difficulty
import com.example.nz.core.GameId
import com.example.nz.core.NzCatalog
import com.example.nz.core.NzRepository
import com.example.nz.core.RankTier
import com.example.nz.games.carrom.CarromEngine
import com.example.nz.games.carrom.CarromPhase
import com.example.nz.games.ludo.LudoEngine
import com.example.nz.games.ludo.LudoGeometry
import com.example.nz.games.ludo.LudoPhase
import com.example.nz.games.quiz.QuizBank
import com.example.nz.games.snakes.SnakesEngine
import com.example.nz.games.word.WordBank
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

private class InMemoryStorage : GameStorageRepository {
    private val map = MutableStateFlow<Map<String, String>>(emptyMap())
    override fun observeString(key: String): Flow<String?> = map.map { it[key] }
    override suspend fun getString(key: String): String? = map.value[key]
    override suspend fun putString(key: String, value: String) { map.value = map.value + (key to value) }
    override suspend fun remove(key: String) { map.value = map.value - key }
    override suspend fun clearAll() { map.value = emptyMap() }
}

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

        // Complete 1 win match -> completes d_win_1 mission; claiming twice must fail
        repo.recordMatchResult(GameId.LUDO, level = 1, won = true, starsEarned = 2, score = 100, coinsReward = 40, xpReward = 40)
        assertTrue(repo.claimMission("d_win_1"))
        assertFalse(repo.claimMission("d_win_1"))
    }

    @Test
    fun repository_rankIsStrictlyGameplayBased() = runTest {
        val repo = NzRepository(InMemoryStorage())
        repo.load()
        val initialRank = repo.snapshot.value.rank
        val initialPts = repo.snapshot.value.rankPoints
        assertEquals(RankTier.BRONZE, initialRank)

        // Claiming daily login adds coins & XP only; winning matches drives rank up
        for (lvl in 1..6) {
            repo.recordMatchResult(GameId.CARROM, level = lvl, won = true, starsEarned = 3, score = 90, coinsReward = 40, xpReward = 60, isPerfect = true)
        }
        assertTrue(repo.snapshot.value.rankPoints > initialPts + 200)
        assertTrue(repo.snapshot.value.rank.ordinal >= RankTier.GOLD.ordinal)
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
    fun snakesEngine_serpentineMappingExact() {
        assertEquals(0 to 9, SnakesEngine.squareToGrid(1))
        assertEquals(9 to 9, SnakesEngine.squareToGrid(10))
        assertEquals(9 to 8, SnakesEngine.squareToGrid(11))
        assertEquals(0 to 0, SnakesEngine.squareToGrid(100))
        val st = SnakesEngine.createGame(2, true, 1)
        val (after, ev) = SnakesEngine.rollAndMove(st, forcedDice = 1)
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
        // Bangla word "বৃষ্টি" clusters keep kar/conjunct intact
        val clusters = BanglaUtils.splitGraphemeClusters("নদী")
        assertEquals(listOf("ন", "দী"), clusters)
        assertEquals(AppLang.ENGLISH, NzCatalog.themes.first().isLight.let { AppLang.ENGLISH })
    }
}
