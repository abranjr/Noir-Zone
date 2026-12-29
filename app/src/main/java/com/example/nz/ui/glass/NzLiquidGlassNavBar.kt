package com.example.nz.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.sp
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzTab
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Compatibility wrapper kept solely so HomeScreen top pills continue compiling unchanged
 * until the user approves changes beyond the navigation bar.
 */
@Composable
fun NzFloatingLiquidGlass(
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalNzGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val overlayColor = if (glass.isDarkMode) {
        Color(0xFF1C1C1E).copy(alpha = 0.60f)
    } else {
        Color.White.copy(alpha = 0.60f)
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f),
            )
            .clip(shape),
    ) {
        NzLiveBlurBackdrop(
            blurRadiusDp = 20f,
            overlayColor = overlayColor,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.40f),
                        topLeft = Offset(0.5f, 0.5f),
                        size = Size((size.width - 1f).coerceAtLeast(0f), (size.height - 1f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                        style = Stroke(width = 1f),
                    )
                },
            content = content,
        )
    }
}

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
 * Clean, minimal iOS 27 floating capsule tab bar built strictly to exact spec:
 * - Floating capsule: height 64.dp, side margin 20.dp, bottom margin 12.dp, fully rounded
 * - Background: live blur (~20 radius) + white 60% (Light) / dark gray 60% (Dark)
 * - Edge: exact 1px white highlight at 40% opacity
 * - Shadow: very soft, 8% black
 * - 4 equal tabs: Home, Games, Store, Profile (icon 24.dp, label 11.sp)
 * - Selected tab: capsule pill in gray 15% opacity, iOS blue icon & label
 * - Slide: follows finger, grows 5% while held, settles with soft spring (no big bounce)
 * - No glow, rainbow colors, thick borders, strong distortion, or gradients
 */
@Composable
fun NzLiquidGlassNavBar(
    selected: NzTab,
    onSelect: (NzTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalNzGlass.current
    val lang = LocalNzLang.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val tabs = NzTab.entries
    val selectedIdx = tabs.indexOf(selected).coerceAtLeast(0)

    var innerWidthPx by remember { mutableFloatStateOf(1f) }
    var isHeld by remember { mutableStateOf(false) }
    var hoverTabIdx by remember { mutableIntStateOf(selectedIdx) }

    val pillPos = remember { Animatable(selectedIdx.toFloat()) }

    val softSpring = remember {
        spring<Float>(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow)
    }

    LaunchedEffect(selectedIdx, isHeld) {
        if (!isHeld) {
            if (glass.reduceMotion) {
                pillPos.snapTo(selectedIdx.toFloat())
            } else {
                pillPos.animateTo(selectedIdx.toFloat(), softSpring)
            }
        }
    }

    val pillScale by animateFloatAsState(
        targetValue = if (isHeld && !glass.reduceMotion) 1.05f else 1f,
        animationSpec = softSpring,
        label = "tab_pill_hold_scale",
    )

    val capsuleShape = RoundedCornerShape(percent = 50)
    val backgroundOverlay = if (glass.isDarkMode) {
        Color(0xFF1C1C1E).copy(alpha = 0.60f)
    } else {
        Color.White.copy(alpha = 0.60f)
    }
    val selectedPillColor = Color(0xFF8E8E93).copy(alpha = 0.15f)
    val activeBlue = if (glass.isDarkMode) Color(0xFF0A84FF) else Color(0xFF007AFF)
    val inactiveColor = if (glass.isDarkMode) {
        Color(0xFFEBEBF5).copy(alpha = 0.68f)
    } else {
        Color(0xFF3C3C43).copy(alpha = 0.72f)
    }
    val activeIdx = if (isHeld) hoverTabIdx else selectedIdx

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = capsuleShape,
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.08f),
                )
                .clip(capsuleShape),
        ) {
            // Live blur (radius ~20) + flat 60% white / dark gray tint
            NzLiveBlurBackdrop(
                blurRadiusDp = 20f,
                overlayColor = backgroundOverlay,
                modifier = Modifier.matchParentSize(),
            )

            // Exact 1px white highlight edge at 40% opacity
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.40f),
                            topLeft = Offset(0.5f, 0.5f),
                            size = Size((size.width - 1f).coerceAtLeast(0f), (size.height - 1f).coerceAtLeast(0f)),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                            style = Stroke(width = 1f),
                        )
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .onSizeChanged { innerWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(tabs.size, glass.reduceMotion) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val slotW = (innerWidthPx / tabs.size).coerceAtLeast(1f)
                            val startIdx = (down.position.x / slotW).toInt().coerceIn(0, tabs.lastIndex)
                            isHeld = true
                            hoverTabIdx = startIdx
                            var lastHapticIdx = selectedIdx

                            if (startIdx != lastHapticIdx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastHapticIdx = startIdx
                            }
                            scope.launch {
                                if (glass.reduceMotion) {
                                    pillPos.snapTo(startIdx.toFloat())
                                } else {
                                    pillPos.animateTo(startIdx.toFloat(), softSpring)
                                }
                            }

                            var released = false
                            while (!released) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    released = true
                                } else {
                                    val x = change.position.x.coerceIn(0f, innerWidthPx)
                                    val continuous = ((x / slotW) - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
                                    val newIdx = (x / slotW).toInt().coerceIn(0, tabs.lastIndex)
                                    scope.launch { pillPos.snapTo(continuous) }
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
                            isHeld = false
                            onSelect(tabs[finalIdx])
                            scope.launch {
                                if (glass.reduceMotion) {
                                    pillPos.snapTo(finalIdx.toFloat())
                                } else {
                                    pillPos.animateTo(finalIdx.toFloat(), softSpring)
                                }
                            }
                        }
                    }
                    .testTag("liquid_glass_tab_bar"),
            ) {
                val slotWidthDp = with(density) { (innerWidthPx / tabs.size).toDp() }

                // Flat gray 15% opacity capsule pill that follows the finger and grows 5% while held
                Box(
                    modifier = Modifier
                        .offset {
                            val slotW = innerWidthPx / tabs.size
                            IntOffset((pillPos.value * slotW).roundToInt(), 0)
                        }
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .clip(RoundedCornerShape(percent = 50))
                        .background(selectedPillColor),
                )

                // 4 equal tabs: Home, Games, Store, Profile
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { idx, tab ->
                        val isActive = idx == activeIdx
                        val tint by animateColorAsState(
                            targetValue = if (isActive) activeBlue else inactiveColor,
                            animationSpec = tween(120),
                            label = "tab_tint_${tab.route}",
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
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                lineHeight = 12.sp,
                                color = tint,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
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
