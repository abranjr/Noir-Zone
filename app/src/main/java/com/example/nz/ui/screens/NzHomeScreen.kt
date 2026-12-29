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
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.nz.ui.components.NzGameEmblem
import com.example.nz.ui.components.NzProgressBar
import com.example.nz.ui.glass.NzGlassTopPill
import com.example.nz.ui.theme.LocalNzPalette

/**
 * Clean native iOS Home screen:
 * - Solid grouped cards (#FFFFFF on #F2F2F7 in Light, #1C1C1E on true #000000 AMOLED in Dark)
 * - Floating light glass ONLY on top action pills (Coins + Profile button) and bottom tab bar
 * - Consistent 20.dp card radius, 16.dp spacing, 0.5.dp hairline dividers, SF Pro-style typography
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
    val cardBorder = if (p.isLight) BorderStroke(0.5.dp, p.hairline) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgDeep),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout)),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── iOS Large Title Header with subtle glass top buttons ──
            item(key = "ios_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Noir Zone",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 33.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp,
                        ),
                        color = p.textPrimary,
                        maxLines = 1,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Top glass coin pill
                        NzGlassTopPill(
                            onClick = onOpenProfile,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("home_top_coins_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                                    text = NzStrings.num(lang, snap.coins),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        // Top glass profile button
                        NzGlassTopPill(
                            onClick = onOpenProfile,
                            modifier = Modifier.size(48.dp).testTag("home_top_profile_btn"),
                        ) {
                            NzAvatarView(
                                avatarItemId = snap.equippedId(StoreSlot.AVATAR),
                                photoPath = snap.profilePhotoPath,
                                frameItemId = "fr_none",
                                rankBand = null,
                                size = 34.dp,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }
                }
            }

            // ── 1. Solid Player & Rank Summary Card ──
            item(key = "home_player_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = p.surface,
                    border = cardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_header"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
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
                                size = 54.dp,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snap.playerName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = displayNameColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = NzStrings.pick(lang, rank.labelEn, rank.labelBn),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = bandColor,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (titleItem != null && titleItem.id != "tl_player") {
                                        Text(
                                            text = "· ${NzStrings.pick(lang, titleItem.nameEn, titleItem.nameBn)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = p.textMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }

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
                                    Icon(Icons.Rounded.Star, null, tint = p.gold, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = if (rank.band.isFinal) {
                                            NzStrings.pick(lang, "Legend · Max Rank", "লিজেন্ড · সর্বোচ্চ র‍্যাঙ্ক")
                                        } else {
                                            "${NzStrings.num(lang, rank.starsInLevel)} / ${NzStrings.num(lang, rank.starsNeeded)} " +
                                                NzStrings.pick(lang, "stars", "স্টার")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = p.textPrimary,
                                    )
                                }
                                Text(
                                    text = "${NzStrings.num(lang, snap.rankStarsTotal)} / ${NzStrings.num(lang, NzRankSystem.TOTAL_STARS_TO_LEGEND)} · ${NzRankSystem.seasonLabel(snap.seasonId)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textSecondary,
                                )
                            }
                            NzProgressBar(fraction = rank.fraction, color = bandColor, height = 6.dp)
                        }

                        if (snap.currentWinStreak > 0 || snap.protectionCards > 0) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (snap.currentWinStreak > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = p.carromAmber.copy(alpha = 0.12f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = p.carromAmber, modifier = Modifier.size(14.dp))
                                            Text(
                                                NzStrings.pick(lang, "${snap.currentWinStreak} streak", "${NzStrings.num(lang, snap.currentWinStreak)} জয়"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = p.carromAmber,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                                if (snap.protectionCards > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = p.primary.copy(alpha = 0.10f),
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
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. Solid "Continue Playing" Card ──
            item(key = "home_continue") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = NzStrings.pick(lang, "CONTINUE PLAYING", "খেলা চালিয়ে যান"),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                        color = p.textSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = p.surface,
                        border = cardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onContinueGame(lastGame) }
                            .testTag("home_continue_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NzGameEmblem(game = lastGame, size = 56.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = NzStrings.gameTitle(lang, lastGame),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = p.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = NzStrings.pick(
                                            lang,
                                            "${snap.rankDifficulty.difficulty.labelEn} · ${NzStrings.gameTag(lang, lastGame)}",
                                            "${NzStrings.diffLabel(lang, snap.rankDifficulty.difficulty)} · ${NzStrings.gameTag(lang, lastGame)}",
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = p.textSecondary,
                                    )
                                }
                            }

                            Button(
                                onClick = { onContinueGame(lastGame) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = p.primary,
                                    contentColor = Color.White,
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("home_continue_play_btn"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = NzStrings.play(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            // ── 3. Solid Grouped "Daily Missions" List (Coins ONLY, no stars!) ──
            item(key = "home_missions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = NzStrings.pick(
                                lang,
                                "DAILY MISSIONS · DAY ${snap.dailyMissionStreakDays}/7",
                                "দৈনিক মিশন · দিন ${NzStrings.num(lang, snap.dailyMissionStreakDays)}/৭",
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                            color = p.textSecondary,
                        )
                        if (snap.canClaimDailyGiftToday) {
                            Surface(
                                onClick = onClaimDailyGift,
                                shape = RoundedCornerShape(50),
                                color = p.success.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, null, tint = p.success, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "+${DailyStreakState.DAILY_FREE_GIFT_COINS}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.success,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    if (snap.clockRollbackDetected) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = p.danger.copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = NzStrings.pick(
                                    lang,
                                    "Device date moved backwards. New daily & season rewards are paused until time catches up.",
                                    "ফোনের তারিখ পিছিয়ে গেছে। নতুন দৈনিক ও সিজন পুরস্কার সাময়িকভাবে বন্ধ আছে।",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.danger,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = p.surface,
                        border = cardBorder,
                        modifier = Modifier.fillMaxWidth().testTag("home_daily_missions_card"),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            dailyMissions.forEachIndexed { idx, ms ->
                                val canClaim = ms.isComplete && !ms.claimed
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = NzStrings.pick(lang, ms.def.titleEn, ms.def.titleBn),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = p.textPrimary,
                                                fontWeight = FontWeight.Medium,
                                            )
                                            Text(
                                                text = "${NzStrings.num(lang, ms.progress)}/${NzStrings.num(lang, ms.def.target)} · +${NzStrings.num(lang, ms.def.rewardCoins)} coins",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = p.textSecondary,
                                            )
                                        }
                                        when {
                                            ms.claimed -> Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = NzStrings.claimed(lang),
                                                tint = p.success,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            canClaim -> Surface(
                                                onClick = { onClaimMission(ms.def.id) },
                                                shape = RoundedCornerShape(50),
                                                color = p.primary,
                                            ) {
                                                Text(
                                                    text = NzStrings.claim(lang),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                )
                                            }
                                            else -> Text(
                                                text = "+${NzStrings.num(lang, ms.def.rewardCoins)}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (p.isLight) p.goldDeep else p.gold,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                    NzProgressBar(
                                        fraction = ms.fraction,
                                        color = if (ms.isComplete) p.success else p.primary,
                                        height = 5.dp,
                                    )
                                }
                                if (idx < dailyMissions.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 16.dp),
                                        thickness = 0.5.dp,
                                        color = p.hairline,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
