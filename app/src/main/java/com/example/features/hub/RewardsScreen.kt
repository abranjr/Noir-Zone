package com.example.features.hub

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.shared.model.AchievementCatalog
import com.example.shared.model.DailyLoginState
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
import com.example.shared.ui.formatCount
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenSoft
import com.example.ui.theme.CourtyardBorder
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.JamunaTeal
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight

@Composable
fun RewardsScreen(
    viewModel: HubViewModel,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current
    val snap by viewModel.snapshot.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) } // 0=Daily, 1=Missions, 2=Achievements

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = AppStrings.pick(lang, "পুরস্কার ও অর্জন", "Rewards & Awards"),
                coins = coins,
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        AppStrings.dailyRewards(lang),
                        AppStrings.missions(lang),
                        AppStrings.achievements(lang),
                    ).forEachIndexed { idx, label ->
                        val active = tab == idx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) PaddyGreen else CourtyardCard,
                            border = BorderStroke(1.5.dp, if (active) PaddyGreen else CourtyardBorder),
                            onClick = { tab = idx },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("rewards_tab_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) Color.White else CourtyardInk,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                feedback?.let { (bn, en) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CorrectGreenSoft,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Text(
                            text = if (lang == AppLanguage.BANGLA) bn else en,
                            color = CorrectGreen,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                when (tab) {
                    0 -> {
                        val daily = snap.dailyLogin
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            item {
                                RoundedDeshiCard(containerColor = MarigoldLight, borderColor = MarigoldGold) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            AppStrings.pick(lang, "৭ দিনের ডেইলি লগইন রিওয়ার্ড", "7-Day Daily Login Rewards"),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = CourtyardInk,
                                        )
                                        Text(
                                            AppStrings.pick(
                                                lang,
                                                "ধারাবাহিকতা: দিন ${formatCount(lang, daily.streakDay)}/৭ (মাঝে একদিন বাদ পড়লেও অগ্রগতি হারাবেন না)",
                                                "Streak: Day ${daily.streakDay}/7 (no harsh reset for a missed day)",
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MarigoldDeep,
                                        )
                                        TactileActionButton(
                                            text = if (daily.claimedToday) AppStrings.claimed(lang)
                                            else AppStrings.pick(lang, "আজকের পুরস্কার নিন", "Claim Today's Reward"),
                                            enabled = !daily.claimedToday,
                                            onClick = viewModel::claimDailyLogin,
                                            containerColor = AltaTerracotta,
                                            modifier = Modifier.fillMaxWidth().testTag("daily_claim_button"),
                                        )
                                    }
                                }
                            }
                            items(DailyLoginState.rewardsByDay.indices.toList()) { idx ->
                                val dayNum = idx + 1
                                val reward = DailyLoginState.rewardsByDay[idx]
                                val claimed = dayNum <= daily.streakDay
                                RoundedDeshiCard(
                                    containerColor = if (claimed) CorrectGreenSoft else CourtyardCard,
                                    borderColor = if (claimed) CorrectGreen else CourtyardBorder,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${AppStrings.pick(lang, "দিন", "Day")} ${formatCount(lang, dayNum)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CourtyardInk,
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = MarigoldDeep, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("+${formatCount(lang, reward)}", style = MaterialTheme.typography.titleSmall, color = MarigoldDeep, fontWeight = FontWeight.Bold)
                                            if (claimed) {
                                                Spacer(Modifier.width(8.dp))
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectGreen, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(12.dp)) }
                        }
                    }

                    1 -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            items(snap.missions, key = { it.id }) { m ->
                                val ready = !m.claimed && m.progress >= m.target
                                RoundedDeshiCard(
                                    borderColor = if (ready) MarigoldGold else CourtyardBorder,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    if (lang == AppLanguage.BANGLA) m.titleBn else m.titleEn,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = CourtyardInk,
                                                )
                                                Text(
                                                    "${formatCount(lang, m.progress)} / ${formatCount(lang, m.target)} • +${formatCount(lang, m.reward)} ${AppStrings.coinsLabel(lang)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = CourtyardInkSoft,
                                                )
                                            }
                                            if (m.claimed) {
                                                DeshiBadge(AppStrings.claimed(lang), CorrectGreenSoft, CorrectGreen)
                                            } else if (ready) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = PaddyGreen,
                                                    onClick = { viewModel.claimMission(m.id) },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                                        Text(AppStrings.claim(lang), color = Color.White, style = MaterialTheme.typography.labelLarge)
                                                    }
                                                }
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { (m.progress.toFloat() / m.target.toFloat()).coerceIn(0f, 1f) },
                                            color = if (m.claimed) CorrectGreen else JamunaTeal,
                                            trackColor = CourtyardBorder,
                                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                                        )
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(12.dp)) }
                        }
                    }

                    else -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            items(AchievementCatalog.all, key = { it.id }) { ach ->
                                val unlocked = ach.id in snap.unlockedAchievementIds
                                val claimed = ach.id in snap.claimedAchievementIds
                                RoundedDeshiCard(
                                    containerColor = if (claimed) CorrectGreenSoft else CourtyardCard,
                                    borderColor = if (unlocked) MarigoldGold else CourtyardBorder,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = if (unlocked) MarigoldDeep else CourtyardInkSoft,
                                            modifier = Modifier.size(32.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                if (lang == AppLanguage.BANGLA) ach.titleBn else ach.titleEn,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = CourtyardInk,
                                            )
                                            Text(
                                                if (lang == AppLanguage.BANGLA) ach.descBn else ach.descEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CourtyardInkSoft,
                                            )
                                            Text(
                                                "+${formatCount(lang, ach.reward)} ${AppStrings.coinsLabel(lang)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MarigoldDeep,
                                            )
                                        }
                                        when {
                                            claimed -> DeshiBadge(AppStrings.claimed(lang), PaddyGreenLight, PaddyGreen)
                                            unlocked -> Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = AltaTerracotta,
                                                onClick = { viewModel.claimAchievement(ach.id) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                                    Text(AppStrings.claim(lang), color = Color.White, style = MaterialTheme.typography.labelLarge)
                                                }
                                            }
                                            else -> DeshiBadge(AppStrings.locked(lang), CourtyardBorder.copy(alpha = 0.45f), CourtyardInkSoft)
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(12.dp)) }
                        }
                    }
                }
            }
        }
    }
}
