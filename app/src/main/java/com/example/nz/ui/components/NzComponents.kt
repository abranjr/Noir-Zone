package com.example.nz.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nz.core.DynamicIslandEvent
import com.example.nz.core.GameId
import com.example.nz.core.LevelState
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzRankBand
import com.example.nz.core.NzStoreCatalog
import com.example.nz.core.NzStrings
import com.example.nz.core.RankTier
import com.example.nz.ui.theme.LocalNzPalette
import com.example.nz.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Clean 4-tab iOS navigation bar: Home, Games, Store, Profile.
 */
enum class NzTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home),
    GAMES("games", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    STORE("store", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    PROFILE("profile", Icons.Rounded.Person, Icons.Outlined.Person),
}

/**
 * Clean iOS-style backdrop supporting optional equipped live wallpapers (Pure / Mesh / Aurora).
 * Optimized for 60 FPS with zero heavy GPU blur stalls on low-end phones.
 */
@Composable
fun NzBackdrop(
    modifier: Modifier = Modifier,
    wallpaperId: String = "wp_mesh",
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalNzPalette.current
    val reduce = LocalReduceMotion.current
    val wp = NzStoreCatalog.byId[wallpaperId]
    val drift = if (!reduce && wallpaperId == "wp_aurora") {
        val inf = rememberInfiniteTransition(label = "wp_drift")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse),
            label = "wp_shift",
        ).value
    } else {
        0.35f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bgDeep)
            .drawBehind {
                if (wallpaperId != "wp_none") {
                    val c1 = if (wp != null && wallpaperId == "wp_aurora") Color(wp.primaryHex) else p.primary
                    val c2 = if (wp != null && wallpaperId == "wp_aurora") Color(wp.secondaryHex) else p.accent
                    val alpha = if (p.isLight) {
                        if (wallpaperId == "wp_aurora") 0.14f else 0.08f
                    } else {
                        if (wallpaperId == "wp_aurora") 0.22f else 0.12f
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(c1.copy(alpha = alpha), Color.Transparent),
                            center = Offset(size.width * (0.20f + drift * 0.55f), size.height * 0.08f),
                            radius = size.width * 0.85f,
                        ),
                        center = Offset(size.width * (0.20f + drift * 0.55f), size.height * 0.08f),
                        radius = size.width * 0.85f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(c2.copy(alpha = alpha * 0.8f), Color.Transparent),
                            center = Offset(size.width * (0.85f - drift * 0.45f), size.height * 0.88f),
                            radius = size.width * 0.78f,
                        ),
                        center = Offset(size.width * (0.85f - drift * 0.45f), size.height * 0.88f),
                        radius = size.width * 0.78f,
                    )
                }
            },
        content = content,
    )
}

/**
 * HIGHEST PRIORITY: Authentic iOS-inspired "Liquid Glass" floating capsule tab bar.
 *
 * Features:
 * - Translucent frosted-glass capsule with crisp specular top/bottom rim highlights & soft shadow.
 * - Continuous flowing liquid glass bubble that tracks taps AND press-hold-slide finger scrubbing.
 * - Velocity-sensitive jelly stretch (scaleX expands, scaleY gently compresses) when sliding.
 * - Icon under the bubble lifts & enlarges smoothly.
 * - Light haptic feedback fires every time the bubble moves onto a new tab.
 * - Respects Light/Dark mode, equipped nav bar glass tint, Reduce Motion, and bottom safe area.
 * - Stays rock-solid at 60 FPS on low-end phones (pure GPU layers, zero RenderEffect stall).
 */
@Composable
fun NzLiquidNavBar(
    selected: NzTab,
    onSelect: (NzTab) -> Unit,
    modifier: Modifier = Modifier,
    glassTintId: String = "nt_clear",
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val tabs = NzTab.entries
    val selectedIdx = tabs.indexOf(selected).coerceAtLeast(0)

    val tintItem = NzStoreCatalog.byId[glassTintId]
    val customTint = if (tintItem != null && glassTintId != "nt_clear") Color(tintItem.primaryHex) else null

    var barWidthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var hoverTabIdx by remember { mutableIntStateOf(selectedIdx) }

    // Bubble continuous position in tab units (0f .. (tabs.size - 1))
    val bubblePos = remember { Animatable(selectedIdx.toFloat()) }
    var velocityStretch by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedIdx, isDragging) {
        if (!isDragging) {
            if (reduceMotion) {
                bubblePos.snapTo(selectedIdx.toFloat())
            } else {
                bubblePos.animateTo(
                    targetValue = selectedIdx.toFloat(),
                    animationSpec = spring(
                        dampingRatio = 0.68f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
            velocityStretch = 0f
        }
    }

    val stretchX by animateFloatAsState(
        targetValue = if (reduceMotion) 1f else (1f + velocityStretch.coerceIn(0f, 0.24f)),
        animationSpec = spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium),
        label = "bubble_stretch_x",
    )
    val stretchY by animateFloatAsState(
        targetValue = if (reduceMotion) 1f else (1f - velocityStretch.coerceIn(0f, 0.14f) * 0.6f),
        animationSpec = spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium),
        label = "bubble_stretch_y",
    )

    val activeIdx = if (isDragging) hoverTabIdx else selectedIdx

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val capsuleShape = RoundedCornerShape(34.dp)
        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = if (p.isLight) 16.dp else 22.dp,
                    shape = capsuleShape,
                    ambientColor = Color.Black.copy(alpha = if (p.isLight) 0.14f else 0.55f),
                    spotColor = (customTint ?: p.primary).copy(alpha = if (p.isLight) 0.12f else 0.26f),
                )
                .clip(capsuleShape)
                .background(
                    Brush.verticalGradient(
                        colors = if (p.isLight) {
                            listOf(
                                (customTint?.copy(alpha = 0.14f) ?: Color(0xDFFFFFFF)),
                                Color(0xC9F4F6FA),
                                (customTint?.copy(alpha = 0.10f) ?: Color(0xD6FFFFFF)),
                            )
                        } else {
                            listOf(
                                (customTint?.copy(alpha = 0.24f) ?: Color(0xD62C2C32)),
                                Color(0xDE1B1B1F),
                                Color(0xE8161619),
                            )
                        },
                    ),
                )
                .drawBehind {
                    // Crisp Liquid Glass outer rim highlight
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (p.isLight) 0.95f else 0.36f),
                                Color.White.copy(alpha = if (p.isLight) 0.35f else 0.10f),
                                Color.White.copy(alpha = if (p.isLight) 0.70f else 0.20f),
                            ),
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = 1.25.dp.toPx()),
                    )
                    // Inner top frosted specular arc line
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (p.isLight) 0.95f else 0.42f),
                                Color.Transparent,
                            ),
                        ),
                        start = Offset(size.width * 0.14f, 1.5.dp.toPx()),
                        end = Offset(size.width * 0.86f, 1.5.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(tabs.size, reduceMotion) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val slotW = (barWidthPx / tabs.size).coerceAtLeast(1f)
                            val initialIdx = (down.position.x / slotW).toInt().coerceIn(0, tabs.lastIndex)
                            isDragging = true
                            hoverTabIdx = initialIdx
                            var lastX = down.position.x
                            var lastHapticIdx = selectedIdx

                            if (initialIdx != lastHapticIdx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastHapticIdx = initialIdx
                            }
                            scope.launch {
                                if (reduceMotion) {
                                    bubblePos.snapTo(initialIdx.toFloat())
                                } else {
                                    bubblePos.animateTo(
                                        initialIdx.toFloat(),
                                        spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMedium),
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
                                    val dx = x - lastX
                                    lastX = x
                                    velocityStretch = (abs(dx) / 14f).coerceIn(0f, 0.24f)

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
                            velocityStretch = 0f
                            onSelect(tabs[finalIdx])
                            scope.launch {
                                if (reduceMotion) {
                                    bubblePos.snapTo(finalIdx.toFloat())
                                } else {
                                    bubblePos.animateTo(
                                        finalIdx.toFloat(),
                                        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                            }
                        }
                    }
                    .testTag("liquid_glass_tab_bar"),
            ) {
                val slotWidthDp = with(density) { (barWidthPx / tabs.size).toDp() }

                // Flowing, stretching Liquid Glass capsule bubble
                Box(
                    modifier = Modifier
                        .offset {
                            val slotW = barWidthPx / tabs.size
                            IntOffset((bubblePos.value * slotW).roundToInt(), 0)
                        }
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp)
                        .graphicsLayer {
                            scaleX = stretchX
                            scaleY = stretchY
                        }
                        .clip(RoundedCornerShape(29.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (p.isLight) {
                                    listOf(
                                        Color.White.copy(alpha = 0.96f),
                                        (customTint ?: p.primary).copy(alpha = 0.14f),
                                        Color.White.copy(alpha = 0.80f),
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.24f),
                                        (customTint ?: p.primary).copy(alpha = 0.26f),
                                        Color.White.copy(alpha = 0.12f),
                                    )
                                },
                            ),
                        )
                        .drawBehind {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (p.isLight) 1f else 0.55f),
                                        Color.White.copy(alpha = if (p.isLight) 0.28f else 0.10f),
                                    ),
                                ),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        },
                )

                // Tab icons & labels
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { idx, tab ->
                        val isActive = idx == activeIdx
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                reduceMotion -> 1f
                                isDragging && isActive -> 1.18f
                                isActive -> 1.10f
                                else -> 0.95f
                            },
                            animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
                            label = "tab_scale_${tab.route}",
                        )
                        val tint by animateColorAsState(
                            targetValue = if (isActive) {
                                customTint ?: p.primary
                            } else {
                                if (p.isLight) Color(0xFF55555A) else Color(0xFFAEAEB2)
                            },
                            animationSpec = tween(160),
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
                                modifier = Modifier
                                    .size(23.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                        translationY = if (isDragging && isActive && !reduceMotion) -3f else 0f
                                    },
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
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
 * Dynamic Island-style top popup banner for rewards, rank changes, streaks, and season resets.
 */
@Composable
fun NzDynamicIslandBanner(
    event: DynamicIslandEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    LaunchedEffect(event?.id) {
        if (event != null) {
            delay(2800L)
            onDismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = event != null,
            enter = if (reduce) fadeIn(tween(150)) else {
                slideInVertically(spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) { -it } +
                    scaleIn(spring(dampingRatio = 0.65f), initialScale = 0.72f) + fadeIn(tween(140))
            },
            exit = if (reduce) fadeOut(tween(150)) else {
                slideOutVertically(tween(220)) { -it } + scaleOut(tween(220), targetScale = 0.78f) + fadeOut(tween(180))
            },
        ) {
            event?.let { ev ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xF0121214),
                    shadowElevation = 18.dp,
                    border = BorderStroke(1.dp, Color(ev.accentHex).copy(alpha = 0.65f)),
                    modifier = Modifier.clickable { onDismiss() }.testTag("dynamic_island_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(ev.glyph, fontSize = 20.sp)
                        Column {
                            Text(
                                text = ev.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = ev.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD1D1D6),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared Avatar/Photo renderer with equipped animated frame and optional rank badge.
 * Used across Home, Profile, Leaderboard, and in-match HUDs!
 */
@Composable
fun NzAvatarView(
    avatarItemId: String,
    photoPath: String?,
    frameItemId: String,
    rankBand: NzRankBand? = null,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val avatarItem = NzStoreCatalog.byId[avatarItemId] ?: NzStoreCatalog.allNatureAvatars.first()
    val frameItem = NzStoreCatalog.byId[frameItemId]
    val p = LocalNzPalette.current

    val bitmap = remember(photoPath) {
        if (!photoPath.isNullOrBlank()) {
            runCatching {
                val f = File(photoPath)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            }.getOrNull()
        } else {
            null
        }
    }

    val ringColors = when (frameItemId) {
        "fr_aqua" -> listOf(Color(0xFF007AFF), Color(0xFF5AC8FA), Color(0xFF007AFF))
        "fr_sakura" -> listOf(Color(0xFFFF6482), Color(0xFFFFC1CC), Color(0xFFFF375F))
        "fr_prism" -> listOf(Color(0xFFAF52DE), Color(0xFF007AFF), Color(0xFF34C759), Color(0xFFFF9500))
        "fr_legend" -> listOf(Color(0xFFFFD166), Color(0xFFFF6B00), Color(0xFFFFF3B0), Color(0xFFFF9500))
        else -> listOf(p.glassBorder, p.glassBorder)
    }
    val ringWidth = if (frameItemId == "fr_none") 1.5.dp else 3.dp

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.sweepGradient(ringColors))
                .padding(ringWidth)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(avatarItem.primaryHex), Color(avatarItem.secondaryHex)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            } else {
                Text(
                    text = avatarItem.glyph,
                    fontSize = (size.value * 0.48f).sp,
                )
            }
        }

        if (rankBand != null) {
            Surface(
                shape = CircleShape,
                color = Color(rankBand.colorHex),
                border = BorderStroke(1.5.dp, p.surface),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.36f).coerceAtLeast(18.dp)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = rankBand.glyph,
                        fontSize = ((size.value * 0.19f).coerceAtLeast(9f)).sp,
                    )
                }
            }
        }
    }
}

@Composable
fun NzLiquidSegmentBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val reduce = LocalReduceMotion.current
    Surface(
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (p.isLight) Color(0x14767680) else Color(0x2E767680),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            val w = maxWidth / options.size.coerceAtLeast(1)
            val offsetX by animateDpAsState(
                targetValue = w * selectedIndex,
                animationSpec = if (reduce) tween(0) else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                label = "seg_offset",
            )
            Surface(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(w)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(11.dp),
                color = if (p.isLight) Color.White else Color(0xFF636366),
                shadowElevation = if (p.isLight) 2.dp else 0.dp,
            ) {}
            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { idx, label ->
                    val active = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { onSelect(idx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) p.textPrimary else p.textSecondary,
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
    cornerRadius: Dp = 20.dp,
    containerColor: Color = LocalNzPalette.current.surface,
    borderColor: Color = LocalNzPalette.current.glassBorder,
    elevationDp: Dp = if (LocalNzPalette.current.isLight) 1.dp else 0.dp,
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
        border = BorderStroke(0.8.dp, borderColor),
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
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = p.hairline.copy(alpha = 0.5f),
            disabledContentColor = p.textMuted,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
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
        color = p.gold.copy(alpha = if (p.isLight) 0.16f else 0.20f),
        border = BorderStroke(0.8.dp, p.gold.copy(alpha = 0.45f)),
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
        color = primary.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, primary.copy(alpha = 0.50f)),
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
    height: Dp = 7.dp,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(if (p.isLight) Color(0x16000000) else Color.White.copy(alpha = 0.14f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.85f)))),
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
                tint = if (i <= stars) p.gold else p.textMuted.copy(alpha = 0.45f),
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
            border = BorderStroke(0.8.dp, p.glassBorder),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("nz_back_btn")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = NzStrings.back(lang),
                    tint = p.primary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = p.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
            Spacer(Modifier.width(6.dp))
        }
        NzCoinPill(coins = coins)
    }
}

@Composable
fun NzGameEmblem(
    game: GameId,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
) {
    val accent = Color(game.accentHex)
    val darker = Color(
        red = accent.red * 0.72f,
        green = accent.green * 0.72f,
        blue = accent.blue * 0.72f,
        alpha = 1f,
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.linearGradient(listOf(accent, darker))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
            val w = this.size.width
            val h = this.size.height
            when (game) {
                GameId.LUDO -> {
                    drawRoundRect(Color.White, cornerRadius = CornerRadius(w * 0.22f, w * 0.22f), style = Stroke(width = w * 0.11f))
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
                            lvl.stars > 0 -> accent.copy(alpha = 0.18f)
                            lvl.unlocked -> p.surfaceElevated
                            nextUnlockable -> p.gold.copy(alpha = 0.14f)
                            else -> p.hairline.copy(alpha = 0.28f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                lvl.stars > 0 -> accent
                                lvl.unlocked -> accent.copy(alpha = 0.40f)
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
                                Text(NzStrings.num(lang, lvl.level), style = MaterialTheme.typography.titleMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                NzStarRow(stars = lvl.stars, size = 11.dp)
                            } else {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = if (nextUnlockable) p.gold else p.textMuted, modifier = Modifier.size(16.dp))
                                if (nextUnlockable) {
                                    Text("${NzStrings.num(lang, lvl.unlockCost)}", style = MaterialTheme.typography.labelSmall, color = p.goldDeep, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
