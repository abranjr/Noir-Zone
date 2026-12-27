package com.example.features.ludo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.features.ludo.domain.LudoEventType
import com.example.features.ludo.domain.LudoGameState
import com.example.features.ludo.domain.LudoPlayer
import com.example.features.ludo.domain.PlayerKind
import com.example.features.ludo.domain.TurnPhase
import com.example.shared.model.LudoBoardTheme
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
import com.example.shared.ui.formatCount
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
    equippedItemIds: Set<String> = emptySet(),
    soundEnabled: Boolean = true,
    animationsEnabled: Boolean = true,
    boardTheme: LudoBoardTheme = LudoBoardTheme.DESHI_COURTYARD,
) {
    val lang = LocalAppLanguage.current
    val state by viewModel.gameState.collectAsStateWithLifecycle()
    val isRolling by viewModel.isRolling.collectAsStateWithLifecycle()
    val displayDice by viewModel.displayDice.collectAsStateWithLifecycle()
    val isAnimating by viewModel.isAnimatingMove.collectAsStateWithLifecycle()
    val hopOverrides by viewModel.hopOverrides.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val coinReward by viewModel.lastCoinReward.collectAsStateWithLifecycle()

    var showRestartDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    val handleBack = {
        if (state != null && state?.isGameOver == false) {
            showExitDialog = true
        } else {
            onBack()
        }
    }
    BackHandler(onBack = handleBack)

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
                Text(
                    AppStrings.pick(lang, "খেলা প্রস্তুত হচ্ছে...", "Preparing board..."),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
        return
    }

    val currentPlayer = activeState.currentPlayer
    val canRoll = currentPlayer.kind == PlayerKind.HUMAN &&
        activeState.phase == TurnPhase.WAITING_FOR_ROLL &&
        !isRolling && !isAnimating
    val hasRoyalDice = "dice_royal" in equippedItemIds
    val hasBambooBoard = "board_bamboo" in equippedItemIds
    val shortLevel = activeState.config.shortLevelNumber

    val headerTitle = if (shortLevel != null) {
        "${AppStrings.shortLudoTitle(lang)} ${formatCount(lang, shortLevel)}"
    } else {
        AppStrings.ludoTitle(lang)
    }

    val displayPlayerName = if (lang == AppLanguage.ENGLISH) {
        "${currentPlayer.color.englishName} (${if (currentPlayer.kind == PlayerKind.BOT) "Bot" else "Player"})"
    } else {
        currentPlayer.name
    }

    val isCompulsoryBanner = activeState.compulsoryEntryRequired &&
        activeState.phase == TurnPhase.WAITING_FOR_MOVE &&
        currentPlayer.kind == PlayerKind.HUMAN
    val bannerMessage = buildLocalizedBannerMessage(activeState, lang, isCompulsoryBanner)
    val bannerState = LudoBannerSnapshot(
        nonce = activeState.lastEvent.nonce,
        message = bannerMessage,
        backgroundColor = if (isCompulsoryBanner) MarigoldLight else currentPlayer.color.softColor(),
        borderColor = if (isCompulsoryBanner) AltaTerracotta else currentPlayer.color.primaryColor().copy(alpha = 0.55f),
        dotColor = currentPlayer.color.primaryColor(),
        isCompulsory = isCompulsoryBanner,
        sixStreak = activeState.consecutiveSixes,
    )

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Phase 1.2: Fixed-height header (muted indicator lives inside header so board never jumps)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                BanglaHeaderBar(
                    title = headerTitle,
                    coins = coins,
                    onBack = handleBack,
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!soundEnabled) {
                                Surface(
                                    shape = CircleShape,
                                    color = CourtyardCard,
                                    border = BorderStroke(1.dp, CourtyardBorder),
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                                            contentDescription = AppStrings.soundOnVisual(lang),
                                            tint = CourtyardInkSoft,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = CourtyardCard,
                                border = BorderStroke(1.dp, CourtyardBorder),
                                shadowElevation = 2.dp,
                            ) {
                                IconButton(
                                    onClick = { showRulesDialog = true },
                                    modifier = Modifier.testTag("ludo_rules_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                        contentDescription = AppStrings.rules(lang),
                                        tint = CourtyardInk,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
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
                                        contentDescription = AppStrings.pick(lang, "নতুন খেলা", "Restart"),
                                        tint = CourtyardInk,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                        }
                    },
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Phase 1.2 & 1.6: Fixed-height status banner with atomic color+text transition
                val renderBanner: @Composable (LudoBannerSnapshot) -> Unit = { snap ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = snap.backgroundColor,
                        border = BorderStroke(
                            width = if (snap.isCompulsory) 2.dp else 1.5.dp,
                            color = snap.borderColor,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (snap.isCompulsory) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = AltaTerracotta,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(snap.dotColor),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = snap.message,
                                style = MaterialTheme.typography.titleSmall,
                                color = CourtyardInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (snap.sixStreak > 0) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MarigoldGold,
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.BANGLA) "৬×${formatCount(lang, snap.sixStreak)}"
                                        else "6×${snap.sixStreak}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CourtyardInk,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (animationsEnabled) {
                    AnimatedContent(
                        targetState = bannerState,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(140)) togetherWith fadeOut(animationSpec = tween(100))
                        },
                        contentKey = { "${it.nonce}_${it.message}_${it.dotColor}" },
                        label = "ludo_status_banner",
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                    ) { snap -> renderBanner(snap) }
                } else {
                    renderBanner(bannerState)
                }

                // Phase 1.2: Fixed-height player status chips row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val targetCount = activeState.config.targetFinishesOverride ?: activeState.config.tokensPerPlayer
                    activeState.players.forEachIndexed { idx, player ->
                        PlayerCompactChip(
                            player = player,
                            isActive = idx == activeState.currentPlayerIndex && !activeState.isGameOver,
                            targetFinishes = targetCount,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                        )
                    }
                }

                // Stationary 15x15 Ludo Board centered in fixed remaining space (NEVER jumps/shakes/zooms)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val boardFrameBg = if (boardTheme == LudoBoardTheme.DESHI_COURTYARD) {
                        if (hasBambooBoard) Color(0xFFDEB149) else Color(0xFF83C7AA)
                    } else {
                        Color(0xFF0B0B0D)
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = boardFrameBg,
                        border = if (hasBambooBoard) BorderStroke(1.5.dp, Color(0xFFF5DE93)) else BorderStroke(1.dp, Color(0xFFD2E0D9)),
                        shadowElevation = if (boardTheme == LudoBoardTheme.DESHI_COURTYARD) 4.dp else 10.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.padding(2.dp)) {
                            LudoBoardCanvas(
                                state = activeState,
                                hopOverrides = hopOverrides,
                                boardTheme = boardTheme,
                                bambooTrim = hasBambooBoard,
                                animationsEnabled = animationsEnabled,
                                onTokenTapped = { tokenId -> viewModel.onTokenTapped(tokenId, animateSteps = animationsEnabled) },
                            )
                        }
                    }
                }

                // Phase 1.1 & 1.2: Fixed-height bottom Dice & Action Console (small token buttons removed!)
                RoundedDeshiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    elevationDp = 5,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AnimatedDiceBox(
                            value = displayDice,
                            rolling = isRolling && animationsEnabled,
                            accentColor = if (hasRoyalDice) MarigoldGold else currentPlayer.color.primaryColor(),
                            borderWidthDp = if (hasRoyalDice) 3.5f else 2.5f,
                            enabled = canRoll,
                            onClick = viewModel::onRollPressed,
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = displayPlayerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = currentPlayer.color.primaryColor(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    isRolling -> AppStrings.pick(lang, "পাশা ঘুরছে...", "Rolling dice...")
                                    currentPlayer.kind == PlayerKind.BOT -> AppStrings.pick(lang, "কম্পিউটার ভাবছে...", "Bot thinking...")
                                    activeState.compulsoryEntryRequired && activeState.phase == TurnPhase.WAITING_FOR_MOVE ->
                                        AppStrings.pick(lang, "বেস থেকে উজ্জ্বল গুটিতে ট্যাপ করুন", "Tap a pulsing token in base")
                                    activeState.phase == TurnPhase.WAITING_FOR_ROLL ->
                                        AppStrings.pick(lang, "পাশায় ট্যাপ করুন বা বাটনে চাপুন", "Tap the dice or Roll button")
                                    activeState.phase == TurnPhase.WAITING_FOR_MOVE ->
                                        AppStrings.pick(lang, "বোর্ডে উজ্জ্বল গুটিতে ট্যাপ করুন", "Tap a pulsing token on board")
                                    else -> AppStrings.pick(lang, "খেলা শেষ!", "Game over!")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CourtyardInkSoft,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        TactileActionButton(
                            text = if (isRolling) "..." else AppStrings.pick(lang, "ঘোরান", "Roll"),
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

    if (showRulesDialog) {
        LudoRulesDialog(onDismiss = { showRulesDialog = false })
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = CourtyardCard,
            title = { Text(AppStrings.exitConfirmTitle(lang), style = MaterialTheme.typography.titleLarge) },
            text = { Text(AppStrings.exitConfirmBody(lang), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        onBack()
                    },
                ) {
                    Text(AppStrings.leave(lang), color = AltaTerracotta, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(AppStrings.stay(lang), color = PaddyGreen, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            containerColor = CourtyardCard,
            title = {
                Text(
                    AppStrings.pick(lang, "নতুন খেলা শুরু করবেন?", "Start a new match?"),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    AppStrings.pick(
                        lang,
                        "বর্তমান খেলাটি বাদ দিয়ে নতুন করে শুরু হবে।",
                        "Your current match will be replaced with a fresh board.",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartDialog = false
                        viewModel.startNewGame()
                    },
                ) {
                    Text(
                        AppStrings.pick(lang, "হ্যাঁ, নতুন শুরু", "Yes, restart"),
                        color = AltaTerracotta,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartDialog = false }) {
                    Text(AppStrings.no(lang))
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
    targetFinishes: Int,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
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
                    text = if (lang == AppLanguage.BANGLA) player.color.displayName else player.color.englishName,
                    style = MaterialTheme.typography.labelSmall,
                    color = CourtyardInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                if (player.kind == PlayerKind.BOT) {
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.SmartToy,
                        contentDescription = AppStrings.pick(lang, "কম্পিউটার", "Bot"),
                        tint = CourtyardInkSoft,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
            Text(
                text = AppStrings.pick(
                    lang,
                    "ঘরে ${formatCount(lang, player.finishedCount)}/${formatCount(lang, targetFinishes)}",
                    "Home ${player.finishedCount}/$targetFinishes",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = CourtyardInkSoft,
            )
        }
    }
}

private data class LudoBannerSnapshot(
    val nonce: Long,
    val message: String,
    val backgroundColor: Color,
    val borderColor: Color,
    val dotColor: Color,
    val isCompulsory: Boolean,
    val sixStreak: Int,
)

private fun buildLocalizedBannerMessage(
    state: LudoGameState,
    lang: AppLanguage,
    isCompulsory: Boolean,
): String {
    val player = state.currentPlayer
    val playerLabel = if (lang == AppLanguage.ENGLISH) {
        "${player.color.englishName}${if (player.kind == PlayerKind.BOT) " (Bot)" else ""}"
    } else {
        player.name
    }
    if (isCompulsory) {
        return AppStrings.pick(
            lang,
            "৬ পড়েছে! ঘরের ভেতর থেকে নিজের গুটি নির্বাচন করুন",
            "Rolled 6! Tap a pulsing token in your base to enter",
        )
    }
    if (lang == AppLanguage.BANGLA) {
        val raw = state.lastEvent.message.trim()
        return if (raw.isNotEmpty()) {
            com.example.core.util.BanglaUtils.toBanglaDigits(raw)
        } else {
            "$playerLabel-এর পালা — পাশা ঘোরান!"
        }
    }
    // English mode: always emit crisp localized event copy (zero Bangla leaks)
    val dice = state.diceValue
    return when (state.lastEvent.type) {
        LudoEventType.TRIPLE_SIX_CANCELLED -> "Three 6s in a row! Third cancelled — $playerLabel's turn"
        LudoEventType.NEED_SIX -> "Need a 6 to leave base — $playerLabel's turn"
        LudoEventType.NO_LEGAL_MOVE -> "No legal move — $playerLabel's turn"
        LudoEventType.CAPTURED -> "Captured! ${state.lastEvent.actor?.englishName ?: playerLabel} gets an extra turn!"
        LudoEventType.REACHED_HOME -> "Reached home! Extra turn for $playerLabel"
        LudoEventType.LEFT_BASE -> "Left base! Extra turn for $playerLabel"
        LudoEventType.EXTRA_TURN_SIX -> "Rolled 6! Roll again, $playerLabel"
        LudoEventType.PLAYER_FINISHED -> "Finished! Now $playerLabel's turn"
        LudoEventType.GAME_WON -> "Match complete! ${state.winnerOrder.firstOrNull()?.englishName ?: playerLabel} won!"
        LudoEventType.COMPULSORY_ENTRY -> "Rolled 6! Tap a base token to enter"
        else -> when {
            state.phase == TurnPhase.WAITING_FOR_MOVE && dice != null ->
                "$playerLabel rolled $dice — tap a pulsing token"
            else -> "$playerLabel's turn — roll the dice!"
        }
    }
}

@Composable
private fun AnimatedDiceBox(
    value: Int?,
    rolling: Boolean,
    accentColor: Color,
    borderWidthDp: Float,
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
        color = if (value == null) Color(0xFFF1F7F4) else Color(0xFFFFFFFF),
        border = BorderStroke(borderWidthDp.dp, accentColor.copy(alpha = if (value == null) 0.72f else 1f)),
        shadowElevation = if (value == null) 2.dp else 4.dp,
    ) {
        if (value == null) {
            // Phase 1.3: Neutral dice face until the current player rolls
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = AppStrings.pick(LocalAppLanguage.current, "পাশা ঘোরান", "Roll dice"),
                    tint = accentColor.copy(alpha = 0.75f),
                    modifier = Modifier.size(30.dp),
                )
            }
        } else {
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
}

@Composable
private fun LudoRulesDialog(onDismiss: () -> Unit) {
    val lang = LocalAppLanguage.current
    val items = if (lang == AppLanguage.BANGLA) {
        listOf(
            "১. ৬ পড়লে এবং বেসে গুটি থাকলে, বেস থেকে গুটি বের করা বাধ্যতামূলক (সব গুটি বেসে থাকলে ০.৫ সেকেন্ড পর স্বয়ংক্রিয়ভাবে বের হয়)।",
            "২. ৬ পড়লে, প্রতিপক্ষের গুটি কাটলে বা গুটি ঘরে পৌঁছালে বাড়তি দান পাবেন।",
            "৩. পরপর তিনবার ৬ পড়লে শেষ দানটি বাতিল হবে এবং পালা বদলে যাবে।",
            "৪. তারা চিহ্নিত ঘর ও শুরুর ঘর নিরাপদ — এখানে কেউ গুটি কাটতে পারে না।",
            "৫. শর্ট লুডু মোডে নির্ধারিত সংখ্যক গুটি আগে ঘরে নিলেই লেভেল জিতবেন।",
        )
    } else {
        listOf(
            "1. Rolling a 6 while any token is at base makes entering a base token mandatory (auto-moves after 0.5s if only 1 legal move or all movable tokens are in base).",
            "2. Rolling 6, capturing an opponent, or reaching home grants a bonus turn.",
            "3. Three consecutive 6s cancel the third roll and pass the turn.",
            "4. Start squares and star squares are safe zones from capture.",
            "5. In Short Ludo levels, finish the target token count first to unlock the next level.",
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CourtyardCard,
        title = { Text(AppStrings.rules(lang), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { line ->
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = CourtyardInk)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(AppStrings.close(lang), color = PaddyGreen, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun LudoVictoryDialog(
    state: LudoGameState,
    coinReward: Int,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    val lang = LocalAppLanguage.current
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
                text = AppStrings.pick(lang, "খেলা শেষ!", "Match Complete!"),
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
                    val wName = if (lang == AppLanguage.BANGLA) winner.name else winner.color.englishName
                    Text(
                        text = AppStrings.pick(lang, "$wName প্রথম হয়েছেন!", "$wName takes 1st place!"),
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
                                text = AppStrings.pick(
                                    lang,
                                    "+${formatCount(lang, coinReward)} কয়েন পেয়েছেন!",
                                    "+$coinReward coins earned!",
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = CourtyardInk,
                            )
                        }
                    }
                }
                state.winnerOrder.forEachIndexed { idx, color ->
                    val p = state.players.firstOrNull { it.color == color } ?: return@forEachIndexed
                    val pName = if (lang == AppLanguage.BANGLA) p.name else p.color.englishName
                    Text(
                        text = "${formatCount(lang, idx + 1)}. $pName",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CourtyardInkSoft,
                    )
                }
            }
        },
        confirmButton = {
            TactileActionButton(
                text = AppStrings.pick(lang, "আবার খেলুন", "Play Again"),
                onClick = onPlayAgain,
                containerColor = PaddyGreen,
            )
        },
        dismissButton = {
            TextButton(onClick = onExit) {
                Text(AppStrings.pick(lang, "হোমে ফিরুন", "Home"), color = CourtyardInkSoft)
            }
        },
    )
}
