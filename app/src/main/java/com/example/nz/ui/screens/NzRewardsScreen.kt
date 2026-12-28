package com.example.nz.ui.screens

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nz.core.AvatarDef
import com.example.nz.core.DailyStreakState
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzCatalog
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.core.ThemeSkinDef
import com.example.nz.ui.components.NzCoinPill
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzLiquidSegmentBar
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NzRewardsScreen(
    snapshot: NzSnapshot,
    onClaimDailyLogin: () -> Unit,
    onClaimChest: () -> Unit,
    onStartSpin: suspend () -> Pair<Int, Int>?,
    onSettleSpin: suspend () -> Int,
    onBuyHintPack: () -> Unit,
    onBuyOrEquipAvatar: (String) -> Unit,
    onBuyOrEquipTheme: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val scope = rememberCoroutineScope()

    var section by remember { mutableIntStateOf(0) }
    var spinning by remember { mutableStateOf(false) }
    var lastSpinPrize by remember { mutableIntStateOf(0) }
    val wheelRotation = remember { Animatable(0f) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(NzStrings.tabRewards(lang), style = MaterialTheme.typography.headlineMedium, color = p.textPrimary)
                        Text(
                            NzStrings.pick(lang, "Daily streaks, lucky spin & shop", "দৈনিক বোনাস, লাকি স্পিন ও শপ"),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                    NzCoinPill(coins = snapshot.coins)
                }
            }

            item {
                NzLiquidSegmentBar(
                    options = listOf(
                        NzStrings.pick(lang, "Daily", "ডেইলি"),
                        NzStrings.pick(lang, "Spin", "স্পিন"),
                        NzStrings.pick(lang, "Shop", "শপ"),
                    ),
                    selectedIndex = section,
                    onSelect = { section = it },
                    modifier = Modifier.fillMaxWidth().testTag("rewards_segment_bar"),
                )
            }

            when (section) {
                0 -> {
                    item {
                        DailyStreakCard(
                            streak = snapshot.streak,
                            onClaim = onClaimDailyLogin,
                        )
                    }
                    item {
                        NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(p.gold.copy(alpha = 0.20f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, null, tint = if (p.isLight) p.goldDeep else p.gold, modifier = Modifier.size(26.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(NzStrings.pick(lang, "Daily Mission Chest", "ডেইলি মিশন চেস্ট"), style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                                    Text(
                                        NzStrings.pick(
                                            lang,
                                            "Finish 2 daily missions to unlock +${DailyStreakState.CHEST_REWARD_COINS} coins",
                                            "২টি দৈনিক মিশন শেষ করলে +${NzStrings.num(lang, DailyStreakState.CHEST_REWARD_COINS)} কয়েন",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textSecondary,
                                    )
                                }
                                NzTactileButton(
                                    text = if (snapshot.streak.chestReady) NzStrings.claim(lang) else NzStrings.pick(lang, "Locked", "লকড"),
                                    enabled = snapshot.streak.chestReady,
                                    onClick = onClaimChest,
                                    containerColor = p.goldDeep,
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    NzStrings.pick(lang, "Daily Lucky Spin", "দৈনিক লাকি স্পিন"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = p.textPrimary,
                                )
                                Text(
                                    NzStrings.pick(
                                        lang,
                                        "One verified free spin per day. Wins are credited directly to your balance.",
                                        "প্রতিদিন ১টি ফ্রি স্পিন। জেতা কয়েন সরাসরি ব্যালেন্সে যোগ হয়।",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textSecondary,
                                    textAlign = TextAlign.Center,
                                )

                                LuckySpinWheelCanvas(
                                    rewards = NzCatalog.spinWheelRewards,
                                    rotationDeg = wheelRotation.value,
                                    modifier = Modifier.size(256.dp),
                                )

                                if (lastSpinPrize > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = p.success.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, p.success.copy(alpha = 0.5f)),
                                    ) {
                                        Text(
                                            text = NzStrings.pick(
                                                lang,
                                                "Won +$lastSpinPrize coins!",
                                                "জিতেছেন +${NzStrings.num(lang, lastSpinPrize)} কয়েন!",
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = p.success,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                        )
                                    }
                                }

                                val canSpin = snapshot.streak.canSpinToday && !spinning
                                NzTactileButton(
                                    text = when {
                                        spinning -> NzStrings.pick(lang, "Spinning...", "ঘুরছে...")
                                        canSpin -> NzStrings.pick(lang, "Spin Free", "ফ্রি স্পিন")
                                        else -> NzStrings.pick(lang, "Come Back Tomorrow", "আগামীকাল আবার আসুন")
                                    },
                                    enabled = canSpin,
                                    onClick = {
                                        if (spinning) return@NzTactileButton
                                        scope.launch {
                                            spinning = true
                                            val result = onStartSpin()
                                            if (result != null) {
                                                val (idx, _) = result
                                                val slice = 360f / NzCatalog.spinWheelRewards.size
                                                // Pointer sits at top (-90 deg). Land center of slice idx under pointer.
                                                val targetMod = (360f - (idx * slice + slice / 2f)) % 360f
                                                val base = wheelRotation.value - (wheelRotation.value % 360f)
                                                val destination = base + 360f * 5f + targetMod
                                                wheelRotation.animateTo(
                                                    targetValue = destination,
                                                    animationSpec = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                                                )
                                                val settled = onSettleSpin()
                                                if (settled > 0) lastSpinPrize = settled
                                            }
                                            spinning = false
                                        }
                                    },
                                    icon = Icons.Rounded.AutoAwesome,
                                    modifier = Modifier.fillMaxWidth(0.75f).testTag("spin_wheel_btn"),
                                )
                            }
                        }
                    }
                }

                else -> {
                    // Hint Pack
                    item {
                        NzGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = p.quizCyan.copy(alpha = if (p.isLight) 0.10f else 0.12f),
                            borderColor = p.quizCyan.copy(alpha = 0.35f),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(p.quizCyan.copy(alpha = 0.20f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Lightbulb, null, tint = p.quizCyan, modifier = Modifier.size(25.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        NzStrings.pick(lang, "Hint Pack (×${NzCatalog.HINT_PACK_COUNT})", "হিন্ট প্যাক (×${NzStrings.num(lang, NzCatalog.HINT_PACK_COUNT)})"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = p.textPrimary,
                                    )
                                    Text(
                                        NzStrings.pick(
                                            lang,
                                            "Owned: ${snapshot.freeHints} hints • For Quiz & Word",
                                            "সংগ্রহে: ${NzStrings.num(lang, snapshot.freeHints)}টি • কুইজ ও শব্দ ধাঁধার জন্য",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textSecondary,
                                    )
                                }
                                NzTactileButton(
                                    text = "${NzStrings.num(lang, NzCatalog.HINT_PACK_PRICE)}",
                                    enabled = snapshot.coins >= NzCatalog.HINT_PACK_PRICE,
                                    onClick = onBuyHintPack,
                                    containerColor = p.quizCyan,
                                    modifier = Modifier.testTag("buy_hint_pack_btn"),
                                )
                            }
                        }
                    }

                    // Avatars grid
                    item {
                        Text(
                            NzStrings.pick(lang, "Player Avatars", "প্লেয়ার অ্যাভাটার"),
                            style = MaterialTheme.typography.titleLarge,
                            color = p.textPrimary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            NzCatalog.avatars.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    pair.forEach { av ->
                                        AvatarShopCard(
                                            avatar = av,
                                            owned = av.id in snapshot.ownedAvatars,
                                            equipped = av.id == snapshot.settings.activeAvatarId,
                                            canAfford = snapshot.coins >= av.price,
                                            onClick = { onBuyOrEquipAvatar(av.id) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Themes
                    item {
                        Text(
                            NzStrings.pick(lang, "Studio Themes", "স্টুডিও থিম"),
                            style = MaterialTheme.typography.titleLarge,
                            color = p.textPrimary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            NzCatalog.themes.forEach { theme ->
                                ThemeShopCard(
                                    theme = theme,
                                    owned = theme.id in snapshot.ownedThemes,
                                    equipped = theme.id == snapshot.settings.activeThemeId,
                                    canAfford = snapshot.coins >= theme.price,
                                    onClick = { onBuyOrEquipTheme(theme.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyStreakCard(
    streak: DailyStreakState,
    onClaim: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    NzGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.snakesCoral.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = p.snakesCoral, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        NzStrings.pick(lang, "7-Day Login Streak", "৭ দিনের লগইন স্ট্রিক"),
                        style = MaterialTheme.typography.titleLarge,
                        color = p.textPrimary,
                    )
                    Text(
                        NzStrings.pick(
                            lang,
                            "Current streak: ${streak.streakDays} day(s)",
                            "চলমান স্ট্রিক: ${NzStrings.num(lang, streak.streakDays)} দিন",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DailyStreakState.cycleRewards.forEachIndexed { idx, reward ->
                    val past = if (streak.claimedToday) {
                        val todayIdx = (streak.cycleDay + 6) % 7
                        idx <= todayIdx
                    } else {
                        idx < streak.cycleDay
                    }
                    val isToday = !streak.claimedToday && idx == streak.cycleDay
                    Surface(
                        modifier = Modifier.weight(1f).height(64.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isToday -> p.primary.copy(alpha = 0.24f)
                            past -> p.success.copy(alpha = 0.16f)
                            else -> p.surfaceElevated
                        },
                        border = BorderStroke(
                            width = if (isToday) 1.5.dp else 1.dp,
                            color = when {
                                isToday -> p.primary
                                past -> p.success.copy(alpha = 0.45f)
                                else -> p.glassBorder
                            },
                        ),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(2.dp),
                        ) {
                            Text(
                                "D${NzStrings.num(lang, idx + 1)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted,
                                fontSize = 10.sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            if (past) {
                                Icon(Icons.Rounded.Check, null, tint = p.success, modifier = Modifier.size(16.dp))
                            } else {
                                Text(
                                    NzStrings.num(lang, reward),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) p.primary else p.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            NzTactileButton(
                text = if (streak.claimedToday) {
                    NzStrings.claimed(lang)
                } else {
                    val amt = DailyStreakState.cycleRewards[streak.cycleDay.coerceIn(0, 6)]
                    NzStrings.pick(lang, "Claim Day Bonus (+$amt)", "আজকের বোনাস নিন (+${NzStrings.num(lang, amt)})")
                },
                enabled = !streak.claimedToday,
                onClick = onClaim,
                modifier = Modifier.fillMaxWidth().testTag("claim_daily_login_btn"),
            )
        }
    }
}

@Composable
private fun LuckySpinWheelCanvas(
    rewards: List<Int>,
    rotationDeg: Float,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val sliceColors = listOf(
        Color(0xFF6E6BFF),
        Color(0xFF22C58B),
        Color(0xFFFFAE42),
        Color(0xFF2CB9FF),
        Color(0xFFFF5E6C),
        Color(0xFFB47CFF),
        Color(0xFFF8C146),
        Color(0xFF14B8A6),
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 12.dp)) {
            val radius = (size.minDimension / 2f) - 10.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val diameter = Size(radius * 2f, radius * 2f)
            val sweep = 360f / rewards.size

            // Outer rim glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.primary.copy(alpha = 0.25f), Color.Transparent),
                    center = center,
                    radius = radius + 14.dp.toPx(),
                ),
                radius = radius + 14.dp.toPx(),
                center = center,
            )

            rotate(degrees = rotationDeg, pivot = center) {
                rewards.forEachIndexed { i, prize ->
                    val startAngle = -90f + i * sweep
                    drawArc(
                        color = sliceColors[i % sliceColors.size],
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = topLeft,
                        size = diameter,
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.35f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = topLeft,
                        size = diameter,
                        style = Stroke(width = 2.dp.toPx()),
                    )

                    val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
                    val tx = center.x + (radius * 0.64f * cos(midRad)).toFloat()
                    val ty = center.y + (radius * 0.64f * sin(midRad)).toFloat() + 6.dp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(
                        NzStrings.num(lang, prize),
                        tx,
                        ty,
                        Paint().apply {
                            color = android.graphics.Color.WHITE
                            textSize = 14.sp.toPx()
                            isFakeBoldText = true
                            textAlign = Paint.Align.CENTER
                            isAntiAlias = true
                        },
                    )
                }
            }

            // Outer bezel & center hub
            drawCircle(Color.White.copy(alpha = 0.7f), radius, center, style = Stroke(width = 3.dp.toPx()))
            drawCircle(p.bgDeep, 22.dp.toPx(), center)
            drawCircle(p.gold, 22.dp.toPx(), center, style = Stroke(width = 3.dp.toPx()))
            drawCircle(p.gold, 7.dp.toPx(), center)

            // Top pointer triangle
            val ptr = Path().apply {
                moveTo(center.x, center.y - radius + 12.dp.toPx())
                lineTo(center.x - 11.dp.toPx(), center.y - radius - 10.dp.toPx())
                lineTo(center.x + 11.dp.toPx(), center.y - radius - 10.dp.toPx())
                close()
            }
            drawPath(ptr, p.gold)
            drawPath(ptr, Color(0xFF2B1C00), style = Stroke(width = 1.5.dp.toPx()))
        }
    }
}

@Composable
private fun AvatarShopCard(
    avatar: AvatarDef,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    NzGlassCard(
        modifier = modifier.clickable(enabled = owned || canAfford, onClick = onClick),
        borderColor = if (equipped) p.primary else p.glassBorder,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(avatar.primaryHex), Color(avatar.secondaryHex)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(avatar.glyph, fontSize = 24.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
            Text(
                NzStrings.pick(lang, avatar.nameEn, avatar.nameBn),
                style = MaterialTheme.typography.titleSmall,
                color = p.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = when {
                    equipped -> p.primary.copy(alpha = 0.22f)
                    owned -> p.success.copy(alpha = 0.16f)
                    canAfford -> p.gold.copy(alpha = 0.18f)
                    else -> p.glassBorder.copy(alpha = 0.4f)
                },
            ) {
                Text(
                    text = when {
                        equipped -> NzStrings.pick(lang, "Equipped", "ব্যবহৃত")
                        owned -> NzStrings.pick(lang, "Equip", "ব্যবহার")
                        else -> "${NzStrings.num(lang, avatar.price)} ◉"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        equipped -> p.primary
                        owned -> p.success
                        canAfford -> if (p.isLight) p.goldDeep else p.gold
                        else -> p.textMuted
                    },
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun ThemeShopCard(
    theme: ThemeSkinDef,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    NzGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = owned || canAfford, onClick = onClick),
        borderColor = if (equipped) Color(theme.primaryHex) else p.glassBorder,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(theme.bgHex))
                    .padding(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(6.dp)).background(Color(theme.primaryHex)))
                    Box(modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(6.dp)).background(Color(theme.accentHex)))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    NzStrings.pick(lang, theme.nameEn, theme.nameBn),
                    style = MaterialTheme.typography.titleMedium,
                    color = p.textPrimary,
                )
                Text(
                    if (theme.isLight) NzStrings.pick(lang, "Light Studio Palette", "লাইট থিম")
                    else NzStrings.pick(lang, "Dark Studio Palette", "ডার্ক থিম"),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textSecondary,
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (equipped) Color(theme.primaryHex) else p.surfaceElevated,
                border = BorderStroke(1.dp, if (equipped) Color(theme.primaryHex) else p.glassBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (equipped) Icons.Rounded.Check else Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = if (equipped) Color.White else p.textPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = when {
                            equipped -> NzStrings.pick(lang, "Active", "সক্রিয়")
                            owned -> NzStrings.pick(lang, "Use", "ব্যবহার")
                            else -> NzStrings.num(lang, theme.price)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (equipped) Color.White else p.textPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
