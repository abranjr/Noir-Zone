package com.example.nz.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.multiplayer.ConnectionTransport
import com.example.core.multiplayer.MultiplayerGameType
import com.example.core.multiplayer.MultiplayerRoomManager
import com.example.core.multiplayer.RoomConnectionStatus
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.components.NzTopBar
import com.example.nz.ui.glass.NzIosTextField
import com.example.nz.ui.theme.LocalNzPalette

@Composable
fun NzMultiplayerScreen(
    roomManager: MultiplayerRoomManager,
    coins: Int,
    playerName: String,
    initialGame: GameId?,
    onLaunchGame: (GameId) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val state by roomManager.roomState.collectAsStateWithLifecycle()
    var joinAddress by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { /* Permissions requested gracefully; transport handles missing grants */ }

    LaunchedEffect(playerName) {
        roomManager.updatePlayerName(playerName)
    }

    LaunchedEffect(initialGame) {
        if (initialGame != null && state.status == RoomConnectionStatus.IDLE) {
            val mpGame = MultiplayerGameType.fromId(initialGame.id)
            roomManager.selectGame(mpGame)
        }
    }

    LaunchedEffect(state.matchStarted) {
        if (state.matchStarted) {
            onLaunchGame(GameId.fromId(state.selectedGame.id))
        }
    }

    fun requestPermissionsFor(transport: ConnectionTransport) {
        val perms = buildList {
            if (transport == ConnectionTransport.BLUETOOTH) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add(Manifest.permission.BLUETOOTH_CONNECT)
                    add(Manifest.permission.BLUETOOTH_SCAN)
                    add(Manifest.permission.BLUETOOTH_ADVERTISE)
                } else {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            } else if (transport == ConnectionTransport.WIFI_DIRECT) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.NEARBY_WIFI_DEVICES)
                } else {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            }
        }
        if (perms.isNotEmpty()) permLauncher.launch(perms.toTypedArray())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                NzTopBar(
                    title = NzStrings.multiplayer(lang),
                    coins = coins,
                    onBack = {
                        roomManager.leaveRoom()
                        onBack()
                    },
                    modifier = Modifier.padding(horizontal = 0.dp),
                )
            }

            // Transport selector
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            NzStrings.pick(lang, "Connection Mode", "সংযোগ পদ্ধতি"),
                            style = MaterialTheme.typography.titleMedium,
                            color = p.textPrimary,
                        )
                        ConnectionTransport.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { t ->
                                    val selected = state.transport == t
                                    val icon = when (t) {
                                        ConnectionTransport.WIFI_LAN -> Icons.Rounded.Wifi
                                        ConnectionTransport.HOTSPOT -> Icons.Rounded.WifiTethering
                                        ConnectionTransport.WIFI_DIRECT -> Icons.Rounded.Router
                                        ConnectionTransport.BLUETOOTH -> Icons.Rounded.Bluetooth
                                    }
                                    Surface(
                                        onClick = {
                                            requestPermissionsFor(t)
                                            roomManager.selectTransport(t)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) p.primarySoft else p.surfaceElevated,
                                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) p.primary else p.glassBorder),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Icon(icon, null, tint = if (selected) p.primary else p.textSecondary, modifier = Modifier.size(18.dp))
                                            Text(
                                                NzStrings.pick(lang, t.enLabel, t.bnLabel),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) p.primary else p.textPrimary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            NzStrings.pick(lang, state.transport.hintEn, state.transport.hintBn),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                }
            }

            // Room Lobby actions
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val statusMsg = NzStrings.pick(lang, state.statusMessageEn, state.statusMessageBn)
                        if (statusMsg.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = p.accentSoft,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    statusMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.accent,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        if (state.status == RoomConnectionStatus.HOSTING || state.status == RoomConnectionStatus.CONNECTED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        NzStrings.pick(lang, "Room Code: ${state.roomCode}", "রুম কোড: ${state.roomCode}"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = p.textPrimary,
                                    )
                                    if (state.hostAddress.isNotBlank()) {
                                        Text(
                                            state.hostAddress,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.textSecondary,
                                        )
                                    }
                                }
                                NzTactileButton(
                                    text = NzStrings.pick(lang, "Leave", "বের হন"),
                                    onClick = { roomManager.leaveRoom() },
                                    containerColor = p.danger.copy(alpha = 0.2f),
                                    contentColor = p.danger,
                                )
                            }

                            state.players.forEach { pl ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(if (pl.isReady) p.success else p.gold))
                                    Text(pl.name, style = MaterialTheme.typography.bodyMedium, color = p.textPrimary, modifier = Modifier.weight(1f))
                                    if (pl.isHost) {
                                        Text("HOST", style = MaterialTheme.typography.labelSmall, color = p.primary, fontWeight = FontWeight.Bold)
                                    } else if (pl.isReady) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = p.success, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            if (state.isHost) {
                                NzTactileButton(
                                    text = NzStrings.pick(lang, "Start Match", "ম্যাচ শুরু করুন"),
                                    onClick = { roomManager.startMatch() },
                                    icon = Icons.Rounded.PlayArrow,
                                    containerColor = p.success,
                                    modifier = Modifier.fillMaxWidth().testTag("mp_start_match_btn"),
                                )
                            } else {
                                NzTactileButton(
                                    text = NzStrings.pick(lang, "Toggle Ready", "প্রস্তুত"),
                                    onClick = { roomManager.toggleReady() },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                NzTactileButton(
                                    text = NzStrings.pick(lang, "Host Room", "রুম খুলুন"),
                                    onClick = {
                                        requestPermissionsFor(state.transport)
                                        roomManager.createRoom(state.transport, state.selectedGame, playerName)
                                    },
                                    modifier = Modifier.weight(1f).testTag("mp_host_room_btn"),
                                )
                                NzTactileButton(
                                    text = NzStrings.pick(lang, "Scan Nearby", "খুঁজুন"),
                                    onClick = {
                                        requestPermissionsFor(state.transport)
                                        roomManager.startDiscovery(state.transport)
                                    },
                                    icon = Icons.Rounded.Search,
                                    containerColor = p.accent,
                                    modifier = Modifier.weight(1f).testTag("mp_scan_btn"),
                                )
                            }

                            NzIosTextField(
                                value = joinAddress,
                                onValueChange = { joinAddress = it },
                                placeholder = NzStrings.pick(lang, "Host IP / Bluetooth Address", "হোস্ট ঠিকানা লিখুন"),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            NzTactileButton(
                                text = NzStrings.pick(lang, "Join Room", "রুমে যুক্ত হন"),
                                enabled = joinAddress.isNotBlank(),
                                onClick = {
                                    requestPermissionsFor(state.transport)
                                    roomManager.joinRoom(joinAddress, state.transport)
                                },
                                containerColor = p.surfaceElevated,
                                contentColor = p.textPrimary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (state.discoveredPeers.isNotEmpty()) {
                item {
                    Text(
                        NzStrings.pick(lang, "Nearby Rooms", "কাছাকাছি রুম"),
                        style = MaterialTheme.typography.titleMedium,
                        color = p.textPrimary,
                    )
                }
                items(state.discoveredPeers, key = { it.address + it.roomCode }) { peer ->
                    NzGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { roomManager.joinRoom(peer.address, peer.transport) },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(peer.displayName, style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                                Text("${peer.gameType.enLabel} • ${peer.address}", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                            }
                            Text(NzStrings.pick(lang, "Join", "যুক্ত"), color = p.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Honest notice on offline/local scope
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.surfaceElevated,
                    border = BorderStroke(1.dp, p.glassBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = p.textMuted, modifier = Modifier.size(18.dp))
                        Text(
                            NzStrings.pick(
                                lang,
                                "Supports real local Wi-Fi, Hotspot, Wi-Fi Direct, and Bluetooth rooms between nearby phones. Worldwide online matchmaking requires an external server.",
                                "একই নেটওয়ার্ক, হটস্পট, ওয়াই-ফাই ডাইরেক্ট ও ব্লুটুথে কাছাকাছি ফোনে খেলা যাবে। দূরবর্তী অনলাইন ম্যাচমেকিংয়ের জন্য আলাদা সার্ভার প্রয়োজন।",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                }
            }
        }
    }
}
