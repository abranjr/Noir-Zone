package com.example.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.shared.ui.CoinPill
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.LocalSeasonalTheme
import com.example.shared.ui.NoirZoneBottomBar
import com.example.shared.ui.NoirZoneTab
import com.example.shared.ui.StitchedActionButton
import com.example.shared.ui.StitchedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.LavenderDeep
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.LightBorder
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MintGreen
import com.example.ui.theme.MintSoft
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyBlueDeep
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondaryReadable

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenLudo: () -> Unit,
    onResumeLudo: () -> Unit,
    onOpenCarrom: () -> Unit,
    onOpenSnakes: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenQuizVs: () -> Unit,
    onOpenWord: () -> Unit,
    onOpenWordVs: () -> Unit,
    onOpenDailyWord: () -> Unit,
    onOpenCreateRoom: () -> Unit,
    onOpenJoinRoom: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenSpin: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectTab: (NoirZoneTab) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val seasonal = LocalSeasonalTheme.current
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val hasSavedLudo by viewModel.hasSavedLudo.collectAsStateWithLifecycle()
    val wordCompleted by viewModel.wordCompletedCount.collectAsStateWithLifecycle()
    val dailyDone by viewModel.dailyDoneToday.collectAsStateWithLifecycle()

    val isPreview = LocalInspectionMode.current
    val ludoPreview = if (isPreview) painterResource(R.drawable.img_ludo_banner) else null

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Clean Light Header
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = EmeraldGreen,
                    border = BorderStroke(2.dp, MintGreen),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Casino,
                            contentDescription = stringResource(R.string.app_name),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    val sub = if (seasonal.badgeBn.isNotEmpty()) {
                        AppStrings.pick(lang, seasonal.badgeBn, seasonal.badgeEn)
                    } else {
                        AppStrings.pick(lang, "আজ কী খেলতে চান?", "Ready to play?")
                    }
                    Text(
                        sub,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryReadable,
                        maxLines = 1,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CardWhite,
                    border = BorderStroke(1.dp, LightBorder),
                    onClick = {
                        viewModel.setLanguage(if (lang == AppLanguage.BANGLA) AppLanguage.ENGLISH else AppLanguage.BANGLA)
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("home_lang_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
                        Text(
                            text = if (lang == AppLanguage.BANGLA) "EN" else "বাং",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldDark,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                CoinPill(coins = coins)
            }

            // 2. Main Scrollable Dashboard Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Continue Playing Banner (only when a real saved Ludo game exists)
                if (hasSavedLudo) {
                    StitchedDeshiCard(
                        containerColor = MintSoft,
                        borderColor = MintGreen,
                        cornerRadius = 18.dp,
                        elevationDp = 1,
                        onClick = onResumeLudo,
                        modifier = Modifier.fillMaxWidth().testTag("home_continue_playing_card"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = EmeraldGreen,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppStrings.pick(lang, "খেলতে থাকুন", "Continue Playing"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = AppStrings.pick(lang, "আপনার সংরক্ষিত লুডু ম্যাচ অপেক্ষা করছে", "Your saved Ludo match is ready"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldDark,
                                )
                            }
                            DeshiBadge(
                                text = AppStrings.resume(lang),
                                containerColor = EmeraldGreen,
                                contentColor = Color.White,
                            )
                        }
                    }
                }

                // Hero Card: Featured Ludo
                StitchedDeshiCard(
                    containerColor = CardWhite,
                    borderColor = MintGreen,
                    cornerRadius = 22.dp,
                    elevationDp = 3,
                    onClick = onOpenLudo,
                    modifier = Modifier.fillMaxWidth().testTag("home_ludo_card"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 8.0f)) {
                            AsyncImage(
                                model = R.drawable.img_ludo_banner,
                                contentDescription = AppStrings.ludoTitle(lang),
                                placeholder = ludoPreview,
                                error = ludoPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier.fillMaxSize().background(
                                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA162420))),
                                ),
                            )
                            DeshiBadge(
                                text = AppStrings.pick(lang, "প্রধান খেলা • ২–৪ জন", "Featured • 2–4 Players"),
                                containerColor = MintGreen,
                                contentColor = TextPrimary,
                                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                            )
                            Text(
                                text = AppStrings.ludoTitle(lang),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    AppStrings.pick(lang, "ক্লাসিক লুডু • বট ও মাল্টিপ্লেয়ার", "Classic Ludo • Bot & Friends"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    AppStrings.pick(lang, "মসৃণ অফলাইন বোর্ড অভিজ্ঞতা", "Smooth offline board gameplay"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryReadable,
                                )
                            }
                            StitchedActionButton(
                                text = AppStrings.playNow(lang),
                                onClick = onOpenLudo,
                                containerColor = EmeraldGreen,
                                contentColor = Color.White,
                                icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                            )
                        }
                    }
                }

                // Section Title: Quick Games
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = AppStrings.pick(lang, "অন্যান্য গেমস", "Quick Games"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        onClick = { onSelectTab(NoirZoneTab.GAMES) },
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("home_see_all_games"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Text(
                                text = AppStrings.pick(lang, "সব দেখুন", "See All"),
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldDark,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Priority order: Quiz, Bengali Word Puzzle, Carrom, Snakes & Ladders
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LightGameCard(
                        title = AppStrings.quizTitle(lang),
                        subtitle = AppStrings.pick(lang, "সলো ও ∞ প্রশ্ন", "Solo & ∞ Quiz"),
                        accent = SkyBlueDeep,
                        softBg = SkyBlueSoft,
                        borderTint = SkyBlue.copy(alpha = 0.7f),
                        icon = Icons.Rounded.Quiz,
                        badge = "VS",
                        badgeBg = SkyBlue,
                        badgeTextColor = TextPrimary,
                        onBadgeClick = onOpenQuizVs,
                        onClick = onOpenQuiz,
                        modifier = Modifier.weight(1f).testTag("home_quiz_card"),
                    )
                    LightGameCard(
                        title = AppStrings.wordTitle(lang),
                        subtitle = AppStrings.pick(lang, "সম্পন্ন ${formatCount(lang, wordCompleted)}/৫০ + ∞", "Done $wordCompleted/50 + ∞"),
                        accent = LavenderDeep,
                        softBg = LavenderSoft,
                        borderTint = SoftLavender.copy(alpha = 0.9f),
                        icon = Icons.Rounded.Spellcheck,
                        badge = "VS",
                        badgeBg = SoftLavender,
                        badgeTextColor = TextPrimary,
                        onBadgeClick = onOpenWordVs,
                        onClick = onOpenWord,
                        modifier = Modifier.weight(1f).testTag("home_word_card"),
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LightGameCard(
                        title = AppStrings.pick(lang, "ক্যারম", "Carrom"),
                        subtitle = AppStrings.pick(lang, "২/৪ জন ও বট", "2P / 4P & Bot"),
                        accent = MarigoldDeep,
                        softBg = MarigoldLight,
                        borderTint = LightBorder,
                        icon = Icons.Rounded.GridOn,
                        onClick = onOpenCarrom,
                        modifier = Modifier.weight(1f).testTag("home_carrom_card"),
                    )
                    LightGameCard(
                        title = AppStrings.pick(lang, "সাপ-মই", "Snakes & Ladders"),
                        subtitle = AppStrings.pick(lang, "১–১০০ ক্লাসিক বোর্ড", "1–100 Classic Board"),
                        accent = EmeraldDark,
                        softBg = MintSoft,
                        borderTint = LightBorder,
                        icon = Icons.Rounded.Stairs,
                        onClick = onOpenSnakes,
                        modifier = Modifier.weight(1f).testTag("home_snakes_card"),
                    )
                }

                // Offline Multiplayer Quick Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StitchedActionButton(
                        text = AppStrings.pick(lang, "রুম তৈরি করুন", "Create Room"),
                        onClick = onOpenCreateRoom,
                        containerColor = EmeraldGreen,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f).testTag("home_create_room_btn"),
                    )
                    StitchedActionButton(
                        text = AppStrings.pick(lang, "রুমে যোগ দিন", "Join Room"),
                        onClick = onOpenJoinRoom,
                        containerColor = SkyBlueDeep,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f).testTag("home_join_room_btn"),
                    )
                }

                // Daily Puzzle Quick Strip
                StitchedDeshiCard(
                    containerColor = MarigoldLight,
                    borderColor = Color(0xFFF0D78B),
                    cornerRadius = 18.dp,
                    elevationDp = 1,
                    onClick = onOpenDailyWord,
                    modifier = Modifier.fillMaxWidth().testTag("home_daily_puzzle_strip"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = RoundedCornerShape(12.dp), color = CardWhite, modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = MarigoldDeep, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.pick(lang, "আজকের বাংলা শব্দ ধাঁধা", "Today's Bangla Word Puzzle"),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (dailyDone) {
                                    AppStrings.pick(lang, "আজকের ধাঁধা সম্পন্ন হয়েছে!", "Completed for today!")
                                } else {
                                    AppStrings.pick(lang, "${BanglaUtils.formatBanglaDateToday()} • ৪৫ কয়েন!", "${BanglaUtils.todayDateKey()} • Win 45 coins!")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (dailyDone) CorrectGreen else MarigoldDeep,
                            )
                        }
                        Icon(
                            if (dailyDone) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = if (dailyDone) CorrectGreen else MarigoldDeep,
                        )
                    }
                }

                // Extras & Rewards Row (preserves ALL Hub destinations cleanly)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HubChip(AppStrings.store(lang), Icons.Rounded.Storefront, EmeraldDark, onOpenStore, "nav_store")
                    HubChip(AppStrings.dailyRewards(lang), Icons.Rounded.CardGiftcard, MarigoldDeep, onOpenRewards, "hub_rewards_chip")
                    HubChip(AppStrings.spin(lang), Icons.Rounded.TrackChanges, LavenderDeep, onOpenSpin, "nav_spin")
                    HubChip(AppStrings.events(lang), Icons.Rounded.EmojiEvents, SkyBlueDeep, onOpenEvents, "hub_events_chip")
                    HubChip(AppStrings.leaderboard(lang), Icons.Rounded.Leaderboard, EmeraldDark, onOpenLeaderboard, "nav_ranks")
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppStrings.offlineBadge(lang), style = MaterialTheme.typography.labelMedium, color = TextSecondaryReadable)
                }
            }

            // 3. Shared Premium Light 4-Tab Bottom Navigation Bar
            NoirZoneBottomBar(
                selectedTab = NoirZoneTab.HOME,
                onSelectTab = onSelectTab,
            )
        }
    }
}

@Composable
private fun LightGameCard(
    title: String,
    subtitle: String,
    accent: Color,
    softBg: Color,
    borderTint: Color,
    icon: ImageVector,
    badge: String? = null,
    badgeBg: Color = MintGreen,
    badgeTextColor: Color = TextPrimary,
    onBadgeClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StitchedDeshiCard(
        containerColor = CardWhite,
        borderColor = borderTint,
        cornerRadius = 20.dp,
        elevationDp = 2,
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(softBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
                }
                if (badge != null) {
                    if (onBadgeClick != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg,
                            onClick = onBadgeClick,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(badge, style = MaterialTheme.typography.labelLarge, color = badgeTextColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        DeshiBadge(text = badge, containerColor = badgeBg, contentColor = badgeTextColor)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryReadable,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HubChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, LightBorder),
        shadowElevation = 1.dp,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp).testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}
