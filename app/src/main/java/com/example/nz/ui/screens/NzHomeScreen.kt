package com.example.nz.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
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
import com.example.nz.core.DailyStreakState
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.MissionPeriod
import com.example.nz.core.NzRankSystem
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStoreCatalog
import com.example.nz.core.NzStrings
import com.example.nz.core.StoreSlot
import com.example.nz.ui.components.NzAvatarView
import com.example.nz.ui.components.NzCoinPill
import com.example.nz.ui.components.NzGameEmblem
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzProgressBar
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.theme.LocalNzPalette

/**
 * Clean, uncluttered native iOS Home screen with generous whitespace showing ONLY:
 * 1. Top player header: avatar (with frame & rank badge), name, rank, star progress, coins
 * 2. Large "Continue Playing" card (launches last-played game with last-used settings)
 * 3. "Daily Missions" card (coins only, zero stars! + Daily Free Gift)
 */
@Composable
fun NzHomeScreen(
    snap: NzSnapshot,
    onContinueGame: (GameId) -> Unit,
    onOpenProfile: () -> Unit,
    onClaimMission: (String) -> Unit,
    onClaimDailyGift: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val rank = snap.rankPosition
    val bandColor = Color(rank.band.colorHex)
    val nameColorItem = NzStoreCatalog.byId[snap.equippedId(StoreSlot.NAME_COLOR)]
    val displayNameColor = if (nameColorItem != null && nameColorItem.id != "nc_default") {
        Color(nameColorItem.primaryHex)
    } else {
        p.textPrimary
    }
    val titleItem = NzStoreCatalog.byId[snap.equippedId(StoreSlot.TITLE)]
    val dailyMissions = snap.missions.filter { it.def.period == MissionPeriod.DAILY }
    val lastGame = snap.lastPlayedGame

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // ── 1. Top Player Summary Card (Clean iOS Header) ──
            item {
                NzGlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("home_profile_header"),
                    cornerRadius = 24.dp,
                    onClick = onOpenProfile,
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NzAvatarView(
                                avatarItemId = snap.equippedId(StoreSlot.AVATAR),
                                photoPath = snap.profilePhotoPath,
                                frameItemId = snap.equippedId(StoreSlot.FRAME),
                                rankBand = rank.band,
                                size = 60.dp,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snap.playerName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = displayNameColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = NzStrings.pick(lang, rank.labelEn, rank.labelBn),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = bandColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (titleItem != null && titleItem.id != "tl_player") {
                                        Text(
                                            text = "• ${NzStrings.pick(lang, titleItem.nameEn, titleItem.nameBn)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            NzCoinPill(coins = snap.coins)
                        }

                        // Shared star progress bar (0..600 -> Legend)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Star, null, tint = p.gold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (rank.band.isFinal) {
                                            NzStrings.pick(lang, "Legend • Max Rank", "লিজেন্ড • সর্বোচ্চ র‍্যাঙ্ক")
                                        } else {
                                            "${NzStrings.num(lang, rank.starsInLevel)} / ${NzStrings.num(lang, rank.starsNeeded)} " +
                                                NzStrings.pick(lang, "stars", "স্টার")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = p.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    text = "${NzStrings.num(lang, snap.rankStarsTotal)} / ${NzStrings.num(lang, NzRankSystem.TOTAL_STARS_TO_LEGEND)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textSecondary,
                                )
                            }
                            NzProgressBar(fraction = rank.fraction, color = bandColor, height = 8.dp)
                        }

                        // Subtle compact indicators: win streak & protection card
                        if (snap.currentWinStreak > 0 || snap.protectionCards > 0) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (snap.currentWinStreak > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = p.carromAmber.copy(alpha = 0.14f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = p.carromAmber, modifier = Modifier.size(14.dp))
                                            Text(
                                                NzStrings.pick(lang, "${snap.currentWinStreak} win streak", "${NzStrings.num(lang, snap.currentWinStreak)} জয়"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = p.carromAmber,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                if (snap.protectionCards > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = p.primary.copy(alpha = 0.12f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.Rounded.Shield, null, tint = p.primary, modifier = Modifier.size(14.dp))
                                            Text(
                                                NzStrings.pick(lang, "${snap.protectionCards} Shield", "${NzStrings.num(lang, snap.protectionCards)} কার্ড"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = p.primary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. Large "Continue Playing" Card ──
            item {
                val gameColor = Color(lastGame.accentHex)
                NzGlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("home_continue_card"),
                    cornerRadius = 28.dp,
                    onClick = { onContinueGame(lastGame) },
                    containerColor = Color.Transparent,
                    borderColor = gameColor.copy(alpha = 0.35f),
                    elevationDp = if (p.isLight) 6.dp else 0.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        gameColor,
                                        Color(gameColor.red * 0.68f, gameColor.green * 0.68f, gameColor.blue * 0.68f, 1f),
                                    ),
                                ),
                            )
                            .padding(22.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.22f),
                                ) {
                                    Text(
                                        text = NzStrings.pick(lang, "Continue Playing", "খেলা চালিয়ে যান"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Black.copy(alpha = 0.18f),
                                ) {
                                    Text(
                                        text = NzRankSystem.seasonLabel(snap.seasonId),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NzGameEmblem(game = lastGame, size = 64.dp)
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = NzStrings.gameTitle(lang, lastGame),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = NzStrings.pick(
                                            lang,
                                            "${snap.rankDifficulty.difficulty.labelEn} tier • ${NzStrings.gameTag(lang, lastGame)}",
                                            "${NzStrings.diffLabel(lang, snap.rankDifficulty.difficulty)} স্তর • ${NzStrings.gameTag(lang, lastGame)}",
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                            }

                            NzTactileButton(
                                text = NzStrings.play(lang),
                                onClick = { onContinueGame(lastGame) },
                                icon = Icons.Rounded.PlayArrow,
                                containerColor = Color.White,
                                contentColor = Color(0xFF111113),
                                modifier = Modifier.fillMaxWidth().testTag("home_continue_play_btn"),
                            )
                        }
                    }
                }
            }

            // ── 3. Clean "Daily Missions" Card (Coins ONLY, no stars!) ──
            item {
                NzGlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("home_daily_missions_card"),
                    cornerRadius = 24.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = NzStrings.pick(lang, "Daily Missions", "দৈনিক মিশন"),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = p.textPrimary,
                                )
                                Text(
                                    text = NzStrings.pick(
                                        lang,
                                        "Coins only • Day ${snap.dailyMissionStreakDays}/7 streak",
                                        "শুধু কয়েন • স্ট্রিক ${NzStrings.num(lang, snap.dailyMissionStreakDays)}/৭ দিন",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textSecondary,
                                )
                            }

                            if (snap.canClaimDailyGiftToday) {
                                Surface(
                                    onClick = onClaimDailyGift,
                                    shape = RoundedCornerShape(50),
                                    color = p.success.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, p.success.copy(alpha = 0.45f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Rounded.CardGiftcard, null, tint = p.success, modifier = Modifier.size(16.dp))
                                        Text(
                                            "+${DailyStreakState.DAILY_FREE_GIFT_COINS}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = p.success,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        if (snap.clockRollbackDetected) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = p.danger.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    NzStrings.pick(
                                        lang,
                                        "Device date moved backwards. New daily & season rewards are paused until time catches up.",
                                        "ফোনের তারিখ পিছিয়ে গেছে। নতুন দৈনিক ও সিজন পুরস্কার সাময়িকভাবে বন্ধ আছে।",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.danger,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        dailyMissions.forEachIndexed { idx, ms ->
                            val canClaim = ms.isComplete && !ms.claimed
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = NzStrings.pick(lang, ms.def.titleEn, ms.def.titleBn),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = p.textPrimary,
                                        )
                                        Text(
                                            text = "${NzStrings.num(lang, ms.progress)}/${NzStrings.num(lang, ms.def.target)} • +${NzStrings.num(lang, ms.def.rewardCoins)} coins",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.textSecondary,
                                        )
                                    }
                                    when {
                                        ms.claimed -> Icon(Icons.Rounded.CheckCircle, null, tint = p.success, modifier = Modifier.size(22.dp))
                                        canClaim -> Surface(
                                            onClick = { onClaimMission(ms.def.id) },
                                            shape = RoundedCornerShape(50),
                                            color = p.primary,
                                            modifier = Modifier.clickable { onClaimMission(ms.def.id) },
                                        ) {
                                            Text(
                                                NzStrings.claim(lang),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                            )
                                        }
                                        else -> Text(
                                            "+${NzStrings.num(lang, ms.def.rewardCoins)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = p.goldDeep,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                NzProgressBar(
                                    fraction = ms.fraction,
                                    color = if (ms.isComplete) p.success else p.primary,
                                    height = 5.dp,
                                )
                                if (idx < dailyMissions.lastIndex) {
                                    Spacer(Modifier.height(2.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
