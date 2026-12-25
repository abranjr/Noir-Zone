package com.example.features.ludo.ui

import android.graphics.Bitmap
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.example.features.ludo.domain.LudoBoardGeometry
import com.example.features.ludo.domain.LudoColor
import com.example.features.ludo.domain.LudoEventType
import com.example.features.ludo.domain.LudoGameState
import com.example.features.ludo.domain.LudoToken
import com.example.features.ludo.domain.PlayerKind
import com.example.features.ludo.domain.TurnPhase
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

/**
 * Interactive 15x15 NOIR ZONE luxury metallic Ludo board Canvas.
 *
 * Performance: The intricate static vector board (4 floral mandalas, infinity-chain borders,
 * 52 beveled obsidian tiles, 20 glossy colored home tiles, sunburst safe rings, gold arrows,
 * and embossed NOIR ZONE emblem) is rasterized ONCE per pixel size into an ImageBitmap cache so
 * every animated token/pulse/burst frame renders at a locked 60 FPS with minimal GPU work.
 *
 * IMPORTANT: The board itself ALWAYS remains completely stationary (never shakes, zooms, or rotates).
 */
@Composable
fun LudoBoardCanvas(
    state: LudoGameState,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "ludo_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.24f,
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

    // Offscreen bitmap cache keyed by exact pixel size
    var cachedBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var cachedSize by remember { mutableStateOf(IntSize.Zero) }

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
                    val (boardOrigin, boardSide) = computeBoardRect(size.width.toFloat(), size.height.toFloat())
                    val cell = boardSide / LudoBoardGeometry.BOARD_SIZE.toFloat()
                    var bestId: Int? = null
                    var bestDist = cell * 1.18f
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

        // Cache the full static vector board on first draw or resize for locked 60 FPS
        val boardImg = if (cachedBitmap != null && cachedSize == IntSize(pxW, pxH)) {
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
                drawLuxuryBoardStatic(boardOrigin, boardSide)
            }
            bmp.asImageBitmap().also {
                cachedBitmap = it
                cachedSize = IntSize(pxW, pxH)
            }
        }

        // Single GPU blit for the entire ornate static board
        drawImage(image = boardImg)

        // Subtle landing ripple on destination cell (board stays completely stationary!)
        rippleGlobalIdx?.let { gIdx ->
            val p = moveRippleProgress.value
            if (p < 1f) {
                val pos = LudoBoardGeometry.mainTrack[gIdx]
                val cx = boardOrigin.x + (pos.col + 0.5f) * cell
                val cy = boardOrigin.y + (pos.row + 0.5f) * cell
                drawCircle(
                    color = LudoBoardPalette.GoldBright.copy(alpha = (1f - p) * 0.78f),
                    radius = cell * (0.34f + p * 0.48f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 4f * (1f - p) + 1f),
                )
            }
        }

        // Dynamic 3D metallic glossy game tokens
        val rendered = allTokens.map { token ->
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

/**
 * Reserves sleek outer metallic frame margins around the exact 15x15 playable grid,
 * leaving room for the 3D beveled gold lower lip at the bottom edge.
 */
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
