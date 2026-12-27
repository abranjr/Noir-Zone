package com.example.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.theme.ResolvedSeasonalTheme
import com.example.core.theme.SeasonalThemeResolver
import com.example.core.util.BanglaUtils
import com.example.ui.theme.CardWhite
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.IvoryBg
import com.example.ui.theme.LightBorder
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MintGreen
import com.example.ui.theme.MintSoft
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondaryReadable

val LocalSeasonalTheme = staticCompositionLocalOf<ResolvedSeasonalTheme> {
    SeasonalThemeResolver.resolve(autoEnabled = false, selected = com.example.core.theme.SeasonalThemeId.CLASSIC)
}

fun formatCount(lang: AppLanguage, value: Int): String =
    if (lang == AppLanguage.BANGLA) BanglaUtils.toBanglaDigits(value) else value.toString()

/**
 * Clean, airy Soft White -> Ivory light canvas with whisper-soft Mint, Sky, and Lavender ambient washes.
 * Lightweight on low-end devices (pure minimal primitives, no blurs or heavy textures).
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
                    colors = listOf(SoftWhite, IvoryBg, SoftWhite),
                ),
            )
            .drawBehind {
                if (seasonal.washColor != Color.Transparent) {
                    drawRect(color = seasonal.washColor)
                }
                // Subtle pastel ambient circles for modern airy depth
                drawCircle(
                    color = MintGreen.copy(alpha = 0.14f),
                    radius = size.width * 0.44f,
                    center = Offset(size.width * 0.92f, size.height * 0.04f),
                )
                drawCircle(
                    color = SkyBlue.copy(alpha = 0.11f),
                    radius = size.width * 0.36f,
                    center = Offset(size.width * 0.05f, size.height * 0.32f),
                )
                drawCircle(
                    color = SoftLavender.copy(alpha = 0.10f),
                    radius = size.width * 0.38f,
                    center = Offset(size.width * 0.95f, size.height * 0.88f),
                )
            },
        content = content,
    )
}

/**
 * Crisp subtle hairline divider replacing heavy dashed borders for the modern light theme.
 */
@Composable
fun NakshiStitchDivider(
    color: Color = LightBorder,
    modifier: Modifier = Modifier,
) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = color.copy(alpha = color.alpha.coerceAtMost(0.85f)),
    )
}

/**
 * Clean modern white card with soft gray-green hairline border and gentle elevation.
 * Keeps existing signature so all screens seamlessly inherit the Premium Light style.
 */
@Composable
fun StitchedDeshiCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CardWhite,
    borderColor: Color = LightBorder,
    stitchColor: Color = Color.Transparent,
    cornerRadius: Dp = 20.dp,
    elevationDp: Int = 2,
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
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = elevationDp.coerceAtMost(4).dp,
    ) {
        Box(content = content)
    }
}

/**
 * Clean modern pill action button with crisp spacing and guaranteed 48dp touch target.
 */
@Composable
fun StitchedActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = EmeraldGreen,
    contentColor: Color = Color.White,
    stitchColor: Color = Color.Transparent,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = if (enabled) containerColor else LightBorder,
        shadowElevation = if (enabled) 2.dp else 0.dp,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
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
                color = if (enabled) contentColor else TextPrimary.copy(alpha = 0.45f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
        border = BorderStroke(1.dp, MarigoldGold.copy(alpha = 0.45f)),
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = AppStrings.coinsLabel(lang),
                tint = MarigoldDeep,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = formatCount(lang, coins),
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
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
            color = CardWhite,
            border = BorderStroke(1.dp, LightBorder),
            shadowElevation = 1.dp,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("header_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = AppStrings.back(lang),
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
    containerColor: Color = CardWhite,
    borderColor: Color = LightBorder,
    elevationDp: Int = 2,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = elevationDp.coerceAtMost(4).dp,
    ) {
        Box(content = content)
    }
}

@Composable
fun TactileActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = EmeraldGreen,
    contentColor: Color = CardWhite,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = LightBorder,
            disabledContentColor = TextPrimary.copy(alpha = 0.45f),
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 0.dp,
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

enum class NoirZoneTab {
    HOME,
    GAMES,
    STATS,
    SETTINGS,
}

/**
 * Shared 4-tab Premium Light Bottom Navigation Bar for Home, Games, Statistics, and Settings.
 */
@Composable
fun NoirZoneBottomBar(
    selectedTab: NoirZoneTab,
    onSelectTab: (NoirZoneTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    Surface(
        color = CardWhite,
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(thickness = 1.dp, color = LightBorder)
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LightBottomNavItem(
                    label = AppStrings.pick(lang, "হোম", "Home"),
                    icon = Icons.Rounded.Home,
                    selected = selectedTab == NoirZoneTab.HOME,
                    onClick = { onSelectTab(NoirZoneTab.HOME) },
                    modifier = Modifier.weight(1f).testTag("nav_home"),
                )
                LightBottomNavItem(
                    label = AppStrings.pick(lang, "গেমস", "Games"),
                    icon = Icons.Rounded.SportsEsports,
                    selected = selectedTab == NoirZoneTab.GAMES,
                    onClick = { onSelectTab(NoirZoneTab.GAMES) },
                    modifier = Modifier.weight(1f).testTag("nav_games"),
                )
                LightBottomNavItem(
                    label = AppStrings.pick(lang, "পরিসংখ্যান", "Stats"),
                    icon = Icons.Rounded.BarChart,
                    selected = selectedTab == NoirZoneTab.STATS,
                    onClick = { onSelectTab(NoirZoneTab.STATS) },
                    modifier = Modifier.weight(1f).testTag("nav_stats"),
                )
                LightBottomNavItem(
                    label = AppStrings.settings(lang),
                    icon = Icons.Rounded.Settings,
                    selected = selectedTab == NoirZoneTab.SETTINGS,
                    onClick = { onSelectTab(NoirZoneTab.SETTINGS) },
                    modifier = Modifier.weight(1f).testTag("nav_settings"),
                )
            }
        }
    }
}

@Composable
private fun LightBottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MintSoft else Color.Transparent,
        onClick = onClick,
        modifier = modifier.heightIn(min = 50.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) EmeraldDark else TextSecondaryReadable,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) EmeraldDark else TextSecondaryReadable,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
