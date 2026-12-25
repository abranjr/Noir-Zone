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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.shared.ui.NakshiStitchDivider
import com.example.shared.ui.StitchedActionButton
import com.example.shared.ui.StitchedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.BambooFrameLight
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CourtyardBorder
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.DarkWoodBrown
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight
import com.example.ui.theme.RicePaperCream
import com.example.ui.theme.RiverBlue
import com.example.ui.theme.RiverBlueLight
import com.example.ui.theme.ShitalPatiLight
import com.example.ui.theme.TerracottaLight
import com.example.ui.theme.TerracottaRed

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
            // 1. Courtyard Top Header
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = DarkWoodBrown,
                        border = BorderStroke(1.5.dp, MarigoldYellow),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Casino, contentDescription = stringResource(R.string.app_name), tint = MarigoldLight, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = DarkWoodBrown,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        val sub = if (seasonal.badgeBn.isNotEmpty()) {
                            AppStrings.pick(lang, seasonal.badgeBn, seasonal.badgeEn)
                        } else {
                            AppStrings.appSubtitle(lang)
                        }
                        Text(sub, style = MaterialTheme.typography.labelSmall, color = seasonal.primaryAccent, maxLines = 1)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CourtyardCard,
                        border = BorderStroke(1.2.dp, DarkWoodBrown.copy(alpha = 0.25f)),
                        onClick = {
                            viewModel.setLanguage(if (lang == AppLanguage.BANGLA) AppLanguage.ENGLISH else AppLanguage.BANGLA)
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("home_lang_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = if (lang == AppLanguage.BANGLA) "EN" else "বাং",
                                style = MaterialTheme.typography.labelLarge,
                                color = PaddyGreen,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    CoinPill(coins = coins)
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = CourtyardCard,
                        border = BorderStroke(1.2.dp, DarkWoodBrown.copy(alpha = 0.25f)),
                        shadowElevation = 2.dp,
                    ) {
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("home_settings_button")) {
                            Icon(Icons.Rounded.Settings, contentDescription = AppStrings.settings(lang), tint = DarkWoodBrown, modifier = Modifier.size(22.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                NakshiStitchDivider(color = TerracottaRed.copy(alpha = 0.55f), modifier = Modifier.height(4.dp))
            }

            // 2. Main Scrollable Deshi Courtyard Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Offline Multiplayer Quick Action Bar (matches approved mockup)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StitchedActionButton(
                        text = AppStrings.pick(lang, "রুম তৈরি করুন", "Create Room"),
                        onClick = onOpenCreateRoom,
                        containerColor = TerracottaRed,
                        icon = { Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f).testTag("home_create_room_btn"),
                    )
                    StitchedActionButton(
                        text = AppStrings.pick(lang, "রুমে যোগ দিন", "Join Room"),
                        onClick = onOpenJoinRoom,
                        containerColor = RiverBlue,
                        icon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f).testTag("home_join_room_btn"),
                    )
                }

                // Hero Card: LUDO (large bamboo-framed stitched card)
                StitchedDeshiCard(
                    containerColor = CourtyardCard,
                    borderColor = BambooFrameLight,
                    stitchColor = TerracottaRed.copy(alpha = 0.55f),
                    elevationDp = 6,
                    onClick = onOpenLudo,
                    modifier = Modifier.fillMaxWidth().testTag("home_ludo_card"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 8.2f)) {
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
                                    Brush.verticalGradient(listOf(Color.Transparent, DarkWoodBrown.copy(alpha = 0.62f))),
                                ),
                            )
                            DeshiBadge(
                                text = AppStrings.pick(lang, "প্রধান খেলা • ২–৪ জন", "Featured • 2–4 Players"),
                                containerColor = TerracottaRed,
                                contentColor = Color.White,
                                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                            )
                            if (hasSavedLudo) {
                                DeshiBadge(
                                    text = AppStrings.pick(lang, "চলমান ম্যাচ", "Saved Match"),
                                    containerColor = PaddyGreen,
                                    contentColor = Color.White,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                                )
                            }
                            Text(
                                text = AppStrings.ludoTitle(lang),
                                style = MaterialTheme.typography.displaySmall,
                                color = RicePaperCream,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    AppStrings.pick(lang, "পদ্ম • ময়ূর • মাছ • ধানের শীষ", "Lotus • Peacock • Fish • Paddy"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkWoodBrown,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    AppStrings.pick(lang, "ক্লাসিক ও অফলাইন মাল্টিপ্লেয়ার", "Classic & Offline Multiplayer"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CourtyardInkSoft,
                                )
                            }
                            if (hasSavedLudo) {
                                StitchedActionButton(
                                    text = AppStrings.resume(lang),
                                    onClick = onResumeLudo,
                                    containerColor = PaddyGreen,
                                    icon = { Icon(Icons.Rounded.Restore, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("home_ludo_resume_chip"),
                                )
                            } else {
                                StitchedActionButton(
                                    text = AppStrings.playNow(lang),
                                    onClick = onOpenLudo,
                                    containerColor = PaddyGreen,
                                    icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                                )
                            }
                        }
                    }
                }

                // 2x2 Grid: Carrom, Snakes & Ladders, Quiz (with VS), Word Riddles (with VS)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DeshiGridGameCard(
                        title = AppStrings.pick(lang, "ক্যারম", "Carrom"),
                        subtitle = AppStrings.pick(lang, "২/৪ জন ও বট", "2P / 4P & Bot"),
                        accent = DarkWoodBrown,
                        softBg = ShitalPatiLight,
                        icon = Icons.Rounded.GridOn,
                        badge = AppStrings.pick(lang, "নতুন", "NEW"),
                        onClick = onOpenCarrom,
                        modifier = Modifier.weight(1f).testTag("home_carrom_card"),
                    )
                    DeshiGridGameCard(
                        title = AppStrings.pick(lang, "সাপ-মই", "Snakes & Ladders"),
                        subtitle = AppStrings.pick(lang, "১–১০০ দেশি বোর্ড", "1–100 Deshi Board"),
                        accent = PaddyGreen,
                        softBg = PaddyGreenLight,
                        icon = Icons.Rounded.Stairs,
                        badge = AppStrings.pick(lang, "নতুন", "NEW"),
                        onClick = onOpenSnakes,
                        modifier = Modifier.weight(1f).testTag("home_snakes_card"),
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DeshiGridGameCard(
                        title = AppStrings.quizTitle(lang),
                        subtitle = AppStrings.pick(lang, "সলো ও ∞ প্রশ্ন", "Solo & ∞ Quiz"),
                        accent = RiverBlue,
                        softBg = RiverBlueLight,
                        icon = Icons.Rounded.Quiz,
                        badge = "VS",
                        onBadgeClick = onOpenQuizVs,
                        onClick = onOpenQuiz,
                        modifier = Modifier.weight(1f).testTag("home_quiz_card"),
                    )
                    DeshiGridGameCard(
                        title = AppStrings.wordTitle(lang),
                        subtitle = AppStrings.pick(lang, "সম্পন্ন ${formatCount(lang, wordCompleted)}/৫০ + ∞", "Done $wordCompleted/50 + ∞"),
                        accent = MarigoldDeep,
                        softBg = MarigoldLight,
                        icon = Icons.Rounded.Spellcheck,
                        badge = "VS",
                        onBadgeClick = onOpenWordVs,
                        onClick = onOpenWord,
                        modifier = Modifier.weight(1f).testTag("home_word_card"),
                    )
                }

                // Daily Puzzle Quick Strip (preserved)
                StitchedDeshiCard(
                    containerColor = MarigoldLight,
                    borderColor = MarigoldYellow,
                    stitchColor = TerracottaRed.copy(alpha = 0.5f),
                    cornerRadius = 18.dp,
                    elevationDp = 2,
                    onClick = onOpenDailyWord,
                    modifier = Modifier.fillMaxWidth().testTag("home_daily_puzzle_strip"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MarigoldYellow, modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = DarkWoodBrown, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.pick(lang, "আজকের বাংলা শব্দ ধাঁধা", "Today's Bangla Word Puzzle"),
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkWoodBrown,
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

                // Quick-access Hub chips (preserves ALL existing Hub destinations)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HubChip(AppStrings.dailyRewards(lang), Icons.Rounded.CardGiftcard, TerracottaRed, onOpenRewards, "hub_rewards_chip")
                    HubChip(AppStrings.events(lang), Icons.Rounded.EmojiEvents, RiverBlue, onOpenEvents, "hub_events_chip")
                    HubChip(AppStrings.profile(lang), Icons.Rounded.Person, PaddyGreen, onOpenProfile, "hub_profile_chip")
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = PaddyGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppStrings.offlineBadge(lang), style = MaterialTheme.typography.labelMedium, color = CourtyardInkSoft)
                }
            }

            // 3. Bamboo-tinted Bottom Navigation Bar with safe navigationBars inset padding
            Surface(
                color = ShitalPatiLight,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)) {
                    NakshiStitchDivider(color = DarkWoodBrown.copy(alpha = 0.30f), modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BottomNavItem(AppStrings.pick(lang, "হোম", "Home"), Icons.Rounded.Home, true, {}, Modifier.weight(1f))
                        BottomNavItem(AppStrings.store(lang), Icons.Rounded.Storefront, false, onOpenStore, Modifier.weight(1f).testTag("nav_store"))
                        BottomNavItem(AppStrings.spin(lang), Icons.Rounded.TrackChanges, false, onOpenSpin, Modifier.weight(1f).testTag("nav_spin"))
                        BottomNavItem(AppStrings.leaderboard(lang), Icons.Rounded.Leaderboard, false, onOpenLeaderboard, Modifier.weight(1f).testTag("nav_ranks"))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeshiGridGameCard(
    title: String,
    subtitle: String,
    accent: Color,
    softBg: Color,
    icon: ImageVector,
    badge: String? = null,
    onBadgeClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StitchedDeshiCard(
        containerColor = CourtyardCard,
        borderColor = accent.copy(alpha = 0.45f),
        stitchColor = accent.copy(alpha = 0.42f),
        cornerRadius = 20.dp,
        elevationDp = 4,
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                            color = TerracottaRed,
                            onClick = onBadgeClick,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(badge, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        DeshiBadge(text = badge, containerColor = accent, contentColor = Color.White)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = DarkWoodBrown, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CourtyardInkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) TerracottaLight else Color.Transparent,
        onClick = onClick,
        modifier = modifier.heightIn(min = 50.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) TerracottaRed else DarkWoodBrown.copy(alpha = 0.72f), modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) TerracottaRed else DarkWoodBrown, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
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
        shape = RoundedCornerShape(16.dp),
        color = CourtyardCard,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.35f)),
        shadowElevation = 2.dp,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp).testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = CourtyardInk, fontWeight = FontWeight.Bold)
        }
    }
}
