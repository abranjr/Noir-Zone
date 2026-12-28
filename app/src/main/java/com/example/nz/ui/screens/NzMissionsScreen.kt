package com.example.nz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nz.core.DailyStreakState
import com.example.nz.core.LocalNzLang
import com.example.nz.core.MissionPeriod
import com.example.nz.core.MissionState
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzCoinPill
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzLiquidSegmentBar
import com.example.nz.ui.components.NzProgressBar
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.theme.LocalNzPalette

@Composable
fun NzMissionsScreen(
    snapshot: NzSnapshot,
    onClaimMission: (String) -> Unit,
    onClaimChest: () -> Unit,
    onClaimWeeklyBonus: () -> Unit,
    onOpenRewards: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    var segment by remember { mutableIntStateOf(0) }

    val period = when (segment) {
        0 -> MissionPeriod.DAILY
        1 -> MissionPeriod.WEEKLY
        else -> MissionPeriod.SPECIAL
    }
    val missions = remember(snapshot.missions, period) {
        snapshot.missions.filter { it.def.period == period }
    }
    val completedCount = missions.count { it.isComplete }
    val claimableCount = missions.count { it.isComplete && !it.claimed }

    val dailyDone = snapshot.missions.count { it.def.period == MissionPeriod.DAILY && it.isComplete }
    val weeklyDone = snapshot.missions.count { it.def.period == MissionPeriod.WEEKLY && it.isComplete }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = NzStrings.tabMissions(lang),
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.textPrimary,
                        )
                        Text(
                            text = NzStrings.pick(
                                lang,
                                "Earn coins & XP from real gameplay",
                                "খেলে খেলে কয়েন ও এক্সপি অর্জন করুন",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                    NzCoinPill(coins = snapshot.coins, onClick = onOpenRewards)
                }
            }

            item {
                NzLiquidSegmentBar(
                    options = listOf(
                        NzStrings.pick(lang, "Daily", "দৈনিক"),
                        NzStrings.pick(lang, "Weekly", "সাপ্তাহিক"),
                        NzStrings.pick(lang, "Special", "বিশেষ"),
                    ),
                    selectedIndex = segment,
                    onSelect = { segment = it },
                    modifier = Modifier.fillMaxWidth().testTag("missions_segment_bar"),
                )
            }

            // Progress summary + Chest / Weekly bonus card
            item {
                val frac = if (missions.isEmpty()) 0f else completedCount.toFloat() / missions.size
                NzGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = p.surfaceElevated,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(p.primary, p.accent))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (period == MissionPeriod.SPECIAL) Icons.Rounded.AutoAwesome else Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${NzStrings.num(lang, completedCount)} / ${NzStrings.num(lang, missions.size)} " +
                                        NzStrings.pick(lang, "Completed", "সম্পন্ন"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.textPrimary,
                                )
                                Text(
                                    text = if (claimableCount > 0) {
                                        NzStrings.pick(
                                            lang,
                                            "$claimableCount reward(s) ready to claim",
                                            "${NzStrings.num(lang, claimableCount)}টি পুরস্কার সংগ্রহের জন্য প্রস্তুত",
                                        )
                                    } else {
                                        NzStrings.pick(
                                            lang,
                                            "Play any game to fill mission bars",
                                            "মিশন পূরণ করতে যেকোনো গেম খেলুন",
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (claimableCount > 0) p.success else p.textSecondary,
                                )
                            }
                        }
                        NzProgressBar(fraction = frac, color = p.primary, height = 9.dp)
                    }
                }
            }

            if (period == MissionPeriod.DAILY) {
                item {
                    val chestClaimed = snapshot.streak.chestClaimedDate.isNotEmpty() && !snapshot.streak.chestReady && dailyDone >= 2
                    BonusBannerCard(
                        title = NzStrings.pick(lang, "Daily Reward Chest", "ডেইলি রিওয়ার্ড চেস্ট"),
                        subtitle = NzStrings.pick(
                            lang,
                            "Complete 2 daily missions (${dailyDone.coerceAtMost(2)}/2) for +${DailyStreakState.CHEST_REWARD_COINS} coins",
                            "২টি দৈনিক মিশন পূরণ করুন (${NzStrings.num(lang, dailyDone.coerceAtMost(2))}/২) → +${NzStrings.num(lang, DailyStreakState.CHEST_REWARD_COINS)} কয়েন",
                        ),
                        rewardCoins = DailyStreakState.CHEST_REWARD_COINS,
                        ready = snapshot.streak.chestReady,
                        claimed = chestClaimed,
                        accent = p.gold,
                        onClaim = onClaimChest,
                        testTag = "daily_chest_claim_btn",
                    )
                }
            }

            if (period == MissionPeriod.WEEKLY) {
                item {
                    val weeklyReady = weeklyDone >= 2 && snapshot.streak.weeklyBonusClaimedWeek.isEmpty()
                    val weeklyClaimed = weeklyDone >= 2 && snapshot.streak.weeklyBonusClaimedWeek.isNotEmpty()
                    BonusBannerCard(
                        title = NzStrings.pick(lang, "Weekly Bonus Vault", "সাপ্তাহিক বোনাস ভল্ট"),
                        subtitle = NzStrings.pick(
                            lang,
                            "Complete 2 weekly missions (${weeklyDone.coerceAtMost(2)}/2) for +${DailyStreakState.WEEKLY_BONUS_COINS} coins",
                            "২টি সাপ্তাহিক মিশন পূরণ করুন (${NzStrings.num(lang, weeklyDone.coerceAtMost(2))}/২) → +${NzStrings.num(lang, DailyStreakState.WEEKLY_BONUS_COINS)} কয়েন",
                        ),
                        rewardCoins = DailyStreakState.WEEKLY_BONUS_COINS,
                        ready = weeklyReady,
                        claimed = weeklyClaimed,
                        accent = p.accent,
                        onClaim = onClaimWeeklyBonus,
                        testTag = "weekly_bonus_claim_btn",
                    )
                }
            }

            items(missions, key = { it.def.id }) { state ->
                MissionCard(
                    state = state,
                    onClaim = { onClaimMission(state.def.id) },
                )
            }
        }
    }
}

@Composable
private fun BonusBannerCard(
    title: String,
    subtitle: String,
    rewardCoins: Int,
    ready: Boolean,
    claimed: Boolean,
    accent: Color,
    onClaim: () -> Unit,
    testTag: String,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    NzGlassCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = accent.copy(alpha = if (p.isLight) 0.11f else 0.13f),
        borderColor = accent.copy(alpha = if (ready) 0.65f else 0.30f),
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
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    tint = if (p.isLight) p.goldDeep else accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = p.textPrimary, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 2)
            }
            when {
                claimed -> Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = p.success.copy(alpha = 0.18f),
                ) {
                    Text(
                        NzStrings.claimed(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.success,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
                ready -> NzTactileButton(
                    text = "+${NzStrings.num(lang, rewardCoins)}",
                    onClick = onClaim,
                    containerColor = if (p.isLight) p.goldDeep else accent,
                    contentColor = if (accent == p.gold && !p.isLight) Color(0xFF1A1200) else Color.White,
                    modifier = Modifier.testTag(testTag),
                )
            }
        }
    }
}

@Composable
private fun MissionCard(
    state: MissionState,
    onClaim: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val accent = state.def.gameFilter?.let { Color(it.accentHex) } ?: p.primary
    val canClaim = state.isComplete && !state.claimed

    NzGlassCard(
        modifier = Modifier.fillMaxWidth().testTag("mission_card_${state.def.id}"),
        borderColor = if (canClaim) p.success.copy(alpha = 0.6f) else p.glassBorder,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (state.claimed) p.success else accent),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = NzStrings.pick(lang, state.def.titleEn, state.def.titleBn),
                        style = MaterialTheme.typography.titleMedium,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = NzStrings.pick(lang, state.def.descEn, state.def.descBn),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary,
                    )
                }
                Text(
                    text = "${NzStrings.num(lang, state.progress)}/${NzStrings.num(lang, state.def.target)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.isComplete) p.success else p.textSecondary,
                    fontWeight = FontWeight.Bold,
                )
            }

            NzProgressBar(
                fraction = state.fraction,
                color = if (state.isComplete) p.success else accent,
                height = 7.dp,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RewardChip(
                        icon = Icons.Rounded.MonetizationOn,
                        label = "+${NzStrings.num(lang, state.def.rewardCoins)}",
                        color = if (p.isLight) p.goldDeep else p.gold,
                    )
                    RewardChip(
                        icon = Icons.Rounded.Bolt,
                        label = "+${NzStrings.num(lang, state.def.rewardXp)} XP",
                        color = p.accent,
                    )
                }

                when {
                    state.claimed -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = p.success, modifier = Modifier.size(18.dp))
                        Text(NzStrings.claimed(lang), style = MaterialTheme.typography.labelMedium, color = p.success)
                    }
                    canClaim -> NzTactileButton(
                        text = NzStrings.claim(lang),
                        onClick = onClaim,
                        containerColor = p.success,
                        modifier = Modifier.testTag("claim_mission_${state.def.id}"),
                    )
                    else -> Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.glassFill,
                        border = BorderStroke(1.dp, p.glassBorder),
                    ) {
                        Text(
                            text = NzStrings.pick(lang, "In progress", "চলমান"),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        }
    }
}
