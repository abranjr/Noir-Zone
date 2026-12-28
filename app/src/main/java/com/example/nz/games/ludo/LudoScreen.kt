package com.example.nz.games.ludo

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.audio.SoundFeedbackManager
import com.example.nz.core.Difficulty
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.GameOptions
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.core.StoreSlot
import com.example.nz.ui.components.NzAvatarView
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzLiquidSegmentBar
import com.example.nz.ui.components.NzStarRow
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.components.NzTopBar
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LudoScreen(
    snapshot: NzSnapshot,
    level: Int,
    sound: SoundFeedbackManager,
    onMatchFinished: (won: Boolean, stars: Int, score: Int, coins: Int, xp: Int) -> Unit,
    onOpenMultiplayer: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val scope = rememberCoroutineScope()

    val savedOpts = snapshot.gameOptions[GameId.LUDO] ?: GameOptions()
    val defaultDiff = snapshot.rankDifficulty.difficulty
    val boardSkinId = snapshot.equippedId(StoreSlot.LUDO_BOARD)
    val pieceSkinId = snapshot.equippedId(StoreSlot.LUDO_PIECE)
    val diceSkinId = snapshot.equippedId(StoreSlot.LUDO_DICE)

    var vsAi by remember { mutableStateOf(savedOpts.vsAi) }
    var playerCount by remember { mutableIntStateOf(savedOpts.playerCount.coerceIn(2, 4)) }
    var difficulty by remember { mutableStateOf(defaultDiff) }
    var state by remember {
        mutableStateOf(
            LudoEngine.createGame(
                playerCount = savedOpts.playerCount.coerceIn(2, 4),
                vsAi = savedOpts.vsAi,
                difficulty = defaultDiff,
                level = level,
                humanName = snapshot.playerName,
            ),
        )
    }
    var reportedFinish by remember { mutableStateOf(false) }
    var diceSpinCount by remember { mutableIntStateOf(0) }
    val diceAngle by animateFloatAsState(
        targetValue = diceSpinCount * 180f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "ludo_dice_rot",
    )

    fun restart() {
        reportedFinish = false
        state = LudoEngine.createGame(playerCount, vsAi, difficulty, level, snapshot.playerName)
    }

    // Record match result exactly once when finished
    LaunchedEffect(state.phase, state.winnerSeat) {
        if (state.phase == LudoPhase.FINISHED && !reportedFinish) {
            reportedFinish = true
            val humanWon = state.winnerSeat == 0 || !vsAi
            val captures = state.players.first().captures
            val stars = LudoEngine.calculateStars(humanWon, captures, state.turnNumber)
            val coins = if (humanWon) (38 * difficulty.coinMultiplier + captures * 8).toInt() else 10
            val xp = if (humanWon) 55 else 20
            val score = (state.players.first().finishedCount * 100) + (captures * 40)
            if (humanWon) sound.playVictory() else sound.playWrong()
            onMatchFinished(humanWon, stars, score, coins, xp)
        }
    }

    // Smooth automated AI turn execution (never skips human manual selection!)
    LaunchedEffect(state.phase, state.currentTurn, state.turnNumber) {
        if (state.phase == LudoPhase.FINISHED) return@LaunchedEffect
        val active = state.activePlayer
        if (!active.isAi) return@LaunchedEffect
        delay(550)
        if (state.phase == LudoPhase.NEED_ROLL) {
            diceSpinCount++
            sound.playDiceRoll()
            state = LudoEngine.rollDice(state)
        } else if (state.phase == LudoPhase.CHOOSE_TOKEN) {
            val pick = LudoEngine.chooseAiToken(state)
            if (pick >= 0) {
                val res = LudoEngine.moveToken(state, pick)
                if (res.captured) sound.playCapture() else if (res.reachedHome) sound.playVictory() else sound.playTokenStep()
                state = res.state
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NzTopBar(
                title = "${NzStrings.gameTitle(lang, GameId.LUDO)} • L${NzStrings.num(lang, level)}",
                coins = snapshot.coins,
                onBack = onBack,
                trailing = {
                    IconButton(onClick = onOpenMultiplayer) {
                        Icon(Icons.Rounded.Groups, contentDescription = NzStrings.multiplayer(lang), tint = p.textPrimary)
                    }
                    IconButton(onClick = { restart() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = NzStrings.restart(lang), tint = p.textPrimary)
                    }
                },
            )

            // Compact Mode + Player Count selector
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NzLiquidSegmentBar(
                    options = listOf(NzStrings.vsAi(lang), NzStrings.sameDevice(lang)),
                    selectedIndex = if (vsAi) 0 else 1,
                    onSelect = { idx ->
                        vsAi = idx == 0
                        restart()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(2, 3, 4).forEach { count ->
                        val active = playerCount == count
                        Surface(
                            onClick = {
                                playerCount = count
                                restart()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) p.ludoGreen.copy(alpha = 0.22f) else p.glassFill,
                            border = BorderStroke(1.dp, if (active) p.ludoGreen else p.glassBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "${NzStrings.num(lang, count)}P",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) p.ludoGreen else p.textSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                    if (vsAi) {
                        Difficulty.entries.forEach { d ->
                            val active = difficulty == d
                            Surface(
                                onClick = {
                                    difficulty = d
                                    restart()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) p.primarySoft else p.glassFill,
                                border = BorderStroke(1.dp, if (active) p.primary else p.glassBorder),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = NzStrings.diffLabel(lang, d).take(3),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) p.primary else p.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            // Player score chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.players.forEach { pl ->
                    val isTurn = pl.seat == state.currentTurn && state.phase != LudoPhase.FINISHED
                    val pc = Color(pl.color.mainHex)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isTurn) pc.copy(alpha = 0.22f) else p.surface,
                        border = BorderStroke(if (isTurn) 1.5.dp else 1.dp, if (isTurn) pc else p.glassBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (pl.seat == 0) {
                                    NzAvatarView(
                                        avatarItemId = snapshot.equippedId(StoreSlot.AVATAR),
                                        photoPath = snapshot.profilePhotoPath,
                                        frameItemId = snapshot.equippedId(StoreSlot.FRAME),
                                        size = 18.dp,
                                    )
                                } else {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(pc))
                                }
                                Text(
                                    NzStrings.pick(lang, pl.nameEn, pl.nameBn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                "${NzStrings.num(lang, pl.finishedCount)}/4 • ${NzStrings.num(lang, pl.captures)}⚔",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isTurn) pc else p.textSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Stationary Luxury 3D Bevelled Ludo Board (zero shake!)
            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                LudoBoardCanvas(
                    state = state,
                    boardSkinId = boardSkinId,
                    pieceSkinId = pieceSkinId,
                    onTokenTap = { tokenIdx ->
                        if (state.activePlayer.isAi || state.phase != LudoPhase.CHOOSE_TOKEN) return@LudoBoardCanvas
                        val res = LudoEngine.moveToken(state, tokenIdx)
                        if (res.captured) sound.playCapture() else if (res.reachedHome) sound.playVictory() else sound.playTokenStep()
                        state = res.state
                    },
                )
            }

            // Floating sleek dice & turn control dock
            NzGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                cornerRadius = 24.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val activeColor = Color(state.activePlayer.color.mainHex)
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(activeColor),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = NzStrings.pick(lang, state.activePlayer.nameEn, state.activePlayer.nameBn),
                            style = MaterialTheme.typography.titleSmall,
                            color = p.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = NzStrings.pick(lang, state.statusEn, state.statusBn),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                            maxLines = 2,
                        )
                    }

                    val canRoll = state.phase == LudoPhase.NEED_ROLL && !state.activePlayer.isAi
                    val diceBg = when (diceSkinId) {
                        "ludo_d_gold" -> Color(0xFFD99B1F)
                        "ludo_d_frost" -> Color(0xFF0A84FF)
                        "ludo_d_plasma" -> Color(0xFF9D4EDD)
                        else -> activeColor
                    }
                    Surface(
                        onClick = {
                            if (!canRoll) return@Surface
                            scope.launch {
                                diceSpinCount++
                                sound.playDiceRoll()
                                state = LudoEngine.rollDice(state)
                            }
                        },
                        enabled = canRoll,
                        shape = RoundedCornerShape(18.dp),
                        color = if (canRoll) diceBg else p.surfaceElevated,
                        border = BorderStroke(1.5.dp, if (canRoll) Color.White.copy(alpha = 0.5f) else p.glassBorder),
                        modifier = Modifier.size(62.dp).testTag("ludo_roll_dice_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.rotate(diceAngle)) {
                            if (state.diceValue in 1..6) {
                                DiceFaceCanvas(
                                    value = state.diceValue,
                                    dotColor = if (canRoll) Color.White else p.textPrimary,
                                    modifier = Modifier.size(40.dp),
                                )
                            } else {
                                Icon(Icons.Rounded.Casino, contentDescription = "Roll Dice", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.phase == LudoPhase.FINISHED) {
        val winner = state.players.getOrNull(state.winnerSeat ?: 0)
        val humanWon = state.winnerSeat == 0 || !vsAi
        val stars = LudoEngine.calculateStars(humanWon, state.players.first().captures, state.turnNumber)
        AlertDialog(
            onDismissRequest = { },
            containerColor = p.surface,
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (humanWon) NzStrings.winner(lang) else NzStrings.pick(lang, "Match Complete", "ম্যাচ শেষ"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (humanWon) p.success else p.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (humanWon) NzStarRow(stars = stars, size = 24.dp)
                }
            },
            text = {
                Text(
                    text = NzStrings.pick(
                        lang,
                        "${winner?.nameEn ?: "Player"} finished all 4 tokens first in ${state.turnNumber} turns!",
                        "${winner?.nameBn ?: "খেলোয়াড়"} ${NzStrings.num(lang, state.turnNumber)} চালে ৪টি গুটি ঘরে পৌঁছেছেন!",
                    ),
                    color = p.textSecondary,
                )
            },
            confirmButton = {
                NzTactileButton(text = NzStrings.replay(lang), onClick = { restart() })
            },
            dismissButton = {
                TextButton(onClick = onBack) { Text(NzStrings.back(lang)) }
            },
        )
    }
}

@Composable
private fun DiceFaceCanvas(
    value: Int,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.13f
        val left = w * 0.22f
        val mid = w * 0.50f
        val right = w * 0.78f
        val top = h * 0.22f
        val center = h * 0.50f
        val bottom = h * 0.78f

        val pips = when (value) {
            1 -> listOf(mid to center)
            2 -> listOf(left to top, right to bottom)
            3 -> listOf(left to top, mid to center, right to bottom)
            4 -> listOf(left to top, right to top, left to bottom, right to bottom)
            5 -> listOf(left to top, right to top, mid to center, left to bottom, right to bottom)
            else -> listOf(left to top, right to top, left to center, right to center, left to bottom, right to bottom)
        }
        pips.forEach { (px, py) ->
            drawCircle(dotColor, r, Offset(px, py))
        }
    }
}
