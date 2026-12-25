package com.example.features.carrom.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.features.carrom.domain.CarromCoin
import com.example.features.carrom.domain.CarromCoinType
import com.example.features.carrom.domain.CarromConstants
import com.example.features.carrom.domain.CarromGameState
import com.example.features.carrom.domain.CarromPhase
import com.example.features.carrom.domain.CarromShotCommand
import com.example.ui.theme.DarkWoodBrown
import com.example.ui.theme.DarkWoodLight
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.TerracottaRed
import kotlin.math.hypot

/**
 * Handcrafted wooden Deshi Carrom board with smooth ivory surface, Bengali center alpona,
 * natural contact shadows, baseline arrows, and pull-back slingshot aiming.
 */
@Composable
fun CarromBoardCanvas(
    state: CarromGameState,
    canInteract: Boolean,
    onShoot: (CarromShotCommand) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("carrom_board_canvas")
            .pointerInput(state.phase, state.currentPlayerIndex, canInteract, state.striker.x, state.striker.y) {
                if (!canInteract || state.phase != CarromPhase.AIMING) return@pointerInput
                detectDragGestures(
                    onDragStart = { start ->
                        dragStart = start
                        dragCurrent = start
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        dragCurrent = change.position
                    },
                    onDragEnd = {
                        val s = dragStart
                        val e = dragCurrent
                        dragStart = null
                        dragCurrent = null
                        if (s != null && e != null) {
                            val pullX = s.x - e.x
                            val pullY = s.y - e.y
                            val pullLen = hypot(pullX, pullY)
                            val maxPull = size.width * 0.28f
                            if (pullLen > 14f) {
                                val power = (pullLen / maxPull).coerceIn(0.18f, 1.0f)
                                onShoot(
                                    CarromShotCommand(
                                        strikerX = state.striker.x,
                                        dirX = pullX / pullLen,
                                        dirY = pullY / pullLen,
                                        power = power,
                                    ),
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        dragStart = null
                        dragCurrent = null
                    },
                )
            },
    ) {
        val w = size.width
        val frame = w * 0.068f
        val playSide = w - frame * 2f
        val ox = frame
        val oy = frame

        // 1. Handcrafted Dark Wood Brown outer frame with warm beveled highlight
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(DarkWoodLight, DarkWoodBrown, Color(0xFF311E11)),
                start = Offset.Zero,
                end = Offset(w, w),
            ),
            topLeft = Offset.Zero,
            size = Size(w, w),
            cornerRadius = CornerRadius(w * 0.052f, w * 0.052f),
        )
        drawRoundRect(
            color = MarigoldYellow.copy(alpha = 0.26f),
            topLeft = Offset(frame * 0.25f, frame * 0.25f),
            size = Size(w - frame * 0.5f, w - frame * 0.5f),
            cornerRadius = CornerRadius(w * 0.042f, w * 0.042f),
            style = Stroke(width = 2.2f),
        )

        // 2. Smooth polished plywood playing surface
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFBF0), Color(0xFFF3E2C1), Color(0xFFE7CFA4)),
                center = Offset(w * 0.5f, w * 0.5f),
                radius = playSide * 0.72f,
            ),
            topLeft = Offset(ox, oy),
            size = Size(playSide, playSide),
            cornerRadius = CornerRadius(w * 0.025f, w * 0.025f),
        )

        // 3. Corner pockets (deep recessed wood holes)
        val pocketR = CarromConstants.POCKET_RADIUS * playSide
        CarromConstants.pockets.forEach { (px, py) ->
            val c = Offset(ox + px * playSide, oy + py * playSide)
            drawCircle(color = DarkWoodBrown.copy(alpha = 0.45f), radius = pocketR + 3f, center = c)
            drawCircle(color = Color(0xFF1D130C), radius = pocketR, center = c)
            drawCircle(color = Color(0xFF0A0604), radius = pocketR * 0.78f, center = Offset(c.x, c.y + 1.5f))
        }

        // 4. Center Alpona circle & diagonal Bengali corner arrows
        drawCarromMarkings(ox, oy, playSide)

        // 5. Aiming slingshot guide line
        val s = dragStart
        val e = dragCurrent
        if (canInteract && state.phase == CarromPhase.AIMING && s != null && e != null) {
            val pullX = s.x - e.x
            val pullY = s.y - e.y
            val pullLen = hypot(pullX, pullY)
            if (pullLen > 12f) {
                val power = (pullLen / (w * 0.28f)).coerceIn(0.18f, 1.0f)
                val sc = Offset(ox + state.striker.x * playSide, oy + state.striker.y * playSide)
                val guideLen = playSide * (0.18f + power * 0.38f)
                val endPt = Offset(sc.x + (pullX / pullLen) * guideLen, sc.y + (pullY / pullLen) * guideLen)
                drawLine(
                    color = TerracottaRed.copy(alpha = 0.85f),
                    start = sc,
                    end = endPt,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                )
                drawCircle(
                    color = MarigoldYellow.copy(alpha = 0.90f),
                    radius = 10f + power * 10f,
                    center = sc,
                    style = Stroke(width = 4f),
                )
            }
        }

        // 6. Coins with grounded wooden shadows
        state.coins.forEach { coin ->
            if (!coin.pocketed) {
                drawCarromPiece(coin, ox, oy, playSide)
            }
        }

        // 7. Active striker
        if (!state.striker.pocketed) {
            drawCarromPiece(state.striker, ox, oy, playSide)
        }
    }
}

private fun DrawScope.drawCarromMarkings(ox: Float, oy: Float, side: Float) {
    val center = Offset(ox + side * 0.5f, oy + side * 0.5f)
    val ink = DarkWoodBrown.copy(alpha = 0.72f)

    // Center Alpona star medallion
    drawCircle(color = TerracottaRed.copy(alpha = 0.14f), radius = side * 0.14f, center = center)
    drawCircle(color = TerracottaRed.copy(alpha = 0.75f), radius = side * 0.14f, center = center, style = Stroke(width = 3f))
    drawCircle(color = ink, radius = side * 0.115f, center = center, style = Stroke(width = 1.6f))
    for (i in 0 until 8) {
        rotate(degrees = i * 45f, pivot = center) {
            val col = if (i % 2 == 0) TerracottaRed.copy(alpha = 0.72f) else DarkWoodBrown.copy(alpha = 0.65f)
            drawLine(col, Offset(center.x, center.y - side * 0.032f), Offset(center.x, center.y - side * 0.115f), strokeWidth = 3f, cap = StrokeCap.Round)
        }
    }
    drawCircle(color = TerracottaRed, radius = side * 0.032f, center = center)
    drawCircle(color = MarigoldYellow, radius = side * 0.015f, center = center)

    // Top & bottom striker baselines with terracotta end circles
    listOf(CarromConstants.TOP_BASELINE_Y, CarromConstants.BOTTOM_BASELINE_Y).forEach { yNorm ->
        val y = oy + yNorm * side
        val x0 = ox + CarromConstants.BASELINE_MIN_X * side
        val x1 = ox + CarromConstants.BASELINE_MAX_X * side
        val barH = side * 0.056f
        drawLine(ink, Offset(x0, y - barH * 0.5f), Offset(x1, y - barH * 0.5f), strokeWidth = 2.6f)
        drawLine(ink, Offset(x0, y + barH * 0.5f), Offset(x1, y + barH * 0.5f), strokeWidth = 2.6f)
        drawCircle(color = TerracottaRed, radius = barH * 0.52f, center = Offset(x0, y))
        drawCircle(color = TerracottaRed, radius = barH * 0.52f, center = Offset(x1, y))
        drawCircle(color = ink, radius = barH * 0.52f, center = Offset(x0, y), style = Stroke(2f))
        drawCircle(color = ink, radius = barH * 0.52f, center = Offset(x1, y), style = Stroke(2f))
    }

    // Left & right side decorative baselines
    listOf(0.195f, 0.805f).forEach { xNorm ->
        val x = ox + xNorm * side
        val y0 = oy + 0.24f * side
        val y1 = oy + 0.76f * side
        drawLine(ink.copy(alpha = 0.42f), Offset(x, y0), Offset(x, y1), strokeWidth = 1.6f)
    }

    // Corner diagonal arrows pointing to each pocket
    val arrows = listOf(
        Offset(ox + 0.14f * side, oy + 0.14f * side) to Offset(ox + 0.34f * side, oy + 0.34f * side),
        Offset(ox + 0.86f * side, oy + 0.14f * side) to Offset(ox + 0.66f * side, oy + 0.34f * side),
        Offset(ox + 0.14f * side, oy + 0.86f * side) to Offset(ox + 0.34f * side, oy + 0.66f * side),
        Offset(ox + 0.86f * side, oy + 0.86f * side) to Offset(ox + 0.66f * side, oy + 0.66f * side),
    )
    arrows.forEach { (start, end) ->
        drawLine(ink.copy(alpha = 0.55f), start, end, strokeWidth = 2.2f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawCarromPiece(coin: CarromCoin, ox: Float, oy: Float, side: Float) {
    val c = Offset(ox + coin.x * side, oy + coin.y * side)
    val r = coin.radius * side
    drawCircle(color = DarkWoodBrown.copy(alpha = 0.30f), radius = r * 1.02f, center = Offset(c.x + 1.5f, c.y + 3.2f))

    val (light, mid, rim) = when (coin.type) {
        CarromCoinType.WHITE -> Triple(Color(0xFFFFFDF7), Color(0xFFE7D3A8), Color(0xFF9C7E4C))
        CarromCoinType.BLACK -> Triple(Color(0xFF564942), Color(0xFF231C18), Color(0xFF0E0A08))
        CarromCoinType.QUEEN -> Triple(Color(0xFFF0604E), Color(0xFFB71C1C), Color(0xFF6B0E0E))
        CarromCoinType.STRIKER -> Triple(Color(0xFFFFF8E1), Color(0xFF0E7490), Color(0xFF084B5E))
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(light, mid, rim),
            center = Offset(c.x - r * 0.28f, c.y - r * 0.28f),
            radius = r * 1.45f,
        ),
        radius = r,
        center = c,
    )
    drawCircle(color = rim, radius = r, center = c, style = Stroke(width = 1.8f))
    if (coin.type == CarromCoinType.STRIKER) {
        drawCircle(color = MarigoldYellow, radius = r * 0.62f, center = c, style = Stroke(width = 2.4f))
        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = r * 0.24f, center = c)
    } else {
        drawCircle(color = Color.White.copy(alpha = if (coin.type == CarromCoinType.BLACK) 0.22f else 0.42f), radius = r * 0.62f, center = c, style = Stroke(width = 1.4f))
    }
}
