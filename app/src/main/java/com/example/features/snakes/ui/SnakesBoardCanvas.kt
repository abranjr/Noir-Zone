package com.example.features.snakes.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.features.ludo.domain.LudoColor
import com.example.features.snakes.domain.SnakesBoardLayout
import com.example.features.snakes.domain.SnakesPlayer
import com.example.ui.theme.BambooFrameDark
import com.example.ui.theme.BambooFrameLight
import com.example.ui.theme.BambooFrameMid
import com.example.ui.theme.DarkWoodBrown
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight
import com.example.ui.theme.RicePaperCream
import com.example.ui.theme.TerracottaRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Handcrafted Deshi 10x10 Snakes & Ladders board with exact zigzag 1..100 numbers,
 * bamboo ladders, expressive curved folk-art snakes, and painted wooden pawns.
 */
@Composable
fun SnakesBoardCanvas(
    players: List<SnakesPlayer>,
    visualOverrides: Map<Int, Int> = emptyMap(),
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("snakes_board_canvas"),
    ) {
        val w = size.width
        val pad = w * 0.036f
        val side = w - pad * 2f
        val cell = side / 10f

        // Jointed bamboo outer frame
        drawRoundRect(
            brush = Brush.linearGradient(listOf(BambooFrameLight, BambooFrameMid, BambooFrameDark)),
            topLeft = Offset.Zero,
            size = Size(w, w),
            cornerRadius = CornerRadius(w * 0.042f, w * 0.042f),
        )

        // Exact 1..100 zigzag cells
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = cell * 0.28f
            textAlign = Paint.Align.LEFT
            color = android.graphics.Color.rgb(78, 49, 29)
        }
        val cellColors = listOf(RicePaperCream, MarigoldLight.copy(alpha = 0.72f), PaddyGreenLight.copy(alpha = 0.65f))
        for (num in 1..100) {
            val (r, c) = SnakesBoardLayout.cellToRowCol(num)
            val x = pad + c * cell
            val y = pad + r * cell
            val fill = when (num) {
                100 -> MarigoldYellow.copy(alpha = 0.55f)
                1 -> PaddyGreen.copy(alpha = 0.26f)
                else -> cellColors[(r + c) % cellColors.size]
            }
            drawRect(color = fill, topLeft = Offset(x, y), size = Size(cell, cell))
            drawRect(color = BambooFrameDark.copy(alpha = 0.24f), topLeft = Offset(x, y), size = Size(cell, cell), style = Stroke(1.2f))

            val label = if (lang == AppLanguage.BANGLA) BanglaUtils.toBanglaDigits(num) else num.toString()
            drawContext.canvas.nativeCanvas.drawText(label, x + cell * 0.10f, y + cell * 0.32f, textPaint)
        }

        // Bamboo ladders
        SnakesBoardLayout.ladders.forEach { (start, end) ->
            drawBambooLadder(cellCenter(pad, cell, start), cellCenter(pad, cell, end), cell)
        }

        // Expressive folk-art snakes
        SnakesBoardLayout.snakes.forEach { (head, tail) ->
            drawFolkSnake(cellCenter(pad, cell, head), cellCenter(pad, cell, tail), cell, head)
        }

        // Wooden pawns grouped by square
        val grouped = players.groupBy { visualOverrides[it.index] ?: it.position }
        grouped.forEach { (sq, list) ->
            val base = cellCenter(pad, cell, sq)
            list.forEachIndexed { i, p ->
                val off = if (list.size == 1) Offset.Zero else {
                    val angle = (2.0 * PI * i) / list.size
                    Offset((cos(angle) * cell * 0.18f).toFloat(), (sin(angle) * cell * 0.18f).toFloat())
                }
                val center = base + off
                val col = when (p.color) {
                    LudoColor.RED -> LudoRed
                    LudoColor.GREEN -> LudoGreen
                    LudoColor.BLUE -> LudoBlue
                    LudoColor.YELLOW -> LudoYellow
                }
                val r = cell * 0.24f
                drawCircle(DarkWoodBrown.copy(alpha = 0.30f), radius = r, center = Offset(center.x, center.y + 3f))
                drawCircle(Color.White, radius = r, center = center)
                drawCircle(col, radius = r * 0.78f, center = center)
                drawCircle(Color.White.copy(alpha = 0.72f), radius = r * 0.22f, center = Offset(center.x - r * 0.22f, center.y - r * 0.24f))
            }
        }
    }
}

private fun cellCenter(pad: Float, cell: Float, square: Int): Offset {
    val (r, c) = SnakesBoardLayout.cellToRowCol(square)
    return Offset(pad + (c + 0.5f) * cell, pad + (r + 0.5f) * cell)
}

private fun DrawScope.drawBambooLadder(start: Offset, end: Offset, cell: Float) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = (-dy / len) * (cell * 0.14f)
    val ny = (dx / len) * (cell * 0.14f)

    // Side rails
    val railW = (cell * 0.085f).coerceAtLeast(2.8f)
    drawLine(DarkWoodBrown.copy(alpha = 0.25f), Offset(start.x + nx, start.y + ny + 2f), Offset(end.x + nx, end.y + ny + 2f), railW, StrokeCap.Round)
    drawLine(DarkWoodBrown.copy(alpha = 0.25f), Offset(start.x - nx, start.y - ny + 2f), Offset(end.x - nx, end.y - ny + 2f), railW, StrokeCap.Round)
    drawLine(BambooFrameDark, Offset(start.x + nx, start.y + ny), Offset(end.x + nx, end.y + ny), railW, StrokeCap.Round)
    drawLine(BambooFrameDark, Offset(start.x - nx, start.y - ny), Offset(end.x - nx, end.y - ny), railW, StrokeCap.Round)

    // Cross rungs
    val rungs = (len / (cell * 0.42f)).toInt().coerceIn(3, 12)
    for (i in 1..rungs) {
        val t = i.toFloat() / (rungs + 1)
        val cx = start.x + dx * t
        val cy = start.y + dy * t
        drawLine(BambooFrameLight, Offset(cx + nx, cy + ny), Offset(cx - nx, cy - ny), railW * 0.72f, StrokeCap.Round)
    }
}

private fun DrawScope.drawFolkSnake(head: Offset, tail: Offset, cell: Float, seed: Int) {
    val dx = tail.x - head.x
    val dy = tail.y - head.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val wave = (if (seed % 2 == 0) 1f else -1f) * cell * 0.46f

    val c1 = Offset(head.x + dx * 0.30f + nx * wave, head.y + dy * 0.30f + ny * wave)
    val c2 = Offset(head.x + dx * 0.70f - nx * wave, head.y + dy * 0.70f - ny * wave)

    val path = Path().apply {
        moveTo(head.x, head.y)
        cubicTo(c1.x, c1.y, c2.x, c2.y, tail.x, tail.y)
    }
    val bodyW = (cell * 0.22f).coerceAtLeast(6f)
    val bodyColor = if (seed % 2 == 0) TerracottaRed else PaddyGreen
    val stripeColor = if (seed % 2 == 0) MarigoldYellow else Color(0xFFB6E6C6)

    drawPath(path, DarkWoodBrown.copy(alpha = 0.25f), style = Stroke(bodyW + 2f, cap = StrokeCap.Round))
    drawPath(path, bodyColor, style = Stroke(bodyW, cap = StrokeCap.Round))
    drawPath(path, stripeColor.copy(alpha = 0.65f), style = Stroke(bodyW * 0.36f, cap = StrokeCap.Round))

    // Expressive snake head & eyes
    drawCircle(bodyColor, radius = cell * 0.20f, center = head)
    drawCircle(Color.White, radius = cell * 0.055f, center = Offset(head.x - cell * 0.07f, head.y - cell * 0.05f))
    drawCircle(Color.White, radius = cell * 0.055f, center = Offset(head.x + cell * 0.07f, head.y - cell * 0.05f))
    drawCircle(DarkWoodBrown, radius = cell * 0.028f, center = Offset(head.x - cell * 0.07f, head.y - cell * 0.05f))
    drawCircle(DarkWoodBrown, radius = cell * 0.028f, center = Offset(head.x + cell * 0.07f, head.y - cell * 0.05f))
}
