package com.example.features.ludo.ui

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.features.ludo.domain.LudoBoardGeometry
import com.example.features.ludo.domain.LudoColor
import com.example.features.ludo.domain.LudoEventType
import com.example.features.ludo.domain.LudoGameState
import com.example.features.ludo.domain.LudoToken
import com.example.features.ludo.domain.PlayerKind
import com.example.features.ludo.domain.TurnPhase
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.BoardGridLine
import com.example.ui.theme.BoardPaper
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

/**
 * Interactive 15x15 Ludo board Canvas.
 * IMPORTANT: The board itself ALWAYS remains completely stationary (never shakes, zooms, or rotates).
 * Capture bursts, cell ripples, and compulsory-entry pulsing rings animate cleanly on top of cells/tokens.
 */
@Composable
fun LudoBoardCanvas(
    state: LudoGameState,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "ludo_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    // In-place capture burst animation (zero board movement!)
    val burstProgress = remember { Animatable(1f) }
    var burstGlobalIdx by remember { mutableStateOf<Int?>(null) }
    var burstColor by remember { mutableStateOf(AltaTerracotta) }

    val moveRippleProgress = remember { Animatable(1f) }
    var rippleGlobalIdx by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.lastEvent.nonce) {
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

    val allTokens = state.players.flatMap { it.tokens }
    val groupedByPos = allTokens.groupBy { LudoBoardGeometry.tokenCoordinates(it) }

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
    for (token in allTokens) {
        val key = token.color to token.id
        val target = targetPositions.getValue(key)
        val animated by animateOffsetAsState(
            targetValue = target,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
            label = "tok_${token.color.name}_${token.id}",
        )
        animatedPositions[key] = animated
    }

    val currentColor = state.currentPlayer.color
    val humanWaitingForMove = state.phase == TurnPhase.WAITING_FOR_MOVE &&
        state.currentPlayer.kind == PlayerKind.HUMAN

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("ludo_board_canvas")
            .pointerInput(state.currentPlayerIndex, state.phase, state.legalTokenIds, allTokens) {
                detectTapGestures { tapOffset ->
                    if (!humanWaitingForMove) return@detectTapGestures
                    val cell = size.width / LudoBoardGeometry.BOARD_SIZE.toFloat()
                    var bestId: Int? = null
                    var bestDist = cell * 1.18f
                    for (token in state.currentPlayer.tokens) {
                        if (token.id !in state.legalTokenIds) continue
                        val pos = animatedPositions[token.color to token.id] ?: continue
                        val px = pos.x * cell
                        val py = pos.y * cell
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
        val cell = size.width / LudoBoardGeometry.BOARD_SIZE.toFloat()

        // Stationary outer board background
        drawRoundRect(
            color = BoardPaper,
            size = size,
            cornerRadius = CornerRadius(cell * 0.45f, cell * 0.45f),
        )

        drawYard(LudoColor.RED, 0, 0, cell)
        drawYard(LudoColor.GREEN, 0, 9, cell)
        drawYard(LudoColor.YELLOW, 9, 9, cell)
        drawYard(LudoColor.BLUE, 9, 0, cell)

        LudoBoardGeometry.mainTrack.forEachIndexed { idx, pos ->
            val fill = when (idx) {
                LudoColor.RED.startIndex -> LudoColor.RED.primaryColor().copy(alpha = 0.85f)
                LudoColor.GREEN.startIndex -> LudoColor.GREEN.primaryColor().copy(alpha = 0.85f)
                LudoColor.YELLOW.startIndex -> LudoColor.YELLOW.primaryColor().copy(alpha = 0.88f)
                LudoColor.BLUE.startIndex -> LudoColor.BLUE.primaryColor().copy(alpha = 0.85f)
                else -> BoardPaper
            }
            val topLeft = Offset(pos.col * cell, pos.row * cell)
            drawRect(color = fill, topLeft = topLeft, size = Size(cell, cell))
            drawRect(color = BoardGridLine, topLeft = topLeft, size = Size(cell, cell), style = Stroke(width = 1.6f))
            if (idx in LudoBoardGeometry.starSafeIndices) {
                drawStar(
                    center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                    outerRadius = cell * 0.34f,
                    innerRadius = cell * 0.16f,
                    color = StarGold,
                    outline = Color(0xFFB45309),
                )
            } else if (idx in LudoBoardGeometry.startSafeIndices) {
                drawStar(
                    center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f),
                    outerRadius = cell * 0.28f,
                    innerRadius = cell * 0.13f,
                    color = Color.White.copy(alpha = 0.92f),
                    outline = Color.White.copy(alpha = 0.4f),
                )
            }
        }

        LudoBoardGeometry.homeStretches.forEach { (color, cells) ->
            cells.forEach { pos ->
                val topLeft = Offset(pos.col * cell, pos.row * cell)
                drawRect(color = color.primaryColor().copy(alpha = 0.82f), topLeft = topLeft, size = Size(cell, cell))
                drawRect(color = BoardGridLine, topLeft = topLeft, size = Size(cell, cell), style = Stroke(width = 1.5f))
            }
        }

        drawCenterHomeTriangles(cell)

        // Subtle landing ripple on destination cell (board stays still!)
        rippleGlobalIdx?.let { gIdx ->
            val p = moveRippleProgress.value
            if (p < 1f) {
                val pos = LudoBoardGeometry.mainTrack[gIdx]
                val cx = (pos.col + 0.5f) * cell
                val cy = (pos.row + 0.5f) * cell
                drawCircle(
                    color = StarGold.copy(alpha = (1f - p) * 0.7f),
                    radius = cell * (0.35f + p * 0.45f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 4f * (1f - p) + 1f),
                )
            }
        }

        drawRoundRect(
            color = BoardGridLine,
            size = size,
            cornerRadius = CornerRadius(cell * 0.45f, cell * 0.45f),
            style = Stroke(width = 3f),
        )

        val rendered = allTokens.map { token ->
            val pos = animatedPositions.getValue(token.color to token.id)
            val isCurrent = token.color == currentColor
            val isLegal = isCurrent && state.phase == TurnPhase.WAITING_FOR_MOVE && token.id in state.legalTokenIds
            RenderedToken(token, Offset(pos.x * cell, pos.y * cell), isLegal, isCurrent)
        }.sortedBy { if (it.isLegal) 2 else if (it.isCurrentTurn) 1 else 0 }

        rendered.forEach { item ->
            drawToken(item, cell, pulseScale, humanWaitingForMove, state.compulsoryEntryRequired)
        }

        // Attractive in-place capture burst & sparkle particles (ZERO board shake!)
        burstGlobalIdx?.let { gIdx ->
            val p = burstProgress.value
            if (p < 1f) {
                val pos = LudoBoardGeometry.mainTrack[gIdx]
                val cx = (pos.col + 0.5f) * cell
                val cy = (pos.row + 0.5f) * cell
                val alpha = (1f - p)
                drawCircle(
                    color = burstColor.copy(alpha = alpha * 0.85f),
                    radius = cell * (0.4f + p * 1.15f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 6f * alpha + 1.5f),
                )
                drawCircle(
                    color = StarGold.copy(alpha = alpha * 0.9f),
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

private fun DrawScope.drawYard(
    color: LudoColor,
    startRow: Int,
    startCol: Int,
    cell: Float,
) {
    val left = startCol * cell
    val top = startRow * cell
    val yardSize = cell * 6f
    drawRect(color = color.primaryColor(), topLeft = Offset(left, top), size = Size(yardSize, yardSize))
    drawRect(color = BoardGridLine, topLeft = Offset(left, top), size = Size(yardSize, yardSize), style = Stroke(width = 2f))

    val pad = cell * 0.72f
    drawRoundRect(
        color = BoardPaper,
        topLeft = Offset(left + pad, top + pad),
        size = Size(yardSize - pad * 2f, yardSize - pad * 2f),
        cornerRadius = CornerRadius(cell * 0.55f, cell * 0.55f),
    )

    LudoBoardGeometry.basePositions.getValue(color).forEach { pos ->
        val cx = (pos.col + 0.5f) * cell
        val cy = (pos.row + 0.5f) * cell
        drawCircle(color = color.softColor(), radius = cell * 0.56f, center = Offset(cx, cy))
        drawCircle(
            color = color.primaryColor().copy(alpha = 0.55f),
            radius = cell * 0.56f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f),
        )
    }
}

private fun DrawScope.drawCenterHomeTriangles(cell: Float) {
    val left = 6f * cell
    val right = 9f * cell
    val top = 6f * cell
    val bottom = 9f * cell
    val cx = 7.5f * cell
    val cy = 7.5f * cell

    val triangles = listOf(
        LudoColor.RED to Path().apply { moveTo(left, top); lineTo(left, bottom); lineTo(cx, cy); close() },
        LudoColor.GREEN to Path().apply { moveTo(left, top); lineTo(right, top); lineTo(cx, cy); close() },
        LudoColor.YELLOW to Path().apply { moveTo(right, top); lineTo(right, bottom); lineTo(cx, cy); close() },
        LudoColor.BLUE to Path().apply { moveTo(left, bottom); lineTo(right, bottom); lineTo(cx, cy); close() },
    )
    triangles.forEach { (color, path) ->
        drawPath(path = path, color = color.primaryColor())
        drawPath(path = path, color = Color.White, style = Stroke(width = 2.4f))
    }
    drawCircle(color = Color.White, radius = cell * 0.34f, center = Offset(cx, cy))
    drawStar(
        center = Offset(cx, cy),
        outerRadius = cell * 0.25f,
        innerRadius = cell * 0.12f,
        color = StarGold,
        outline = Color(0xFFB45309),
    )
}

private fun DrawScope.drawToken(
    item: RenderedToken,
    cell: Float,
    pulseScale: Float,
    highlightTap: Boolean,
    compulsoryEntry: Boolean,
) {
    val radius = cell * 0.36f
    val center = item.center

    if (item.isLegal && highlightTap) {
        val ringColor = if (compulsoryEntry && item.token.isInBase) AltaTerracotta else StarGold
        drawCircle(
            color = Color.White.copy(alpha = 0.94f),
            radius = radius * (pulseScale + 0.28f),
            center = center,
        )
        drawCircle(
            color = ringColor,
            radius = radius * (pulseScale + 0.28f),
            center = center,
            style = Stroke(width = if (compulsoryEntry) 5.2f else 4.2f),
        )
    }

    drawCircle(color = Color.Black.copy(alpha = 0.26f), radius = radius, center = Offset(center.x, center.y + cell * 0.06f))
    drawCircle(color = Color.White, radius = radius, center = center)
    drawCircle(color = item.token.color.primaryColor(), radius = radius * 0.80f, center = center)
    drawCircle(
        color = item.token.color.darkColor().copy(alpha = 0.65f),
        radius = radius * 0.56f,
        center = center,
        style = Stroke(width = 2.2f),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
    )
}

private fun DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
    outline: Color,
) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = Math.toRadians((-90 + i * 36).toDouble())
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
    drawPath(path = path, color = outline, style = Stroke(width = 1.4f))
}
