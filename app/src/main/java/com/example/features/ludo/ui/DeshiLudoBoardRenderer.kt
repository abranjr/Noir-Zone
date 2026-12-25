package com.example.features.ludo.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.features.ludo.domain.LudoBoardGeometry
import com.example.features.ludo.domain.LudoColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal object DeshiBoardPalette {
    val BambooLight = Color(0xFFD5A96C)
    val BambooMid = Color(0xFFAE7E46)
    val BambooDark = Color(0xFF7A5328)
    val BambooGoldLight = Color(0xFFF6D984)
    val BambooGoldMid = Color(0xFFD4A23E)
    val BambooGoldDark = Color(0xFF91671D)

    val PaperBase = Color(0xFFFFFCF5)
    val PaperWarm = Color(0xFFFFF3DD)
    val TileFill = Color(0xFFFFFAF0)
    val TileBorder = Color(0xFFDCC9AE)
    val InkWarm = Color(0xFF2B2118)

    val MarigoldBright = Color(0xFFFBBF24)
    val MarigoldRich = Color(0xFFD97706)
    val MarigoldSoft = Color(0xFFFFF0BF)
    val TerracottaAlert = Color(0xFFD84315)

    data class DeshiTone(
        val light: Color,
        val primary: Color,
        val dark: Color,
        val courtyardSoft: Color,
        val alpona: Color,
    )

    val Red = DeshiTone(
        light = Color(0xFFF26D63),
        primary = Color(0xFFD9382E),
        dark = Color(0xFF9B2119),
        courtyardSoft = Color(0xFFFFEAE7),
        alpona = Color(0xFFF4B6AF),
    )

    val Green = DeshiTone(
        light = Color(0xFF4FBE7A),
        primary = Color(0xFF1E8A4C),
        dark = Color(0xFF125A31),
        courtyardSoft = Color(0xFFE3F6EA),
        alpona = Color(0xFFA2DDB7),
    )

    val Yellow = DeshiTone(
        light = Color(0xFFF9C846),
        primary = Color(0xFFE59D00),
        dark = Color(0xFF9E6A00),
        courtyardSoft = Color(0xFFFFF5D4),
        alpona = Color(0xFFF4D378),
    )

    val Blue = DeshiTone(
        light = Color(0xFF5CA2EE),
        primary = Color(0xFF1B6AC9),
        dark = Color(0xFF104587),
        courtyardSoft = Color(0xFFE4F0FD),
        alpona = Color(0xFFA8CBF5),
    )

    fun tone(color: LudoColor): DeshiTone = when (color) {
        LudoColor.RED -> Red
        LudoColor.GREEN -> Green
        LudoColor.YELLOW -> Yellow
        LudoColor.BLUE -> Blue
    }
}

/**
 * Renders the warm cream & bamboo Deshi village courtyard ("উঠোন") 15x15 Ludo board.
 * Rasterized once per (size, bambooTrim) into an ImageBitmap cache for locked 60 FPS gameplay.
 */
internal fun DrawScope.drawDeshiBoardStatic(
    boardOrigin: Offset,
    boardSide: Float,
    bambooTrim: Boolean,
) {
    val w = size.width
    val h = size.height
    val outerCorner = w * 0.036f
    val lipDepth = w * 0.020f
    val frameLight = if (bambooTrim) DeshiBoardPalette.BambooGoldLight else DeshiBoardPalette.BambooLight
    val frameMid = if (bambooTrim) DeshiBoardPalette.BambooGoldMid else DeshiBoardPalette.BambooMid
    val frameDark = if (bambooTrim) DeshiBoardPalette.BambooGoldDark else DeshiBoardPalette.BambooDark

    // 1. Soft 3D lower bamboo rim lip
    drawRoundRect(
        color = frameDark,
        topLeft = Offset(0f, h - lipDepth * 2.4f),
        size = Size(w, lipDepth * 2.4f),
        cornerRadius = CornerRadius(outerCorner, outerCorner),
    )

    // Main woven bamboo outer slab
    val bodyH = h - lipDepth * 0.9f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(frameLight, frameMid, frameDark.copy(alpha = 0.92f)),
            start = Offset.Zero,
            end = Offset(w, bodyH),
        ),
        topLeft = Offset.Zero,
        size = Size(w, bodyH),
        cornerRadius = CornerRadius(outerCorner, outerCorner),
    )

    // Subtle bamboo segment notches along outer frame
    val notchColor = frameDark.copy(alpha = 0.28f)
    val notchStroke = (w * 0.004f).coerceAtLeast(1.2f)
    listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
        val x = w * frac
        val y = bodyH * frac
        drawLine(notchColor, Offset(x, 0f), Offset(x, boardOrigin.y * 0.72f), strokeWidth = notchStroke)
        drawLine(notchColor, Offset(x, boardOrigin.y + boardSide + boardOrigin.y * 0.28f), Offset(x, bodyH), strokeWidth = notchStroke)
        drawLine(notchColor, Offset(0f, y), Offset(boardOrigin.x * 0.72f, y), strokeWidth = notchStroke)
        drawLine(notchColor, Offset(boardOrigin.x + boardSide + boardOrigin.x * 0.28f, y), Offset(w, y), strokeWidth = notchStroke)
    }

    // Inner bright rim highlight
    drawRoundRect(
        color = Color.White.copy(alpha = if (bambooTrim) 0.52f else 0.36f),
        topLeft = Offset(2f, 2f),
        size = Size(w - 4f, bodyH - 4f),
        cornerRadius = CornerRadius(outerCorner, outerCorner),
        style = Stroke(width = (w * 0.004f).coerceAtLeast(1.4f)),
    )

    val cell = boardSide / LudoBoardGeometry.BOARD_SIZE.toFloat()
    val ox = boardOrigin.x
    val oy = boardOrigin.y
    val pad = cell * 0.12f

    // 2. Warm ivory courtyard paper bed behind the 15x15 grid
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(DeshiBoardPalette.PaperBase, DeshiBoardPalette.PaperWarm, DeshiBoardPalette.PaperBase),
            startY = oy - pad,
            endY = oy + boardSide + pad,
        ),
        topLeft = Offset(ox - pad, oy - pad),
        size = Size(boardSide + pad * 2f, boardSide + pad * 2f),
        cornerRadius = CornerRadius(cell * 0.20f, cell * 0.20f),
    )
    drawRoundRect(
        color = frameDark.copy(alpha = 0.45f),
        topLeft = Offset(ox - pad, oy - pad),
        size = Size(boardSide + pad * 2f, boardSide + pad * 2f),
        cornerRadius = CornerRadius(cell * 0.20f, cell * 0.20f),
        style = Stroke(width = (cell * 0.04f).coerceAtLeast(1.4f)),
    )

    // 3. Four warm Deshi corner yards
    drawDeshiYard(LudoColor.RED, ox, oy, cell)
    drawDeshiYard(LudoColor.GREEN, ox + 9f * cell, oy, cell)
    drawDeshiYard(LudoColor.BLUE, ox, oy + 9f * cell, cell)
    drawDeshiYard(LudoColor.YELLOW, ox + 9f * cell, oy + 9f * cell, cell)

    // 4. All 52 main track tiles
    LudoBoardGeometry.mainTrack.forEachIndexed { idx, pos ->
        val tl = Offset(ox + pos.col * cell, oy + pos.row * cell)
        val center = Offset(tl.x + cell * 0.5f, tl.y + cell * 0.5f)
        val startTone = when (idx) {
            LudoColor.RED.startIndex -> DeshiBoardPalette.Red
            LudoColor.GREEN.startIndex -> DeshiBoardPalette.Green
            LudoColor.YELLOW.startIndex -> DeshiBoardPalette.Yellow
            LudoColor.BLUE.startIndex -> DeshiBoardPalette.Blue
            else -> null
        }
        val isStarSafe = idx in LudoBoardGeometry.starSafeIndices

        when {
            startTone != null -> {
                drawDeshiColoredTile(tl, cell, startTone)
                drawDeshiStartEmblem(center, cell)
            }
            isStarSafe -> {
                drawDeshiPaperTile(tl, cell, fill = DeshiBoardPalette.MarigoldSoft, border = DeshiBoardPalette.MarigoldBright.copy(alpha = 0.72f))
                drawDeshiStar(center, cell * 0.31f, DeshiBoardPalette.MarigoldRich, DeshiBoardPalette.MarigoldBright)
            }
            else -> drawDeshiPaperTile(tl, cell, fill = DeshiBoardPalette.TileFill, border = DeshiBoardPalette.TileBorder)
        }
    }

    // 5. All 20 colored home stretch tiles
    LudoBoardGeometry.homeStretches.forEach { (color, cells) ->
        val tone = DeshiBoardPalette.tone(color)
        cells.forEach { pos ->
            drawDeshiColoredTile(Offset(ox + pos.col * cell, oy + pos.row * cell), cell, tone)
        }
    }

    // 6. Directional arm entry arrows guiding players toward their home lane
    drawDeshiChevron(Offset(ox + 7.5f * cell, oy + 0.5f * cell), cell, 180f, DeshiBoardPalette.Green.primary)
    drawDeshiChevron(Offset(ox + 14.5f * cell, oy + 7.5f * cell), cell, -90f, DeshiBoardPalette.Yellow.dark)
    drawDeshiChevron(Offset(ox + 7.5f * cell, oy + 14.5f * cell), cell, 0f, DeshiBoardPalette.Blue.primary)
    drawDeshiChevron(Offset(ox + 0.5f * cell, oy + 7.5f * cell), cell, 90f, DeshiBoardPalette.Red.primary)

    // 7. Central 3x3 4-color home triangles + warm cream/marigold Noir Zone medallion
    drawDeshiCenterCourt(Offset(ox + 7.5f * cell, oy + 7.5f * cell), cell)
}

private fun DrawScope.drawDeshiYard(
    color: LudoColor,
    left: Float,
    top: Float,
    cell: Float,
) {
    val tone = DeshiBoardPalette.tone(color)
    val yardSize = cell * 6f
    val outerPad = cell * 0.14f
    val x0 = left + outerPad
    val y0 = top + outerPad
    val s = yardSize - outerPad * 2f
    val corner = cell * 0.34f

    // Solid warm player-color outer yard border card
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(tone.light, tone.primary, tone.dark),
            start = Offset(x0, y0),
            end = Offset(x0 + s, y0 + s),
        ),
        topLeft = Offset(x0, y0),
        size = Size(s, s),
        cornerRadius = CornerRadius(corner, corner),
    )

    // Sunlit inner cream courtyard plate
    val inset = cell * 0.62f
    val ix0 = left + inset
    val iy0 = top + inset
    val innerS = yardSize - inset * 2f
    val innerCorner = cell * 0.28f
    drawRoundRect(
        color = tone.courtyardSoft,
        topLeft = Offset(ix0, iy0),
        size = Size(innerS, innerS),
        cornerRadius = CornerRadius(innerCorner, innerCorner),
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.72f),
        topLeft = Offset(ix0, iy0),
        size = Size(innerS, innerS),
        cornerRadius = CornerRadius(innerCorner, innerCorner),
        style = Stroke(width = (cell * 0.055f).coerceAtLeast(1.8f)),
    )

    // Subtle traditional alpona petal ring at the center of the yard
    val yardCenter = Offset(left + yardSize * 0.5f, top + yardSize * 0.5f)
    val motifR = cell * 1.48f
    for (i in 0 until 8) {
        rotate(degrees = i * 45f, pivot = yardCenter) {
            val petal = Path().apply {
                moveTo(yardCenter.x, yardCenter.y - motifR * 0.26f)
                cubicTo(
                    yardCenter.x - motifR * 0.24f, yardCenter.y - motifR * 0.60f,
                    yardCenter.x - motifR * 0.14f, yardCenter.y - motifR * 0.96f,
                    yardCenter.x, yardCenter.y - motifR,
                )
                cubicTo(
                    yardCenter.x + motifR * 0.14f, yardCenter.y - motifR * 0.96f,
                    yardCenter.x + motifR * 0.24f, yardCenter.y - motifR * 0.60f,
                    yardCenter.x, yardCenter.y - motifR * 0.26f,
                )
                close()
            }
            drawPath(petal, color = tone.alpona.copy(alpha = 0.36f))
        }
    }
    drawCircle(
        color = tone.alpona.copy(alpha = 0.55f),
        radius = motifR * 0.26f,
        center = yardCenter,
        style = Stroke(width = (cell * 0.032f).coerceAtLeast(1.0f)),
    )

    // Crisp recessed base seats matching exact LudoBoardGeometry.basePositions
    LudoBoardGeometry.basePositions.getValue(color).forEach { pos ->
        val px = left + ((pos.col % 9) + 0.5f) * cell
        val py = top + ((pos.row % 9) + 0.5f) * cell
        val r = cell * 0.45f
        drawCircle(color = tone.dark.copy(alpha = 0.14f), radius = r, center = Offset(px, py + cell * 0.03f))
        drawCircle(color = DeshiBoardPalette.PaperBase, radius = r, center = Offset(px, py))
        drawCircle(
            color = tone.primary.copy(alpha = 0.85f),
            radius = r,
            center = Offset(px, py),
            style = Stroke(width = (cell * 0.055f).coerceAtLeast(1.6f)),
        )
        drawCircle(
            color = tone.alpona.copy(alpha = 0.65f),
            radius = r * 0.72f,
            center = Offset(px, py),
            style = Stroke(width = (cell * 0.025f).coerceAtLeast(0.9f)),
        )
    }
}

private fun DrawScope.drawDeshiPaperTile(
    topLeft: Offset,
    cell: Float,
    fill: Color,
    border: Color,
) {
    val gap = (cell * 0.045f).coerceAtLeast(1.0f)
    val s = cell - gap * 2f
    val cr = CornerRadius(cell * 0.14f, cell * 0.14f)
    drawRoundRect(
        color = fill,
        topLeft = Offset(topLeft.x + gap, topLeft.y + gap),
        size = Size(s, s),
        cornerRadius = cr,
    )
    drawRoundRect(
        color = border,
        topLeft = Offset(topLeft.x + gap, topLeft.y + gap),
        size = Size(s, s),
        cornerRadius = cr,
        style = Stroke(width = (cell * 0.030f).coerceAtLeast(1.0f)),
    )
}

private fun DrawScope.drawDeshiColoredTile(
    topLeft: Offset,
    cell: Float,
    tone: DeshiBoardPalette.DeshiTone,
) {
    val gap = (cell * 0.045f).coerceAtLeast(1.0f)
    val s = cell - gap * 2f
    val tl = Offset(topLeft.x + gap, topLeft.y + gap)
    val cr = CornerRadius(cell * 0.14f, cell * 0.14f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(tone.light, tone.primary),
            startY = tl.y,
            endY = tl.y + s,
        ),
        topLeft = tl,
        size = Size(s, s),
        cornerRadius = cr,
    )
    drawRoundRect(
        color = tone.dark.copy(alpha = 0.45f),
        topLeft = tl,
        size = Size(s, s),
        cornerRadius = cr,
        style = Stroke(width = (cell * 0.032f).coerceAtLeast(1.1f)),
    )
    drawLine(
        color = Color.White.copy(alpha = 0.42f),
        start = Offset(tl.x + s * 0.18f, tl.y + s * 0.14f),
        end = Offset(tl.x + s * 0.82f, tl.y + s * 0.14f),
        strokeWidth = (cell * 0.04f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawDeshiStartEmblem(center: Offset, cell: Float) {
    drawCircle(
        color = Color.White.copy(alpha = 0.90f),
        radius = cell * 0.25f,
        center = center,
        style = Stroke(width = (cell * 0.055f).coerceAtLeast(1.6f)),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = cell * 0.10f,
        center = center,
    )
}

private fun DrawScope.drawDeshiStar(
    center: Offset,
    outerR: Float,
    strokeColor: Color,
    fillColor: Color,
) {
    val innerR = outerR * 0.46f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = -PI / 2.0 + (PI * i) / 5.0
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = fillColor)
    drawPath(path, color = strokeColor, style = Stroke(width = (outerR * 0.14f).coerceAtLeast(1.2f), join = StrokeJoin.Round))
}

private fun DrawScope.drawDeshiChevron(
    center: Offset,
    cell: Float,
    rotationDeg: Float,
    color: Color,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val hw = cell * 0.20f
        val hh = cell * 0.13f
        val p = Path().apply {
            moveTo(center.x - hw, center.y + hh)
            lineTo(center.x, center.y - hh)
            lineTo(center.x + hw, center.y + hh)
        }
        drawPath(p, color = color.copy(alpha = 0.85f), style = Stroke((cell * 0.08f).coerceAtLeast(2.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawDeshiCenterCourt(center: Offset, cell: Float) {
    val half = cell * 1.5f
    val left = center.x - half
    val top = center.y - half
    val right = center.x + half
    val bottom = center.y + half

    // 4 crisp colored home triangles converging on the courtyard center
    val leftTri = Path().apply { moveTo(left, top); lineTo(center.x, center.y); lineTo(left, bottom); close() }
    val topTri = Path().apply { moveTo(left, top); lineTo(right, top); lineTo(center.x, center.y); close() }
    val rightTri = Path().apply { moveTo(right, top); lineTo(right, bottom); lineTo(center.x, center.y); close() }
    val botTri = Path().apply { moveTo(left, bottom); lineTo(right, bottom); lineTo(center.x, center.y); close() }

    drawPath(leftTri, brush = Brush.linearGradient(listOf(DeshiBoardPalette.Red.light, DeshiBoardPalette.Red.primary), Offset(left, center.y), center))
    drawPath(topTri, brush = Brush.linearGradient(listOf(DeshiBoardPalette.Green.light, DeshiBoardPalette.Green.primary), Offset(center.x, top), center))
    drawPath(rightTri, brush = Brush.linearGradient(listOf(DeshiBoardPalette.Yellow.light, DeshiBoardPalette.Yellow.primary), Offset(right, center.y), center))
    drawPath(botTri, brush = Brush.linearGradient(listOf(DeshiBoardPalette.Blue.light, DeshiBoardPalette.Blue.primary), Offset(center.x, bottom), center))

    val divider = Stroke(width = (cell * 0.055f).coerceAtLeast(1.8f), join = StrokeJoin.Round)
    drawLine(Color.White, Offset(left, top), Offset(right, bottom), strokeWidth = divider.width)
    drawLine(Color.White, Offset(right, top), Offset(left, bottom), strokeWidth = divider.width)
    drawRect(color = Color.White, topLeft = Offset(left, top), size = Size(cell * 3f, cell * 3f), style = divider)

    // Warm cream & marigold center medallion
    val discR = cell * 0.72f
    drawCircle(color = DeshiBoardPalette.InkWarm.copy(alpha = 0.22f), radius = discR + 2f, center = Offset(center.x, center.y + 2f))
    drawCircle(color = DeshiBoardPalette.PaperBase, radius = discR, center = center)
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(DeshiBoardPalette.MarigoldBright, DeshiBoardPalette.MarigoldRich),
            start = Offset(center.x - discR, center.y - discR),
            end = Offset(center.x + discR, center.y + discR),
        ),
        radius = discR,
        center = center,
        style = Stroke(width = (cell * 0.09f).coerceAtLeast(2.4f)),
    )

    val nc = drawContext.canvas.nativeCanvas
    val textSizePx = cell * 0.30f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textSize = textSizePx
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.05f
        color = android.graphics.Color.rgb(43, 33, 24)
    }
    nc.drawText("NOIR", center.x, center.y - textSizePx * 0.14f, paint)
    paint.color = android.graphics.Color.rgb(180, 83, 9)
    nc.drawText("ZONE", center.x, center.y + textSizePx * 0.88f, paint)
}

/**
 * Draws a warm lacquered 3D Deshi Ludo pawn with ivory collar, glossy dome, and pulsing ring.
 */
internal fun DrawScope.drawDeshiToken(
    center: Offset,
    color: LudoColor,
    cell: Float,
    isLegal: Boolean,
    highlightTap: Boolean,
    compulsoryEntry: Boolean,
    isInBase: Boolean,
    pulseScale: Float,
) {
    val tone = DeshiBoardPalette.tone(color)
    val radius = cell * 0.35f

    if (isLegal && highlightTap) {
        val ringColor = if (compulsoryEntry && isInBase) DeshiBoardPalette.TerracottaAlert else DeshiBoardPalette.MarigoldBright
        val pulseR = radius * (pulseScale + 0.30f)
        drawCircle(color = ringColor.copy(alpha = 0.28f), radius = pulseR * 1.12f, center = center)
        drawCircle(
            color = ringColor,
            radius = pulseR,
            center = center,
            style = Stroke(width = if (compulsoryEntry) 5.2f else 4.0f),
        )
    }

    // Soft grounded shadow
    drawCircle(
        color = DeshiBoardPalette.InkWarm.copy(alpha = 0.28f),
        radius = radius * 1.02f,
        center = Offset(center.x, center.y + cell * 0.075f),
    )

    // Crisp ivory wooden collar
    drawCircle(color = DeshiBoardPalette.PaperBase, radius = radius, center = center)
    drawCircle(
        color = tone.dark.copy(alpha = 0.45f),
        radius = radius,
        center = center,
        style = Stroke(width = (cell * 0.03f).coerceAtLeast(1.0f)),
    )

    // Glossy 3D dome
    val domeR = radius * 0.80f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(tone.light, tone.primary, tone.dark),
            center = Offset(center.x - domeR * 0.28f, center.y - domeR * 0.30f),
            radius = domeR * 1.45f,
        ),
        radius = domeR,
        center = center,
    )

    // Subtle carved inner ring + specular dot
    drawCircle(
        color = Color.White.copy(alpha = 0.32f),
        radius = domeR * 0.58f,
        center = center,
        style = Stroke(width = (cell * 0.025f).coerceAtLeast(0.9f)),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.78f),
        radius = domeR * 0.24f,
        center = Offset(center.x - domeR * 0.26f, center.y - domeR * 0.28f),
    )
}
