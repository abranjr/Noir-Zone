package com.example.core.multiplayer

import org.json.JSONObject
import java.util.UUID

enum class ConnectionTransport(
    val id: String,
    val bnLabel: String,
    val enLabel: String,
    val hintBn: String,
    val hintEn: String,
) {
    WIFI_LAN(
        id = "wifi_lan",
        bnLabel = "লোকাল ওয়াই-ফাই",
        enLabel = "Local Wi-Fi",
        hintBn = "একই ওয়াই-ফাইয়ে ইন্টারনেট ছাড়াই খেলুন",
        hintEn = "Same Wi-Fi router, no internet needed",
    ),
    HOTSPOT(
        id = "hotspot",
        bnLabel = "মোবাইল হটস্পট",
        enLabel = "Hotspot",
        hintBn = "একটি ফোনের হটস্পটে অন্যরা যুক্ত হোন",
        hintEn = "One phone hosts hotspot, no data needed",
    ),
    WIFI_DIRECT(
        id = "wifi_direct",
        bnLabel = "ওয়াই-ফাই ডাইরেক্ট",
        enLabel = "Wi-Fi Direct",
        hintBn = "রাউটার ছাড়াই সরাসরি সংযোগ",
        hintEn = "Direct device-to-device P2P link",
    ),
    BLUETOOTH(
        id = "bluetooth",
        bnLabel = "ব্লুটুথ",
        enLabel = "Bluetooth",
        hintBn = "পেয়ার করা ফোনের সাথে সরাসরি সংযোগ",
        hintEn = "Direct RFCOMM Bluetooth link",
    ),
}

enum class MultiplayerGameType(
    val id: String,
    val bnLabel: String,
    val enLabel: String,
    val minPlayers: Int,
    val maxPlayers: Int,
) {
    LUDO("ludo", "লুডু", "Ludo", 2, 4),
    CARROM("carrom", "ক্যারম", "Carrom", 2, 4),
    SNAKES("snakes", "সাপ-মই", "Snakes & Ladders", 2, 4),
    QUIZ("quiz", "কুইজ VS", "Quiz VS", 2, 4),
    WORD("word", "শব্দ ধাঁধা VS", "Word Riddle VS", 2, 4),
    ;

    companion object {
        fun fromId(id: String): MultiplayerGameType = entries.firstOrNull { it.id == id } ?: LUDO
    }
}

enum class RoomConnectionStatus {
    IDLE,
    DISCOVERING,
    HOSTING,
    CONNECTING,
    CONNECTED,
    DISCONNECTED,
    ERROR,
}

data class DiscoveredPeer(
    val id: String,
    val displayName: String,
    val address: String,
    val roomCode: String = "",
    val gameType: MultiplayerGameType = MultiplayerGameType.LUDO,
    val transport: ConnectionTransport,
)

data class RoomPlayer(
    val playerId: String,
    val name: String,
    val isHost: Boolean = false,
    val isReady: Boolean = false,
    val isConnected: Boolean = true,
)

data class RoomState(
    val status: RoomConnectionStatus = RoomConnectionStatus.IDLE,
    val transport: ConnectionTransport = ConnectionTransport.WIFI_LAN,
    val isHost: Boolean = false,
    val roomCode: String = "",
    val hostAddress: String = "",
    val localPlayerId: String = UUID.randomUUID().toString().take(8),
    val localPlayerName: String = "খেলোয়াড়",
    val selectedGame: MultiplayerGameType = MultiplayerGameType.LUDO,
    val maxPlayers: Int = 4,
    val matchStarted: Boolean = false,
    val stateSeq: Long = 0L,
    val players: List<RoomPlayer> = emptyList(),
    val discoveredPeers: List<DiscoveredPeer> = emptyList(),
    val statusMessageBn: String = "",
    val statusMessageEn: String = "",
    val hostDisconnectedBanner: Boolean = false,
    val lastSyncedPayload: String? = null,
)

/**
 * Reliable line-delimited JSON envelope with actionId deduplication & sequence tracking.
 */
data class WireMessage(
    val type: String,
    val actionId: String = UUID.randomUUID().toString().take(12),
    val senderId: String = "",
    val seq: Long = 0L,
    val payload: String = "{}",
    val timestamp: Long = System.currentTimeMillis(),
) {
    fun toJsonLine(): String = JSONObject()
        .put("type", type)
        .put("actionId", actionId)
        .put("senderId", senderId)
        .put("seq", seq)
        .put("payload", payload)
        .put("timestamp", timestamp)
        .toString()

    companion object {
        const val TYPE_JOIN = "JOIN"
        const val TYPE_READY = "READY"
        const val TYPE_LOBBY_STATE = "LOBBY_STATE"
        const val TYPE_START_MATCH = "START_MATCH"
        const val TYPE_GAME_ACTION = "GAME_ACTION"
        const val TYPE_GAME_STATE = "GAME_STATE"
        const val TYPE_REMATCH = "REMATCH"
        const val TYPE_LEAVE = "LEAVE"
        const val TYPE_PING = "PING"

        fun fromJsonLine(raw: String): WireMessage? = runCatching {
            val o = JSONObject(raw)
            WireMessage(
                type = o.getString("type"),
                actionId = o.optString("actionId"),
                senderId = o.optString("senderId"),
                seq = o.optLong("seq", 0L),
                payload = o.optString("payload", "{}"),
                timestamp = o.optLong("timestamp", 0L),
            )
        }.getOrNull()
    }
}
