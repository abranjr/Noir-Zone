package com.example.features.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.shared.ui.CoinPill
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.NoirZoneBottomBar
import com.example.shared.ui.NoirZoneTab
import com.example.shared.ui.StitchedActionButton
import com.example.shared.ui.StitchedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CardWhite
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
fun GamesScreen(
    coins: Int,
    hasSavedLudo: Boolean,
    wordCompleted: Int,
    onOpenLudo: () -> Unit,
    onResumeLudo: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenQuizVs: () -> Unit,
    onOpenWord: () -> Unit,
    onOpenWordVs: () -> Unit,
    onOpenDailyWord: () -> Unit,
    onOpenCarrom: () -> Unit,
    onOpenSnakes: () -> Unit,
    onOpenCreateRoom: () -> Unit,
    onOpenJoinRoom: () -> Unit,
    onSelectTab: (NoirZoneTab) -> Unit,
) {
    val lang = LocalAppLanguage.current

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.pick(lang, "সব গেমস", "All Games"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = AppStrings.pick(lang, "১০০% অফলাইন • ৫টি ক্লাসিক খেলা", "100% Offline • 5 Classic Games"),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryReadable,
                    )
                }
                CoinPill(coins = coins)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. Ludo (Highest Priority)
                GameDirectoryCard(
                    title = AppStrings.ludoTitle(lang),
                    subtitle = AppStrings.pick(lang, "২–৪ জন, স্মার্ট বট ও ক্লাসিক নিয়ম", "2–4 Players, Smart Bot & Classic Rules"),
                    badge = AppStrings.pick(lang, "প্রধান খেলা", "Featured"),
                    badgeBg = MintGreen,
                    badgeContent = TextPrimary,
                    iconBg = MintSoft,
                    iconTint = EmeraldDark,
                    borderAccent = MintGreen,
                    icon = Icons.Rounded.Casino,
                    primaryActionLabel = if (hasSavedLudo) AppStrings.resume(lang) else AppStrings.playNow(lang),
                    primaryActionIcon = if (hasSavedLudo) Icons.Rounded.Restore else Icons.Rounded.PlayArrow,
                    primaryActionColor = EmeraldGreen,
                    onPrimaryClick = if (hasSavedLudo) onResumeLudo else onOpenLudo,
                    secondaryActionLabel = if (hasSavedLudo) AppStrings.pick(lang, "নতুন ম্যাচ", "New Match") else null,
                    onSecondaryClick = if (hasSavedLudo) onOpenLudo else null,
                    testTag = "games_ludo_card",
                )

                // 2. Quiz
                GameDirectoryCard(
                    title = AppStrings.quizTitle(lang),
                    subtitle = AppStrings.pick(lang, "সলো ও অসীম প্রশ্নোত্তর চ্যালেঞ্জ", "Solo & Unlimited Trivia Challenge"),
                    badge = AppStrings.pick(lang, "বুদ্ধিমত্তা", "Trivia"),
                    badgeBg = SkyBlue,
                    badgeContent = TextPrimary,
                    iconBg = SkyBlueSoft,
                    iconTint = SkyBlueDeep,
                    borderAccent = SkyBlue.copy(alpha = 0.8f),
                    icon = Icons.Rounded.Quiz,
                    primaryActionLabel = AppStrings.playNow(lang),
                    primaryActionIcon = Icons.Rounded.PlayArrow,
                    primaryActionColor = SkyBlueDeep,
                    onPrimaryClick = onOpenQuiz,
                    secondaryActionLabel = AppStrings.pick(lang, "VS মোড", "VS Mode"),
                    onSecondaryClick = onOpenQuizVs,
                    testTag = "games_quiz_card",
                )

                // 3. Bengali Word Puzzle
                GameDirectoryCard(
                    title = AppStrings.wordTitle(lang),
                    subtitle = AppStrings.pick(
                        lang,
                        "সম্পন্ন ${formatCount(lang, wordCompleted)}/৫০ + অসীম ধাঁধা",
                        "Solved $wordCompleted/50 + Unlimited",
                    ),
                    badge = AppStrings.pick(lang, "শব্দ খেলা", "Word"),
                    badgeBg = SoftLavender,
                    badgeContent = TextPrimary,
                    iconBg = LavenderSoft,
                    iconTint = LavenderDeep,
                    borderAccent = SoftLavender,
                    icon = Icons.Rounded.Spellcheck,
                    primaryActionLabel = AppStrings.playNow(lang),
                    primaryActionIcon = Icons.Rounded.PlayArrow,
                    primaryActionColor = LavenderDeep,
                    onPrimaryClick = onOpenWord,
                    secondaryActionLabel = AppStrings.pick(lang, "VS মোড", "VS Mode"),
                    onSecondaryClick = onOpenWordVs,
                    testTag = "games_word_card",
                )

                // Daily Puzzle shortcut
                StitchedDeshiCard(
                    containerColor = MarigoldLight,
                    borderColor = Color(0xFFF0D78B),
                    cornerRadius = 18.dp,
                    elevationDp = 1,
                    onClick = onOpenDailyWord,
                    modifier = Modifier.fillMaxWidth().testTag("games_daily_word_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardWhite),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = MarigoldDeep, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.pick(lang, "আজকের শব্দ ধাঁধা", "Daily Word Puzzle"),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = AppStrings.pick(lang, "প্রতিদিনের নতুন বাংলা চ্যালেঞ্জ", "Fresh daily Bangla challenge"),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryReadable,
                            )
                        }
                    }
                }

                // 4. Carrom
                GameDirectoryCard(
                    title = AppStrings.pick(lang, "ক্যারম", "Carrom"),
                    subtitle = AppStrings.pick(lang, "স্মুথ ফিজিক্স স্ট্রাইকার ও বট", "Smooth Physics Striker & Bot"),
                    badge = AppStrings.pick(lang, "বোর্ড", "Board"),
                    badgeBg = MarigoldLight,
                    badgeContent = MarigoldDeep,
                    iconBg = MarigoldLight,
                    iconTint = MarigoldDeep,
                    borderAccent = LightBorder,
                    icon = Icons.Rounded.GridOn,
                    primaryActionLabel = AppStrings.playNow(lang),
                    primaryActionIcon = Icons.Rounded.PlayArrow,
                    primaryActionColor = TextPrimary,
                    onPrimaryClick = onOpenCarrom,
                    testTag = "games_carrom_card",
                )

                // 5. Snakes & Ladders
                GameDirectoryCard(
                    title = AppStrings.pick(lang, "সাপ-মই", "Snakes & Ladders"),
                    subtitle = AppStrings.pick(lang, "১–১০০ ক্লাসিক বোর্ড ও পরিবারিক মজা", "1–100 Classic Board Fun"),
                    badge = AppStrings.pick(lang, "ক্লাসিক", "Classic"),
                    badgeBg = MintSoft,
                    badgeContent = EmeraldDark,
                    iconBg = MintSoft,
                    iconTint = EmeraldDark,
                    borderAccent = LightBorder,
                    icon = Icons.Rounded.Stairs,
                    primaryActionLabel = AppStrings.playNow(lang),
                    primaryActionIcon = Icons.Rounded.PlayArrow,
                    primaryActionColor = EmeraldGreen,
                    onPrimaryClick = onOpenSnakes,
                    testTag = "games_snakes_card",
                )

                // Offline Multiplayer Room Section
                Text(
                    text = AppStrings.pick(lang, "অফলাইন মাল্টিপ্লেয়ার রুম", "Offline Multiplayer Room"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StitchedActionButton(
                        text = AppStrings.pick(lang, "রুম তৈরি", "Create Room"),
                        onClick = onOpenCreateRoom,
                        containerColor = EmeraldGreen,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f).testTag("games_create_room_btn"),
                    )
                    StitchedActionButton(
                        text = AppStrings.pick(lang, "রুমে যোগ", "Join Room"),
                        onClick = onOpenJoinRoom,
                        containerColor = SkyBlueDeep,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f).testTag("games_join_room_btn"),
                    )
                }

                Spacer(Modifier.height(10.dp))
            }

            NoirZoneBottomBar(
                selectedTab = NoirZoneTab.GAMES,
                onSelectTab = onSelectTab,
            )
        }
    }
}

@Composable
private fun GameDirectoryCard(
    title: String,
    subtitle: String,
    badge: String,
    badgeBg: Color,
    badgeContent: Color,
    iconBg: Color,
    iconTint: Color,
    borderAccent: Color,
    icon: ImageVector,
    primaryActionLabel: String,
    primaryActionIcon: ImageVector,
    primaryActionColor: Color,
    onPrimaryClick: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    testTag: String,
) {
    StitchedDeshiCard(
        containerColor = CardWhite,
        borderColor = borderAccent,
        cornerRadius = 20.dp,
        elevationDp = 2,
        onClick = onPrimaryClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        DeshiBadge(text = badge, containerColor = badgeBg, contentColor = badgeContent)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryReadable,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StitchedActionButton(
                    text = primaryActionLabel,
                    onClick = onPrimaryClick,
                    containerColor = primaryActionColor,
                    contentColor = Color.White,
                    icon = { Icon(primaryActionIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f),
                )
                if (secondaryActionLabel != null && onSecondaryClick != null) {
                    Surface(
                        onClick = onSecondaryClick,
                        shape = RoundedCornerShape(16.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, LightBorder),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Text(
                                text = secondaryActionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
