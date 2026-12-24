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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spellcheck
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
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CourtyardBorder
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.JamunaTeal
import com.example.ui.theme.JamunaTealLight
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenLudo: () -> Unit,
    onResumeLudo: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenWord: () -> Unit,
    onOpenDailyWord: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenSpin: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val hasSavedLudo by viewModel.hasSavedLudo.collectAsStateWithLifecycle()
    val wordCompleted by viewModel.wordCompletedCount.collectAsStateWithLifecycle()
    val dailyDone by viewModel.dailyDoneToday.collectAsStateWithLifecycle()

    val isPreview = LocalInspectionMode.current
    val ludoPreview = if (isPreview) painterResource(R.drawable.img_ludo_banner) else null
    val quizPreview = if (isPreview) painterResource(R.drawable.img_quiz_card) else null
    val wordPreview = if (isPreview) painterResource(R.drawable.img_word_card) else null

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Noir Zone title, compact BN/EN toggle, Coin wallet, Settings button
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaddyGreen,
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Casino, contentDescription = stringResource(R.string.app_name), tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
                    Text(AppStrings.appSubtitle(lang), style = MaterialTheme.typography.labelSmall, color = CourtyardInkSoft)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CourtyardCard,
                    border = BorderStroke(1.2.dp, CourtyardBorder),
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
                    border = BorderStroke(1.2.dp, CourtyardBorder),
                    shadowElevation = 2.dp,
                ) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("home_settings_button")) {
                        Icon(Icons.Rounded.Settings, contentDescription = AppStrings.settings(lang), tint = CourtyardInk, modifier = Modifier.size(22.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero Large Card: LUDO (main priority) — original layout preserved
                RoundedDeshiCard(
                    containerColor = CourtyardCard,
                    borderColor = AltaTerracotta.copy(alpha = 0.45f),
                    elevationDp = 6,
                    onClick = onOpenLudo,
                    modifier = Modifier.fillMaxWidth().testTag("home_ludo_card"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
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
                                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))),
                                ),
                            )
                            DeshiBadge(
                                text = AppStrings.pick(lang, "প্রধান খেলা • ২–৪ জন", "Featured • 2–4 Players"),
                                containerColor = AltaTerracotta,
                                contentColor = Color.White,
                                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                            )
                            if (hasSavedLudo) {
                                DeshiBadge(
                                    text = AppStrings.pick(lang, "চলমান খেলা আছে", "Match in progress"),
                                    containerColor = PaddyGreen,
                                    contentColor = Color.White,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                                )
                            }
                            Text(
                                text = AppStrings.ludoTitle(lang),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppStrings.pick(lang, "ক্লাসিক ও শর্ট লুডু লেভেল", "Classic & Short Ludo Levels"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CourtyardInk,
                                )
                                Text(
                                    text = AppStrings.pick(lang, "পাস-অ্যান্ড-প্লে ও কম্পিউটার • বাধ্যতামূলক ৬", "Pass-and-Play & Bot • Mandatory 6"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CourtyardInkSoft,
                                )
                            }
                            if (hasSavedLudo) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PaddyGreenLight,
                                    border = BorderStroke(1.2.dp, PaddyGreen),
                                    onClick = onResumeLudo,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("home_ludo_resume_chip"),
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = PaddyGreen, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(AppStrings.resume(lang), style = MaterialTheme.typography.labelLarge, color = PaddyGreen)
                                    }
                                }
                            } else {
                                Surface(shape = RoundedCornerShape(14.dp), color = AltaTerracotta) {
                                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(AppStrings.playNow(lang), style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                // Two smaller cards side by side: QUIZ & WORD PUZZLE — original layout preserved
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SmallGameCard(
                        title = AppStrings.quizTitle(lang),
                        subtitle = AppStrings.pick(lang, "৪ বিভাগ + লেভেল + ∞", "4 Categories + Levels + ∞"),
                        badge = "∞ ${AppStrings.unlimited(lang)}",
                        imageRes = R.drawable.img_quiz_card,
                        imageCd = AppStrings.quizTitle(lang),
                        previewPainter = quizPreview,
                        accent = JamunaTeal,
                        softBg = JamunaTealLight,
                        icon = Icons.Rounded.Quiz,
                        onClick = onOpenQuiz,
                        modifier = Modifier.weight(1f).testTag("home_quiz_card"),
                    )
                    SmallGameCard(
                        title = AppStrings.wordTitle(lang),
                        subtitle = AppStrings.pick(
                            lang,
                            "সম্পন্ন ${formatCount(lang, wordCompleted)}/৫০ + ∞",
                            "Done $wordCompleted/50 + ∞",
                        ),
                        badge = "∞ ${AppStrings.unlimited(lang)}",
                        imageRes = R.drawable.img_word_card,
                        imageCd = AppStrings.wordTitle(lang),
                        previewPainter = wordPreview,
                        accent = MarigoldDeep,
                        softBg = MarigoldLight,
                        icon = Icons.Rounded.Spellcheck,
                        onClick = onOpenWord,
                        modifier = Modifier.weight(1f).testTag("home_word_card"),
                    )
                }

                // Quick-access Deshi Hub strip (Store, Daily/Missions, Spin, Events, Ranks, Profile)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HubChip(AppStrings.store(lang), Icons.Rounded.Storefront, PaddyGreen, onOpenStore, "hub_store_chip")
                    HubChip(AppStrings.dailyRewards(lang), Icons.Rounded.CardGiftcard, AltaTerracotta, onOpenRewards, "hub_rewards_chip")
                    HubChip(AppStrings.spin(lang), Icons.Rounded.TrackChanges, MarigoldDeep, onOpenSpin, "hub_spin_chip")
                    HubChip(AppStrings.events(lang), Icons.Rounded.EmojiEvents, JamunaTeal, onOpenEvents, "hub_events_chip")
                    HubChip(AppStrings.leaderboard(lang), Icons.Rounded.Leaderboard, PaddyGreen, onOpenLeaderboard, "hub_ranks_chip")
                    HubChip(AppStrings.profile(lang), Icons.Rounded.Person, AltaTerracotta, onOpenProfile, "hub_profile_chip")
                }

                // Daily Puzzle Quick Strip — preserved
                RoundedDeshiCard(
                    containerColor = MarigoldLight,
                    borderColor = MarigoldGold.copy(alpha = 0.7f),
                    elevationDp = 3,
                    onClick = onOpenDailyWord,
                    modifier = Modifier.fillMaxWidth().testTag("home_daily_puzzle_strip"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = RoundedCornerShape(14.dp), color = MarigoldGold, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = CourtyardInk, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.pick(lang, "আজকের বাংলা শব্দ ধাঁধা", "Today's Bangla Word Puzzle"),
                                style = MaterialTheme.typography.titleMedium,
                                color = CourtyardInk,
                            )
                            Text(
                                text = if (dailyDone) {
                                    AppStrings.pick(lang, "আজকের ধাঁধা সম্পন্ন হয়েছে!", "Completed for today!")
                                } else {
                                    AppStrings.pick(
                                        lang,
                                        "${BanglaUtils.formatBanglaDateToday()} • খেললেই ৪৫ কয়েন!",
                                        "${BanglaUtils.todayDateKey()} • Win 45 coins!",
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (dailyDone) CorrectGreen else MarigoldDeep,
                            )
                        }
                        if (dailyDone) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectGreen)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MarigoldDeep)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = PaddyGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(AppStrings.offlineBadge(lang), style = MaterialTheme.typography.labelMedium, color = CourtyardInkSoft)
                }
                Spacer(Modifier.height(6.dp))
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
        shape = RoundedCornerShape(16.dp),
        color = CourtyardCard,
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.35f)),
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

@Composable
private fun SmallGameCard(
    title: String,
    subtitle: String,
    badge: String,
    imageRes: Int,
    imageCd: String,
    previewPainter: androidx.compose.ui.graphics.painter.Painter?,
    accent: Color,
    softBg: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoundedDeshiCard(
        borderColor = accent.copy(alpha = 0.4f),
        elevationDp = 4,
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
                AsyncImage(
                    model = imageRes,
                    contentDescription = imageCd,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                DeshiBadge(
                    text = badge,
                    containerColor = accent,
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(softBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, color = CourtyardInk, fontWeight = FontWeight.Bold)
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CourtyardInkSoft)
            }
        }
    }
}
