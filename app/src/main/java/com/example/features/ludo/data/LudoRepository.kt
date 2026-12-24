package com.example.features.ludo.data

import com.example.core.data.GameStorageRepository
import com.example.features.ludo.domain.BotDifficulty
import com.example.features.ludo.domain.LudoColor
import com.example.features.ludo.domain.LudoConfig
import com.example.features.ludo.domain.LudoEvent
import com.example.features.ludo.domain.LudoEventType
import com.example.features.ludo.domain.LudoGameState
import com.example.features.ludo.domain.LudoMode
import com.example.features.ludo.domain.LudoPlayer
import com.example.features.ludo.domain.LudoToken
import com.example.features.ludo.domain.PlayerKind
import com.example.features.ludo.domain.TurnPhase
import com.example.shared.model.GameConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

interface LudoRepository {
    val hasSavedGame: Flow<Boolean>
    val completedShortLevels: Flow<Set<Int>>
    suspend fun saveGame(state: LudoGameState)
    suspend fun loadSavedGame(): LudoGameState?
    suspend fun clearSavedGame()
    suspend fun markShortLevelCompleted(levelNumber: Int)
}

class LocalLudoRepository(
    private val storage: GameStorageRepository,
) : LudoRepository {

    override val hasSavedGame: Flow<Boolean> = storage.observeString(GameConstants.KEY_LUDO_SAVE)
        .map { raw -> !raw.isNullOrBlank() }

    override val completedShortLevels: Flow<Set<Int>> = storage.observeString(KEY_SHORT_LEVELS)
        .map { raw ->
            if (raw.isNullOrBlank()) emptySet()
            else raw.split(",").mapNotNull { it.toIntOrNull() }.toSet()
        }

    override suspend fun markShortLevelCompleted(levelNumber: Int) {
        val current = storage.getString(KEY_SHORT_LEVELS)
            ?.split(",")?.mapNotNull { it.toIntOrNull() }?.toMutableSet()
            ?: mutableSetOf()
        if (current.add(levelNumber)) {
            storage.putString(KEY_SHORT_LEVELS, current.sorted().joinToString(","))
        }
    }

    override suspend fun saveGame(state: LudoGameState) {
        if (state.isGameOver) {
            storage.remove(GameConstants.KEY_LUDO_SAVE)
            return
        }
        storage.putString(GameConstants.KEY_LUDO_SAVE, encode(state))
    }

    override suspend fun loadSavedGame(): LudoGameState? {
        val raw = storage.getString(GameConstants.KEY_LUDO_SAVE) ?: return null
        return try {
            decode(raw)
        } catch (_: Exception) {
            storage.remove(GameConstants.KEY_LUDO_SAVE)
            null
        }
    }

    override suspend fun clearSavedGame() {
        storage.remove(GameConstants.KEY_LUDO_SAVE)
    }

    private fun encode(state: LudoGameState): String {
        val root = JSONObject()
        val cfg = JSONObject().apply {
            put("mode", state.config.mode.name)
            put("playerCount", state.config.playerCount)
            put("quickMode", state.config.quickMode)
            put("botDifficulty", state.config.botDifficulty.name)
            put("shortLevelNumber", state.config.shortLevelNumber ?: -1)
            put("targetFinishesOverride", state.config.targetFinishesOverride ?: -1)
        }
        root.put("config", cfg)
        val playersArr = JSONArray()
        for (p in state.players) {
            val po = JSONObject().apply {
                put("color", p.color.name)
                put("name", p.name)
                put("kind", p.kind.name)
                put("finishRank", p.finishRank ?: -1)
                val tokensArr = JSONArray()
                for (t in p.tokens) {
                    tokensArr.put(
                        JSONObject().apply {
                            put("id", t.id)
                            put("steps", t.steps)
                        },
                    )
                }
                put("tokens", tokensArr)
            }
            playersArr.put(po)
        }
        root.put("players", playersArr)
        root.put("currentPlayerIndex", state.currentPlayerIndex)
        root.put("diceValue", state.diceValue ?: -1)
        root.put("consecutiveSixes", state.consecutiveSixes)
        root.put("phase", state.phase.name)
        root.put("legalTokenIds", JSONArray(state.legalTokenIds))
        root.put("compulsoryEntryRequired", state.compulsoryEntryRequired)
        root.put("winnerOrder", JSONArray(state.winnerOrder.map { it.name }))
        root.put("turnNumber", state.turnNumber)
        root.put("eventMessage", state.lastEvent.message)
        root.put("eventType", state.lastEvent.type.name)
        return root.toString()
    }

    private fun decode(raw: String): LudoGameState {
        val root = JSONObject(raw)
        val cfgObj = root.getJSONObject("config")
        val shortLvl = cfgObj.optInt("shortLevelNumber", -1)
        val targetOv = cfgObj.optInt("targetFinishesOverride", -1)
        val config = LudoConfig(
            mode = LudoMode.valueOf(cfgObj.getString("mode")),
            playerCount = cfgObj.getInt("playerCount"),
            quickMode = cfgObj.getBoolean("quickMode"),
            botDifficulty = BotDifficulty.valueOf(cfgObj.getString("botDifficulty")),
            shortLevelNumber = if (shortLvl > 0) shortLvl else null,
            targetFinishesOverride = if (targetOv > 0) targetOv else null,
        )
        val playersArr = root.getJSONArray("players")
        val players = (0 until playersArr.length()).map { i ->
            val po = playersArr.getJSONObject(i)
            val color = LudoColor.valueOf(po.getString("color"))
            val rankRaw = po.optInt("finishRank", -1)
            val tokensArr = po.getJSONArray("tokens")
            val tokens = (0 until tokensArr.length()).map { j ->
                val to = tokensArr.getJSONObject(j)
                LudoToken(
                    id = to.getInt("id"),
                    color = color,
                    steps = to.getInt("steps"),
                )
            }
            LudoPlayer(
                color = color,
                name = po.getString("name"),
                kind = PlayerKind.valueOf(po.getString("kind")),
                tokens = tokens,
                finishRank = if (rankRaw > 0) rankRaw else null,
            )
        }
        val legalArr = root.optJSONArray("legalTokenIds") ?: JSONArray()
        val legalIds = (0 until legalArr.length()).map { legalArr.getInt(it) }
        val winnerArr = root.optJSONArray("winnerOrder") ?: JSONArray()
        val winners = (0 until winnerArr.length()).map { LudoColor.valueOf(winnerArr.getString(it)) }
        val diceRaw = root.optInt("diceValue", -1)
        return LudoGameState(
            config = config,
            players = players,
            currentPlayerIndex = root.getInt("currentPlayerIndex"),
            diceValue = if (diceRaw in 1..6) diceRaw else null,
            consecutiveSixes = root.optInt("consecutiveSixes", 0),
            phase = TurnPhase.valueOf(root.getString("phase")),
            legalTokenIds = legalIds,
            compulsoryEntryRequired = root.optBoolean("compulsoryEntryRequired", false),
            winnerOrder = winners,
            turnNumber = root.optInt("turnNumber", 1),
            lastEvent = LudoEvent(
                type = runCatching { LudoEventType.valueOf(root.optString("eventType", "NONE")) }
                    .getOrDefault(LudoEventType.NONE),
                message = root.optString("eventMessage", "আগের খেলা আবার শুরু হয়েছে!"),
                nonce = 1L,
            ),
        )
    }

    companion object {
        const val KEY_SHORT_LEVELS = "ludo_short_completed_levels"
    }
}
