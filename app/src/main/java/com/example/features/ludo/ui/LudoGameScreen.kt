package com.example.features.ludo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.util.BanglaUtils
import com.example.features.ludo.domain.LudoGameState
import com.example.features.ludo.domain.LudoPlayer
import com.example.features.ludo.domain.PlayerKind
import com.example.features.ludo.domain.TurnPhase
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.CourtyardBorder
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.PaddyGreen

@Composable
fun LudoGameScreen(
    viewModel: LudoViewModel,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val state by viewModel.gameState.collectAsStateWithLifecycle()
    val isRolling by viewModel.isRolling.collectAsStateWithLifecycle()
    val displayDice by viewModel.displayDice.collectAsStateWithLifecycle()
    val isAnimating by viewModel.isAnimatingMove.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val coinReward by viewModel.lastCoinReward.collectAsStateWithLifecycle()

    var showRestartDialog by remember { mutableStateOf(false) }

    val activeState = state
    if (activeState == null) {
        DeshiCourtyardBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("খেলা প্রস্তুত হচ্ছে...", style = MaterialTheme.typography.titleLarge)
            }
        }
        return
    }

    val currentPlayer = activeState.currentPlayer
    val canRoll = currentPlayer.kind == PlayerKind.HUMAN &&
        activeState.phase == TurnPhase.WAITING_FOR_ROLL &&
        !isRolling && !isAnimating

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = stringResource(R.string.ludo_title),
                coins = coins,
                onBack = onBack,
                trailing = {
                    Surface(
                        shape = CircleShape,
                        color = CourtyardCard,
                        border = BorderStroke(1.dp, CourtyardBorder),
                        shadowElevation = 2.dp,
                    ) {
                        IconButton(
                            onClick = { showRestartDialog = true },
                            modifier = Modifier.testTag("ludo_restart_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "নতুন খেলা",
                                tint = CourtyardInk,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                },
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Status message banner
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = currentPlayer.color.softColor(),
                    border = BorderStroke(1.5.dp, currentPlayer.color.primaryColor().copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(currentPlayer.color.primaryColor()),
                        )
                        Spacer(Modifier.width(8.dp))
                        AnimatedContent(
                            targetState = activeState.lastEvent.message,
                            label = "ludo_status_msg",
                            modifier = Modifier.weight(1f),
                        ) { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.titleSmall,
                                color = CourtyardInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (activeState.consecutiveSixes > 0) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MarigoldGold,
                            ) {
                                Text(
                                    text = "৬×${BanglaUtils.toBanglaDigits(activeState.consecutiveSixes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CourtyardInk,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                // Player status chips row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activeState.players.forEachIndexed { idx, player ->
                        PlayerCompactChip(
                            player = player,
                            isActive = idx == activeState.currentPlayerIndex && !activeState.isGameOver,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // 15x15 Ludo Board inside framed warm wooden-feel card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF7A4E2D),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.padding(6.dp)) {
                        LudoBoardCanvas(
                            state = activeState,
                            onTokenTapped = viewModel::onTokenTapped,
                        )
                    }
                }

                // Bottom Dice & Action Console
                RoundedDeshiCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevationDp = 5,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        AnimatedDiceBox(
                            value = displayDice,
                            rolling = isRolling,
                            accentColor = currentPlayer.color.primaryColor(),
                            enabled = canRoll,
                            onClick = viewModel::onRollPressed,
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentPlayer.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = currentPlayer.color.primaryColor(),
                            )
                            Text(
                                text = when {
                                    isRolling -> "পাশা ঘুরছে..."
                                    currentPlayer.kind == PlayerKind.BOT -> "কম্পিউটার ভাবছে..."
                                    activeState.phase == TurnPhase.WAITING_FOR_ROLL -> "পাশায় ট্যাপ করুন বা বাটনে চাপুন"
                                    activeState.phase == TurnPhase.WAITING_FOR_MOVE -> "উজ্জ্বল গুটিতে ট্যাপ করুন"
                                    else -> "খেলা শেষ!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CourtyardInkSoft,
                            )
                            if (activeState.phase == TurnPhase.WAITING_FOR_MOVE &&
                                currentPlayer.kind == PlayerKind.HUMAN &&
                                activeState.legalTokenIds.size > 1
                            ) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    activeState.legalTokenIds.forEach { tid ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = currentPlayer.color.softColor(),
                                            border = BorderStroke(1.5.dp, currentPlayer.color.primaryColor()),
                                            modifier = Modifier
                                                .clickable { viewModel.onTokenTapped(tid) }
                                                .testTag("ludo_pick_token_$tid"),
                                        ) {
                                            Text(
                                                text = "গুটি ${BanglaUtils.toBanglaDigits(tid + 1)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = currentPlayer.color.primaryColor(),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        TactileActionButton(
                            text = if (isRolling) "..." else "ঘোরান",
                            enabled = canRoll,
                            onClick = viewModel::onRollPressed,
                            containerColor = currentPlayer.color.primaryColor(),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            modifier = Modifier.testTag("ludo_roll_button"),
                        )
                    }
                }
            }
        }
    }

    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            title = { Text("নতুন খেলা শুরু করবেন?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("বর্তমান খেলাটি বাদ দিয়ে নতুন করে শুরু হবে।", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartDialog = false
                        viewModel.startNewGame()
                    },
                ) {
                    Text("হ্যাঁ, নতুন শুরু", color = AltaTerracotta, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartDialog = false }) {
                    Text("না")
                }
            },
        )
    }

    if (activeState.isGameOver) {
        LudoVictoryDialog(
            state = activeState,
            coinReward = coinReward,
            onPlayAgain = { viewModel.startNewGame() },
            onExit = onBack,
        )
    }
}

@Composable
private fun PlayerCompactChip(
    player: LudoPlayer,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val total = player.tokens.size
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) player.color.softColor() else CourtyardCard,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) player.color.primaryColor() else CourtyardBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(player.color.primaryColor()),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = player.color.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = CourtyardInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                if (player.kind == PlayerKind.BOT) {
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = "কম্পিউটার",
                        tint = CourtyardInkSoft,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
            Text(
                text = "ঘরে ${BanglaUtils.toBanglaDigits(player.finishedCount)}/${BanglaUtils.toBanglaDigits(total)}",
                style = MaterialTheme.typography.labelSmall,
                color = CourtyardInkSoft,
            )
        }
    }
}

@Composable
private fun AnimatedDiceBox(
    value: Int,
    rolling: Boolean,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (rolling) 360f else 0f,
        animationSpec = tween(durationMillis = if (rolling) 350 else 180),
        label = "dice_rot",
    )
    val scale by animateFloatAsState(
        targetValue = if (rolling) 1.12f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "dice_scale",
    )

    Surface(
        modifier = Modifier
            .size(62.dp)
            .rotate(rotation)
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("ludo_dice_box"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFFFCF3),
        border = BorderStroke(2.5.dp, accentColor),
        shadowElevation = 5.dp,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val w = size.width
            val h = size.height
            val r = w * 0.125f
            val pipColor = if (value == 6) AltaTerracotta else CourtyardInk

            fun pip(fx: Float, fy: Float) {
                drawCircle(color = pipColor, radius = r, center = Offset(w * fx, h * fy))
            }

            when (value) {
                1 -> pip(0.5f, 0.5f)
                2 -> { pip(0.24f, 0.24f); pip(0.76f, 0.76f) }
                3 -> { pip(0.22f, 0.22f); pip(0.5f, 0.5f); pip(0.78f, 0.78f) }
                4 -> { pip(0.24f, 0.24f); pip(0.76f, 0.24f); pip(0.24f, 0.76f); pip(0.76f, 0.76f) }
                5 -> { pip(0.22f, 0.22f); pip(0.78f, 0.22f); pip(0.5f, 0.5f); pip(0.22f, 0.78f); pip(0.78f, 0.78f) }
                else -> {
                    pip(0.24f, 0.18f); pip(0.76f, 0.18f)
                    pip(0.24f, 0.50f); pip(0.76f, 0.50f)
                    pip(0.24f, 0.82f); pip(0.76f, 0.82f)
                }
            }
        }
    }
}

@Composable
private fun LudoVictoryDialog(
    state: LudoGameState,
    coinReward: Int,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    val winnerColor = state.winnerOrder.firstOrNull()
    val winner = state.players.firstOrNull { it.color == winnerColor }
    AlertDialog(
        onDismissRequest = {},
        containerColor = CourtyardCard,
        icon = {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = MarigoldGold,
                modifier = Modifier.size(48.dp),
            )
        },
        title = {
            Text(
                text = "খেলা শেষ!",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (winner != null) {
                    Text(
                        text = "${winner.name} প্রথম হয়েছেন!",
                        style = MaterialTheme.typography.titleMedium,
                        color = winner.color.primaryColor(),
                        textAlign = TextAlign.Center,
                    )
                }
                if (coinReward > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MarigoldLight,
                        border = BorderStroke(1.dp, MarigoldGold),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = MarigoldDeep,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "+${BanglaUtils.toBanglaDigits(coinReward)} কয়েন পেয়েছেন!",
                                style = MaterialTheme.typography.labelLarge,
                                color = CourtyardInk,
                            )
                        }
                    }
                }
                state.winnerOrder.forEachIndexed { idx, color ->
                    val p = state.players.firstOrNull { it.color == color } ?: return@forEachIndexed
                    Text(
                        text = "${BanglaUtils.toBanglaDigits(idx + 1)}. ${p.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CourtyardInkSoft,
                    )
                }
            }
        },
        confirmButton = {
            TactileActionButton(
                text = "আবার খেলুন",
                onClick = onPlayAgain,
                containerColor = PaddyGreen,
            )
        },
        dismissButton = {
            TextButton(onClick = onExit) {
                Text("হোমে ফিরুন", color = CourtyardInkSoft)
            }
        },
    )
}
