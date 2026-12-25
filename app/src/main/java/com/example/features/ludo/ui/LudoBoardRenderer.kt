package com.example.features.ludo.ui

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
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

internal object LudoBoardPalette {
    // Deep Charcoal & Obsidian Board Surfaces
    val ObsidianDeep = Color(0xFF0A0A0B)
    val CharcoalBase = Color(0xFF141416)
    val CharcoalSurface = Color(0xFF1C1C1F)
    val CharcoalMid = Color(0xFF232327)
    val TileTopLight = Color(0xFF45454B)
    val TileLeftLight = Color(0xFF333338)
    val TileRightDark = Color(0xFF151518)
    val TileBottomDark = Color(0xFF0D0D0F)
    val TileFaceTop = Color(0xFF29292D)
    val TileFaceBottom = Color(0xFF151518)

    // Antique Metallic Gold
    val GoldBright = Color(0xFFF9E5A0)
    val GoldLight = Color(0xFFE6C36B)
    val GoldMid = Color(0xFFC89D46)
    val GoldAntique = Color(0xFF9F782B)
    val GoldDeep = Color(0xFF6B4D18)

    // Exact Metallic Player Palettes
    data class MetallicTone(
        val highlight: Color,
        val mid: Color,
        val rich: Color,
        val shadow: Color,
        val strokeBright: Color,
        val strokeMid: Color,
    )

    val Red = MetallicTone(
        highlight = Color(0xFFF0656E),
        mid = Color(0xFFD6323D),
        rich = Color(0xFFB31E2A),
        shadow = Color(0xFF610C14),
        strokeBright = Color(0xFFF08389),
        strokeMid = Color(0xFFC93B47),
    )

    val Green = MetallicTone(
        highlight = Color(0xFF61D693),
        mid = Color(0xFF2AA869),
        rich = Color(0xFF1B8450),
        shadow = Color(0xFF0C462A),
        strokeBright = Color(0xFF72DF9F),
        strokeMid = Color(0xFF2DA468),
    )

    val Blue = MetallicTone(
        highlight = Color(0xFF72B9F2),
        mid = Color(0xFF2E81C9),
        rich = Color(0xFF1C62A3),
        shadow = Color(0xFF0B3157),
        strokeBright = Color(0xFF7EC0F5),
        strokeMid = Color(0xFF2F84CC),
    )

    val Yellow = MetallicTone(
        highlight = Color(0xFFFFE585),
        mid = Color(0xFFEDBA44),
        rich = Color(0xFFD29A24),
        shadow = Color(0xFF7C550B),
        strokeBright = Color(0xFFF8D878),
        strokeMid = Color(0xFFD4A236),
    )

    fun tone(color: LudoColor): MetallicTone = when (color) {
        LudoColor.RED -> Red
        LudoColor.GREEN -> Green
        LudoColor.BLUE -> Blue
        LudoColor.YELLOW -> Yellow
    }
}

/**
 * Renders the complete static Noir Zone luxury metallic Ludo board onto a DrawScope.
 * Called ONCE per canvas size change and cached into an ImageBitmap for locked 60 FPS playback.
 * Grid coordinates strictly match LudoBoardGeometry (15x15 playable cells inside a thin metallic frame).
 */
internal fun DrawScope.drawLuxuryBoardStatic(
    boardOrigin: Offset,
    boardSide: Float,
) {
    val w = size.width
    val h = size.height
    val outerCorner = w * 0.028f
    val slabBottomDepth = w * 0.022f

    // 1. Deep charcoal metallic outer slab with 3D beveled gold lower lip
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(LudoBoardPalette.GoldDeep, LudoBoardPalette.GoldMid, LudoBoardPalette.GoldBright, LudoBoardPalette.GoldAntique),
            startY = h - slabBottomDepth * 2.2f,
            endY = h,
        ),
        topLeft = Offset(0f, h - slabBottomDepth * 2.4f),
        size = Size(w, slabBottomDepth * 2.4f),
        cornerRadius = CornerRadius(outerCorner, outerCorner),
    )

    // Main obsidian slab body resting slightly above the gold beveled base lip
    val bodyHeight = h - slabBottomDepth * 0.95f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF28282B), LudoBoardPalette.CharcoalBase, Color(0xFF101012)),
            start = Offset.Zero,
            end = Offset(w, bodyHeight),
        ),
        topLeft = Offset.Zero,
        size = Size(w, bodyHeight),
        cornerRadius = CornerRadius(outerCorner, outerCorner),
    )

    // Crisp outer top-edge gold specular bevel
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                LudoBoardPalette.GoldLight.copy(alpha = 0.72f),
                LudoBoardPalette.GoldAntique.copy(alpha = 0.25f),
                LudoBoardPalette.GoldMid.copy(alpha = 0.55f),
            ),
            startY = 0f,
            endY = bodyHeight,
        ),
        topLeft = Offset(1.5f, 1.5f),
        size = Size(w - 3f, bodyHeight - 3f),
        cornerRadius = CornerRadius(outerCorner, outerCorner),
        style = Stroke(width = w * 0.0045f),
    )

    // Inner antique metallic gold rectangular hairline framing the 15x15 playing grid
    val cell = boardSide / LudoBoardGeometry.BOARD_SIZE.toFloat()
    val framePad = cell * 0.14f
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(LudoBoardPalette.GoldLight, LudoBoardPalette.GoldAntique, LudoBoardPalette.GoldBright, LudoBoardPalette.GoldMid),
            start = boardOrigin,
            end = Offset(boardOrigin.x + boardSide, boardOrigin.y + boardSide),
        ),
        topLeft = Offset(boardOrigin.x - framePad, boardOrigin.y - framePad),
        size = Size(boardSide + framePad * 2f, boardSide + framePad * 2f),
        cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f),
        style = Stroke(width = (cell * 0.045f).coerceAtLeast(1.8f)),
    )

    // Recessed matte charcoal inner bed beneath all arms & yards
    drawRect(
        color = LudoBoardPalette.ObsidianDeep,
        topLeft = boardOrigin,
        size = Size(boardSide, boardSide),
    )

    // Delicate gold structural dividers flanking the 4 central 3x6 arms
    val armStroke = (cell * 0.032f).coerceAtLeast(1.4f)
    val ox = boardOrigin.x
    val oy = boardOrigin.y
    val dividerColor = LudoBoardPalette.GoldMid.copy(alpha = 0.72f)
    // Vertical separators around top & bottom arms
    listOf(6f, 9f).forEach { col ->
        drawLine(dividerColor, Offset(ox + col * cell, oy), Offset(ox + col * cell, oy + 6f * cell), strokeWidth = armStroke)
        drawLine(dividerColor, Offset(ox + col * cell, oy + 9f * cell), Offset(ox + col * cell, oy + 15f * cell), strokeWidth = armStroke)
    }
    // Horizontal separators around left & right arms
    listOf(6f, 9f).forEach { row ->
        drawLine(dividerColor, Offset(ox, oy + row * cell), Offset(ox + 6f * cell, oy + row * cell), strokeWidth = armStroke)
        drawLine(dividerColor, Offset(ox + 9f * cell, oy + row * cell), Offset(ox + 15f * cell, oy + row * cell), strokeWidth = armStroke)
    }

    // 2. Four ornate player yards (exact positions: TL Red, TR Green, BL Blue, BR Yellow)
    drawOrnamentalYard(LudoColor.RED, ox, oy, cell)
    drawOrnamentalYard(LudoColor.GREEN, ox + 9f * cell, oy, cell)
    drawOrnamentalYard(LudoColor.BLUE, ox, oy + 9f * cell, cell)
    drawOrnamentalYard(LudoColor.YELLOW, ox + 9f * cell, oy + 9f * cell, cell)

    // 3. All 52 main track tiles — 3D raised obsidian beveled tiles
    LudoBoardGeometry.mainTrack.forEachIndexed { idx, pos ->
        val tl = Offset(ox + pos.col * cell, oy + pos.row * cell)
        drawBeveledCharcoalTile(tl, cell)

        val center = Offset(tl.x + cell * 0.5f, tl.y + cell * 0.5f)
        when (idx) {
            LudoColor.RED.startIndex -> drawSunburstMarker(center, cell, LudoBoardPalette.Red, filledCenter = true)
            LudoColor.GREEN.startIndex -> drawSunburstMarker(center, cell, LudoBoardPalette.Green, filledCenter = true)
            LudoColor.YELLOW.startIndex -> drawSunburstMarker(center, cell, LudoBoardPalette.Yellow, filledCenter = true)
            LudoColor.BLUE.startIndex -> drawSunburstMarker(center, cell, LudoBoardPalette.Blue, filledCenter = true)
            in LudoBoardGeometry.starSafeIndices -> drawSunburstMarker(center, cell, LudoBoardPalette.Yellow, filledCenter = false)
        }
    }

    // 4. All 20 home stretch tiles — 3D glossy raised metallic colored tiles
    LudoBoardGeometry.homeStretches.forEach { (color, cells) ->
        val tone = LudoBoardPalette.tone(color)
        cells.forEach { pos ->
            drawBeveledMetallicTile(Offset(ox + pos.col * cell, oy + pos.row * cell), cell, tone)
        }
    }

    // 5. Four gold directional entry chevrons on arm head cells (0,7), (7,14), (14,7), (7,0)
    drawGoldChevron(Offset(ox + 7.5f * cell, oy + 0.5f * cell), cell, rotationDeg = 180f) // Top pointing down
    drawGoldChevron(Offset(ox + 14.5f * cell, oy + 7.5f * cell), cell, rotationDeg = -90f) // Right pointing left
    drawGoldChevron(Offset(ox + 7.5f * cell, oy + 14.5f * cell), cell, rotationDeg = 0f)   // Bottom pointing up
    drawGoldChevron(Offset(ox + 0.5f * cell, oy + 7.5f * cell), cell, rotationDeg = 90f)   // Left pointing right

    // 6. Central NOIR ZONE 3x3 emblem with 12-petal gold lotus mandala & embossed typography
    drawCenterNoirZoneEmblem(Offset(ox + 7.5f * cell, oy + 7.5f * cell), cell)

    // 7. Four feathered diagonal antique gold arrows at center corners (clockwise guidance)
    val arrowDist = cell * 1.56f
    val cx = ox + 7.5f * cell
    val cy = oy + 7.5f * cell
    drawOrnateDiagonalArrow(Offset(cx - arrowDist, cy - arrowDist), cell, rotationDeg = 45f)   // TL -> NE
    drawOrnateDiagonalArrow(Offset(cx + arrowDist, cy - arrowDist), cell, rotationDeg = 135f)  // TR -> SE
    drawOrnateDiagonalArrow(Offset(cx + arrowDist, cy + arrowDist), cell, rotationDeg = -135f) // BR -> SW
    drawOrnateDiagonalArrow(Offset(cx - arrowDist, cy + arrowDist), cell, rotationDeg = -45f)  // BL -> NW
}

private fun DrawScope.drawOrnamentalYard(
    color: LudoColor,
    left: Float,
    top: Float,
    cell: Float,
) {
    val tone = LudoBoardPalette.tone(color)
    val yardSize = cell * 6f
    val outerPad = cell * 0.14f
    val innerLeft = left + outerPad
    val innerTop = top + outerPad
    val innerSize = yardSize - outerPad * 2f

    // Subtle recessed dark-metallic yard plate
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF28282C), LudoBoardPalette.CharcoalSurface, Color(0xFF131315)),
            center = Offset(left + yardSize * 0.5f, top + yardSize * 0.5f),
            radius = yardSize * 0.68f,
        ),
        topLeft = Offset(innerLeft, innerTop),
        size = Size(innerSize, innerSize),
        cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f),
    )

    // Subtle bevel border around yard plate
    drawRoundRect(
        color = Color.White.copy(alpha = 0.08f),
        topLeft = Offset(innerLeft, innerTop),
        size = Size(innerSize, innerSize),
        cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f),
        style = Stroke(width = (cell * 0.03f).coerceAtLeast(1.2f)),
    )

    // Ornate metallic chain/infinity-knot border framing all 4 edges of the yard
    val borderInset = cell * 0.44f
    val bLeft = left + borderInset
    val bTop = top + borderInset
    val bSize = yardSize - borderInset * 2f
    val bandThickness = cell * 0.36f
    val linkCount = 5
    val linkSpan = bSize / linkCount

    // Top & bottom repeating horizontal links
    for (i in 0 until linkCount) {
        val xCenter = bLeft + (i + 0.5f) * linkSpan
        drawChainLink(Offset(xCenter, bTop), linkSpan * 0.96f, bandThickness, tone, horizontal = true)
        drawChainLink(Offset(xCenter, bTop + bSize), linkSpan * 0.96f, bandThickness, tone, horizontal = true)
    }
    // Left & right repeating vertical links
    for (i in 0 until linkCount) {
        val yCenter = bTop + (i + 0.5f) * linkSpan
        drawChainLink(Offset(bLeft, yCenter), linkSpan * 0.96f, bandThickness, tone, horizontal = false)
        drawChainLink(Offset(bLeft + bSize, yCenter), linkSpan * 0.96f, bandThickness, tone, horizontal = false)
    }

    // Crisp inner hairline square inside the filigree frame
    val hairlineInset = borderInset + bandThickness * 0.68f
    drawRect(
        color = tone.strokeMid.copy(alpha = 0.32f),
        topLeft = Offset(left + hairlineInset, top + hairlineInset),
        size = Size(yardSize - hairlineInset * 2f, yardSize - hairlineInset * 2f),
        style = Stroke(width = (cell * 0.022f).coerceAtLeast(0.9f)),
    )

    // Large detailed 12-petal double-layered floral lotus mandala in center of the yard
    val center = Offset(left + yardSize * 0.5f, top + yardSize * 0.5f)
    drawFloralMandala(
        center = center,
        outerRadius = cell * 1.98f,
        primaryStroke = tone.strokeBright,
        secondaryStroke = tone.strokeMid,
        shadowColor = Color.Black.copy(alpha = 0.65f),
        strokeWidth = (cell * 0.036f).coerceAtLeast(1.1f),
    )

    // Refined metallic recessed base-token rings matching exact LudoBoardGeometry.basePositions
    // (subtle so the floral mandala remains the visual star while giving clear token seats)
    LudoBoardGeometry.basePositions.getValue(color).forEach { pos ->
        val px = left + ((pos.col % 9) + 0.5f) * cell
        val py = top + ((pos.row % 9) + 0.5f) * cell
        val r = cell * 0.43f
        drawCircle(color = Color.Black.copy(alpha = 0.38f), radius = r, center = Offset(px, py))
        drawCircle(
            color = tone.strokeMid.copy(alpha = 0.42f),
            radius = r,
            center = Offset(px, py),
            style = Stroke(width = (cell * 0.032f).coerceAtLeast(1.2f)),
        )
        drawCircle(
            color = tone.strokeBright.copy(alpha = 0.25f),
            radius = r * 0.78f,
            center = Offset(px, py),
            style = Stroke(width = (cell * 0.02f).coerceAtLeast(0.9f)),
        )
    }
}

private fun DrawScope.drawChainLink(
    center: Offset,
    length: Float,
    thickness: Float,
    tone: LudoBoardPalette.MetallicTone,
    horizontal: Boolean,
) {
    rotate(degrees = if (horizontal) 0f else 90f, pivot = center) {
        val halfW = length * 0.48f
        val halfH = thickness * 0.46f
        val strokeW = (thickness * 0.16f).coerceAtLeast(1.0f)

        // Drop shadow pass
        val shadowShift = Offset(1.2f, 1.8f)
        drawOval(
            color = Color.Black.copy(alpha = 0.58f),
            topLeft = Offset(center.x - halfW * 0.92f, center.y - halfH) + shadowShift,
            size = Size(halfW * 1.84f, halfH * 2f),
            style = Stroke(width = strokeW * 1.25f),
        )

        // Outer metallic double-rail bars
        val barTop = center.y - halfH
        val barBot = center.y + halfH
        drawLine(tone.strokeMid, Offset(center.x - halfW, barTop), Offset(center.x + halfW, barTop), strokeW, cap = StrokeCap.Round)
        drawLine(tone.strokeBright, Offset(center.x - halfW, barBot), Offset(center.x + halfW, barBot), strokeW, cap = StrokeCap.Round)

        // Symmetric infinity-loop double medallion curves
        val loopR = halfH * 0.62f
        val leftX = center.x - halfW * 0.50f
        val rightX = center.x + halfW * 0.50f

        listOf(leftX, rightX).forEach { lx ->
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(tone.strokeBright, tone.rich, tone.strokeMid),
                    startY = center.y - loopR,
                    endY = center.y + loopR,
                ),
                radius = loopR,
                center = Offset(lx, center.y),
                style = Stroke(width = strokeW),
            )
            drawCircle(
                color = tone.highlight.copy(alpha = 0.65f),
                radius = loopR * 0.36f,
                center = Offset(lx, center.y),
            )
        }

        // Center hourglass waist connector
        drawArc(
            color = tone.strokeBright,
            startAngle = 120f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(center.x - loopR * 0.65f, center.y - halfH * 0.85f),
            size = Size(loopR * 1.3f, halfH * 1.7f),
            style = Stroke(width = strokeW * 0.9f),
        )
        drawArc(
            color = tone.strokeMid,
            startAngle = -60f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(center.x - loopR * 0.65f, center.y - halfH * 0.85f),
            size = Size(loopR * 1.3f, halfH * 1.7f),
            style = Stroke(width = strokeW * 0.9f),
        )
    }
}

private fun DrawScope.drawFloralMandala(
    center: Offset,
    outerRadius: Float,
    primaryStroke: Color,
    secondaryStroke: Color,
    shadowColor: Color,
    strokeWidth: Float,
) {
    val petalCount = 12
    val innerBase = outerRadius * 0.28f

    // Shadow pass slightly offset down-right for crisp metallic relief
    val sOffset = Offset(strokeWidth * 0.65f, strokeWidth * 1.15f)
    for (i in 0 until petalCount) {
        val baseAngle = (360f / petalCount) * i
        // Secondary offset petal layer peeking behind
        drawLotusPetal(
            center = center + sOffset,
            innerR = innerBase,
            outerR = outerRadius * 0.86f,
            widthRatio = 0.20f,
            angleDeg = baseAngle + 15f,
            strokeColor = shadowColor,
            strokeWidth = strokeWidth * 1.25f,
            withVein = false,
        )
        // Primary tall lotus petal
        drawLotusPetal(
            center = center + sOffset,
            innerR = innerBase,
            outerR = outerRadius,
            widthRatio = 0.22f,
            angleDeg = baseAngle,
            strokeColor = shadowColor,
            strokeWidth = strokeWidth * 1.35f,
            withVein = false,
        )
    }

    // Metallic rendered secondary petals
    for (i in 0 until petalCount) {
        val baseAngle = (360f / petalCount) * i + 15f
        drawLotusPetal(
            center = center,
            innerR = innerBase,
            outerR = outerRadius * 0.86f,
            widthRatio = 0.19f,
            angleDeg = baseAngle,
            strokeColor = secondaryStroke.copy(alpha = 0.82f),
            strokeWidth = strokeWidth * 0.85f,
            withVein = true,
        )
    }

    // Metallic rendered primary petals
    for (i in 0 until petalCount) {
        val baseAngle = (360f / petalCount) * i
        drawLotusPetal(
            center = center,
            innerR = innerBase,
            outerR = outerRadius,
            widthRatio = 0.22f,
            angleDeg = baseAngle,
            strokeColor = primaryStroke,
            strokeWidth = strokeWidth,
            withVein = true,
        )
    }

    // Concentric ornate rings at center of mandala
    val ringRadii = listOf(0.30f, 0.255f, 0.185f, 0.115f, 0.06f)
    ringRadii.forEachIndexed { idx, factor ->
        val r = outerRadius * factor
        drawCircle(
            color = shadowColor,
            radius = r,
            center = center + sOffset * 0.6f,
            style = Stroke(width = strokeWidth * 1.15f),
        )
        drawCircle(
            color = if (idx % 2 == 0) primaryStroke else secondaryStroke,
            radius = r,
            center = center,
            style = Stroke(width = if (idx == 0) strokeWidth * 1.25f else strokeWidth * 0.9f),
        )
    }

    // 12 tiny accent beads around the collar ring
    val beadRingR = outerRadius * 0.22f
    for (i in 0 until petalCount) {
        val rad = Math.toRadians((i * (360.0 / petalCount)))
        val bx = center.x + (cos(rad) * beadRingR).toFloat()
        val by = center.y + (sin(rad) * beadRingR).toFloat()
        drawCircle(color = primaryStroke, radius = strokeWidth * 0.65f, center = Offset(bx, by))
    }
}

private fun DrawScope.drawLotusPetal(
    center: Offset,
    innerR: Float,
    outerR: Float,
    widthRatio: Float,
    angleDeg: Float,
    strokeColor: Color,
    strokeWidth: Float,
    withVein: Boolean,
) {
    rotate(degrees = angleDeg, pivot = center) {
        val len = outerR - innerR
        val halfW = len * widthRatio
        val startY = center.y - innerR
        val tipY = center.y - outerR
        val midY = center.y - (innerR + len * 0.56f)

        val outerPath = Path().apply {
            moveTo(center.x, startY)
            cubicTo(
                center.x - halfW * 1.25f, startY - len * 0.30f,
                center.x - halfW * 1.05f, midY - len * 0.22f,
                center.x, tipY,
            )
            cubicTo(
                center.x + halfW * 1.05f, midY - len * 0.22f,
                center.x + halfW * 1.25f, startY - len * 0.30f,
                center.x, startY,
            )
            close()
        }
        drawPath(path = outerPath, color = strokeColor, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))

        if (withVein) {
            val innerScale = 0.68f
            val innerTip = center.y - (innerR + len * (0.12f + 0.72f * innerScale + 0.10f))
            val innerStart = center.y - (innerR + len * 0.10f)
            val ihw = halfW * 0.55f
            val innerPath = Path().apply {
                moveTo(center.x, innerStart)
                cubicTo(center.x - ihw, innerStart - len * 0.25f, center.x - ihw * 0.85f, innerTip + len * 0.22f, center.x, innerTip)
                cubicTo(center.x + ihw * 0.85f, innerTip + len * 0.22f, center.x + ihw, innerStart - len * 0.25f, center.x, innerStart)
                close()
            }
            drawPath(path = innerPath, color = strokeColor.copy(alpha = 0.78f), style = Stroke(width = strokeWidth * 0.68f))
            // Center vertical vein line + delicate tear droplet
            drawLine(
                color = strokeColor.copy(alpha = 0.68f),
                start = Offset(center.x, innerStart - len * 0.05f),
                end = Offset(center.x, innerTip + len * 0.10f),
                strokeWidth = strokeWidth * 0.55f,
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawBeveledCharcoalTile(
    topLeft: Offset,
    cell: Float,
) {
    val gap = (cell * 0.042f).coerceAtLeast(1.0f)
    val bevel = cell * 0.135f
    val x0 = topLeft.x + gap
    val y0 = topLeft.y + gap
    val s = cell - gap * 2f
    val x1 = x0 + s
    val y1 = y0 + s
    val ix0 = x0 + bevel
    val iy0 = y0 + bevel
    val ix1 = x1 - bevel
    val iy1 = y1 - bevel

    // Top trapezoid bevel (bright light reflection)
    val topBevel = Path().apply { moveTo(x0, y0); lineTo(x1, y0); lineTo(ix1, iy0); lineTo(ix0, iy0); close() }
    drawPath(topBevel, brush = Brush.verticalGradient(listOf(LudoBoardPalette.TileTopLight, LudoBoardPalette.TileLeftLight), y0, iy0))

    // Left trapezoid bevel
    val leftBevel = Path().apply { moveTo(x0, y0); lineTo(ix0, iy0); lineTo(ix0, iy1); lineTo(x0, y1); close() }
    drawPath(leftBevel, color = LudoBoardPalette.TileLeftLight)

    // Right trapezoid bevel (deep shadow)
    val rightBevel = Path().apply { moveTo(x1, y0); lineTo(x1, y1); lineTo(ix1, iy1); lineTo(ix1, iy0); close() }
    drawPath(rightBevel, color = LudoBoardPalette.TileRightDark)

    // Bottom trapezoid bevel (deepest shadow)
    val bottomBevel = Path().apply { moveTo(x0, y1); lineTo(ix0, iy1); lineTo(ix1, iy1); lineTo(x1, y1); close() }
    drawPath(bottomBevel, color = LudoBoardPalette.TileBottomDark)

    // Raised inner plateau
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(LudoBoardPalette.TileFaceTop, LudoBoardPalette.TileFaceBottom),
            start = Offset(ix0, iy0),
            end = Offset(ix1, iy1),
        ),
        topLeft = Offset(ix0, iy0),
        size = Size(ix1 - ix0, iy1 - iy0),
    )

    // Subtle specular crisp top-left inner ridge highlight
    drawLine(Color.White.copy(alpha = 0.16f), Offset(ix0, iy0), Offset(ix1, iy0), strokeWidth = 1.0f)
    drawLine(Color.White.copy(alpha = 0.10f), Offset(ix0, iy0), Offset(ix0, iy1), strokeWidth = 1.0f)
}

private fun DrawScope.drawBeveledMetallicTile(
    topLeft: Offset,
    cell: Float,
    tone: LudoBoardPalette.MetallicTone,
) {
    val gap = (cell * 0.045f).coerceAtLeast(1.0f)
    val bevel = cell * 0.135f
    val x0 = topLeft.x + gap
    val y0 = topLeft.y + gap
    val s = cell - gap * 2f
    val x1 = x0 + s
    val y1 = y0 + s
    val ix0 = x0 + bevel
    val iy0 = y0 + bevel
    val ix1 = x1 - bevel
    val iy1 = y1 - bevel

    // Top bevel (bright specular highlight)
    val topBevel = Path().apply { moveTo(x0, y0); lineTo(x1, y0); lineTo(ix1, iy0); lineTo(ix0, iy0); close() }
    drawPath(topBevel, brush = Brush.verticalGradient(listOf(tone.highlight, tone.mid), y0, iy0))

    // Left bevel
    val leftBevel = Path().apply { moveTo(x0, y0); lineTo(ix0, iy0); lineTo(ix0, iy1); lineTo(x0, y1); close() }
    drawPath(leftBevel, color = tone.mid)

    // Right bevel
    val rightBevel = Path().apply { moveTo(x1, y0); lineTo(x1, y1); lineTo(ix1, iy1); lineTo(ix1, iy0); close() }
    drawPath(rightBevel, color = tone.shadow.copy(alpha = 0.92f))

    // Bottom bevel
    val bottomBevel = Path().apply { moveTo(x0, y1); lineTo(ix0, iy1); lineTo(ix1, iy1); lineTo(x1, y1); close() }
    drawPath(bottomBevel, color = tone.shadow)

    // Raised glossy colored face
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(tone.highlight.copy(alpha = 0.92f), tone.mid, tone.rich),
            start = Offset(ix0, iy0),
            end = Offset(ix1, iy1),
        ),
        topLeft = Offset(ix0, iy0),
        size = Size(ix1 - ix0, iy1 - iy0),
    )

    // Crisp glass-like specular top-left rim highlight
    drawLine(Color.White.copy(alpha = 0.55f), Offset(ix0, iy0), Offset(ix1, iy0), strokeWidth = 1.2f)
    drawLine(Color.White.copy(alpha = 0.35f), Offset(ix0, iy0), Offset(ix0, iy1), strokeWidth = 1.1f)
}

/**
 * Draws the iconic 24-ray metallic sunburst ring seen on all 4 start squares (filledCenter = true)
 * and all 4 gold safe star squares (filledCenter = false).
 */
private fun DrawScope.drawSunburstMarker(
    center: Offset,
    cell: Float,
    tone: LudoBoardPalette.MetallicTone,
    filledCenter: Boolean,
) {
    val outerR = cell * 0.37f
    val innerR = cell * 0.24f
    val rayCount = 24
    val rayStroke = (cell * 0.032f).coerceAtLeast(1.1f)

    // Subtle dark recessed ring behind sunburst
    drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = outerR * 1.04f, center = center)

    // 24 crisp radiating metallic teeth/spokes
    for (i in 0 until rayCount) {
        val rad = Math.toRadians(i * (360.0 / rayCount))
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val spokeColor = if (filledCenter) {
            if (i % 2 == 0) Color(0xFFF3F6F9) else tone.highlight
        } else {
            if (i % 2 == 0) LudoBoardPalette.GoldBright else LudoBoardPalette.GoldMid
        }
        drawLine(
            color = spokeColor,
            start = Offset(center.x + cosA * innerR, center.y + sinA * innerR),
            end = Offset(center.x + cosA * outerR, center.y + sinA * outerR),
            strokeWidth = rayStroke,
            cap = StrokeCap.Butt,
        )
    }

    if (filledCenter) {
        // Glossy recessed player-colored center disc
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tone.highlight, tone.mid, tone.shadow),
                center = Offset(center.x - innerR * 0.25f, center.y - innerR * 0.25f),
                radius = innerR * 1.35f,
            ),
            radius = innerR * 0.96f,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = innerR * 0.94f,
            center = center,
            style = Stroke(width = (cell * 0.022f).coerceAtLeast(0.8f)),
        )
    } else {
        // Hollow charcoal safe ring center
        drawCircle(
            color = LudoBoardPalette.CharcoalBase,
            radius = innerR * 0.94f,
            center = center,
        )
        drawCircle(
            color = LudoBoardPalette.GoldLight.copy(alpha = 0.85f),
            radius = innerR * 0.94f,
            center = center,
            style = Stroke(width = (cell * 0.024f).coerceAtLeast(0.9f)),
        )
    }
}

private fun DrawScope.drawGoldChevron(
    center: Offset,
    cell: Float,
    rotationDeg: Float,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val hw = cell * 0.22f
        val hh = cell * 0.14f
        val sw = (cell * 0.075f).coerceAtLeast(2.2f)
        val chevron = Path().apply {
            moveTo(center.x - hw, center.y + hh)
            lineTo(center.x, center.y - hh)
            lineTo(center.x + hw, center.y + hh)
        }
        // Dark drop shadow
        val shadowPath = Path().apply {
            moveTo(center.x - hw, center.y + hh + 2.2f)
            lineTo(center.x, center.y - hh + 2.2f)
            lineTo(center.x + hw, center.y + hh + 2.2f)
        }
        drawPath(shadowPath, color = Color.Black.copy(alpha = 0.65f), style = Stroke(sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(
            chevron,
            brush = Brush.verticalGradient(listOf(LudoBoardPalette.GoldBright, LudoBoardPalette.GoldMid, LudoBoardPalette.GoldAntique), center.y - hh, center.y + hh),
            style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

private fun DrawScope.drawOrnateDiagonalArrow(
    center: Offset,
    cell: Float,
    rotationDeg: Float,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val len = cell * 0.92f
        val half = len * 0.5f
        val shaftW = (cell * 0.075f).coerceAtLeast(2.2f)
        val headW = cell * 0.18f
        val headL = cell * 0.28f

        // Shadow pass
        val s = 2.5f
        drawLine(Color.Black.copy(alpha = 0.72f), Offset(center.x + s, center.y + half + s), Offset(center.x + s, center.y - half + headL * 0.4f + s), shaftW * 1.25f, cap = StrokeCap.Round)

        val goldBrush = Brush.linearGradient(
            colors = listOf(LudoBoardPalette.GoldBright, LudoBoardPalette.GoldLight, LudoBoardPalette.GoldMid, LudoBoardPalette.GoldAntique),
            start = Offset(center.x - headW, center.y - half),
            end = Offset(center.x + headW, center.y + half),
        )

        // Arrow shaft
        drawLine(goldBrush, Offset(center.x, center.y + half - cell * 0.06f), Offset(center.x, center.y - half + headL * 0.35f), shaftW, cap = StrokeCap.Round)

        // Pointed beveled arrowhead
        val head = Path().apply {
            moveTo(center.x, center.y - half)
            lineTo(center.x - headW, center.y - half + headL)
            lineTo(center.x, center.y - half + headL * 0.65f)
            lineTo(center.x + headW, center.y - half + headL)
            close()
        }
        drawPath(head, brush = goldBrush)
        drawPath(head, color = LudoBoardPalette.GoldDeep, style = Stroke(width = 1.0f, join = StrokeJoin.Round))

        // Feathered tail chevrons
        val featherY1 = center.y + half - cell * 0.20f
        val featherY2 = center.y + half - cell * 0.08f
        listOf(featherY1, featherY2).forEach { fy ->
            drawLine(goldBrush, Offset(center.x - headW * 0.68f, fy + cell * 0.12f), Offset(center.x, fy), shaftW * 0.68f, cap = StrokeCap.Round)
            drawLine(goldBrush, Offset(center.x + headW * 0.68f, fy + cell * 0.12f), Offset(center.x, fy), shaftW * 0.68f, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawCenterNoirZoneEmblem(
    center: Offset,
    cell: Float,
) {
    val boxSize = cell * 3f
    val left = center.x - boxSize * 0.5f
    val top = center.y - boxSize * 0.5f

    // Deep obsidian recessed square center bed
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF26262A), LudoBoardPalette.ObsidianDeep),
            center = center,
            radius = boxSize * 0.65f,
        ),
        topLeft = Offset(left, top),
        size = Size(boxSize, boxSize),
    )

    // Gold floral ornamental petals radiating from behind the central disc
    drawFloralMandala(
        center = center,
        outerRadius = cell * 1.46f,
        primaryStroke = LudoBoardPalette.GoldBright,
        secondaryStroke = LudoBoardPalette.GoldMid,
        shadowColor = Color.Black.copy(alpha = 0.78f),
        strokeWidth = (cell * 0.030f).coerceAtLeast(1.0f),
    )

    // Circular black medallion with double metallic gold bevel ring
    val discR = cell * 0.88f
    drawCircle(color = Color.Black.copy(alpha = 0.75f), radius = discR + 3f, center = Offset(center.x, center.y + 3f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF28282D), Color(0xFF121215), Color(0xFF070708)),
            center = Offset(center.x - discR * 0.25f, center.y - discR * 0.30f),
            radius = discR * 1.4f,
        ),
        radius = discR,
        center = center,
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(LudoBoardPalette.GoldBright, LudoBoardPalette.GoldAntique, LudoBoardPalette.GoldBright, LudoBoardPalette.GoldDeep),
            start = Offset(center.x - discR, center.y - discR),
            end = Offset(center.x + discR, center.y + discR),
        ),
        radius = discR,
        center = center,
        style = Stroke(width = (cell * 0.085f).coerceAtLeast(2.4f)),
    )
    drawCircle(
        color = LudoBoardPalette.GoldBright.copy(alpha = 0.45f),
        radius = discR * 0.88f,
        center = center,
        style = Stroke(width = (cell * 0.018f).coerceAtLeast(0.8f)),
    )

    // Embossed gold metallic typography: NOIR / ZONE
    val nc = drawContext.canvas.nativeCanvas
    val textSizePx = cell * 0.41f
    val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)

    val line1Y = center.y - textSizePx * 0.16f
    val line2Y = center.y + textSizePx * 0.88f

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = serifBold
        textSize = textSizePx
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.06f
        color = android.graphics.Color.BLACK
    }
    nc.drawText("NOIR", center.x + 1.5f, line1Y + 2.5f, shadowPaint)
    nc.drawText("ZONE", center.x + 1.5f, line2Y + 2.5f, shadowPaint)

    val goldTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = serifBold
        textSize = textSizePx
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.06f
        shader = LinearGradient(
            0f,
            line1Y - textSizePx * 0.8f,
            0f,
            line2Y + textSizePx * 0.2f,
            intArrayOf(
                android.graphics.Color.rgb(255, 244, 198),
                android.graphics.Color.rgb(232, 194, 102),
                android.graphics.Color.rgb(165, 120, 38),
                android.graphics.Color.rgb(245, 214, 130),
            ),
            floatArrayOf(0f, 0.38f, 0.65f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    nc.drawText("NOIR", center.x, line1Y, goldTextPaint)
    nc.drawText("ZONE", center.x, line2Y, goldTextPaint)
}

/**
 * Draws a machined 3D glossy metallic Ludo pawn with antique gold collar and specular highlight.
 */
internal fun DrawScope.drawLuxuryToken(
    center: Offset,
    color: LudoColor,
    cell: Float,
    isLegal: Boolean,
    highlightTap: Boolean,
    compulsoryEntry: Boolean,
    isInBase: Boolean,
    pulseScale: Float,
) {
    val tone = LudoBoardPalette.tone(color)
    val radius = cell * 0.34f

    if (isLegal && highlightTap) {
        val ringColor = if (compulsoryEntry && isInBase) Color(0xFFFF6B57) else LudoBoardPalette.GoldBright
        val pulseR = radius * (pulseScale + 0.30f)
        drawCircle(color = ringColor.copy(alpha = 0.28f), radius = pulseR * 1.08f, center = center)
        drawCircle(
            color = ringColor,
            radius = pulseR,
            center = center,
            style = Stroke(width = if (compulsoryEntry) 5.0f else 3.8f),
        )
    }

    // Contact shadow on raised beveled tile
    drawCircle(
        color = Color.Black.copy(alpha = 0.58f),
        radius = radius * 1.02f,
        center = Offset(center.x, center.y + cell * 0.065f),
    )

    // Machined antique gold outer collar
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(LudoBoardPalette.GoldBright, LudoBoardPalette.GoldMid, LudoBoardPalette.GoldDeep),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius),
        ),
        radius = radius,
        center = center,
    )

    // Inner glossy 3D metallic dome
    val domeR = radius * 0.80f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(tone.highlight, tone.mid, tone.rich, tone.shadow),
            center = Offset(center.x - domeR * 0.30f, center.y - domeR * 0.32f),
            radius = domeR * 1.48f,
        ),
        radius = domeR,
        center = center,
    )

    // Precision inner groove ring
    drawCircle(
        color = Color.Black.copy(alpha = 0.32f),
        radius = domeR * 0.62f,
        center = center,
        style = Stroke(width = (cell * 0.024f).coerceAtLeast(1.0f)),
    )

    // Glossy specular top-left highlight reflection
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = domeR * 0.24f,
        center = Offset(center.x - domeR * 0.28f, center.y - domeR * 0.30f),
    )
}
