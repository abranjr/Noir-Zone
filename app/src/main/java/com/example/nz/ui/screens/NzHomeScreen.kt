package com.example.nz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.MissionPeriod
import com.example.nz.core.NzCatalog
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzCoinPill
import com.example.nz.ui.components.NzGameEmblem
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzProgressBar
import com.example.nz.ui.components.NzRankBadge
import com.example.nz.ui.components.NzStarRow
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.theme.LocalNzPalette

@Composable
fun NzHomeScreen(
    snap: NzSnapshot,
    onOpenGame: (GameId) -> Unit,
    onOpenLevels: (GameId) -> Unit,
    onOpenMissions: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenDailyQuiz: () -> Unit,
    onOpenDailyWord: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val avatar = NzCatalog.avatars.firstOrNull { it.id == snap.settings.activeAvatarId } ?: NzCatalog.avatars.first()
    val dailyMissions = snap.missions.filter { it.def.period == MissionPeriod.DAILY }
    val claimableRewardsCount = (if (!snap.streak.claimedToday) 1 else 0) +
        (if (snap.streak.chestReady) 1 else 0) +
        (if (snap.streak.canSpinToday) 1 else 0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Compact Profile Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(avatar.primaryHex), Color(avatar.secondaryHex))))
                        .clickable(onClick = onOpenProfile),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(avatar.glyph, color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenProfile)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = snap.playerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = p.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        NzRankBadge(rank = snap.rank)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${NzStrings.pick(lang, "LVL", "লেভেল")} ${NzStrings.num(lang, snap.playerLevel)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textSecondary,
                            fontWeight = FontWeight.Bold,
                        )
                        NzProgressBar(
                            fraction = snap.xpInCurrentLevel.toFloat() / snap.xpForNextLevel,
                            color = p.primary,
                            height = 6.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                NzCoinPill(coins = snap.coins, onClick = onOpenRewards)
            }
        }

        // 2. Quick Streak & Rewards Strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NzGlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 18.dp,
                    onClick = onOpenRewards,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFF6E40).copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFF6E40), modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${NzStrings.num(lang, snap.streak.streakDays)} ${NzStrings.pick(lang, "Day Streak", "দিনের স্ট্রিক")}",
                                style = MaterialTheme.typography.titleSmall,
                                color = p.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (claimableRewardsCount > 0) {
                                    NzStrings.pick(lang, "$claimableRewardsCount ready to claim", "${NzStrings.num(lang, claimableRewardsCount)}টি রিওয়ার্ড তৈরি")
                                } else {
                                    NzStrings.pick(lang, "Come back tomorrow", "আগামীকাল আবার আসুন")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (claimableRewardsCount > 0) p.gold else p.textSecondary,
                            )
                        }
                    }
                }
                NzGlassCard(
                    modifier = Modifier.weight(0.75f),
                    cornerRadius = 18.dp,
                    onClick = onOpenProfile,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = p.gold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = NzStrings.num(lang, snap.totalStars),
                                style = MaterialTheme.typography.titleSmall,
                                color = p.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = NzStrings.pick(lang, "Total Stars", "মোট স্টার"),
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        // 3. Featured Challenge Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(p.primary, Color(0xFF3E44D9), p.accent)))
                    .clickable { onOpenGame(GameId.LUDO) }
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.22f),
                        ) {
                            Text(
                                text = NzStrings.pick(lang, "FEATURED • PLAY. PROGRESS. ACHIEVE.", "প্রধান খেলা • আজকের চ্যালেঞ্জ"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = NzStrings.pick(lang, "Ludo Arena", "লুডু অ্যারেনা"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Text(
                            text = NzStrings.pick(lang, "Climb 10 levels against smart AI or play friends locally.", "স্মার্ট AI বা বন্ধুদের সাথে ১০টি লেভেল জিতুন।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                        Spacer(Modifier.height(4.dp))
                        NzTactileButton(
                            text = NzStrings.play(lang),
                            onClick = { onOpenLevels(GameId.LUDO) },
                            containerColor = Color.White,
                            contentColor = Color(0xFF141A26),
                            icon = Icons.Rounded.PlayArrow,
                            modifier = Modifier.testTag("home_featured_play"),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    NzGameEmblem(game = GameId.LUDO, size = 76.dp)
                }
            }
        }

        // 4. Quick Access — All 5 Games
        item {
            SectionHeader(
                title = NzStrings.pick(lang, "All Games", "সব গেমস"),
                action = NzStrings.pick(lang, "See All", "সব দেখুন"),
                onAction = onOpenGames,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GameId.entries.forEach { game ->
                    val stats = snap.gameStats[game]
                    NzGlassCard(
                        modifier = Modifier.width(116.dp).testTag("home_quick_${game.id}"),
                        cornerRadius = 20.dp,
                        onClick = { onOpenLevels(game) },
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            NzGameEmblem(game = game, size = 48.dp)
                            Text(
                                text = NzStrings.gameTitle(lang, game),
                                style = MaterialTheme.typography.labelLarge,
                                color = p.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "★ ${NzStrings.num(lang, stats?.totalStars ?: 0)}/${NzStrings.num(lang, game.totalLevels * 3)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.gold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // 5. Special Daily Events (Quiz & Shobdo Dhadha)
        item {
            SectionHeader(
                title = NzStrings.pick(lang, "Daily Challenges", "দৈনিক চ্যালেঞ্জ"),
                action = null,
                onAction = null,
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DailyChallengeTile(
                    title = NzStrings.pick(lang, "Daily Quiz", "ডেইলি কুইজ"),
                    subtitle = NzStrings.pick(lang, "Bonus +80 coins", "বোনাস +৮০ কয়েন"),
                    accent = p.quizCyan,
                    onClick = onOpenDailyQuiz,
                    modifier = Modifier.weight(1f),
                )
                DailyChallengeTile(
                    title = NzStrings.pick(lang, "Daily Word", "আজকের শব্দ"),
                    subtitle = NzStrings.pick(lang, "Bonus +70 coins", "বোনাস +৭০ কয়েন"),
                    accent = p.wordViolet,
                    onClick = onOpenDailyWord,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 6. Daily Missions Preview
        item {
            SectionHeader(
                title = NzStrings.pick(lang, "Daily Missions", "দৈনিক মিশন"),
                action = NzStrings.pick(lang, "View All", "সব মিশন"),
                onAction = onOpenMissions,
            )
            Spacer(Modifier.height(10.dp))
            NzGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    dailyMissions.take(3).forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.TaskAlt,
                                contentDescription = null,
                                tint = if (m.isComplete) p.success else p.textMuted,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = NzStrings.pick(lang, m.def.titleEn, m.def.titleBn),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = p.textPrimary,
                                    )
                                    Text(
                                        text = "${NzStrings.num(lang, m.progress)}/${NzStrings.num(lang, m.def.target)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.textSecondary,
                                    )
                                }
                                NzProgressBar(
                                    fraction = m.fraction,
                                    color = if (m.isComplete) p.success else p.primary,
                                    height = 6.dp,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Recently Played (only when player has actual matches)
        if (snap.recentPlays.isNotEmpty()) {
            item {
                SectionHeader(title = NzStrings.pick(lang, "Recently Played", "সম্প্রতি খেলা"), action = null, onAction = null)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snap.recentPlays.take(3).forEach { recent ->
                        NzGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            onClick = { onOpenLevels(recent.gameId) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NzGameEmblem(game = recent.gameId, size = 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${NzStrings.gameTitle(lang, recent.gameId)} • ${NzStrings.level(lang)} ${NzStrings.num(lang, recent.level)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = p.textPrimary,
                                    )
                                    Text(
                                        text = if (recent.won) NzStrings.pick(lang, "Victory", "বিজয়") else NzStrings.pick(lang, "Played", "সম্পন্ন"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (recent.won) p.success else p.textSecondary,
                                    )
                                }
                                NzStarRow(stars = recent.stars, size = 14.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    action: String?,
    onAction: (() -> Unit)?,
) {
    val p = LocalNzPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
        if (action != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = action, style = MaterialTheme.typography.labelLarge, color = p.primary)
                Spacer(Modifier.width(3.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = p.primary, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun DailyChallengeTile(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    NzGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        borderColor = accent.copy(alpha = 0.35f),
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = p.textPrimary, fontWeight = FontWeight.Bold)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
        }
    }
}
