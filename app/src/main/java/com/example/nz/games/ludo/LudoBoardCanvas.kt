package com.example.nz.games.ludo

import android.graphics.Paint
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Luxury Obsidian & Antique-Gold 3D Bevelled Ludo Board rendered cleanly on Compose Canvas.
 * Matches the iconic NOIR ZONE reference layout:
 *  - Top-Left: Crimson Red | Top-Right: Emerald Green
 *  - Bottom-Left: Electric Blue | Bottom-Right: Golden Yellow
 *  - Bevelled charcoal tiles, ornate floral mandalas, metallic gold directional arrows,
 *    and central "NOIR ZONE" emblem — zero board shake for crisp locked 60 FPS gameplay.
 */
@Composable
fun LudoBoardCanvas(
    state: LudoState,
    onTokenTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    boardSkinId: String = "ludo_b_obsidian",
    pieceSkinId: String = "ludo_p_classic",
) {
    val pulseTransition = rememberInfiniteTransition(label = "ludo_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_ring",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(state.phase, state.currentTurn, state.legalMoves, state.players) {
                detectTapGestures { tap ->
                    if (state.phase != LudoPhase.CHOOSE_TOKEN) return@detectTapGestures
                    val active = state.activePlayer
                    if (active.isAi) return@detectTapGestures
                    val boardSize = size.width.toFloat()
                    val pad = boardSize * 0.045f
                    val inner = boardSize - pad * 2f
                    val cell = inner / 15f

                    var bestIdx = -1
                    var bestDist = cell * 0.95f
                    state.legalMoves.forEach { idx ->
                        val (gx, gy) = LudoGeometry.tokenBoardPos(active.color, idx, active.tokens[idx])
                        val cx = pad + gx * cell
                        val cy = pad + gy * cell
                        val d = hypot(tap.x - cx, tap.y - cy)
                        if (d < bestDist) {
                            bestDist = d
                            bestIdx = idx
                        }
                    }
                    if (bestIdx >= 0) onTokenTap(bestIdx)
                }
            }
            .testTag("ludo_board_canvas"),
    ) {
        val boardW = size.width
        val (goldBright, goldMid, goldDark, obsidian, charcoal, tileTop, tileBot) = when (boardSkinId) {
            "ludo_b_forest" -> LudoDeckPalette(Color(0xFFA7F3D0), Color(0xFF34D399), Color(0xFF065F46), Color(0xFF0B241A), Color(0xFF143527), Color(0xFF1E4A37), Color(0xFF0F2C20))
            "ludo_b_ocean" -> LudoDeckPalette(Color(0xFFBAE6FD), Color(0xFF38BDF8), Color(0xFF075985), Color(0xFF082036), Color(0xFF0F3152), Color(0xFF19456E), Color(0xFF0D2842))
            "ludo_b_space" -> LudoDeckPalette(Color(0xFFE9D5FF), Color(0xFFA855F7), Color(0xFF4C1D95), Color(0xFF110C22), Color(0xFF1D1538), Color(0xFF281D4B), Color(0xFF140E29))
            "ludo_b_royal" -> LudoDeckPalette(Color(0xFFFFE599), Color(0xFFE0A82E), Color(0xFF6B142B), Color(0xFF2A0913), Color(0xFF3D101E), Color(0xFF4C1827), Color(0xFF290913))
            "ludo_b_marble" -> LudoDeckPalette(Color(0xFF007AFF), Color(0xFF64A6FF), Color(0xFFB0B8C4), Color(0xFFF2F4F8), Color(0xFFE4E8F0), Color(0xFFFFFFFF), Color(0xFFE2E6EE))
            else -> LudoDeckPalette(Color(0xFFF3D28A), Color(0xFFC99D4A), Color(0xFF7B5920), Color(0xFF141518), Color(0xFF1F2126), Color(0xFF2A2C32), Color(0xFF121316))
        }

        // Outer beveled frame
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(goldMid, goldDark, Color(0xFF2A2012))),
            topLeft = Offset(0f, 0f),
            size = Size(boardW, boardW),
            cornerRadius = CornerRadius(boardW * 0.045f, boardW * 0.045f),
        )
        // Raised playing deck
        val deckInset = boardW * 0.018f
        drawRoundRect(
            brush = Brush.linearGradient(listOf(charcoal, obsidian, obsidian)),
            topLeft = Offset(deckInset, deckInset),
            size = Size(boardW - deckInset * 2f, boardW - deckInset * 2f),
            cornerRadius = CornerRadius(boardW * 0.036f, boardW * 0.036f),
        )
        // Thin inner trim line
        val trimInset = boardW * 0.032f
        drawRoundRect(
            color = goldMid.copy(alpha = 0.72f),
            topLeft = Offset(trimInset, trimInset),
            size = Size(boardW - trimInset * 2f, boardW - trimInset * 2f),
            cornerRadius = CornerRadius(boardW * 0.026f, boardW * 0.026f),
            style = Stroke(width = boardW * 0.0035f),
        )

        val pad = boardW * 0.045f
        val inner = boardW - pad * 2f
        val cell = inner / 15f

        // Draw 4 corner metallic ornamental home yards
        drawHomeYard(LudoColor.RED, pad, pad, cell, charcoal)
        drawHomeYard(LudoColor.GREEN, pad + cell * 9f, pad, cell, charcoal)
        drawHomeYard(LudoColor.BLUE, pad, pad + cell * 9f, cell, charcoal)
        drawHomeYard(LudoColor.YELLOW, pad + cell * 9f, pad + cell * 9f, cell, charcoal)

        // Draw raised 3D outer track tiles
        LudoGeometry.mainTrack.forEachIndexed { idx, c ->
            val x = pad + c.col * cell
            val y = pad + c.row * cell
            drawBevelTile(x, y, cell, tileTop, tileBot)

            // Start squares tinted with player's glossy metallic ring
            when (idx) {
                0 -> drawSafeStarRing(x, y, cell, Color(LudoColor.RED.mainHex), filled = true)
                13 -> drawSafeStarRing(x, y, cell, Color(LudoColor.GREEN.mainHex), filled = true)
                26 -> drawSafeStarRing(x, y, cell, Color(LudoColor.YELLOW.mainHex), filled = true)
                39 -> drawSafeStarRing(x, y, cell, Color(LudoColor.BLUE.mainHex), filled = true)
                in LudoGeometry.safeIndices -> drawSafeStarRing(x, y, cell, goldBright, filled = false)
            }
        }

        // Draw glossy colored home stretch lanes
        LudoGeometry.homeStretches.forEach { (color, cells) ->
            val main = Color(color.mainHex)
            val deep = Color(color.deepHex)
            cells.forEach { c ->
                val x = pad + c.col * cell
                val y = pad + c.row * cell
                drawBevelTile(x, y, cell, main, deep)
            }
        }

        // Outer arm directional chevrons pointing into home stretches
        drawChevronArrow(pad + 0.5f * cell, pad + 7.5f * cell, 0f, cell * 0.24f, goldBright)
        drawChevronArrow(pad + 7.5f * cell, pad + 0.5f * cell, 90f, cell * 0.24f, goldBright)
        drawChevronArrow(pad + 14.5f * cell, pad + 7.5f * cell, 180f, cell * 0.24f, goldBright)
        drawChevronArrow(pad + 7.5f * cell, pad + 14.5f * cell, 270f, cell * 0.24f, goldBright)

        // Central 3×3 NOIR ZONE ornamental emblem
        drawCenterEmblem(pad + cell * 6f, pad + cell * 6f, cell * 3f, goldBright, goldMid, obsidian)

        // Corner pointer arrows around the central emblem
        drawDiagonalPointer(pad + 5.75f * cell, pad + 5.75f * cell, 45f, cell * 0.42f, goldBright)
        drawDiagonalPointer(pad + 9.25f * cell, pad + 5.75f * cell, 135f, cell * 0.42f, goldBright)
        drawDiagonalPointer(pad + 9.25f * cell, pad + 9.25f * cell, 225f, cell * 0.42f, goldBright)
        drawDiagonalPointer(pad + 5.75f * cell, pad + 9.25f * cell, 315f, cell * 0.42f, goldBright)

        // Draw tokens grouped gently so overlapping tokens offset cleanly
        val grouped = mutableMapOf<Pair<Int, Int>, MutableList<Triple<LudoPlayer, Int, Pair<Float, Float>>>>()
        state.players.forEach { pl ->
            pl.tokens.forEachIndexed { idx, step ->
                val pos = LudoGeometry.tokenBoardPos(pl.color, idx, step)
                val key = (pos.first * 10).toInt() to (pos.second * 10).toInt()
                grouped.getOrPut(key) { mutableListOf() }.add(Triple(pl, idx, pos))
            }
        }

        grouped.values.forEach { stack ->
            stack.forEachIndexed { si, (pl, idx, pos) ->
                val isLegal = state.phase == LudoPhase.CHOOSE_TOKEN &&
                    pl.seat == state.currentTurn &&
                    !pl.isAi &&
                    idx in state.legalMoves
                val offsetMag = if (stack.size > 1) cell * 0.14f else 0f
                val angle = (si * 2f * Math.PI / stack.size.coerceAtLeast(1)).toFloat()
                val cx = pad + pos.first * cell + cos(angle) * offsetMag
                val cy = pad + pos.second * cell + sin(angle) * offsetMag
                drawToken(
                    cx = cx,
                    cy = cy,
                    radius = cell * if (stack.size > 1) 0.31f else 0.36f,
                    color = pl.color,
                    isLegal = isLegal,
                    pulse = pulse,
                    pieceSkinId = pieceSkinId,
                )
            }
        }
    }
}

private data class LudoDeckPalette(
    val goldBright: Color,
    val goldMid: Color,
    val goldDark: Color,
    val obsidian: Color,
    val charcoal: Color,
    val tileTop: Color,
    val tileBot: Color,
)

private fun DrawScope.drawHomeYard(
    color: LudoColor,
    left: Float,
    top: Float,
    cell: Float,
    charcoal: Color,
) {
    val yardSize = cell * 6f
    val main = Color(color.mainHex)
    val glow = Color(color.glowHex)
    val deep = Color(color.deepHex)
    val inset = cell * 0.24f

    // Dark recessed corner frame
    drawRoundRect(
        color = charcoal,
        topLeft = Offset(left + inset * 0.4f, top + inset * 0.4f),
        size = Size(yardSize - inset * 0.8f, yardSize - inset * 0.8f),
        cornerRadius = CornerRadius(cell * 0.35f, cell * 0.35f),
    )
    // Ornate metallic colored double-frame border
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(glow, main, deep),
            start = Offset(left, top),
            end = Offset(left + yardSize, top + yardSize),
        ),
        topLeft = Offset(left + inset, top + inset),
        size = Size(yardSize - inset * 2f, yardSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.25f, cell * 0.25f),
        style = Stroke(width = cell * 0.14f),
    )
    drawRoundRect(
        color = main.copy(alpha = 0.50f),
        topLeft = Offset(left + inset * 2.0f, top + inset * 2.0f),
        size = Size(yardSize - inset * 4.0f, yardSize - inset * 4.0f),
        cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f),
        style = Stroke(width = cell * 0.055f),
    )

    // Central floral mandala linework
    val cx = left + yardSize / 2f
    val cy = top + yardSize / 2f
    val petalCount = 12
    val petalLen = cell * 1.48f
    for (i in 0 until petalCount) {
        val deg = i * (360f / petalCount)
        rotate(deg, pivot = Offset(cx, cy)) {
            val petal = Path().apply {
                moveTo(cx, cy - cell * 0.46f)
                quadraticTo(cx + cell * 0.34f, cy - cell * 1.02f, cx, cy - petalLen)
                quadraticTo(cx - cell * 0.34f, cy - cell * 1.02f, cx, cy - cell * 0.46f)
                close()
            }
            drawPath(petal, main.copy(alpha = 0.20f))
            drawPath(petal, glow.copy(alpha = 0.72f), style = Stroke(width = cell * 0.045f))
            drawCircle(glow.copy(alpha = 0.5f), radius = cell * 0.05f, center = Offset(cx, cy - cell * 1.05f))
        }
    }
    drawCircle(main.copy(alpha = 0.22f), radius = cell * 0.52f, center = Offset(cx, cy))
    drawCircle(glow.copy(alpha = 0.85f), radius = cell * 0.52f, center = Offset(cx, cy), style = Stroke(width = cell * 0.06f))
    drawCircle(main.copy(alpha = 0.65f), radius = cell * 0.28f, center = Offset(cx, cy), style = Stroke(width = cell * 0.045f))

    // 4 subtle recessed token base pads
    LudoGeometry.baseSlots(color).forEach { (gx, gy) ->
        val sx = (left / cell - (left / cell).toInt() + gx) // unused
        val px = left + (gx - when (color) {
            LudoColor.GREEN, LudoColor.YELLOW -> 9f
            else -> 0f
        }) * cell
        val py = top + (gy - when (color) {
            LudoColor.BLUE, LudoColor.YELLOW -> 9f
            else -> 0f
        }) * cell
        if (sx >= -1000f) {
            drawCircle(Color(0xFF0E0F12), radius = cell * 0.44f, center = Offset(px, py))
            drawCircle(main.copy(alpha = 0.65f), radius = cell * 0.44f, center = Offset(px, py), style = Stroke(width = cell * 0.06f))
        }
    }
}

private fun DrawScope.drawBevelTile(
    x: Float,
    y: Float,
    cell: Float,
    topColor: Color,
    bottomColor: Color,
) {
    val gap = cell * 0.065f
    val cr = CornerRadius(cell * 0.14f, cell * 0.14f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(topColor, bottomColor), startY = y, endY = y + cell),
        topLeft = Offset(x + gap, y + gap),
        size = Size(cell - gap * 2f, cell - gap * 2f),
        cornerRadius = cr,
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.14f),
        topLeft = Offset(x + gap, y + gap),
        size = Size(cell - gap * 2f, cell - gap * 2f),
        cornerRadius = cr,
        style = Stroke(width = cell * 0.03f),
    )
}

private fun DrawScope.drawSafeStarRing(
    x: Float,
    y: Float,
    cell: Float,
    ringColor: Color,
    filled: Boolean,
) {
    val cx = x + cell / 2f
    val cy = y + cell / 2f
    val outer = cell * 0.36f
    val inner = cell * 0.25f
    if (filled) {
        drawCircle(ringColor.copy(alpha = 0.85f), radius = inner, center = Offset(cx, cy))
    }
    // Ornamental dashed sunburst ring matching the reference board
    for (i in 0 until 16) {
        val rad = Math.toRadians(i * 22.5)
        drawLine(
            color = ringColor.copy(alpha = 0.92f),
            start = Offset(cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat()),
            end = Offset(cx + (outer * cos(rad)).toFloat(), cy + (outer * sin(rad)).toFloat()),
            strokeWidth = cell * 0.048f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawChevronArrow(
    cx: Float,
    cy: Float,
    deg: Float,
    size: Float,
    color: Color,
) {
    rotate(deg, pivot = Offset(cx, cy)) {
        val path = Path().apply {
            moveTo(cx - size * 0.45f, cy - size * 0.72f)
            lineTo(cx + size * 0.45f, cy)
            lineTo(cx - size * 0.45f, cy + size * 0.72f)
        }
        drawPath(path, color, style = Stroke(width = size * 0.36f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawDiagonalPointer(
    cx: Float,
    cy: Float,
    deg: Float,
    len: Float,
    color: Color,
) {
    rotate(deg, pivot = Offset(cx, cy)) {
        drawLine(color, Offset(cx - len, cy), Offset(cx + len * 0.4f, cy), strokeWidth = len * 0.19f, cap = StrokeCap.Round)
        val head = Path().apply {
            moveTo(cx + len * 0.75f, cy)
            lineTo(cx + len * 0.1f, cy - len * 0.35f)
            lineTo(cx + len * 0.1f, cy + len * 0.35f)
            close()
        }
        drawPath(head, color)
    }
}

private fun DrawScope.drawCenterEmblem(
    left: Float,
    top: Float,
    span: Float,
    goldBright: Color,
    goldMid: Color,
    obsidian: Color,
) {
    val cx = left + span / 2f
    val cy = top + span / 2f
    val petals = 12
    for (i in 0 until petals) {
        rotate(i * (360f / petals), pivot = Offset(cx, cy)) {
            val path = Path().apply {
                moveTo(cx, cy - span * 0.25f)
                quadraticTo(cx + span * 0.14f, cy - span * 0.42f, cx, cy - span * 0.56f)
                quadraticTo(cx - span * 0.14f, cy - span * 0.42f, cx, cy - span * 0.25f)
                close()
            }
            drawPath(path, obsidian)
            drawPath(path, goldBright, style = Stroke(width = span * 0.020f))
        }
    }
    // Outer antique gold bezel
    drawCircle(
        brush = Brush.radialGradient(listOf(goldBright, goldMid), center = Offset(cx, cy), radius = span * 0.36f),
        radius = span * 0.36f,
        center = Offset(cx, cy),
    )
    drawCircle(obsidian, radius = span * 0.315f, center = Offset(cx, cy))
    drawCircle(goldBright.copy(alpha = 0.75f), radius = span * 0.295f, center = Offset(cx, cy), style = Stroke(width = span * 0.012f))

    val paint = Paint().apply {
        color = android.graphics.Color.rgb(245, 214, 140)
        textSize = span * 0.145f
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        letterSpacing = 0.08f
    }
    drawContext.canvas.nativeCanvas.drawText("NOIR", cx, cy - span * 0.025f, paint)
    drawContext.canvas.nativeCanvas.drawText("ZONE", cx, cy + span * 0.125f, paint)
}

private fun DrawScope.drawToken(
    cx: Float,
    cy: Float,
    radius: Float,
    color: LudoColor,
    isLegal: Boolean,
    pulse: Float,
    pieceSkinId: String = "ludo_p_classic",
) {
    val main = Color(color.mainHex)
    val glow = Color(color.glowHex)
    val deep = Color(color.deepHex)
    val rimColor = when (pieceSkinId) {
        "ludo_p_crystal" -> Color(0xFFA5F3FC)
        "ludo_p_galaxy" -> Color(0xFFD8B4FE)
        "ludo_p_animal" -> Color(0xFFFDE68A)
        "ludo_p_legend" -> Color(0xFFFFD166)
        else -> Color(0xFFF3D28A)
    }

    if (isLegal) {
        val ringR = radius * (1.26f + pulse * 0.36f)
        drawCircle(
            color = Color(0xFFFFE082).copy(alpha = 0.90f - pulse * 0.45f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = radius * 0.20f),
        )
    }

    // Contact shadow
    drawCircle(Color.Black.copy(alpha = 0.50f), radius = radius * 0.96f, center = Offset(cx, cy + radius * 0.18f))
    // Outer metallic ring
    drawCircle(rimColor, radius = radius, center = Offset(cx, cy))
    // Glossy domed pawn body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow, main, deep),
            center = Offset(cx - radius * 0.28f, cy - radius * 0.30f),
            radius = radius * 1.15f,
        ),
        radius = radius * 0.84f,
        center = Offset(cx, cy),
    )
    when (pieceSkinId) {
        "ludo_p_crystal" -> drawCircle(Color.White.copy(alpha = 0.72f), radius = radius * 0.44f, center = Offset(cx, cy), style = Stroke(width = radius * 0.14f))
        "ludo_p_galaxy" -> drawCircle(Color(0xFFE9D5FF), radius = radius * 0.30f, center = Offset(cx, cy))
        "ludo_p_legend" -> drawCircle(Color(0xFFFFD166), radius = radius * 0.34f, center = Offset(cx, cy), style = Stroke(width = radius * 0.16f))
    }
    // Specular highlight dot
    drawCircle(Color.White.copy(alpha = 0.68f), radius = radius * 0.24f, center = Offset(cx - radius * 0.26f, cy - radius * 0.28f))
}
