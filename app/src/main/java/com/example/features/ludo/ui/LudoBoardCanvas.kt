package com.example.features.ludo.ui

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.features.ludo.domain.LudoBoardGeometry
import com.example.features.ludo.domain.LudoColor
import com.example.features.ludo.domain.LudoEventType
import com.example.features.ludo.domain.LudoGameState
import com.example.features.ludo.domain.LudoToken
import com.example.features.ludo.domain.PlayerKind
import com.example.features.ludo.domain.TurnPhase
import com.example.shared.model.LudoBoardTheme
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.StarGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RenderedToken(
    val token: LudoToken,
    val center: Offset,
    val isLegal: Boolean,
    val isCurrentTurn: Boolean,
)

private data class BoardCacheKey(
    val size: IntSize,
    val theme: LudoBoardTheme,
    val bambooTrim: Boolean,
)

/**
 * Interactive 15x15 Ludo board Canvas supporting both:
 * - [LudoBoardTheme.DESHI_COURTYARD]: Warm cream & bamboo village courtyard board
 * - [LudoBoardTheme.ROYAL_OBSIDIAN]: Classic black & antique gold metallic board
 *
 * Static board geometry is cached in an ImageBitmap keyed by (size, theme, bambooTrim) for locked 60 FPS.
 * The board itself ALWAYS remains completely stationary (never shakes, zooms, or rotates).
 */
@Composable
fun LudoBoardCanvas(
    state: LudoGameState,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hopOverrides: Map<Pair<LudoColor, Int>, Int> = emptyMap(),
    boardTheme: LudoBoardTheme = LudoBoardTheme.DESHI_COURTYARD,
    bambooTrim: Boolean = false,
    animationsEnabled: Boolean = true,
) {
    val lang = LocalAppLanguage.current
    val pulseTransition = rememberInfiniteTransition(label = "ludo_pulse")
    val animatedPulse by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )
    val pulseScale = if (animationsEnabled) animatedPulse else 1.08f

    // In-place capture burst animation (zero board movement!)
    val burstProgress = remember { Animatable(1f) }
    var burstGlobalIdx by remember { mutableStateOf<Int?>(null) }
    var burstColor by remember { mutableStateOf(AltaTerracotta) }

    val moveRippleProgress = remember { Animatable(1f) }
    var rippleGlobalIdx by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.lastEvent.nonce, animationsEnabled) {
        if (!animationsEnabled) {
            burstProgress.snapTo(1f)
            moveRippleProgress.snapTo(1f)
            return@LaunchedEffect
        }
        val ev = state.lastEvent
        if (ev.type == LudoEventType.CAPTURED && ev.capturedGlobalIndex != null) {
            burstGlobalIdx = ev.capturedGlobalIndex
            burstColor = ev.capturedColor?.primaryColor() ?: AltaTerracotta
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, animationSpec = tween(560, easing = FastOutSlowInEasing))
        }
        if (ev.movedGlobalIndex != null) {
            rippleGlobalIdx = ev.movedGlobalIndex
            moveRippleProgress.snapTo(0f)
            moveRippleProgress.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
    }

    var cachedBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var cachedKey by remember { mutableStateOf<BoardCacheKey?>(null) }

    // Apply transient step-by-step hop overrides without altering saved gameState
    val visualTokens = state.players.flatMap { p ->
        p.tokens.map { token ->
            val overrideStep = hopOverrides[token.color to token.id]
            if (overrideStep != null) token.copy(steps = overrideStep) else token
        }
    }
    val groupedByPos = visualTokens.groupBy { LudoBoardGeometry.tokenCoordinates(it) }

    val targetPositions: Map<Pair<LudoColor, Int>, Offset> = buildMap {
        groupedByPos.forEach { (baseCoord, list) ->
            val count = list.size
            list.forEachIndexed { idx, token ->
                val offset = if (count == 1) {
                    0f to 0f
                } else {
                    val angle = (2.0 * PI * idx) / count
                    val radius = if (token.isFinished) 0.14f else 0.22f
                    (cos(angle) * radius).toFloat() to (sin(angle) * radius).toFloat()
                }
                put(
                    token.color to token.id,
                    Offset(baseCoord.first + offset.first, baseCoord.second + offset.second),
                )
            }
        }
    }

    val animatedPositions = mutableMapOf<Pair<LudoColor, Int>, Offset>()
    for (token in visualTokens) {
        val key = token.color to token.id
        val target = targetPositions.getValue(key)
        val animated by animateOffsetAsState(
            targetValue = target,
            animationSpec = if (animationsEnabled) {
                spring(dampingRatio = 0.78f, stiffness = 520f)
            } else {
                tween(durationMillis = 0)
            },
            label = "tok_${token.color.name}_${token.id}",
        )
        animatedPositions[key] = animated
    }

    // Track/home-stretch stack counts (>=2 tokens on same cell) for clear stack readability
    val stackBadges = groupedByPos.mapNotNull { (coord, list) ->
        if (list.size >= 2 && list.none { it.isInBase || it.isFinished }) {
            coord to list.size
        } else {
            null
        }
    }

    val currentColor = state.currentPlayer.color
    val humanWaitingForMove = state.phase == TurnPhase.WAITING_FOR_MOVE &&
        state.currentPlayer.kind == PlayerKind.HUMAN

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("ludo_board_canvas")
            .pointerInput(state.currentPlayerIndex, state.phase, state.legalTokenIds, visualTokens) {
                detectTapGestures { tapOffset ->
                    if (!humanWaitingForMove) return@detectTapGestures
                    val (boardOrigin, boardSide) = computeBoardRect(size.width.toFloat(), size.height.toFloat())
                    val cell = boardSide / LudoBoardGeometry.BOARD_SIZE.toFloat()
                    var bestId: Int? = null
                    var bestDist = cell * 1.38f
                    for (token in state.currentPlayer.tokens) {
                        if (token.id !in state.legalTokenIds) continue
                        val pos = animatedPositions[token.color to token.id] ?: continue
                        val px = boardOrigin.x + pos.x * cell
                        val py = boardOrigin.y + pos.y * cell
                        val d = hypot(tapOffset.x - px, tapOffset.y - py)
                        if (d < bestDist) {
                            bestDist = d
                            bestId = token.id
                        }
                    }
                    if (bestId != null) onTokenTapped(bestId)
                }
            },
    ) {
        val pxW = size.width.toInt().coerceAtLeast(1)
        val pxH = size.height.toInt().coerceAtLeast(1)
        val (boardOrigin, boardSide) = computeBoardRect(size.width, size.height)
        val cell = boardSide / LudoBoardGeometry.BOARD_SIZE.toFloat()
        val desiredKey = BoardCacheKey(IntSize(pxW, pxH), boardTheme, bambooTrim)

        val boardImg = if (cachedBitmap != null && cachedKey == desiredKey) {
            cachedBitmap!!
        } else {
            val bmp = Bitmap.createBitmap(pxW, pxH, Bitmap.Config.ARGB_8888)
            val drawScope = CanvasDrawScope()
            drawScope.draw(
                density = Density(1f),
                layoutDirection = LayoutDirection.Ltr,
                canvas = ComposeCanvas(android.graphics.Canvas(bmp)),
                size = Size(pxW.toFloat(), pxH.toFloat()),
            ) {
                if (boardTheme == LudoBoardTheme.DESHI_COURTYARD) {
                    drawDeshiBoardStatic(boardOrigin, boardSide, bambooTrim)
                } else {
                    drawLuxuryBoardStatic(boardOrigin, boardSide)
                }
            }
            bmp.asImageBitmap().also {
                cachedBitmap = it
                cachedKey = desiredKey
            }
        }

        drawImage(image = boardImg)

        // Subtle landing ripple on destination cell (board stays completely stationary!)
        rippleGlobalIdx?.let { gIdx ->
            val p = moveRippleProgress.value
            if (p < 1f) {
                val pos = LudoBoardGeometry.mainTrack[gIdx]
                val cx = boardOrigin.x + (pos.col + 0.5f) * cell
                val cy = boardOrigin.y + (pos.row + 0.5f) * cell
                val ringColor = if (boardTheme == LudoBoardTheme.DESHI_COURTYARD) {
                    DeshiBoardPalette.MarigoldRich
                } else {
                    LudoBoardPalette.GoldBright
                }
                drawCircle(
                    color = ringColor.copy(alpha = (1f - p) * 0.78f),
                    radius = cell * (0.34f + p * 0.48f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 4f * (1f - p) + 1f),
                )
            }
        }

        // Dynamic game tokens
        val rendered = visualTokens.map { token ->
            val pos = animatedPositions.getValue(token.color to token.id)
            val isCurrent = token.color == currentColor
            val isLegal = isCurrent && state.phase == TurnPhase.WAITING_FOR_MOVE && token.id in state.legalTokenIds
            RenderedToken(
                token = token,
                center = Offset(boardOrigin.x + pos.x * cell, boardOrigin.y + pos.y * cell),
                isLegal = isLegal,
                isCurrentTurn = isCurrent,
            )
        }.sortedBy { if (it.isLegal) 2 else if (it.isCurrentTurn) 1 else 0 }

        rendered.forEach { item ->
            if (boardTheme == LudoBoardTheme.DESHI_COURTYARD) {
                drawDeshiToken(
                    center = item.center,
                    color = item.token.color,
                    cell = cell,
                    isLegal = item.isLegal,
                    highlightTap = humanWaitingForMove,
                    compulsoryEntry = state.compulsoryEntryRequired,
                    isInBase = item.token.isInBase,
                    pulseScale = pulseScale,
                )
            } else {
                drawLuxuryToken(
                    center = item.center,
                    color = item.token.color,
                    cell = cell,
                    isLegal = item.isLegal,
                    highlightTap = humanWaitingForMove,
                    compulsoryEntry = state.compulsoryEntryRequired,
                    isInBase = item.token.isInBase,
                    pulseScale = pulseScale,
                )
            }
        }

        // Crisp numeric stack badge when 2+ tokens share the same track/home-stretch square
        if (stackBadges.isNotEmpty()) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = cell * 0.30f
                textAlign = Paint.Align.CENTER
                color = android.graphics.Color.WHITE
            }
            val badgeR = cell * 0.21f
            stackBadges.forEach { (coord, count) ->
                val bx = boardOrigin.x + (coord.first + 0.33f) * cell
                val by = boardOrigin.y + (coord.second - 0.33f) * cell
                drawCircle(color = Color.White, radius = badgeR + 1.6f, center = Offset(bx, by))
                drawCircle(color = AltaTerracotta, radius = badgeR, center = Offset(bx, by))
                val label = if (lang == AppLanguage.BANGLA) BanglaUtils.toBanglaDigits(count) else count.toString()
                drawContext.canvas.nativeCanvas.drawText(label, bx, by + badgePaint.textSize * 0.36f, badgePaint)
            }
        }

        // In-place capture burst & sparkle particles (ZERO board shake!)
        burstGlobalIdx?.let { gIdx ->
            val p = burstProgress.value
            if (p < 1f) {
                val pos = LudoBoardGeometry.mainTrack[gIdx]
                val cx = boardOrigin.x + (pos.col + 0.5f) * cell
                val cy = boardOrigin.y + (pos.row + 0.5f) * cell
                val alpha = (1f - p)
                drawCircle(
                    color = burstColor.copy(alpha = alpha * 0.88f),
                    radius = cell * (0.4f + p * 1.15f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 6f * alpha + 1.5f),
                )
                drawCircle(
                    color = StarGold.copy(alpha = alpha * 0.92f),
                    radius = cell * (0.28f + p * 0.78f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 4f * alpha + 1f),
                )
                for (i in 0 until 8) {
                    val angle = (2.0 * PI * i) / 8.0
                    val dist = cell * (0.35f + p * 1.0f)
                    val px = cx + (cos(angle) * dist).toFloat()
                    val py = cy + (sin(angle) * dist).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) StarGold.copy(alpha = alpha) else burstColor.copy(alpha = alpha),
                        radius = cell * 0.14f * alpha + 2f,
                        center = Offset(px, py),
                    )
                }
            }
        }
    }
}

private fun computeBoardRect(width: Float, height: Float): Pair<Offset, Float> {
    val sideInset = width * 0.044f
    val topInset = height * 0.042f
    val bottomLip = height * 0.062f
    val availW = width - sideInset * 2f
    val availH = height - topInset - bottomLip
    val boardSide = minOf(availW, availH)
    val ox = (width - boardSide) * 0.5f
    val oy = topInset + (availH - boardSide) * 0.5f
    return Offset(ox, oy) to boardSide
}
