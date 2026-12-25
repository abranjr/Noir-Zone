package com.example.core.multiplayer

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Collections
import kotlin.random.Random

/**
 * Host-authoritative offline multiplayer Room Manager shared across all 5 Noir Zone games:
 * Ludo, Carrom, Snakes & Ladders, Quiz VS, and Word Riddle VS.
 * Enforces actionId deduplication, sequence ordering, and clear host-disconnect recovery.
 */
class MultiplayerRoomManager(
    context: Context,
) : TransportCallbacks {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _roomState = MutableStateFlow(RoomState())
    val roomState: StateFlow<RoomState> = _roomState.asStateFlow()

    private val seenActionIds = Collections.newSetFromMap(object : LinkedHashMap<String, Boolean>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean = size > 256
    })

    private var transport: OfflineTransport? = null
    private var lastJoinedAddress: String? = null

    fun selectTransport(type: ConnectionTransport) {
        if (_roomState.value.status == RoomConnectionStatus.CONNECTED || _roomState.value.status == RoomConnectionStatus.HOSTING) return
        _roomState.value = _roomState.value.copy(transport = type)
    }

    fun updatePlayerName(name: String) {
        val cleaned = name.trim().take(20).ifEmpty { "খেলোয়াড়" }
        _roomState.value = _roomState.value.copy(localPlayerName = cleaned)
    }

    fun selectGame(game: MultiplayerGameType) {
        val s = _roomState.value
        if (!s.isHost) return
        val next = s.copy(selectedGame = game, stateSeq = s.stateSeq + 1)
        _roomState.value = next
        broadcastLobbyState()
    }

    fun selectMaxPlayers(limit: Int) {
        val s = _roomState.value
        if (!s.isHost) return
        val next = s.copy(maxPlayers = limit.coerceIn(2, 4), stateSeq = s.stateSeq + 1)
        _roomState.value = next
        broadcastLobbyState()
    }

    fun createRoom(
        transportType: ConnectionTransport = _roomState.value.transport,
        game: MultiplayerGameType = _roomState.value.selectedGame,
        playerName: String = _roomState.value.localPlayerName,
    ) {
        leaveRoom()
        val code = (1000 + Random.nextInt(9000)).toString()
        val localId = _roomState.value.localPlayerId
        val hostPlayer = RoomPlayer(localId, playerName.ifBlank { "হোস্ট" }, isHost = true, isReady = true)
        _roomState.value = RoomState(
            status = RoomConnectionStatus.HOSTING,
            transport = transportType,
            isHost = true,
            roomCode = code,
            localPlayerId = localId,
            localPlayerName = hostPlayer.name,
            selectedGame = game,
            players = listOf(hostPlayer),
            statusMessageBn = "রুম তৈরি হয়েছে! কোড: $code",
            statusMessageEn = "Room created! Code: $code",
        )
        transport = buildTransport(transportType).also {
            it.startHost(code, hostPlayer.name, game)
        }
    }

    fun startDiscovery(transportType: ConnectionTransport = _roomState.value.transport) {
        if (_roomState.value.status == RoomConnectionStatus.HOSTING) return
        transport?.stop()
        _roomState.value = _roomState.value.copy(
            status = RoomConnectionStatus.DISCOVERING,
            transport = transportType,
            discoveredPeers = emptyList(),
            statusMessageBn = "কাছাকাছি রুম খোঁজা হচ্ছে...",
            statusMessageEn = "Scanning nearby devices...",
        )
        transport = buildTransport(transportType).also { it.startDiscovery() }
    }

    fun joinRoom(address: String, transportType: ConnectionTransport = _roomState.value.transport) {
        val clean = address.trim()
        if (clean.isEmpty()) return
        lastJoinedAddress = clean
        transport?.stop()
        _roomState.value = _roomState.value.copy(
            status = RoomConnectionStatus.CONNECTING,
            transport = transportType,
            isHost = false,
            hostDisconnectedBanner = false,
            statusMessageBn = "রুমে যোগ দেওয়া হচ্ছে...",
            statusMessageEn = "Connecting to room...",
        )
        transport = buildTransport(transportType).also { tr ->
            tr.connectToPeer(clean) { ok, info ->
                if (ok) {
                    _roomState.value = _roomState.value.copy(
                        status = RoomConnectionStatus.CONNECTED,
                        hostAddress = info,
                        statusMessageBn = "রুমে সংযুক্ত!",
                        statusMessageEn = "Connected to room!",
                    )
                    val payload = JSONObject()
                        .put("playerId", _roomState.value.localPlayerId)
                        .put("name", _roomState.value.localPlayerName)
                        .toString()
                    tr.sendToHost(WireMessage(type = WireMessage.TYPE_JOIN, senderId = _roomState.value.localPlayerId, payload = payload))
                } else {
                    _roomState.value = _roomState.value.copy(
                        status = RoomConnectionStatus.ERROR,
                        statusMessageBn = "সংযোগ করা যায়নি: $info",
                        statusMessageEn = "Connection failed: $info",
                    )
                }
            }
        }
    }

    fun toggleReady() {
        val s = _roomState.value
        val updated = s.players.map {
            if (it.playerId == s.localPlayerId) it.copy(isReady = !it.isReady) else it
        }
        val myReady = updated.firstOrNull { it.playerId == s.localPlayerId }?.isReady ?: false
        _roomState.value = s.copy(players = updated)
        if (s.isHost) {
            broadcastLobbyState()
        } else {
            transport?.sendToHost(
                WireMessage(
                    type = WireMessage.TYPE_READY,
                    senderId = s.localPlayerId,
                    payload = JSONObject().put("ready", myReady).toString(),
                ),
            )
        }
    }

    fun startMatch(): Boolean {
        val s = _roomState.value
        if (!s.isHost || s.players.isEmpty()) return false
        val next = s.copy(matchStarted = true, stateSeq = s.stateSeq + 1)
        _roomState.value = next
        transport?.broadcast(
            WireMessage(
                type = WireMessage.TYPE_START_MATCH,
                senderId = s.localPlayerId,
                seq = next.stateSeq,
                payload = JSONObject().put("game", s.selectedGame.id).toString(),
            ),
        )
        return true
    }

    fun sendGameAction(actionPayloadJson: String) {
        val s = _roomState.value
        val msg = WireMessage(type = WireMessage.TYPE_GAME_ACTION, senderId = s.localPlayerId, payload = actionPayloadJson)
        if (s.isHost) {
            onMessageReceived(msg, "local")
        } else {
            transport?.sendToHost(msg)
        }
    }

    fun broadcastSyncedGameState(stateJson: String) {
        val s = _roomState.value
        if (!s.isHost) return
        val nextSeq = s.stateSeq + 1
        _roomState.value = s.copy(stateSeq = nextSeq, lastSyncedPayload = stateJson)
        transport?.broadcast(
            WireMessage(
                type = WireMessage.TYPE_GAME_STATE,
                senderId = s.localPlayerId,
                seq = nextSeq,
                payload = stateJson,
            ),
        )
    }

    fun attemptReconnect() {
        val addr = lastJoinedAddress ?: return
        joinRoom(addr, _roomState.value.transport)
    }

    fun leaveRoom() {
        val s = _roomState.value
        if (s.status == RoomConnectionStatus.CONNECTED) {
            transport?.sendToHost(WireMessage(type = WireMessage.TYPE_LEAVE, senderId = s.localPlayerId))
        }
        transport?.stop()
        transport = null
        seenActionIds.clear()
        _roomState.value = RoomState(
            transport = s.transport,
            localPlayerId = s.localPlayerId,
            localPlayerName = s.localPlayerName,
            selectedGame = s.selectedGame,
        )
    }

    private fun buildTransport(type: ConnectionTransport): OfflineTransport = when (type) {
        ConnectionTransport.WIFI_LAN, ConnectionTransport.HOTSPOT -> LanSocketTransport(type, scope, this)
        ConnectionTransport.WIFI_DIRECT -> WifiDirectTransport(appContext, scope, this)
        ConnectionTransport.BLUETOOTH -> BluetoothRfcommTransport(appContext, scope, this)
    }

    private fun broadcastLobbyState() {
        val s = _roomState.value
        val arr = JSONArray()
        s.players.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.playerId)
                    .put("name", p.name)
                    .put("isHost", p.isHost)
                    .put("isReady", p.isReady),
            )
        }
        val payload = JSONObject()
            .put("roomCode", s.roomCode)
            .put("game", s.selectedGame.id)
            .put("maxPlayers", s.maxPlayers)
            .put("players", arr)
            .toString()
        transport?.broadcast(WireMessage(type = WireMessage.TYPE_LOBBY_STATE, senderId = s.localPlayerId, seq = s.stateSeq, payload = payload))
    }

    override fun onMessageReceived(msg: WireMessage, connectionKey: String) {
        // Deduplicate repeated deliveries
        if (msg.actionId.isNotEmpty() && !seenActionIds.add(msg.actionId)) return
        val s = _roomState.value
        when (msg.type) {
            WireMessage.TYPE_JOIN -> if (s.isHost) {
                val obj = runCatching { JSONObject(msg.payload) }.getOrNull() ?: return
                val pId = obj.optString("playerId").ifBlank { return }
                val pName = obj.optString("name", "খেলোয়াড়").take(20)
                if (s.players.size >= s.maxPlayers && s.players.none { it.playerId == pId }) return
                val updated = (s.players.filterNot { it.playerId == pId } + RoomPlayer(pId, pName, false, false))
                _roomState.value = s.copy(players = updated, stateSeq = s.stateSeq + 1)
                broadcastLobbyState()
            }
            WireMessage.TYPE_READY -> if (s.isHost) {
                val ready = runCatching { JSONObject(msg.payload).optBoolean("ready", false) }.getOrDefault(false)
                val updated = s.players.map { if (it.playerId == msg.senderId) it.copy(isReady = ready) else it }
                _roomState.value = s.copy(players = updated, stateSeq = s.stateSeq + 1)
                broadcastLobbyState()
            }
            WireMessage.TYPE_LEAVE -> if (s.isHost) {
                val updated = s.players.filterNot { it.playerId == msg.senderId }
                _roomState.value = s.copy(players = updated, stateSeq = s.stateSeq + 1)
                broadcastLobbyState()
            }
            WireMessage.TYPE_LOBBY_STATE -> if (!s.isHost) {
                val obj = runCatching { JSONObject(msg.payload) }.getOrNull() ?: return
                val arr = obj.optJSONArray("players") ?: JSONArray()
                val parsed = (0 until arr.length()).mapNotNull { i ->
                    val po = arr.optJSONObject(i) ?: return@mapNotNull null
                    RoomPlayer(po.optString("id"), po.optString("name"), po.optBoolean("isHost"), po.optBoolean("isReady"))
                }
                _roomState.value = s.copy(
                    roomCode = obj.optString("roomCode", s.roomCode),
                    selectedGame = MultiplayerGameType.fromId(obj.optString("game")),
                    maxPlayers = obj.optInt("maxPlayers", 4),
                    players = parsed,
                    stateSeq = msg.seq,
                )
            }
            WireMessage.TYPE_START_MATCH -> if (!s.isHost) {
                val gameId = runCatching { JSONObject(msg.payload).optString("game") }.getOrDefault(s.selectedGame.id)
                _roomState.value = s.copy(
                    selectedGame = MultiplayerGameType.fromId(gameId),
                    matchStarted = true,
                    stateSeq = msg.seq,
                )
            }
            WireMessage.TYPE_GAME_STATE -> if (!s.isHost && msg.seq >= s.stateSeq) {
                _roomState.value = s.copy(stateSeq = msg.seq, lastSyncedPayload = msg.payload)
            }
            WireMessage.TYPE_GAME_ACTION -> if (s.isHost) {
                // Only registered players in the room may submit game actions
                if (s.players.none { it.playerId == msg.senderId }) return
                _roomState.value = s.copy(lastSyncedPayload = msg.payload)
            }
        }
    }

    override fun onPeerDiscovered(peer: DiscoveredPeer) {
        val current = _roomState.value.discoveredPeers
        if (current.none { it.address == peer.address && it.roomCode == peer.roomCode }) {
            _roomState.value = _roomState.value.copy(discoveredPeers = current + peer)
        }
    }

    override fun onHostAddressReady(address: String) {
        _roomState.value = _roomState.value.copy(hostAddress = address)
    }

    override fun onConnectionLost(isHostDisconnect: Boolean, reason: String) {
        _roomState.value = _roomState.value.copy(
            status = RoomConnectionStatus.DISCONNECTED,
            hostDisconnectedBanner = isHostDisconnect,
            statusMessageBn = if (isHostDisconnect) "হোস্টের সংযোগ বিচ্ছিন্ন! পুনরায় চেষ্টা করুন।" else "সংযোগ বিচ্ছিন্ন: $reason",
            statusMessageEn = if (isHostDisconnect) "Host disconnected. Tap Reconnect or leave safely." else "Disconnected: $reason",
        )
    }
}
