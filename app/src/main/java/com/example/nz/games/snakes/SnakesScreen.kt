package com.example.nz.games.snakes

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun SnakesScreen(
    snapshot: NzSnapshot,
    level: Int,
    sound: SoundFeedbackManager,
    onMatchFinished: (won: Boolean, stars: Int, score: Int, coins: Int, xp: Int) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val savedOpts = snapshot.gameOptions[GameId.SNAKES] ?: GameOptions()
    val rCfg = snapshot.rankDifficulty
    val diff = rCfg.difficulty
    val snakeSkin = snapshot.equippedId(StoreSlot.SNAKE_STYLE)
    val ladderSkin = snapshot.equippedId(StoreSlot.LADDER_STYLE)
    val boardSkin = snapshot.equippedId(StoreSlot.SNAKE_BOARD)

    var vsAi by remember { mutableStateOf(savedOpts.vsAi) }
    var playerCount by remember { mutableIntStateOf(savedOpts.playerCount.coerceIn(2, 4)) }
    var state by remember {
        mutableStateOf(
            SnakesEngine.createGame(
                playerCount = savedOpts.playerCount.coerceIn(2, 4),
                vsAi = savedOpts.vsAi,
                level = level,
                difficulty = diff,
                humanName = snapshot.playerName,
                extraSnakes = rCfg.snakesExtraCount,
                removeLadders = rCfg.laddersRemovedCount,
            ),
        )
    }
    var reported by remember { mutableStateOf(false) }

    fun restart() {
        reported = false
        state = SnakesEngine.createGame(
            playerCount = playerCount,
            vsAi = vsAi,
            level = level,
            difficulty = diff,
            humanName = snapshot.playerName,
            extraSnakes = rCfg.snakesExtraCount,
            removeLadders = rCfg.laddersRemovedCount,
        )
    }

    LaunchedEffect(state.finished) {
        if (state.finished && !reported) {
            reported = true
            val won = state.winnerSeat == 0 || !vsAi
            val stars = when {
                !won -> 0
                state.turnCount <= 30 -> 3
                state.turnCount <= 48 -> 2
                else -> 1
            }
            val coins = if (won) 35 + stars * 10 else 10
            if (won) sound.playVictory() else sound.playWrong()
            onMatchFinished(won, stars, state.players.first().pos * 5, coins, if (won) 50 else 18)
        }
    }

    LaunchedEffect(state.currentTurn, state.turnCount, state.finished) {
        if (state.finished || !state.activePlayer.isAi) return@LaunchedEffect
        delay(650)
        sound.playDiceRoll()
        val (next, ev) = SnakesEngine.rollAndMove(state)
        when (ev) {
            "ladder" -> sound.playLadderClimb()
            "snake" -> sound.playSnakeBite()
            else -> sound.playTokenStep()
        }
        state = next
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
                title = "${NzStrings.gameTitle(lang, GameId.SNAKES)} • L${NzStrings.num(lang, level)}",
                coins = snapshot.coins,
                onBack = onBack,
                trailing = {
                    IconButton(onClick = { restart() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = NzStrings.restart(lang), tint = p.textPrimary)
                    }
                },
            )

            Column(modifier = Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NzLiquidSegmentBar(
                    options = listOf(NzStrings.vsAi(lang), NzStrings.sameDevice(lang)),
                    selectedIndex = if (vsAi) 0 else 1,
                    onSelect = {
                        vsAi = it == 0
                        restart()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { cnt ->
                        val active = playerCount == cnt
                        Surface(
                            onClick = {
                                playerCount = cnt
                                restart()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) p.snakesCoral.copy(alpha = 0.22f) else p.glassFill,
                            border = BorderStroke(1.dp, if (active) p.snakesCoral else p.glassBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                "${NzStrings.num(lang, cnt)}P",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) p.snakesCoral else p.textSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 9.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Player position strip
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.players.forEach { pl ->
                    val active = pl.seat == state.currentTurn && !state.finished
                    val pc = Color(pl.colorHex)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) pc.copy(alpha = 0.22f) else p.surface,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) pc else p.glassBorder),
                    ) {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (pl.seat == 0) {
                                NzAvatarView(
                                    avatarItemId = snapshot.equippedId(StoreSlot.AVATAR),
                                    photoPath = snapshot.profilePhotoPath,
                                    frameItemId = snapshot.equippedId(StoreSlot.FRAME),
                                    size = 20.dp,
                                )
                            }
                            Text(NzStrings.pick(lang, pl.nameEn, pl.nameBn), style = MaterialTheme.typography.labelSmall, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("#${NzStrings.num(lang, pl.pos)}", style = MaterialTheme.typography.labelLarge, color = pc, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Modern 10×10 Serpentine Board Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .aspectRatio(1f)
                    .testTag("snakes_board_canvas"),
            ) {
                val cell = size.width / 10f
                val (tileA, tileB) = when (boardSkin) {
                    "sn_b_meadow" -> Color(0xFFF0FAF2) to Color(0xFFD5EEDA)
                    "sn_b_sunset" -> Color(0xFFFFEFE8) to Color(0xFFF3DBE4)
                    else -> (if (p.isLight) Color(0xFFF6F8FC) else Color(0xFF192130)) to (if (p.isLight) Color(0xFFE7ECF6) else Color(0xFF121824))
                }
                val numColor = if (p.isLight || boardSkin != "sn_b_studio") android.graphics.Color.rgb(70, 82, 102) else android.graphics.Color.argb(175, 210, 222, 245)
                val (ladderRail, ladderRung) = when (ladderSkin) {
                    "sn_l_bamboo" -> Color(0xFF9C6644) to Color(0xFFDDB892)
                    "sn_l_gold" -> Color(0xFFD99B1F) to Color(0xFFFFE082)
                    "sn_l_crystal" -> Color(0xFF0A84FF) to Color(0xFFBAE6FD)
                    else -> Color(0xFF22C58B) to Color(0xFF7AF2C4)
                }
                val (snakeBody, snakeHead) = when (snakeSkin) {
                    "sn_s_emerald" -> Color(0xFF2E9E47) to Color(0xFF145A26)
                    "sn_s_gold" -> Color(0xFFD99B1F) to Color(0xFF9A6800)
                    "sn_s_neon" -> Color(0xFFFF2D55) to Color(0xFFBF5AF2)
                    else -> Color(0xFFFF5E6C) to Color(0xFFFF2F47)
                }

                val textPaint = Paint().apply {
                    color = numColor
                    textSize = 10.sp.toPx()
                    isAntiAlias = true
                    isFakeBoldText = true
                }

                for (sq in 1..100) {
                    val (col, row) = SnakesEngine.squareToGrid(sq)
                    val x = col * cell
                    val y = row * cell
                    val tint = when {
                        sq == 100 -> p.gold.copy(alpha = 0.45f)
                        sq in state.ladders -> ladderRail.copy(alpha = 0.22f)
                        sq in state.snakes -> snakeBody.copy(alpha = 0.22f)
                        (col + row) % 2 == 0 -> tileA
                        else -> tileB
                    }
                    drawRect(tint, Offset(x, y), Size(cell, cell))
                    drawRect(p.glassBorder, Offset(x, y), Size(cell, cell), style = Stroke(0.75f))
                    drawContext.canvas.nativeCanvas.drawText(
                        sq.toString(),
                        x + cell * 0.12f,
                        y + cell * 0.30f,
                        textPaint,
                    )
                }

                // Draw ladders cleanly
                state.ladders.forEach { (from, to) ->
                    val (fc, fr) = SnakesEngine.squareToGrid(from)
                    val (tc, tr) = SnakesEngine.squareToGrid(to)
                    val s = Offset((fc + 0.5f) * cell, (fr + 0.5f) * cell)
                    val e = Offset((tc + 0.5f) * cell, (tr + 0.5f) * cell)
                    val ang = atan2(e.y - s.y, e.x - s.x)
                    val perpX = -sin(ang) * cell * 0.14f
                    val perpY = cos(ang) * cell * 0.14f
                    drawLine(ladderRail, Offset(s.x + perpX, s.y + perpY), Offset(e.x + perpX, e.y + perpY), cell * 0.08f, StrokeCap.Round)
                    drawLine(ladderRail, Offset(s.x - perpX, s.y - perpY), Offset(e.x - perpX, e.y - perpY), cell * 0.08f, StrokeCap.Round)
                    val steps = (hypot(e.x - s.x, e.y - s.y) / (cell * 0.45f)).toInt().coerceAtLeast(3)
                    for (i in 1 until steps) {
                        val t = i.toFloat() / steps
                        val mx = s.x + (e.x - s.x) * t
                        val my = s.y + (e.y - s.y) * t
                        drawLine(ladderRung, Offset(mx + perpX, my + perpY), Offset(mx - perpX, my - perpY), cell * 0.06f, StrokeCap.Round)
                    }
                }

                // Draw smooth curved snakes
                state.snakes.forEach { (head, tail) ->
                    val (hc, hr) = SnakesEngine.squareToGrid(head)
                    val (tc, tr) = SnakesEngine.squareToGrid(tail)
                    val s = Offset((hc + 0.5f) * cell, (hr + 0.5f) * cell)
                    val e = Offset((tc + 0.5f) * cell, (tr + 0.5f) * cell)
                    val dx = e.x - s.x
                    val dy = e.y - s.y
                    val c1 = Offset(s.x + dx * 0.25f + cell * 0.55f, s.y + dy * 0.30f)
                    val c2 = Offset(s.x + dx * 0.75f - cell * 0.55f, s.y + dy * 0.70f)
                    val path = Path().apply {
                        moveTo(s.x, s.y)
                        cubicTo(c1.x, c1.y, c2.x, c2.y, e.x, e.y)
                    }
                    drawPath(path, snakeBody.copy(alpha = 0.85f), style = Stroke(cell * 0.14f, cap = StrokeCap.Round))
                    drawCircle(snakeHead, cell * 0.18f, s)
                    drawCircle(Color.White, cell * 0.045f, Offset(s.x - cell * 0.06f, s.y - cell * 0.04f))
                    drawCircle(Color.White, cell * 0.045f, Offset(s.x + cell * 0.06f, s.y - cell * 0.04f))
                }

                // Draw pawns
                state.players.forEachIndexed { idx, pl ->
                    val (c, r) = SnakesEngine.squareToGrid(pl.pos)
                    val ox = ((idx % 2) - 0.5f) * cell * 0.26f
                    val oy = ((idx / 2) - 0.5f) * cell * 0.24f + cell * 0.08f
                    val cx = (c + 0.5f) * cell + ox
                    val cy = (r + 0.5f) * cell + oy
                    drawCircle(Color.Black.copy(alpha = 0.35f), cell * 0.21f, Offset(cx, cy + 2f))
                    drawCircle(Color(pl.colorHex), cell * 0.20f, Offset(cx, cy))
                    drawCircle(Color.White, cell * 0.20f, Offset(cx, cy), style = Stroke(2.2f))
                }
            }

            // Dice control bar
            NzGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(state.activePlayer.colorHex)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(NzStrings.pick(lang, state.activePlayer.nameEn, state.activePlayer.nameBn), style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                        Text(NzStrings.pick(lang, state.statusEn, state.statusBn), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 2)
                    }
                    val canRoll = !state.finished && !state.activePlayer.isAi
                    NzTactileButton(
                        text = if (state.diceValue > 0) "${NzStrings.num(lang, state.diceValue)}" else NzStrings.pick(lang, "Roll", "চালুন"),
                        enabled = canRoll,
                        onClick = {
                            sound.playDiceRoll()
                            val (next, ev) = SnakesEngine.rollAndMove(state)
                            when (ev) {
                                "ladder" -> sound.playLadderClimb()
                                "snake" -> sound.playSnakeBite()
                                else -> sound.playTokenStep()
                            }
                            state = next
                        },
                        icon = Icons.Rounded.Casino,
                        containerColor = Color(state.activePlayer.colorHex),
                        modifier = Modifier.testTag("snakes_roll_btn"),
                    )
                }
            }
        }
    }

    if (state.finished) {
        val won = state.winnerSeat == 0 || !vsAi
        val stars = when {
            !won -> 0
            state.turnCount <= 30 -> 3
            state.turnCount <= 48 -> 2
            else -> 1
        }
        AlertDialog(
            onDismissRequest = { },
            containerColor = p.surface,
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(if (won) NzStrings.winner(lang) else NzStrings.pick(lang, "Finished", "সমাপ্ত"), style = MaterialTheme.typography.headlineSmall, color = if (won) p.success else p.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    if (won) NzStarRow(stars = stars, size = 24.dp)
                }
            },
            text = {
                Text(
                    NzStrings.pick(
                        lang,
                        "Completed in ${state.turnCount} rolls!",
                        "${NzStrings.num(lang, state.turnCount)} চালে ম্যাচ শেষ!",
                    ),
                    color = p.textSecondary,
                )
            },
            confirmButton = { NzTactileButton(NzStrings.replay(lang), onClick = { restart() }) },
            dismissButton = { TextButton(onClick = onBack) { Text(NzStrings.back(lang)) } },
        )
    }
}
