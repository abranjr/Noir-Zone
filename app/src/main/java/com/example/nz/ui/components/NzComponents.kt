package com.example.nz.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.nz.core.GameId
import com.example.nz.core.LevelState
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzStrings
import com.example.nz.core.RankTier
import com.example.nz.ui.theme.LocalNzPalette

enum class NzTab(val route: String, val icon: ImageVector) {
    HOME("home", Icons.Rounded.Home),
    GAMES("games", Icons.Rounded.SportsEsports),
    MISSIONS("missions", Icons.Rounded.TaskAlt),
    REWARDS("rewards", Icons.Rounded.CardGiftcard),
    PROFILE("profile", Icons.Rounded.Person),
}

/**
 * Lightweight studio gaming backdrop with soft ambient gradients (zero real-time blur for locked 60 FPS).
 */
@Composable
fun NzBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalNzPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(p.bgDeep, p.bgMid, p.bgDeep),
                ),
            )
            .drawBehind {
                val alpha1 = if (p.isLight) 0.12f else 0.18f
                val alpha2 = if (p.isLight) 0.08f else 0.13f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(p.primary.copy(alpha = alpha1), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.65f,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.65f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(p.accent.copy(alpha = alpha2), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.82f),
                        radius = size.width * 0.60f,
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.82f),
                    radius = size.width * 0.60f,
                )
            },
        content = content,
    )
}

/**
 * Original NOIR ZONE Liquid Glass floating bottom capsule navigation bar.
 * Inspired by liquid translucency with a gliding spring capsule indicator,
 * specular top highlight, and lightweight GPU rendering for 60 FPS on mid-range phones.
 */
@Composable
fun NzLiquidNavBar(
    selected: NzTab,
    onSelect: (NzTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val tabs = NzTab.entries
    val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(33.dp),
            color = Color.Transparent,
            shadowElevation = if (p.isLight) 10.dp else 14.dp,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        p.glassHighlight,
                        p.glassBorder,
                        p.glassBorder.copy(alpha = 0.06f),
                    ),
                ),
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (p.isLight) {
                                listOf(Color(0xEEFFFFFF), Color(0xD8F2F6FC))
                            } else {
                                listOf(
                                    Color(0xDF232C40),
                                    Color(0xEC141A27),
                                )
                            },
                        ),
                    ),
            ) {
                // Specular top inner liquid sheen line
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(0.76f)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (p.isLight) 0.9f else 0.34f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                ) {
                    val slotWidth = maxWidth / tabs.size
                    val indicatorOffset by animateDpAsState(
                        targetValue = slotWidth * selectedIndex,
                        animationSpec = spring(
                            dampingRatio = 0.72f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "liquid_tab_offset",
                    )

                    // Fluid sliding liquid capsule pill
                    Box(
                        modifier = Modifier
                            .offset(x = indicatorOffset)
                            .width(slotWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = if (p.isLight) {
                                        listOf(p.primary.copy(alpha = 0.22f), p.primary.copy(alpha = 0.11f))
                                    } else {
                                        listOf(p.primary.copy(alpha = 0.38f), p.accent.copy(alpha = 0.18f))
                                    },
                                ),
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (p.isLight) 0.55f else 0.24f),
                                                Color.Transparent,
                                            ),
                                        ),
                                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                        style = Stroke(width = 1.dp.toPx()),
                                    )
                                },
                        )
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        tabs.forEach { tab ->
                            val isSelected = tab == selected
                            val iconScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.08f else 0.94f,
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                                label = "tab_icon_scale_${tab.name}",
                            )
                            val tint by animateColorAsState(
                                targetValue = if (isSelected) {
                                    if (p.isLight) p.primary else Color.White
                                } else {
                                    p.textSecondary
                                },
                                animationSpec = tween(180),
                                label = "tab_tint_${tab.name}",
                            )
                            val label = when (tab) {
                                NzTab.HOME -> NzStrings.tabHome(lang)
                                NzTab.GAMES -> NzStrings.tabGames(lang)
                                NzTab.MISSIONS -> NzStrings.tabMissions(lang)
                                NzTab.REWARDS -> NzStrings.tabRewards(lang)
                                NzTab.PROFILE -> NzStrings.tabProfile(lang)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(28.dp))
                                    .clickable { onSelect(tab) }
                                    .testTag("liquid_nav_${tab.route}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = label,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .scale(iconScale),
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable liquid-glass segmented capsule switcher for tabs/filters.
 */
@Composable
fun NzLiquidSegmentBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    Surface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(24.dp),
        color = p.glassFill,
        border = BorderStroke(1.dp, p.glassBorder),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val w = maxWidth / options.size.coerceAtLeast(1)
            val offsetX by animateDpAsState(
                targetValue = w * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                label = "seg_offset",
            )
            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(w)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(p.primary, p.accent))),
            )
            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { idx, label ->
                    val active = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelect(idx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else p.textSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NzGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = LocalNzPalette.current.surface,
    borderColor: Color = LocalNzPalette.current.glassBorder,
    elevationDp: Dp = 2.dp,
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
        shadowElevation = elevationDp,
    ) {
        Box(content = content)
    }
}

@Composable
fun NzTactileButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalNzPalette.current.primary,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val p = LocalNzPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = p.glassBorder,
            disabledContentColor = p.textMuted,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun NzCoinPill(
    coins: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    Surface(
        shape = RoundedCornerShape(50),
        color = p.gold.copy(alpha = if (p.isLight) 0.18f else 0.16f),
        border = BorderStroke(1.dp, p.gold.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 38.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("nz_coin_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = NzStrings.coins(lang),
                tint = if (p.isLight) p.goldDeep else p.gold,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = NzStrings.num(lang, coins),
                style = MaterialTheme.typography.labelLarge,
                color = p.textPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun NzRankBadge(
    rank: RankTier,
    modifier: Modifier = Modifier,
) {
    val lang = LocalNzLang.current
    val primary = Color(rank.colorHex)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = primary.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.55f)),
    ) {
        Text(
            text = NzStrings.rankTitle(lang, rank),
            style = MaterialTheme.typography.labelSmall,
            color = primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun NzProgressBar(
    fraction: Float,
    color: Color = LocalNzPalette.current.primary,
    height: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(if (p.isLight) Color(0x180F172A) else Color.White.copy(alpha = 0.10f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.80f)))),
        )
    }
}

@Composable
fun NzStarRow(
    stars: Int,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..3) {
            Icon(
                imageVector = if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = null,
                tint = if (i <= stars) p.gold else p.textMuted.copy(alpha = 0.55f),
                modifier = Modifier.size(size),
            )
        }
    }
}

@Composable
fun NzTopBar(
    title: String,
    coins: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = p.glassFill,
            border = BorderStroke(1.dp, p.glassBorder),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("nz_back_btn")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = NzStrings.back(lang),
                    tint = p.textPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = p.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
            Spacer(Modifier.width(8.dp))
        }
        NzCoinPill(coins = coins)
    }
}

/**
 * Custom lightweight vector game emblems — cohesive across all 5 NOIR ZONE games.
 */
@Composable
fun NzGameEmblem(
    game: GameId,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
) {
    val accent = Color(game.accentHex)
    val darker = Color(
        red = accent.red * 0.65f,
        green = accent.green * 0.65f,
        blue = accent.blue * 0.65f,
        alpha = 1f,
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.30f))
            .background(Brush.linearGradient(listOf(accent, darker))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
            val w = this.size.width
            val h = this.size.height
            when (game) {
                GameId.LUDO -> {
                    // Clean 4-quadrant Ludo die emblem
                    drawRoundRect(
                        color = Color.White,
                        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                        style = Stroke(width = w * 0.11f),
                    )
                    val r = w * 0.10f
                    drawCircle(Color.White, r, Offset(w * 0.30f, h * 0.30f))
                    drawCircle(Color.White, r, Offset(w * 0.70f, h * 0.30f))
                    drawCircle(Color.White, r, Offset(w * 0.30f, h * 0.70f))
                    drawCircle(Color.White, r, Offset(w * 0.70f, h * 0.70f))
                    drawCircle(Color.White.copy(alpha = 0.85f), r * 0.9f, Offset(w * 0.50f, h * 0.50f))
                }
                GameId.CARROM -> {
                    drawCircle(Color.White, w * 0.44f, Offset(w / 2f, h / 2f), style = Stroke(w * 0.09f))
                    drawCircle(Color.White, w * 0.22f, Offset(w / 2f, h / 2f))
                    drawCircle(darker, w * 0.08f, Offset(w / 2f, h / 2f))
                }
                GameId.SNAKES -> {
                    val path = Path().apply {
                        moveTo(w * 0.18f, h * 0.82f)
                        cubicTo(w * 0.10f, h * 0.42f, w * 0.90f, h * 0.56f, w * 0.82f, h * 0.18f)
                    }
                    drawPath(path, Color.White, style = Stroke(w * 0.16f, cap = StrokeCap.Round))
                    drawCircle(Color.White, w * 0.13f, Offset(w * 0.82f, h * 0.18f))
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(w * 0.25f, h * 0.15f), Offset(w * 0.55f, h * 0.15f), w * 0.07f, StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(w * 0.25f, h * 0.34f), Offset(w * 0.55f, h * 0.34f), w * 0.07f, StrokeCap.Round)
                }
                GameId.QUIZ -> {
                    drawCircle(Color.White.copy(alpha = 0.22f), w * 0.48f, Offset(w / 2f, h / 2f))
                    drawArc(
                        color = Color.White,
                        startAngle = 200f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(w * 0.25f, h * 0.14f),
                        size = Size(w * 0.50f, h * 0.40f),
                        style = Stroke(w * 0.13f, cap = StrokeCap.Round),
                    )
                    drawLine(Color.White, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.50f, h * 0.65f), w * 0.13f, StrokeCap.Round)
                    drawCircle(Color.White, w * 0.09f, Offset(w * 0.50f, h * 0.83f))
                }
                GameId.WORD -> {
                    val s = w * 0.40f
                    drawRoundRect(Color.White, Offset(w * 0.06f, h * 0.12f), Size(s, s), CornerRadius(w * 0.09f, w * 0.09f))
                    drawRoundRect(Color.White.copy(alpha = 0.72f), Offset(w * 0.54f, h * 0.12f), Size(s, s), CornerRadius(w * 0.09f, w * 0.09f))
                    drawRoundRect(Color.White.copy(alpha = 0.72f), Offset(w * 0.06f, h * 0.56f), Size(s, s), CornerRadius(w * 0.09f, w * 0.09f))
                    drawRoundRect(Color.White, Offset(w * 0.54f, h * 0.56f), Size(s, s), CornerRadius(w * 0.09f, w * 0.09f))
                }
            }
        }
    }
}

/**
 * Reusable 10-Level Selector Bottom Sheet shared by all 5 games.
 * Shows 0–3 stars, lock icon, and coin unlock action for the next locked level.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NzLevelSelectSheet(
    game: GameId,
    levels: List<LevelState>,
    coins: Int,
    onSelectLevel: (Int) -> Unit,
    onUnlockLevel: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val accent = Color(game.accentHex)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surface,
        contentColor = p.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NzGameEmblem(game = game, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(NzStrings.gameTitle(lang, game), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                    Text(
                        "${NzStrings.levels(lang)} • ${NzStrings.num(lang, levels.sumOf { it.stars })}/${NzStrings.num(lang, levels.size * 3)} ★",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary,
                    )
                }
                NzCoinPill(coins = coins)
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 260.dp),
            ) {
                items(levels, key = { it.level }) { lvl ->
                    val nextUnlockable = !lvl.unlocked && (lvl.level == 1 || levels.getOrNull(lvl.level - 2)?.unlocked == true)
                    Surface(
                        onClick = {
                            when {
                                lvl.unlocked -> onSelectLevel(lvl.level)
                                nextUnlockable && coins >= lvl.unlockCost -> onUnlockLevel(lvl.level)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            lvl.stars > 0 -> accent.copy(alpha = 0.22f)
                            lvl.unlocked -> p.surfaceElevated
                            nextUnlockable -> p.gold.copy(alpha = 0.14f)
                            else -> p.glassBorder.copy(alpha = 0.35f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                lvl.stars > 0 -> accent
                                lvl.unlocked -> accent.copy(alpha = 0.45f)
                                nextUnlockable -> p.gold.copy(alpha = 0.55f)
                                else -> p.glassBorder
                            },
                        ),
                        modifier = Modifier.heightIn(min = 66.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (lvl.unlocked) {
                                Text(
                                    text = NzStrings.num(lang, lvl.level),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(2.dp))
                                NzStarRow(stars = lvl.stars, size = 11.dp)
                            } else {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (nextUnlockable) p.gold else p.textMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                if (nextUnlockable) {
                                    Text(
                                        text = "${NzStrings.num(lang, lvl.unlockCost)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (p.isLight) p.goldDeep else p.gold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = NzStrings.pick(
                    lang,
                    "Complete a level to unlock the next, or tap the next locked level to unlock with coins.",
                    "পরবর্তী লেভেল আনলক করতে আগেরটি জিতুন, অথবা কয়েন দিয়ে আনলক করুন।",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = p.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
