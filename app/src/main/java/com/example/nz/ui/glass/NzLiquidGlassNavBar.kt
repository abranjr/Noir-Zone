package com.example.nz.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzTab
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Shared restrained iOS Glass surface for floating chrome ONLY:
 * nav bar, top floating buttons, sheets, and popups.
 *
 * Uses light real blur (Android 12+), a thin crisp 1px-style highlight rim, and a soft shadow.
 * Zero warping, zero glow, zero rainbow colors, zero heavy borders.
 */
@Composable
fun NzFloatingLiquidGlass(
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalNzGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseColor = if (glass.isDarkMode) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    // Restrained iOS frosted material opacity (defaults cleanly around 0.72 Light / 0.76 Dark)
    val tintAlpha = if (glass.isDarkMode) {
        (0.62f + glass.tintLevel * 0.24f).coerceIn(0.60f, 0.88f)
    } else {
        (0.58f + glass.tintLevel * 0.26f).coerceIn(0.56f, 0.86f)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (glass.isDarkMode) 0.45f else 0.10f),
                spotColor = Color.Black.copy(alpha = if (glass.isDarkMode) 0.45f else 0.12f),
            )
            .clip(shape),
    ) {
        NzLiquidGlassSurfaceSlice(
            cornerRadiusDp = cornerRadius.value,
            adaptiveTint = baseColor,
            tintAlpha = tintAlpha,
            modifier = Modifier.matchParentSize(),
        )

        // Thin 1px-style subtle highlight edge
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val topEdge = if (glass.isDarkMode) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.85f)
                    val bottomEdge = if (glass.isDarkMode) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(topEdge, bottomEdge)),
                        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                        style = Stroke(width = 0.8.dp.toPx()),
                    )
                },
            content = content,
        )
    }
}

/**
 * Floating glass pill/circle button for top navigation controls ONLY (e.g. coin pill, avatar/back button).
 */
@Composable
fun NzGlassTopPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 50.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    NzFloatingLiquidGlass(
        cornerRadius = cornerRadius,
        shadowElevation = 6.dp,
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(onClick = onClick),
        content = content,
    )
}

/**
 * Authentic iPhone (iOS) floating capsule tab bar:
 * - Equal spacing across 4 tabs (Home, Games, Store, Profile)
 * - 18.dp horizontal side margins (respects gesture bar inset)
 * - Light background blur, thin 1px highlight edge, soft shadow
 * - Subtle translucent glass pill that slides smoothly with calm damped spring and follows finger drag
 * - Light haptic feedback when crossing tabs
 * - NO distortion, NO glow, NO rainbow colors, NO heavy borders, NO big bouncing, NO extra orb
 */
@Composable
fun NzLiquidGlassNavBar(
    selected: NzTab,
    onSelect: (NzTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val glass = LocalNzGlass.current
    val lang = LocalNzLang.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val tabs = NzTab.entries
    val selectedIdx = tabs.indexOf(selected).coerceAtLeast(0)

    var barWidthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var hoverTabIdx by remember { mutableIntStateOf(selectedIdx) }

    val bubblePos = remember { Animatable(selectedIdx.toFloat()) }

    // Calm, restrained iOS slide curve (zero exaggerated bounce)
    LaunchedEffect(selectedIdx, isDragging) {
        if (!isDragging) {
            if (glass.reduceMotion) {
                bubblePos.snapTo(selectedIdx.toFloat())
            } else {
                bubblePos.animateTo(
                    targetValue = selectedIdx.toFloat(),
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
                )
            }
        }
    }

    val activeIdx = if (isDragging) hoverTabIdx else selectedIdx

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        NzFloatingLiquidGlass(
            cornerRadius = 32.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .height(64.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 5.dp, vertical = 5.dp)
                    .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(tabs.size, glass.reduceMotion) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val slotW = (barWidthPx / tabs.size).coerceAtLeast(1f)
                            val initialIdx = (down.position.x / slotW).toInt().coerceIn(0, tabs.lastIndex)
                            isDragging = true
                            hoverTabIdx = initialIdx
                            var lastHapticIdx = selectedIdx

                            if (initialIdx != lastHapticIdx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastHapticIdx = initialIdx
                            }
                            scope.launch {
                                if (glass.reduceMotion) {
                                    bubblePos.snapTo(initialIdx.toFloat())
                                } else {
                                    bubblePos.animateTo(
                                        initialIdx.toFloat(),
                                        spring(dampingRatio = 0.90f, stiffness = 520f),
                                    )
                                }
                            }

                            var released = false
                            while (!released) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    released = true
                                } else {
                                    val x = change.position.x.coerceIn(0f, barWidthPx)
                                    val continuous = ((x / slotW) - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
                                    val newIdx = (x / slotW).toInt().coerceIn(0, tabs.lastIndex)
                                    scope.launch { bubblePos.snapTo(continuous) }
                                    if (newIdx != hoverTabIdx) {
                                        hoverTabIdx = newIdx
                                        if (newIdx != lastHapticIdx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            lastHapticIdx = newIdx
                                        }
                                    }
                                    change.consume()
                                }
                            }

                            val finalIdx = hoverTabIdx.coerceIn(0, tabs.lastIndex)
                            isDragging = false
                            onSelect(tabs[finalIdx])
                            scope.launch {
                                if (glass.reduceMotion) {
                                    bubblePos.snapTo(finalIdx.toFloat())
                                } else {
                                    bubblePos.animateTo(
                                        finalIdx.toFloat(),
                                        spring(dampingRatio = 0.88f, stiffness = 460f),
                                    )
                                }
                            }
                        }
                    }
                    .testTag("liquid_glass_tab_bar"),
            ) {
                val slotWidthDp = with(density) { (barWidthPx / tabs.size).toDp() }

                // Subtle sliding glass pill under the active tab (zero bouncing or glow)
                Box(
                    modifier = Modifier
                        .offset {
                            val slotW = barWidthPx / tabs.size
                            IntOffset((bubblePos.value * slotW).roundToInt(), 0)
                        }
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(27.dp))
                        .background(
                            if (glass.isDarkMode) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.065f),
                        )
                        .drawBehind {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = if (glass.isDarkMode) {
                                        listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                                    } else {
                                        listOf(Color.White.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.03f))
                                    },
                                ),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                style = Stroke(width = 0.6.dp.toPx()),
                            )
                        },
                )

                // Equal-spaced tab items
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { idx, tab ->
                        val isActive = idx == activeIdx
                        val tint by animateColorAsState(
                            targetValue = if (isActive) {
                                p.primary
                            } else {
                                if (glass.isDarkMode) Color(0xFFAEAEB2) else Color(0xFF6C6C70)
                            },
                            animationSpec = tween(140),
                            label = "ios_tab_tint_${tab.route}",
                        )
                        val label = when (tab) {
                            NzTab.HOME -> NzStrings.tabHome(lang)
                            NzTab.GAMES -> NzStrings.tabGames(lang)
                            NzTab.STORE -> NzStrings.pick(lang, "Store", "স্টোর")
                            NzTab.PROFILE -> NzStrings.tabProfile(lang)
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("liquid_nav_${tab.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (isActive) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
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

/**
 * Clean solid iOS circle chip used inside top chrome when not using blur.
 */
@Composable
fun NzIosSolidChip(
    borderColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = backgroundColor,
        border = BorderStroke(0.5.dp, borderColor),
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
