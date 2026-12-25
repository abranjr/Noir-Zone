package com.example.features.ludo.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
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

    // Subtle Shital Pati woven reed mat strip tucked inside the bamboo frame
    val matStep = (w * 0.024f).coerceAtLeast(7f)
    val matColor = frameLight.copy(alpha = 0.22f)
    var mx = boardOrigin.x - w * 0.02f
    while (mx < boardOrigin.x + boardSide + w * 0.02f) {
        drawLine(matColor, Offset(mx, boardOrigin.y * 0.45f), Offset(mx, boardOrigin.y + boardSide + boardOrigin.y * 0.55f), strokeWidth = 1f)
        mx += matStep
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

    // Traditional Nakshi Kantha dashed stitch inner frame around the yard
    drawRoundRect(
        color = Color.White.copy(alpha = 0.65f),
        topLeft = Offset(ix0 + cell * 0.08f, iy0 + cell * 0.08f),
        size = Size(innerS - cell * 0.16f, innerS - cell * 0.16f),
        cornerRadius = CornerRadius(innerCorner * 0.85f, innerCorner * 0.85f),
        style = Stroke(
            width = (cell * 0.036f).coerceAtLeast(1.2f),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.22f, cell * 0.14f), 0f),
        ),
    )

    // Distinct Bengali folk-art emblem centered cleanly between the 4 clear pawn seats
    val yardCenter = Offset(left + yardSize * 0.5f, top + yardSize * 0.5f)
    val motifR = cell * 0.86f
    when (color) {
        LudoColor.RED -> drawLotusMotif(yardCenter, motifR, tone)
        LudoColor.GREEN -> drawPeacockMotif(yardCenter, motifR, tone)
        LudoColor.BLUE -> drawFishMotif(yardCenter, motifR, tone)
        LudoColor.YELLOW -> drawPaddySheafMotif(yardCenter, motifR, tone)
    }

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
    // Delicate Nakshi Kantha running-stitch border on printed-cloth squares
    drawRoundRect(
        color = border,
        topLeft = Offset(topLeft.x + gap, topLeft.y + gap),
        size = Size(s, s),
        cornerRadius = cr,
        style = Stroke(
            width = (cell * 0.030f).coerceAtLeast(1.0f),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.16f, cell * 0.10f), 0f),
        ),
    )
}

private fun DrawScope.drawLotusMotif(center: Offset, r: Float, tone: DeshiBoardPalette.DeshiTone) {
    val petals = listOf(-48f, -24f, 0f, 24f, 48f)
    petals.forEachIndexed { idx, deg ->
        rotate(degrees = deg, pivot = Offset(center.x, center.y + r * 0.28f)) {
            val scale = if (idx == 2) 1.0f else if (idx == 1 || idx == 3) 0.88f else 0.74f
            val p = Path().apply {
                moveTo(center.x, center.y + r * 0.24f)
                cubicTo(
                    center.x - r * 0.26f * scale, center.y - r * 0.08f,
                    center.x - r * 0.18f * scale, center.y - r * 0.56f * scale,
                    center.x, center.y - r * 0.74f * scale,
                )
                cubicTo(
                    center.x + r * 0.18f * scale, center.y - r * 0.56f * scale,
                    center.x + r * 0.26f * scale, center.y - r * 0.08f,
                    center.x, center.y + r * 0.24f,
                )
                close()
            }
            drawPath(p, color = tone.alpona.copy(alpha = 0.78f))
            drawPath(p, color = tone.primary.copy(alpha = 0.55f), style = Stroke(width = (r * 0.045f).coerceAtLeast(1.1f)))
        }
    }
    // Lotus water cradle arc
    val baseArc = Path().apply {
        moveTo(center.x - r * 0.62f, center.y + r * 0.30f)
        quadraticTo(center.x, center.y + r * 0.62f, center.x + r * 0.62f, center.y + r * 0.30f)
    }
    drawPath(baseArc, color = tone.primary.copy(alpha = 0.62f), style = Stroke(width = (r * 0.06f).coerceAtLeast(1.4f), cap = StrokeCap.Round))
}

private fun DrawScope.drawPeacockMotif(center: Offset, r: Float, tone: DeshiBoardPalette.DeshiTone) {
    // Graceful fan tail plumes behind the peacock silhouette
    listOf(-65f, -38f, -10f, 18f, 45f).forEach { deg ->
        rotate(degrees = deg, pivot = Offset(center.x - r * 0.08f, center.y + r * 0.20f)) {
            drawOval(
                color = tone.alpona.copy(alpha = 0.68f),
                topLeft = Offset(center.x - r * 0.12f, center.y - r * 0.72f),
                size = Size(r * 0.24f, r * 0.80f),
            )
            drawCircle(
                color = DeshiBoardPalette.MarigoldRich.copy(alpha = 0.65f),
                radius = r * 0.075f,
                center = Offset(center.x, center.y - r * 0.54f),
            )
            drawCircle(
                color = tone.dark.copy(alpha = 0.55f),
                radius = r * 0.036f,
                center = Offset(center.x, center.y - r * 0.54f),
            )
        }
    }
    // Peacock body & neck
    val body = Path().apply {
        moveTo(center.x - r * 0.28f, center.y + r * 0.42f)
        cubicTo(center.x - r * 0.32f, center.y + r * 0.02f, center.x - r * 0.08f, center.y - r * 0.14f, center.x - r * 0.18f, center.y - r * 0.36f)
        cubicTo(center.x - r * 0.22f, center.y - r * 0.50f, center.x + r * 0.04f, center.y - r * 0.50f, center.x - r * 0.02f, center.y - r * 0.30f)
        cubicTo(center.x - r * 0.06f, center.y - r * 0.10f, center.x + r * 0.22f, center.y + r * 0.12f, center.x - r * 0.08f, center.y + r * 0.44f)
        close()
    }
    drawPath(body, color = tone.primary.copy(alpha = 0.72f))
    drawCircle(color = DeshiBoardPalette.PaperBase, radius = r * 0.04f, center = Offset(center.x - r * 0.12f, center.y - r * 0.38f))
}

private fun DrawScope.drawFishMotif(center: Offset, r: Float, tone: DeshiBoardPalette.DeshiTone) {
    val body = Path().apply {
        moveTo(center.x - r * 0.62f, center.y)
        cubicTo(center.x - r * 0.28f, center.y - r * 0.50f, center.x + r * 0.30f, center.y - r * 0.46f, center.x + r * 0.52f, center.y)
        cubicTo(center.x + r * 0.30f, center.y + r * 0.46f, center.x - r * 0.28f, center.y + r * 0.50f, center.x - r * 0.62f, center.y)
        close()
    }
    val tail = Path().apply {
        moveTo(center.x + r * 0.42f, center.y)
        lineTo(center.x + r * 0.78f, center.y - r * 0.34f)
        lineTo(center.x + r * 0.66f, center.y)
        lineTo(center.x + r * 0.78f, center.y + r * 0.34f)
        close()
    }
    drawPath(tail, color = tone.primary.copy(alpha = 0.62f))
    drawPath(body, color = tone.alpona.copy(alpha = 0.85f))
    drawPath(body, color = tone.primary.copy(alpha = 0.72f), style = Stroke(width = (r * 0.055f).coerceAtLeast(1.2f)))
    // Folk scale arcs & eye
    drawArc(tone.primary.copy(alpha = 0.45f), startAngle = -65f, sweepAngle = 130f, useCenter = false, topLeft = Offset(center.x - r * 0.32f, center.y - r * 0.24f), size = Size(r * 0.36f, r * 0.48f), style = Stroke(width = (r * 0.04f).coerceAtLeast(1f)))
    drawArc(tone.primary.copy(alpha = 0.45f), startAngle = -65f, sweepAngle = 130f, useCenter = false, topLeft = Offset(center.x - r * 0.12f, center.y - r * 0.24f), size = Size(r * 0.36f, r * 0.48f), style = Stroke(width = (r * 0.04f).coerceAtLeast(1f)))
    drawCircle(color = tone.dark.copy(alpha = 0.8f), radius = r * 0.07f, center = Offset(center.x - r * 0.36f, center.y - r * 0.06f))
    drawCircle(color = Color.White, radius = r * 0.028f, center = Offset(center.x - r * 0.38f, center.y - r * 0.08f))
}

private fun DrawScope.drawPaddySheafMotif(center: Offset, r: Float, tone: DeshiBoardPalette.DeshiTone) {
    val stalkAngles = listOf(-32f, -16f, 0f, 16f, 32f)
    stalkAngles.forEach { deg ->
        rotate(degrees = deg, pivot = Offset(center.x, center.y + r * 0.36f)) {
            drawLine(
                color = tone.dark.copy(alpha = 0.65f),
                start = Offset(center.x, center.y + r * 0.48f),
                end = Offset(center.x, center.y - r * 0.56f),
                strokeWidth = (r * 0.055f).coerceAtLeast(1.3f),
                cap = StrokeCap.Round,
            )
            // Grains near tip
            listOf(-0.20f, -0.36f, -0.52f).forEach { yOff ->
                drawOval(
                    color = tone.primary.copy(alpha = 0.78f),
                    topLeft = Offset(center.x - r * 0.13f, center.y + r * (yOff - 0.06f)),
                    size = Size(r * 0.11f, r * 0.18f),
                )
                drawOval(
                    color = tone.primary.copy(alpha = 0.78f),
                    topLeft = Offset(center.x + r * 0.02f, center.y + r * (yOff - 0.06f)),
                    size = Size(r * 0.11f, r * 0.18f),
                )
            }
        }
    }
    // Tied ribbon knot
    drawRoundRect(
        color = DeshiBoardPalette.TerracottaAlert.copy(alpha = 0.65f),
        topLeft = Offset(center.x - r * 0.24f, center.y + r * 0.14f),
        size = Size(r * 0.48f, r * 0.12f),
        cornerRadius = CornerRadius(r * 0.06f, r * 0.06f),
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

    // Central Bengali Alpona floral mandala ring wrapping the Noir Zone wood medallion
    val petalRingR = cell * 1.12f
    drawCircle(color = DeshiBoardPalette.TerracottaAlert.copy(alpha = 0.85f), radius = petalRingR * 0.90f, center = center)
    for (i in 0 until 12) {
        rotate(degrees = i * 30f, pivot = center) {
            val petal = Path().apply {
                moveTo(center.x, center.y - petalRingR * 0.56f)
                quadraticTo(center.x - cell * 0.20f, center.y - petalRingR * 0.82f, center.x, center.y - petalRingR * 0.96f)
                quadraticTo(center.x + cell * 0.20f, center.y - petalRingR * 0.82f, center.x, center.y - petalRingR * 0.56f)
                close()
            }
            drawPath(petal, color = DeshiBoardPalette.PaperBase.copy(alpha = 0.92f))
        }
    }

    // Dark wood medallion with crisp gold Noir Zone lettering
    val discR = cell * 0.68f
    drawCircle(color = DeshiBoardPalette.InkWarm.copy(alpha = 0.28f), radius = discR + 2f, center = Offset(center.x, center.y + 2f))
    drawCircle(color = Color(0xFF4E311D), radius = discR, center = center)
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(DeshiBoardPalette.MarigoldBright, DeshiBoardPalette.MarigoldRich),
            start = Offset(center.x - discR, center.y - discR),
            end = Offset(center.x + discR, center.y + discR),
        ),
        radius = discR,
        center = center,
        style = Stroke(width = (cell * 0.085f).coerceAtLeast(2.2f)),
    )

    val nc = drawContext.canvas.nativeCanvas
    val textSizePx = cell * 0.28f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textSize = textSizePx
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.05f
        color = android.graphics.Color.rgb(255, 240, 191)
    }
    nc.drawText("NOIR", center.x, center.y - textSizePx * 0.14f, paint)
    paint.color = android.graphics.Color.rgb(251, 191, 36)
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
