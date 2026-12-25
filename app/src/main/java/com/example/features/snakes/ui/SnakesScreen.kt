package com.example.features.snakes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.features.ludo.domain.LudoColor
import com.example.features.snakes.domain.SnakesDifficulty
import com.example.features.snakes.domain.SnakesMode
import com.example.features.snakes.domain.SnakesPhase
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.StitchedActionButton
import com.example.shared.ui.StitchedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.DarkWoodBrown
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight
import com.example.ui.theme.RiverBlue
import com.example.ui.theme.TerracottaRed

@Composable
fun SnakesScreen(
    viewModel: SnakesViewModel,
    coins: Int,
    onBack: () -> Unit,
    onOpenMultiplayer: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val visualOverrides by viewModel.visualOverrides.collectAsStateWithLifecycle()

    BackHandler {
        if (state.phase != SnakesPhase.SETUP) viewModel.returnToSetup() else onBack()
    }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = AppStrings.pick(lang, "সাপ-মই", "Snakes & Ladders"),
                coins = coins,
                onBack = { if (state.phase != SnakesPhase.SETUP) viewModel.returnToSetup() else onBack() },
            )

            if (state.phase == SnakesPhase.SETUP) {
                SnakesSetupContent(
                    onStart = { mode, diff, count -> viewModel.startMatch(mode, diff, count) },
                    onOpenMultiplayer = onOpenMultiplayer,
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Status Banner (fixed min height so board stays steady)
                    StitchedDeshiCard(
                        containerColor = MarigoldLight,
                        borderColor = MarigoldYellow,
                        stitchColor = TerracottaRed.copy(alpha = 0.55f),
                        cornerRadius = 16.dp,
                        elevationDp = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = AppStrings.pick(lang, state.statusBn, state.statusEn),
                                style = MaterialTheme.typography.titleSmall,
                                color = CourtyardInk,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // 10x10 Board
                    SnakesBoardCanvas(
                        players = state.players,
                        visualOverrides = visualOverrides,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Player positions strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.players.forEach { p ->
                            val isActive = p.index == state.currentPlayerIndex && state.phase != SnakesPhase.FINISHED
                            val col = when (p.color) {
                                LudoColor.RED -> LudoRed
                                LudoColor.GREEN -> LudoGreen
                                LudoColor.BLUE -> LudoBlue
                                LudoColor.YELLOW -> LudoYellow
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActive) col.copy(alpha = 0.16f) else CourtyardCard,
                                border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) col else DarkWoodBrown.copy(alpha = 0.25f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Surface(shape = CircleShape, color = col, modifier = Modifier.size(10.dp)) {}
                                    Text(
                                        text = formatCount(lang, p.position),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CourtyardInk,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    if (state.phase == SnakesPhase.FINISHED) {
                        val winP = state.players.getOrNull(state.winnerIndex ?: 0)
                        StitchedDeshiCard(
                            containerColor = PaddyGreenLight,
                            borderColor = PaddyGreen,
                            stitchColor = PaddyGreen.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MarigoldYellow, modifier = Modifier.size(32.dp))
                                Text(
                                    text = AppStrings.pick(lang, "সাবাশ! ${winP?.nameBn ?: "বিজয়ী"} জিতেছেন!", "${winP?.nameEn ?: "Winner"} Wins!"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CourtyardInk,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StitchedActionButton(
                                        text = AppStrings.pick(lang, "আবার খেলুন", "Rematch"),
                                        onClick = { viewModel.rematch() },
                                        containerColor = TerracottaRed,
                                        icon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                                        modifier = Modifier.testTag("snakes_rematch_button"),
                                    )
                                    StitchedActionButton(
                                        text = AppStrings.pick(lang, "নতুন ম্যাচ", "Setup"),
                                        onClick = { viewModel.returnToSetup() },
                                        containerColor = DarkWoodBrown,
                                    )
                                }
                            }
                        }
                    } else {
                        StitchedDeshiCard(
                            containerColor = CourtyardCard,
                            borderColor = DarkWoodBrown.copy(alpha = 0.4f),
                            stitchColor = DarkWoodBrown.copy(alpha = 0.25f),
                            cornerRadius = 20.dp,
                            elevationDp = 3,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MarigoldLight,
                                    border = BorderStroke(1.8.dp, DarkWoodBrown.copy(alpha = 0.45f)),
                                    modifier = Modifier.size(56.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = state.diceValue?.let { formatCount(lang, it) } ?: "?",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = DarkWoodBrown,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                StitchedActionButton(
                                    text = AppStrings.pick(lang, "চাল দিন!", "Roll Dice"),
                                    onClick = { viewModel.rollDice() },
                                    enabled = state.phase == SnakesPhase.WAITING_ROLL && !state.currentPlayer.isBot,
                                    containerColor = TerracottaRed,
                                    icon = { Icon(Icons.Rounded.Casino, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("snakes_roll_button"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnakesSetupContent(
    onStart: (SnakesMode, SnakesDifficulty, Int) -> Unit,
    onOpenMultiplayer: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    var mode by remember { mutableStateOf(SnakesMode.VS_BOT) }
    var diff by remember { mutableStateOf(SnakesDifficulty.MEDIUM) }
    var playerCount by remember { mutableIntStateOf(2) }

    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StitchedDeshiCard(
            containerColor = CourtyardCard,
            borderColor = PaddyGreen.copy(alpha = 0.45f),
            stitchColor = PaddyGreen.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(AppStrings.pick(lang, "খেলার ধরন", "Game Mode"), style = MaterialTheme.typography.titleMedium, color = CourtyardInk, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SnakesMode.entries.forEach { m ->
                        val active = mode == m
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) PaddyGreen else CourtyardCard,
                            border = BorderStroke(1.4.dp, if (active) PaddyGreen else DarkWoodBrown.copy(alpha = 0.3f)),
                            onClick = { mode = m },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(AppStrings.pick(lang, m.bnLabel, m.enLabel), style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Text(AppStrings.pick(lang, "খেলোয়াড় সংখ্যা", "Players"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { n ->
                        val active = playerCount == n
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) TerracottaRed else CourtyardCard,
                            border = BorderStroke(1.4.dp, if (active) TerracottaRed else DarkWoodBrown.copy(alpha = 0.3f)),
                            onClick = { playerCount = n },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(AppStrings.pick(lang, "${formatCount(lang, n)} জন", "$n Players"), style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (mode == SnakesMode.VS_BOT) {
                    Spacer(Modifier.height(2.dp))
                    Text(AppStrings.pick(lang, "কম্পিউটারের মান", "Difficulty"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SnakesDifficulty.entries.forEach { d ->
                            val active = diff == d
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) RiverBlue else CourtyardCard,
                                border = BorderStroke(1.4.dp, if (active) RiverBlue else DarkWoodBrown.copy(alpha = 0.3f)),
                                onClick = { diff = d },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                    Text(AppStrings.pick(lang, d.bnLabel, d.enLabel), style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        StitchedActionButton(
            text = AppStrings.pick(lang, "সাপ-মই শুরু করুন", "Start Snakes & Ladders"),
            onClick = { onStart(mode, diff, playerCount) },
            containerColor = PaddyGreen,
            icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("snakes_start_button"),
        )

        StitchedActionButton(
            text = AppStrings.pick(lang, "অফলাইন মাল্টিপ্লেয়ার রুম", "Offline Multiplayer Room"),
            onClick = onOpenMultiplayer,
            containerColor = RiverBlue,
            icon = { Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("snakes_multiplayer_button"),
        )
    }
}
