package com.example.nz.games.carrom

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import kotlin.math.hypot

@Composable
fun CarromScreen(
    snapshot: NzSnapshot,
    level: Int,
    sound: SoundFeedbackManager,
    onMatchFinished: (won: Boolean, stars: Int, score: Int, coins: Int, xp: Int) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val savedOpts = snapshot.gameOptions[GameId.CARROM] ?: GameOptions()
    val defaultDiff = snapshot.rankDifficulty.difficulty
    val strikerSkin = snapshot.equippedId(StoreSlot.CARROM_STRIKER)
    val coinsSkin = snapshot.equippedId(StoreSlot.CARROM_COINS)
    val boardSkin = snapshot.equippedId(StoreSlot.CARROM_BOARD)
    val pocketSkin = snapshot.equippedId(StoreSlot.CARROM_POCKET)

    var vsAi by remember { mutableStateOf(savedOpts.vsAi) }
    var state by remember { mutableStateOf(CarromEngine.createGame(level, savedOpts.vsAi, defaultDiff)) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurr by remember { mutableStateOf<Offset?>(null) }
    var reportedFinish by remember { mutableStateOf(false) }

    fun restart() {
        reportedFinish = false
        dragStart = null
        dragCurr = null
        state = CarromEngine.createGame(level, vsAi, defaultDiff)
    }

    // 60 FPS physics loop active strictly while discs are moving
    LaunchedEffect(state.phase) {
        if (state.phase != CarromPhase.MOVING) return@LaunchedEffect
        var lastNanos = 0L
        while (state.phase == CarromPhase.MOVING) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f)
                lastNanos = now
                val (next, hit) = CarromEngine.stepPhysics(state, dt)
                if (hit) sound.playCarromCoinHit()
                state = next
            }
        }
    }

    // AI shot trigger
    LaunchedEffect(state.phase, state.currentPlayer, vsAi) {
        if (!vsAi || state.phase != CarromPhase.AIMING || state.currentPlayer != 1) return@LaunchedEffect
        delay(700)
        val (sx, vel) = CarromEngine.computeAiShot(state)
        val positioned = CarromEngine.moveStrikerX(state, sx)
        sound.playCarromStrike()
        state = CarromEngine.shootStriker(positioned, vel.first, vel.second)
    }

    // Match result persistence (once)
    LaunchedEffect(state.phase) {
        if (state.phase == CarromPhase.FINISHED && !reportedFinish) {
            reportedFinish = true
            val won = state.winnerPlayer == 0 || !vsAi
            val score = state.scores[0]
            val stars = when {
                !won -> 0
                state.fouls[0] == 0 && state.scores[0] >= state.scores[1] + 20 -> 3
                state.scores[0] > state.scores[1] -> 2
                else -> 1
            }
            val coins = if (won) 40 + stars * 10 else 10
            val xp = if (won) 55 else 20
            if (won) sound.playVictory() else sound.playWrong()
            onMatchFinished(won, stars, score, coins, xp)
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
                title = "${NzStrings.gameTitle(lang, GameId.CARROM)} • L${NzStrings.num(lang, level)}",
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

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    NzAvatarView(
                        avatarItemId = snapshot.equippedId(StoreSlot.AVATAR),
                        photoPath = snapshot.profilePhotoPath,
                        frameItemId = snapshot.equippedId(StoreSlot.FRAME),
                        size = 40.dp,
                    )
                    CarromScoreChip(
                        label = NzStrings.pick(lang, snapshot.playerName, "আপনি"),
                        score = state.scores[0],
                        active = state.currentPlayer == 0,
                        accent = Color(0xFFF6F2E8),
                        textTint = Color(0xFF1A1A1A),
                        modifier = Modifier.weight(1f),
                    )
                    CarromScoreChip(
                        label = if (vsAi) NzStrings.pick(lang, "AI Opponent", "এআই প্রতিপক্ষ") else NzStrings.pick(lang, "Player 2", "খেলোয়াড় ২"),
                        score = state.scores[1],
                        active = state.currentPlayer == 1,
                        accent = Color(0xFF23262E),
                        textTint = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Carrom Board Canvas with pull-back slingshot aiming
            val canHumanAim = state.phase == CarromPhase.AIMING && (!vsAi || state.currentPlayer == 0)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .aspectRatio(1f)
                    .pointerInput(canHumanAim, state.strikerX, state.currentPlayer) {
                        if (!canHumanAim) return@pointerInput
                        detectDragGestures(
                            onDragStart = { offset ->
                                dragStart = offset
                                dragCurr = offset
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                dragCurr = change.position
                            },
                            onDragEnd = {
                                val start = dragStart
                                val end = dragCurr
                                dragStart = null
                                dragCurr = null
                                if (start != null && end != null) {
                                    val pullX = start.x - end.x
                                    val pullY = start.y - end.y
                                    val pullDist = hypot(pullX, pullY)
                                    if (pullDist > 18f) {
                                        val gain = 7.6f
                                        sound.playCarromStrike()
                                        state = CarromEngine.shootStriker(state, pullX * gain, pullY * gain)
                                    }
                                }
                            },
                            onDragCancel = {
                                dragStart = null
                                dragCurr = null
                            },
                        )
                    }
                    .testTag("carrom_board_canvas"),
            ) {
                val s = size.width / CarromEngine.BOARD
                val boardW = size.width

                val (frameCols, surfaceCols) = when (boardSkin) {
                    "cr_b_walnut" -> listOf(Color(0xFF18191E), Color(0xFF0E0F12)) to listOf(Color(0xFF3A3D47), Color(0xFF24262E))
                    "cr_b_frost" -> listOf(Color(0xFF1B4965), Color(0xFF0E2F44)) to listOf(Color(0xFFEAF6FF), Color(0xFFCDE9FC))
                    else -> listOf(Color(0xFF3B2418), Color(0xFF1F120C), Color(0xFF3E2618)) to listOf(Color(0xFFF3E2C2), Color(0xFFE1C99E))
                }
                val pocketRim = when (pocketSkin) {
                    "cr_pk_spark" -> Color(0xFF5AC8FA)
                    "cr_pk_flare" -> Color(0xFFFF9500)
                    else -> Color(0xFFD9AE5F)
                }
                val strikerColor = when (strikerSkin) {
                    "cr_st_jade" -> Color(0xFF34C759)
                    "cr_st_ruby" -> Color(0xFFFF3B30)
                    "cr_st_prism" -> Color(0xFFAF52DE)
                    "cr_st_legend" -> Color(0xFFFFD166)
                    else -> p.primary
                }
                val (whiteCoin, blackCoin) = when (coinsSkin) {
                    "cr_c_pearl" -> Color(0xFFF7F7FA) to Color(0xFF48484A)
                    "cr_c_gold" -> Color(0xFFFFD166) to Color(0xFF141416)
                    else -> Color(0xFFFAF5EA) to Color(0xFF23252C)
                }

                // Outer frame
                drawRoundRect(
                    brush = Brush.linearGradient(frameCols),
                    size = Size(boardW, boardW),
                    cornerRadius = CornerRadius(32f * s, 32f * s),
                )
                // Playing surface
                val m = CarromEngine.WALL_MARGIN * s
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = surfaceCols,
                        center = Offset(boardW / 2f, boardW / 2f),
                        radius = boardW * 0.65f,
                    ),
                    topLeft = Offset(m, m),
                    size = Size(boardW - m * 2f, boardW - m * 2f),
                    cornerRadius = CornerRadius(24f * s, 24f * s),
                )

                // Ornamental center rosette
                val center = Offset(boardW / 2f, boardW / 2f)
                drawCircle(Color(0xFF9C3A32).copy(alpha = 0.25f), 118f * s, center, style = Stroke(3f * s))
                drawCircle(Color(0xFF2E2219).copy(alpha = 0.35f), 98f * s, center, style = Stroke(2f * s))
                drawCircle(Color(0xFFCC3344).copy(alpha = 0.25f), 32f * s, center)

                // Baseline rails
                listOf(CarromEngine.BASE_Y_P0, CarromEngine.BASE_Y_P1).forEach { by ->
                    val y = by * s
                    val left = CarromEngine.MIN_STRIKER_X * s
                    val right = CarromEngine.MAX_STRIKER_X * s
                    drawLine(Color(0xFF3E281C).copy(alpha = 0.55f), Offset(left, y - 22f * s), Offset(right, y - 22f * s), 2.5f * s)
                    drawLine(Color(0xFF3E281C).copy(alpha = 0.55f), Offset(left, y + 22f * s), Offset(right, y + 22f * s), 2.5f * s)
                    drawCircle(Color(0xFFCC3344), 16f * s, Offset(left, y))
                    drawCircle(Color(0xFFCC3344), 16f * s, Offset(right, y))
                }

                // 4 Corner Pockets
                CarromEngine.pockets.forEach { (px, py) ->
                    val pr = CarromEngine.POCKET_RADIUS * s
                    drawCircle(Color(0xFF100C0A), pr, Offset(px * s, py * s))
                    drawCircle(pocketRim.copy(alpha = 0.70f), pr, Offset(px * s, py * s), style = Stroke(3f * s))
                }

                // Slingshot aim preview line
                val striker = state.discs.firstOrNull { it.type == DiscType.STRIKER }
                if (canHumanAim && striker != null && dragStart != null && dragCurr != null) {
                    val pullX = dragStart!!.x - dragCurr!!.x
                    val pullY = dragStart!!.y - dragCurr!!.y
                    val mag = hypot(pullX, pullY)
                    if (mag > 14f) {
                        val sp = Offset(striker.x * s, striker.y * s)
                        val guideLen = (mag * 1.9f).coerceAtMost(boardW * 0.45f)
                        val nx = pullX / mag
                        val ny = pullY / mag
                        drawLine(
                            color = p.primary.copy(alpha = 0.90f),
                            start = sp,
                            end = Offset(sp.x + nx * guideLen, sp.y + ny * guideLen),
                            strokeWidth = 5f * s,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f * s, 10f * s)),
                        )
                        drawCircle(p.accent.copy(alpha = 0.45f), 14f * s, Offset(sp.x - nx * 40f * s, sp.y - ny * 40f * s))
                    }
                }

                // Draw all unpocketed discs
                state.discs.filter { !it.pocketed }.forEach { d ->
                    val cx = d.x * s
                    val cy = d.y * s
                    val r = d.radius * s
                    drawCircle(Color.Black.copy(alpha = 0.30f), r * 0.95f, Offset(cx + 2f * s, cy + 4f * s))
                    when (d.type) {
                        DiscType.WHITE -> {
                            drawCircle(whiteCoin, r, Offset(cx, cy))
                            drawCircle(Color(0xFFC2B290), r, Offset(cx, cy), style = Stroke(2.5f * s))
                            drawCircle(Color(0xFFD8C9A9), r * 0.56f, Offset(cx, cy), style = Stroke(2f * s))
                        }
                        DiscType.BLACK -> {
                            drawCircle(blackCoin, r, Offset(cx, cy))
                            drawCircle(Color(0xFF5D6472), r, Offset(cx, cy), style = Stroke(2.5f * s))
                            drawCircle(Color(0xFF474E5C), r * 0.56f, Offset(cx, cy), style = Stroke(2f * s))
                        }
                        DiscType.QUEEN -> {
                            drawCircle(Color(0xFFE03A4F), r, Offset(cx, cy))
                            drawCircle(Color(0xFFF8C146), r, Offset(cx, cy), style = Stroke(3f * s))
                            drawCircle(Color(0xFFFF96A3), r * 0.48f, Offset(cx, cy))
                        }
                        DiscType.STRIKER -> {
                            drawCircle(strikerColor, r, Offset(cx, cy))
                            drawCircle(Color.White.copy(alpha = 0.85f), r, Offset(cx, cy), style = Stroke(3f * s))
                            drawCircle(Color.White.copy(alpha = 0.45f), r * 0.55f, Offset(cx, cy), style = Stroke(2f * s))
                        }
                    }
                }
            }

            // Striker position slider + status footer
            NzGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = NzStrings.pick(lang, state.statusEn, state.statusBn),
                            style = MaterialTheme.typography.titleSmall,
                            color = p.textPrimary,
                        )
                        Text(
                            text = NzStrings.pick(lang, "Drag back to flick", "টেনে ছেড়ে শট নিন"),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textSecondary,
                        )
                    }
                    Slider(
                        value = state.strikerX,
                        onValueChange = { x ->
                            if (canHumanAim) state = CarromEngine.moveStrikerX(state, x)
                        },
                        enabled = canHumanAim,
                        valueRange = CarromEngine.MIN_STRIKER_X..CarromEngine.MAX_STRIKER_X,
                        colors = SliderDefaults.colors(
                            thumbColor = p.carromAmber,
                            activeTrackColor = p.carromAmber,
                        ),
                    )
                }
            }
        }
    }

    if (state.phase == CarromPhase.FINISHED) {
        val won = state.winnerPlayer == 0 || !vsAi
        val stars = when {
            !won -> 0
            state.fouls[0] == 0 && state.scores[0] >= state.scores[1] + 20 -> 3
            state.scores[0] > state.scores[1] -> 2
            else -> 1
        }
        AlertDialog(
            onDismissRequest = { },
            containerColor = p.surface,
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (won) NzStrings.winner(lang) else NzStrings.pick(lang, "Game Over", "খেলা শেষ"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (won) p.success else p.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (won) NzStarRow(stars = stars, size = 24.dp)
                }
            },
            text = {
                Text(
                    NzStrings.pick(
                        lang,
                        "Final Score: ${state.scores[0]} — ${state.scores[1]}",
                        "চূড়ান্ত স্কোর: ${NzStrings.num(lang, state.scores[0])} — ${NzStrings.num(lang, state.scores[1])}",
                    ),
                    color = p.textSecondary,
                )
            },
            confirmButton = { NzTactileButton(NzStrings.replay(lang), onClick = { restart() }) },
            dismissButton = { TextButton(onClick = onBack) { Text(NzStrings.back(lang)) } },
        )
    }
}

@Composable
private fun CarromScoreChip(
    label: String,
    score: Int,
    active: Boolean,
    accent: Color,
    textTint: Color,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (active) p.carromAmber.copy(alpha = 0.22f) else p.surface,
        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) p.carromAmber else p.glassBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(50), color = accent, border = BorderStroke(1.dp, p.glassBorder)) {
                    Box(modifier = Modifier.padding(8.dp))
                }
                Text(label, style = MaterialTheme.typography.labelLarge, color = p.textPrimary, maxLines = 1)
            }
            Text("$score", style = MaterialTheme.typography.titleMedium, color = p.carromAmber, fontWeight = FontWeight.Bold)
        }
    }
}
