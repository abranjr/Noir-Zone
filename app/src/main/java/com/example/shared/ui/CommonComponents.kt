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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.CourtyardBorder
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardCream
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardWarm
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import kotlin.math.cos
import kotlin.math.sin

fun formatCount(lang: AppLanguage, value: Int): String =
    if (lang == AppLanguage.BANGLA) BanglaUtils.toBanglaDigits(value) else value.toString()

/**
 * Warm sunlit village courtyard background with subtle alpona/naksha radial motifs.
 */
@Composable
fun DeshiCourtyardBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CourtyardCream, CourtyardWarm, CourtyardCream),
                ),
            )
            .drawBehind {
                val accentColor = MarigoldGold.copy(alpha = 0.08f)
                val ringColor = AltaTerracotta.copy(alpha = 0.045f)
                // Soft sunlit top-right alpona mandala motif
                val topCenter = Offset(size.width * 0.92f, size.height * 0.08f)
                drawCircle(color = accentColor, radius = size.width * 0.42f, center = topCenter)
                drawCircle(
                    color = ringColor,
                    radius = size.width * 0.30f,
                    center = topCenter,
                    style = Stroke(width = 3f),
                )
                for (i in 0 until 12) {
                    val angle = Math.toRadians((i * 30).toDouble())
                    val petal = Offset(
                        topCenter.x + (cos(angle) * size.width * 0.24f).toFloat(),
                        topCenter.y + (sin(angle) * size.width * 0.24f).toFloat(),
                    )
                    drawCircle(color = ringColor, radius = 14f, center = petal)
                }
                // Soft bottom-left courtyard glow
                val bottomCenter = Offset(size.width * 0.08f, size.height * 0.92f)
                drawCircle(color = accentColor, radius = size.width * 0.36f, center = bottomCenter)
                drawCircle(
                    color = ringColor,
                    radius = size.width * 0.22f,
                    center = bottomCenter,
                    style = Stroke(width = 2.5f),
                )
            },
        content = content,
    )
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
