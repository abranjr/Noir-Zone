package com.example

import com.example.core.multiplayer.WireMessage
import com.example.core.theme.SeasonalThemeId
import com.example.core.theme.SeasonalThemeResolver
import com.example.features.carrom.domain.CarromCoinType
import com.example.features.carrom.domain.CarromDifficulty
import com.example.features.carrom.domain.CarromMode
import com.example.features.carrom.domain.CarromPhase
import com.example.features.carrom.domain.CarromPhysicsEngine
import com.example.features.carrom.domain.CarromShotCommand
import com.example.features.snakes.domain.SnakesBoardLayout
import com.example.features.snakes.domain.SnakesDifficulty
import com.example.features.snakes.domain.SnakesEngine
import com.example.features.snakes.domain.SnakesEventType
import com.example.features.snakes.domain.SnakesMode
import com.example.features.snakes.domain.SnakesPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NewFeaturesUnitTest {

    @Test
    fun carromInitialBoardHas19CoinsAndSettlesShot() {
        val state = CarromPhysicsEngine.createNewMatch(CarromMode.VS_BOT, CarromDifficulty.MEDIUM)
        assertEquals(9, state.whiteRemaining)
        assertEquals(9, state.blackRemaining)
        assertTrue(state.queenRemaining)
        assertEquals(CarromPhase.AIMING, state.phase)

        // Fire striker toward center cluster and verify simulation runs & settles cleanly
        var sim = CarromPhysicsEngine.launchShot(state, CarromShotCommand(0.5f, 0f, -1f, 0.85f))
        assertEquals(CarromPhase.MOVING, sim.phase)

        var ticks = 0
        var settled = false
        while (ticks < 600 && !settled) {
            val res = CarromPhysicsEngine.stepSimulation(sim, 0.016f)
            sim = res.state
            settled = res.isSettled
            ticks++
        }
        assertTrue("Carrom physics shot should settle under friction", settled)
        assertTrue(sim.phase == CarromPhase.AIMING || sim.phase == CarromPhase.FINISHED)
    }

    @Test
    fun carromBotPlansValidShotDirection() {
        val state = CarromPhysicsEngine.createNewMatch(CarromMode.VS_BOT, CarromDifficulty.HARD)
        val cmd = CarromPhysicsEngine.planBotShot(state)
        assertTrue(cmd.power in 0.12f..1.0f)
        assertTrue(cmd.dirX != 0f || cmd.dirY != 0f)
    }

    @Test
    fun carromHasExactCountPerColor() {
        val coins = CarromPhysicsEngine.buildInitialCoins()
        assertEquals(19, coins.size)
        assertEquals(1, coins.count { it.type == CarromCoinType.QUEEN })
        assertEquals(9, coins.count { it.type == CarromCoinType.WHITE })
        assertEquals(9, coins.count { it.type == CarromCoinType.BLACK })
    }

    @Test
    fun snakesZigZagCoordinatesAndRulesWork() {
        assertEquals(9 to 0, SnakesBoardLayout.cellToRowCol(1))
        assertEquals(9 to 9, SnakesBoardLayout.cellToRowCol(10))
        assertEquals(8 to 9, SnakesBoardLayout.cellToRowCol(11))
        assertEquals(0 to 0, SnakesBoardLayout.cellToRowCol(100))

        val start = SnakesEngine.createMatch(SnakesMode.LOCAL, SnakesDifficulty.MEDIUM, 2)
        // Roll 3 from square 1 -> square 4 -> ladder to 14
        val ladderOut = SnakesEngine.applyRoll(start, 3)
        assertEquals(SnakesEventType.LADDER, ladderOut.eventType)
        assertEquals(14, ladderOut.nextState.players[0].position)

        // Exact 100 rule: player at 98 rolling 4 stays at 98
        val nearEnd = start.copy(
            players = listOf(start.players[0].copy(position = 98), start.players[1]),
        )
        val blocked = SnakesEngine.applyRoll(nearEnd, 4)
        assertEquals(SnakesEventType.EXACT_BLOCKED, blocked.eventType)
        assertEquals(98, blocked.nextState.players[0].position)

        // Exact win: player at 98 rolling 2 lands on 100 and wins
        val winOut = SnakesEngine.applyRoll(nearEnd, 2)
        assertEquals(SnakesEventType.WIN, winOut.eventType)
        assertEquals(SnakesPhase.FINISHED, winOut.nextState.phase)
    }

    @Test
    fun seasonalThemeResolverDetectsKeyBangladeshiFestivals() {
        assertEquals(SeasonalThemeId.POHELA_BOISHAKH, SeasonalThemeResolver.detectByDate(4, 14, 2026))
        assertEquals(SeasonalThemeId.RAINY_SEASON, SeasonalThemeResolver.detectByDate(7, 20, 2026))
        assertEquals(SeasonalThemeId.VICTORY_DAY, SeasonalThemeResolver.detectByDate(12, 16, 2026))
        assertEquals(SeasonalThemeId.WINTER_PITHA, SeasonalThemeResolver.detectByDate(1, 10, 2026))
    }

    @Test
    fun wireMessageRoundTripsJsonCleanly() {
        val orig = WireMessage(
            type = WireMessage.TYPE_GAME_ACTION,
            actionId = "abc123",
            senderId = "p1",
            seq = 7L,
            payload = "{\"roll\":6}",
        )
        val parsed = WireMessage.fromJsonLine(orig.toJsonLine())
        assertNotNull(parsed)
        assertEquals(orig.type, parsed?.type)
        assertEquals(orig.actionId, parsed?.actionId)
        assertEquals(orig.senderId, parsed?.senderId)
        assertEquals(orig.seq, parsed?.seq)
        assertEquals(orig.payload, parsed?.payload)
    }
}
