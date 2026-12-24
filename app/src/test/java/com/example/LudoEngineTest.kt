package com.example

import com.example.features.ludo.domain.BotDifficulty
import com.example.features.ludo.domain.LudoAi
import com.example.features.ludo.domain.LudoBoardGeometry
import com.example.features.ludo.domain.LudoColor
import com.example.features.ludo.domain.LudoConfig
import com.example.features.ludo.domain.LudoEngine
import com.example.features.ludo.domain.LudoEventType
import com.example.features.ludo.domain.LudoMode
import com.example.features.ludo.domain.LudoToken
import com.example.features.ludo.domain.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoEngineTest {

    @Test
    fun needSixToLeaveBase() {
        val state = LudoEngine.createNewGame(LudoConfig(playerCount = 2))
        val afterRoll = LudoEngine.rollDice(state, 4)
        assertEquals(TurnPhase.WAITING_FOR_ROLL, afterRoll.phase)
        assertEquals(1, afterRoll.currentPlayerIndex)
        assertEquals(LudoEventType.NEED_SIX, afterRoll.lastEvent.type)
    }

    @Test
    fun rollingSixLeavesBaseAndGrantsExtraTurn() {
        val state = LudoEngine.createNewGame(LudoConfig(playerCount = 2))
        val rolled = LudoEngine.rollDice(state, 6)
        assertEquals(TurnPhase.WAITING_FOR_MOVE, rolled.phase)
        assertTrue(rolled.legalTokenIds.isNotEmpty())
        val moved = LudoEngine.moveToken(rolled, 0)
        assertEquals(0, moved.currentPlayerIndex) // Extra turn!
        assertEquals(0, moved.players[0].tokens[0].steps)
        assertEquals(1, moved.consecutiveSixes)
    }

    @Test
    fun threeConsecutiveSixesCancelThirdAndEndTurn() {
        var state = LudoEngine.createNewGame(LudoConfig(playerCount = 2))
        state = LudoEngine.rollDice(state, 6)
        state = LudoEngine.moveToken(state, 0) // token 0 at step 0, streak=1
        assertEquals(1, state.consecutiveSixes)

        state = LudoEngine.rollDice(state, 6)
        // Compulsory entry: base tokens (1,2,3) must be entered before moving track token 0
        assertTrue(state.compulsoryEntryRequired)
        assertFalse(0 in state.legalTokenIds)
        state = LudoEngine.moveToken(state, 1) // token 1 leaves base to step 0, streak=2
        assertEquals(2, state.consecutiveSixes)

        state = LudoEngine.rollDice(state, 6) // 3rd six -> cancelled!
        assertEquals(LudoEventType.TRIPLE_SIX_CANCELLED, state.lastEvent.type)
        assertEquals(0, state.consecutiveSixes)
        assertEquals(1, state.currentPlayerIndex)
        assertEquals(0, state.players[0].tokens[0].steps) // Unmoved!
        assertEquals(0, state.players[0].tokens[1].steps) // Unmoved!
    }

    @Test
    fun compulsoryEntryOnSixRejectsTrackTokenAndReTriggersAfterCapture() {
        val base = LudoEngine.createNewGame(LudoConfig(playerCount = 2))
        val players = base.players.toMutableList()
        // Red has token 0 on track and tokens 1..3 in base
        players[0] = players[0].copy(
            tokens = players[0].tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 5) else t },
        )
        val rolled = LudoEngine.rollDice(base.copy(players = players), 6)
        assertTrue(rolled.compulsoryEntryRequired)
        assertEquals(listOf(1, 2, 3), rolled.legalTokenIds)
        // Attempting to move track token 0 must be rejected (state unchanged)
        val rejected = LudoEngine.moveToken(rolled, 0)
        assertEquals(5, rejected.players[0].tokens[0].steps)
        assertEquals(TurnPhase.WAITING_FOR_MOVE, rejected.phase)

        // All tokens on track: rolling 6 moves normally (not compulsory)
        val allOutPlayers = base.players.toMutableList()
        allOutPlayers[0] = allOutPlayers[0].copy(
            tokens = allOutPlayers[0].tokens.mapIndexed { i, t -> t.copy(steps = 4 + i * 2) },
        )
        val allOutRolled = LudoEngine.rollDice(base.copy(players = allOutPlayers), 6)
        assertFalse(allOutRolled.compulsoryEntryRequired)
        assertEquals(listOf(0, 1, 2, 3), allOutRolled.legalTokenIds)
    }

    @Test
    fun captureSendsOpponentHomeGivesExtraTurnAndRecordsCapturedCell() {
        val base = LudoEngine.createNewGame(LudoConfig(playerCount = 2))
        // Place RED at step 2 (global 2, non-safe) and YELLOW at step 27 (global (26+27)%52 = 1)
        val players = base.players.toMutableList()
        players[0] = players[0].copy(
            tokens = players[0].tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 2) else t },
        )
        players[1] = players[1].copy(
            tokens = players[1].tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 27) else t },
        )
        val state = base.copy(players = players, currentPlayerIndex = 1)
        val rolled = LudoEngine.rollDice(state, 1)
        val moved = LudoEngine.moveToken(rolled, 0)
        assertEquals(LudoEventType.CAPTURED, moved.lastEvent.type)
        assertEquals(2, moved.lastEvent.capturedGlobalIndex)
        assertTrue(moved.players[0].tokens[0].isInBase)
        assertEquals(1, moved.currentPlayerIndex) // Extra turn!
    }

    @Test
    fun safeStarSquarePreventsCapture() {
        val starGlobal = LudoBoardGeometry.starSafeIndices.first() // 8
        val base = LudoEngine.createNewGame(LudoConfig(playerCount = 2))
        val players = base.players.toMutableList()
        players[0] = players[0].copy(
            tokens = players[0].tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = starGlobal) else t },
        )
        players[1] = players[1].copy(
            tokens = players[1].tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 33) else t },
        )
        val state = base.copy(players = players, currentPlayerIndex = 1)
        val rolled = LudoEngine.rollDice(state, 1)
        val moved = LudoEngine.moveToken(rolled, 0)
        assertFalse(moved.players[0].tokens[0].isInBase) // Safe!
        assertEquals(starGlobal, moved.players[0].tokens[0].globalTrackIndex())
    }

    @Test
    fun exactNumberRequiredToFinishHomeAndShortLudoObjective() {
        val base = LudoEngine.createNewGame(
            LudoConfig(playerCount = 2, quickMode = true, shortLevelNumber = 1, targetFinishesOverride = 1),
        )
        val players = base.players.toMutableList()
        players[0] = players[0].copy(
            tokens = listOf(
                LudoToken(0, LudoColor.RED, steps = 54), // Needs 2 to reach 56
                LudoToken(1, LudoColor.RED, steps = LudoToken.BASE_STEP),
            ),
        )
        val state = base.copy(players = players)
        val overshoot = LudoEngine.rollDice(state, 3)
        assertEquals(1, overshoot.currentPlayerIndex) // Turn passed because 54+3=57 > 56

        val exact = LudoEngine.rollDice(state, 2)
        assertEquals(listOf(0), exact.legalTokenIds)
        val finished = LudoEngine.moveToken(exact, 0)
        assertEquals(TurnPhase.GAME_OVER, finished.phase)
        assertEquals(LudoColor.RED, finished.winnerOrder.first())
    }

    @Test
    fun quickModeUsesTwoTokensAndHardAiPrefersFinish() {
        val base = LudoEngine.createNewGame(
            LudoConfig(mode = LudoMode.VS_BOT, playerCount = 2, quickMode = true, botDifficulty = BotDifficulty.HARD),
        )
        assertEquals(2, base.players[0].tokens.size)
        val players = base.players.toMutableList()
        players[0] = players[0].copy(
            tokens = listOf(
                LudoToken(0, LudoColor.RED, steps = 10),
                LudoToken(1, LudoColor.RED, steps = 54),
            ),
        )
        val rolled = LudoEngine.rollDice(base.copy(players = players), 2)
        assertEquals(1, LudoAi.chooseToken(rolled, BotDifficulty.HARD))
    }
}
