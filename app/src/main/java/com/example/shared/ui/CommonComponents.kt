package com.example.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.theme.ResolvedSeasonalTheme
import com.example.core.theme.SeasonalThemeResolver
import com.example.core.util.BanglaUtils
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.CourtyardBorder
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardCream
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardWarm
import com.example.ui.theme.DarkWoodBrown
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.ShitalPatiDark
import com.example.ui.theme.TerracottaRed
import kotlin.math.cos
import kotlin.math.sin

val LocalSeasonalTheme = staticCompositionLocalOf<ResolvedSeasonalTheme> {
    SeasonalThemeResolver.resolve(autoEnabled = false, selected = com.example.core.theme.SeasonalThemeId.CLASSIC)
}

fun formatCount(lang: AppLanguage, value: Int): String =
    if (lang == AppLanguage.BANGLA) BanglaUtils.toBanglaDigits(value) else value.toString()

/**
 * Warm sunlit village courtyard background with subtle Shital Pati weave,
 * Alpona corner flourishes, and non-intrusive seasonal tinting.
 */
@Composable
fun DeshiCourtyardBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val seasonal = LocalSeasonalTheme.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CourtyardCream, CourtyardWarm, CourtyardCream),
                ),
            )
            .drawBehind {
                // Non-intrusive seasonal courtyard wash
                drawRect(color = seasonal.washColor)

                // Subtle Shital Pati diagonal reed weave (lightweight, high-contrast safe)
                val step = 46f
                val weaveColor = ShitalPatiDark.copy(alpha = 0.16f)
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(weaveColor, Offset(x, 0f), Offset(x + size.height, size.height), strokeWidth = 1f)
                    x += step
                }

                val accentColor = seasonal.secondaryAccent.copy(alpha = 0.08f)
                val ringColor = seasonal.primaryAccent.copy(alpha = 0.06f)

                // Soft sunlit top-right alpona mandala motif
                val topCenter = Offset(size.width * 0.94f, size.height * 0.06f)
                drawCircle(color = accentColor, radius = size.width * 0.40f, center = topCenter)
                drawCircle(
                    color = ringColor,
                    radius = size.width * 0.28f,
                    center = topCenter,
                    style = Stroke(width = 2.5f),
                )
                for (i in 0 until 12) {
                    val angle = Math.toRadians((i * 30).toDouble())
                    val petal = Offset(
                        topCenter.x + (cos(angle) * size.width * 0.22f).toFloat(),
                        topCenter.y + (sin(angle) * size.width * 0.22f).toFloat(),
                    )
                    drawCircle(color = ringColor, radius = 12f, center = petal)
                }

                // Soft bottom-left courtyard alpona glow
                val bottomCenter = Offset(size.width * 0.06f, size.height * 0.94f)
                drawCircle(color = accentColor, radius = size.width * 0.34f, center = bottomCenter)
                drawCircle(
                    color = ringColor,
                    radius = size.width * 0.21f,
                    center = bottomCenter,
                    style = Stroke(width = 2.2f),
                )
            },
        content = content,
    )
}

/**
 * Thin dashed Nakshi Kantha running-stitch horizontal divider.
 */
@Composable
fun NakshiStitchDivider(
    color: Color = TerracottaRed.copy(alpha = 0.55f),
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawLine(
                    color = color,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                )
            },
    )
}

/**
 * Rounded Deshi card with an authentic thin dashed Nakshi Kantha inner running-stitch border.
 */
@Composable
fun StitchedDeshiCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CourtyardCard,
    borderColor: Color = DarkWoodBrown.copy(alpha = 0.35f),
    stitchColor: Color = TerracottaRed.copy(alpha = 0.55f),
    cornerRadius: Dp = 24.dp,
    elevationDp: Int = 4,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = elevationDp.dp,
    ) {
        Box(
            modifier = Modifier.drawWithContent {
                drawContent()
                val inset = 5.dp.toPx()
                val cr = (cornerRadius - 4.dp).coerceAtLeast(6.dp).toPx()
                drawRoundRect(
                    color = stitchColor,
                    topLeft = Offset(inset, inset),
                    size = Size((size.width - inset * 2f).coerceAtLeast(0f), (size.height - inset * 2f).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(cr, cr),
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                    ),
                )
            },
            content = content,
        )
    }
}

/**
 * Rounded stitched button matching the approved Deshi village courtyard visual language.
 */
@Composable
fun StitchedActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = TerracottaRed,
    contentColor: Color = Color.White,
    stitchColor: Color = Color.White.copy(alpha = 0.55f),
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = if (enabled) containerColor else CourtyardBorder,
        shadowElevation = if (enabled) 3.dp else 0.dp,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier
                .drawWithContent {
                    drawContent()
                    val inset = 4.dp.toPx()
                    drawRoundRect(
                        color = if (enabled) stitchColor else CourtyardInk.copy(alpha = 0.16f),
                        topLeft = Offset(inset, inset),
                        size = Size((size.width - inset * 2f).coerceAtLeast(0f), (size.height - inset * 2f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                        ),
                    )
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                icon()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) contentColor else CourtyardInk.copy(alpha = 0.48f),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun CoinPill(
    coins: Int,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    Surface(
        modifier = modifier.testTag("coin_balance_pill"),
        shape = RoundedCornerShape(50),
        color = MarigoldLight,
        border = BorderStroke(1.5.dp, MarigoldGold.copy(alpha = 0.65f)),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = AppStrings.coinsLabel(lang),
                tint = MarigoldDeep,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = formatCount(lang, coins),
                style = MaterialTheme.typography.labelLarge,
                color = CourtyardInk,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun BanglaHeaderBar(
    title: String,
    coins: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val lang = LocalAppLanguage.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = CourtyardCard,
            border = BorderStroke(1.dp, CourtyardBorder),
            shadowElevation = 2.dp,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("header_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = AppStrings.back(lang),
                    tint = CourtyardInk,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = CourtyardInk,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
            Spacer(Modifier.width(8.dp))
        }
        CoinPill(coins = coins)
    }
}

@Composable
fun RoundedDeshiCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CourtyardCard,
    borderColor: Color = CourtyardBorder,
    elevationDp: Int = 4,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = elevationDp.dp,
    ) {
        Box(content = content)
    }
}

@Composable
fun TactileActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = AltaTerracotta,
    contentColor: Color = CourtyardCard,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = CourtyardBorder,
            disabledContentColor = CourtyardInk.copy(alpha = 0.45f),
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 4.dp,
            pressedElevation = 1.dp,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun DeshiBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
