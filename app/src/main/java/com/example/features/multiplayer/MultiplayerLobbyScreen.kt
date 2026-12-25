package com.example.features.multiplayer

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.multiplayer.ConnectionTransport
import com.example.core.multiplayer.MultiplayerGameType
import com.example.core.multiplayer.MultiplayerRoomManager
import com.example.core.multiplayer.RoomConnectionStatus
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.StitchedActionButton
import com.example.shared.ui.StitchedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.DarkWoodBrown
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight
import com.example.ui.theme.RiverBlue
import com.example.ui.theme.RiverBlueLight
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaRed

@Composable
fun MultiplayerLobbyScreen(
    roomManager: MultiplayerRoomManager,
    coins: Int,
    startInJoinMode: Boolean = false,
    onBack: () -> Unit,
    onLaunchGame: (MultiplayerGameType) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val state by roomManager.roomState.collectAsStateWithLifecycle()
    var joinAddress by remember { mutableStateOf("") }
    var nameInput by remember(state.localPlayerName) { mutableStateOf(state.localPlayerName) }
    var permNote by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val allOk = grants.values.all { it }
        if (!allOk) {
            permNote = AppStrings.pick(
                lang,
                "ওয়াই-ফাই ডাইরেক্ট বা ব্লুটুথের জন্য অনুমতি প্রয়োজন। লোকাল ওয়াই-ফাই/হটস্পট চালু আছে।",
                "Permission needed for Wi-Fi Direct/Bluetooth. Local Wi-Fi & Hotspot remain ready.",
            )
        } else {
            permNote = null
        }
    }

    LaunchedEffect(state.matchStarted) {
        if (state.matchStarted) {
            onLaunchGame(state.selectedGame)
        }
    }

    BackHandler { onBack() }

    val isInRoom = state.status == RoomConnectionStatus.HOSTING || state.status == RoomConnectionStatus.CONNECTED

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = AppStrings.pick(lang, "অফলাইন রুম", "Offline Room"),
                coins = coins,
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.hostDisconnectedBanner) {
                    StitchedDeshiCard(
                        containerColor = TerracottaLight,
                        borderColor = TerracottaRed,
                        stitchColor = TerracottaRed,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                AppStrings.pick(lang, state.statusMessageBn, state.statusMessageEn),
                                style = MaterialTheme.typography.titleSmall,
                                color = TerracottaRed,
                                fontWeight = FontWeight.Bold,
                            )
                            StitchedActionButton(
                                text = AppStrings.pick(lang, "পুনরায় সংযোগ", "Reconnect"),
                                onClick = { roomManager.attemptReconnect() },
                                containerColor = TerracottaRed,
                                icon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                            )
                        }
                    }
                }

                if (!isInRoom) {
                    // Player name
                    StitchedDeshiCard(
                        containerColor = CourtyardCard,
                        borderColor = DarkWoodBrown.copy(alpha = 0.35f),
                        stitchColor = MarigoldYellow.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = {
                                    nameInput = it
                                    roomManager.updatePlayerName(it)
                                },
                                label = { Text(AppStrings.pick(lang, "আপনার নাম", "Your Name")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("mp_name_input"),
                            )
                            Text(
                                AppStrings.pick(lang, "সংযোগ পদ্ধতি বেছে নিন", "Connection Method"),
                                style = MaterialTheme.typography.titleSmall,
                                color = CourtyardInk,
                                fontWeight = FontWeight.Bold,
                            )
                            ConnectionTransport.entries.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { tr ->
                                        val active = state.transport == tr
                                        val icon = when (tr) {
                                            ConnectionTransport.WIFI_LAN -> Icons.Rounded.Wifi
                                            ConnectionTransport.HOTSPOT -> Icons.Rounded.WifiTethering
                                            ConnectionTransport.WIFI_DIRECT -> Icons.Rounded.Link
                                            ConnectionTransport.BLUETOOTH -> Icons.Rounded.Bluetooth
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (active) RiverBlue else CourtyardCard,
                                            border = BorderStroke(1.3.dp, if (active) RiverBlue else DarkWoodBrown.copy(alpha = 0.25f)),
                                            onClick = {
                                                roomManager.selectTransport(tr)
                                                requestNeededPermissions(tr, permissionLauncher::launch)
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(icon, contentDescription = null, tint = if (active) Color.White else RiverBlue, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.size(6.dp))
                                                Text(AppStrings.pick(lang, tr.bnLabel, tr.enLabel), style = MaterialTheme.typography.labelMedium, color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                AppStrings.pick(lang, state.transport.hintBn, state.transport.hintEn),
                                style = MaterialTheme.typography.bodySmall,
                                color = CourtyardInkSoft,
                            )
                            permNote?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = TerracottaRed)
                            }
                        }
                    }

                    // Create Room & Join Room actions
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StitchedActionButton(
                            text = AppStrings.pick(lang, "রুম তৈরি করুন", "Create Room"),
                            onClick = { roomManager.createRoom(state.transport, state.selectedGame, nameInput) },
                            containerColor = TerracottaRed,
                            modifier = Modifier.weight(1f).testTag("mp_create_room"),
                        )
                        StitchedActionButton(
                            text = AppStrings.pick(lang, "খুঁজুন", "Scan"),
                            onClick = { roomManager.startDiscovery(state.transport) },
                            containerColor = PaddyGreen,
                            modifier = Modifier.weight(0.75f).testTag("mp_scan_rooms"),
                        )
                    }

                    // Join by IP / Bluetooth Address
                    StitchedDeshiCard(
                        containerColor = if (startInJoinMode) RiverBlueLight else CourtyardCard,
                        borderColor = RiverBlue.copy(alpha = 0.45f),
                        stitchColor = RiverBlue.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                AppStrings.pick(lang, "হোস্ট ঠিকানায় যোগ দিন", "Join by Host Address"),
                                style = MaterialTheme.typography.titleSmall,
                                color = CourtyardInk,
                                fontWeight = FontWeight.Bold,
                            )
                            OutlinedTextField(
                                value = joinAddress,
                                onValueChange = { joinAddress = it },
                                label = {
                                    Text(
                                        when (state.transport) {
                                            ConnectionTransport.BLUETOOTH -> AppStrings.pick(lang, "ব্লুটুথ ঠিকানা", "BT MAC Address")
                                            ConnectionTransport.HOTSPOT -> AppStrings.pick(lang, "হটস্পট IP (যেমন 192.168.43.1)", "Hotspot IP (e.g. 192.168.43.1)")
                                            else -> AppStrings.pick(lang, "হোস্ট IP ঠিকানা", "Host IP Address")
                                        },
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("mp_join_input"),
                            )
                            StitchedActionButton(
                                text = AppStrings.pick(lang, "রুমে যোগ দিন", "Join Room"),
                                onClick = { roomManager.joinRoom(joinAddress, state.transport) },
                                containerColor = RiverBlue,
                                modifier = Modifier.fillMaxWidth().testTag("mp_join_button"),
                            )
                        }
                    }

                    if (state.discoveredPeers.isNotEmpty()) {
                        StitchedDeshiCard(containerColor = CourtyardCard, borderColor = PaddyGreen.copy(alpha = 0.45f), stitchColor = PaddyGreen.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(AppStrings.pick(lang, "পাওয়া ডিভাইস/রুম", "Nearby Rooms / Devices"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CourtyardInk)
                                state.discoveredPeers.forEach { peer ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = PaddyGreenLight,
                                        border = BorderStroke(1.dp, PaddyGreen),
                                        onClick = { roomManager.joinRoom(peer.address, peer.transport) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column {
                                                Text(peer.displayName, fontWeight = FontWeight.Bold, color = CourtyardInk)
                                                Text("${peer.address}${if (peer.roomCode.isNotEmpty()) " • #${peer.roomCode}" else ""}", style = MaterialTheme.typography.bodySmall, color = CourtyardInkSoft)
                                            }
                                            Text(AppStrings.pick(lang, "যোগ দিন", "Join"), fontWeight = FontWeight.Bold, color = PaddyGreen)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (state.statusMessageBn.isNotEmpty()) {
                        Text(AppStrings.pick(lang, state.statusMessageBn, state.statusMessageEn), style = MaterialTheme.typography.bodyMedium, color = CourtyardInkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    // Active Lobby Room
                    StitchedDeshiCard(
                        containerColor = MarigoldLight,
                        borderColor = MarigoldYellow,
                        stitchColor = TerracottaRed.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(AppStrings.pick(lang, "রুম কোড", "ROOM CODE"), style = MaterialTheme.typography.labelMedium, color = CourtyardInkSoft)
                            Text(state.roomCode.ifEmpty { "----" }, style = MaterialTheme.typography.displaySmall, color = TerracottaRed, fontWeight = FontWeight.Bold)
                            if (state.hostAddress.isNotEmpty()) {
                                Text(AppStrings.pick(lang, "ঠিকানা: ${state.hostAddress}", "Address: ${state.hostAddress}"), style = MaterialTheme.typography.bodySmall, color = CourtyardInk)
                            }
                        }
                    }

                    // Host Game Selector
                    if (state.isHost) {
                        StitchedDeshiCard(containerColor = CourtyardCard, borderColor = DarkWoodBrown.copy(alpha = 0.35f), stitchColor = RiverBlue.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(AppStrings.pick(lang, "খেলা নির্বাচন (হোস্ট)", "Select Game (Host)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CourtyardInk)
                                MultiplayerGameType.entries.chunked(3).forEach { row ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        row.forEach { g ->
                                            val active = state.selectedGame == g
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (active) TerracottaRed else CourtyardCard,
                                                border = BorderStroke(1.2.dp, if (active) TerracottaRed else DarkWoodBrown.copy(alpha = 0.25f)),
                                                onClick = { roomManager.selectGame(g) },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                                    Text(AppStrings.pick(lang, g.bnLabel, g.enLabel), style = MaterialTheme.typography.labelMedium, color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(2, 3, 4).forEach { lim ->
                                        val active = state.maxPlayers == lim
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (active) PaddyGreen else CourtyardCard,
                                            border = BorderStroke(1.2.dp, if (active) PaddyGreen else DarkWoodBrown.copy(alpha = 0.25f)),
                                            onClick = { roomManager.selectMaxPlayers(lim) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("${formatCount(lang, lim)} ${AppStrings.pick(lang, "জন", "P")}", color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Roster
                    StitchedDeshiCard(containerColor = CourtyardCard, borderColor = PaddyGreen.copy(alpha = 0.45f), stitchColor = PaddyGreen.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                AppStrings.pick(lang, "খেলোয়াড় তালিকা (${formatCount(lang, state.players.size)}/${formatCount(lang, state.maxPlayers)})", "Lobby (${state.players.size}/${state.maxPlayers})"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CourtyardInk,
                            )
                            state.players.forEach { p ->
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${p.name}${if (p.isHost) " ★" else ""}", style = MaterialTheme.typography.bodyLarge, color = CourtyardInk, fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (p.isReady) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PaddyGreen, modifier = Modifier.size(18.dp))
                                        Text(
                                            if (p.isReady) AppStrings.pick(lang, "প্রস্তুত", "Ready") else AppStrings.pick(lang, "অপেক্ষা", "Waiting"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (p.isReady) PaddyGreen else CourtyardInkSoft,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StitchedActionButton(
                            text = AppStrings.pick(lang, "প্রস্তুত/বাতিল", "Toggle Ready"),
                            onClick = { roomManager.toggleReady() },
                            containerColor = RiverBlue,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.isHost) {
                            StitchedActionButton(
                                text = AppStrings.pick(lang, "খেলা শুরু", "Start Match"),
                                onClick = {
                                    if (roomManager.startMatch()) {
                                        onLaunchGame(state.selectedGame)
                                    }
                                },
                                containerColor = TerracottaRed,
                                icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White) },
                                modifier = Modifier.weight(1f).testTag("mp_start_match"),
                            )
                        }
                    }
                    StitchedActionButton(
                        text = AppStrings.pick(lang, "রুম ছাড়ুন", "Leave Room"),
                        onClick = { roomManager.leaveRoom() },
                        containerColor = DarkWoodBrown,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun requestNeededPermissions(
    transport: ConnectionTransport,
    launch: (Array<String>) -> Unit,
) {
    val perms = mutableListOf<String>()
    when (transport) {
        ConnectionTransport.WIFI_DIRECT -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms += Manifest.permission.NEARBY_WIFI_DEVICES
            } else {
                perms += Manifest.permission.ACCESS_FINE_LOCATION
            }
        }
        ConnectionTransport.BLUETOOTH -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                perms += Manifest.permission.BLUETOOTH_CONNECT
                perms += Manifest.permission.BLUETOOTH_SCAN
                perms += Manifest.permission.BLUETOOTH_ADVERTISE
            } else {
                perms += Manifest.permission.ACCESS_FINE_LOCATION
            }
        }
        else -> return
    }
    if (perms.isNotEmpty()) launch(perms.toTypedArray())
}
