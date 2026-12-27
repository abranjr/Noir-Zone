package com.example.features.hub

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Stairs
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.shared.ui.CoinPill
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.NoirZoneBottomBar
import com.example.shared.ui.NoirZoneTab
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenSoft
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.LavenderDeep
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.LightBorder
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MintGreen
import com.example.ui.theme.MintSoft
import com.example.ui.theme.SkyBlueDeep
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondaryReadable

@Composable
fun ProfileScreen(
    viewModel: HubViewModel,
    onBack: () -> Unit,
    onSelectTab: ((NoirZoneTab) -> Unit)? = null,
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current
    val snap by viewModel.snapshot.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    var showEditName by remember { mutableStateOf(false) }
    var draftName by remember(snap.playerName) { mutableStateOf(snap.playerName) }

    val hasCrown = "badge_crown" in snap.equippedItemIds
    val hasStar = "badge_star" in snap.equippedItemIds
    val ludoWinRate = if (snap.ludoMatches > 0) (snap.ludoWins * 100 / snap.ludoMatches) else 0
    val quizAccuracy = if (snap.quizAnswered > 0) (snap.quizCorrect * 100 / snap.quizAnswered) else 0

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
                        text = AppStrings.pick(lang, "পরিসংখ্যান ও প্রোফাইল", "Statistics & Profile"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = AppStrings.pick(lang, "লোকালি সংরক্ষিত আসল স্কোর", "Real local offline stats"),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryReadable,
                    )
                }
                CoinPill(coins = coins)
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    RoundedDeshiCard(containerColor = MintSoft, borderColor = MintGreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = EmeraldGreen,
                                modifier = Modifier.size(58.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = when {
                                            hasCrown -> Icons.Rounded.WorkspacePremium
                                            hasStar -> Icons.Rounded.Stars
                                            else -> Icons.Rounded.Person
                                        },
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.playerName, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    text = AppStrings.pick(
                                        lang,
                                        "মোট অর্জিত কয়েন: ${formatCount(lang, snap.totalCoinsEarned)}",
                                        "Total coins earned: ${snap.totalCoinsEarned}",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldDark,
                                )
                                if (hasCrown || hasStar) {
                                    Spacer(Modifier.height(4.dp))
                                    DeshiBadge(
                                        text = if (hasCrown) AppStrings.pick(lang, "চ্যাম্পিয়ন মুকুট", "Champion Crown")
                                        else AppStrings.pick(lang, "তারকা ব্যাজ", "Star Badge"),
                                        containerColor = CardWhite,
                                        contentColor = MarigoldDeep,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { draftName = snap.playerName; showEditName = true },
                                modifier = Modifier.testTag("profile_edit_name_button"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = AppStrings.pick(lang, "নাম পরিবর্তন", "Edit name"), tint = TextPrimary)
                            }
                        }
                    }
                }

                // Overall Metrics
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatSummaryTile(
                            label = AppStrings.pick(lang, "মোট খেলা", "Played"),
                            value = formatCount(lang, snap.totalGamesPlayed),
                            bg = CardWhite,
                            accent = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        StatSummaryTile(
                            label = AppStrings.pick(lang, "মোট জয়", "Wins"),
                            value = formatCount(lang, snap.totalWins),
                            bg = MintSoft,
                            accent = EmeraldDark,
                            modifier = Modifier.weight(1f),
                        )
                        StatSummaryTile(
                            label = AppStrings.pick(lang, "পরাজয়", "Losses"),
                            value = formatCount(lang, snap.totalLosses),
                            bg = MarigoldLight,
                            accent = MarigoldDeep,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Per-Game Breakdown
                item {
                    Text(
                        text = AppStrings.pick(lang, "গেমভিত্তিক পরিসংখ্যান", "Game Breakdown"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameStatRow(
                            title = AppStrings.ludoTitle(lang),
                            detail = AppStrings.pick(
                                lang,
                                "${formatCount(lang, snap.ludoMatches)} ম্যাচ • ${formatCount(lang, snap.ludoWins)} জয় (${formatCount(lang, ludoWinRate)}%)",
                                "${snap.ludoMatches} matches • ${snap.ludoWins} wins ($ludoWinRate%)",
                            ),
                            icon = Icons.Rounded.Casino,
                            iconBg = MintSoft,
                            iconTint = EmeraldDark,
                        )
                        GameStatRow(
                            title = AppStrings.quizTitle(lang),
                            detail = AppStrings.pick(
                                lang,
                                "${formatCount(lang, snap.quizCorrect)}/${formatCount(lang, snap.quizAnswered)} সঠিক (${formatCount(lang, quizAccuracy)}% নির্ভুলতা)",
                                "${snap.quizCorrect}/${snap.quizAnswered} correct ($quizAccuracy% accuracy)",
                            ),
                            icon = Icons.Rounded.Quiz,
                            iconBg = SkyBlueSoft,
                            iconTint = SkyBlueDeep,
                        )
                        GameStatRow(
                            title = AppStrings.wordTitle(lang),
                            detail = AppStrings.pick(
                                lang,
                                "${formatCount(lang, snap.wordSolved)}টি ধাঁধা সমাধান",
                                "${snap.wordSolved} puzzles solved",
                            ),
                            icon = Icons.Rounded.Spellcheck,
                            iconBg = LavenderSoft,
                            iconTint = LavenderDeep,
                        )
                        GameStatRow(
                            title = AppStrings.pick(lang, "ক্যারম", "Carrom"),
                            detail = AppStrings.pick(
                                lang,
                                "${formatCount(lang, snap.carromMatches)} ম্যাচ • ${formatCount(lang, snap.carromWins)} জয়",
                                "${snap.carromMatches} matches • ${snap.carromWins} wins",
                            ),
                            icon = Icons.Rounded.GridOn,
                            iconBg = MarigoldLight,
                            iconTint = MarigoldDeep,
                        )
                        GameStatRow(
                            title = AppStrings.pick(lang, "সাপ-মই", "Snakes & Ladders"),
                            detail = AppStrings.pick(
                                lang,
                                "${formatCount(lang, snap.snakesMatches)} ম্যাচ • ${formatCount(lang, snap.snakesWins)} জয়",
                                "${snap.snakesMatches} matches • ${snap.snakesWins} wins",
                            ),
                            icon = Icons.Rounded.Stairs,
                            iconBg = MintSoft,
                            iconTint = EmeraldDark,
                        )
                    }
                }

                item {
                    Text(
                        text = AppStrings.pick(lang, "সাম্প্রতিক খেলার ইতিহাস", "Recent Activity"),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (snap.history.isEmpty()) {
                    item {
                        RoundedDeshiCard(containerColor = CardWhite, borderColor = LightBorder, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    AppStrings.pick(lang, "এখনো কোনো খেলা রেকর্ড হয়নি", "No matches recorded yet"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    AppStrings.pick(lang, "যেকোনো খেলা শুরু করলে আপনার পরিসংখ্যান এখানে দেখাবে।", "Play any game to see your real progress here."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryReadable,
                                )
                            }
                        }
                    }
                } else {
                    items(snap.history.take(25), key = { it.id }) { entry ->
                        RoundedDeshiCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (lang == AppLanguage.BANGLA) BanglaUtils.toBanglaDigits(entry.summaryBn) else entry.summaryEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        BanglaUtils.formatDateKey(entry.dateKey, lang == AppLanguage.BANGLA),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryReadable,
                                    )
                                }
                                DeshiBadge(
                                    text = if (entry.won) AppStrings.pick(lang, "জয়", "Win") else AppStrings.pick(lang, "শেষ", "Played"),
                                    containerColor = if (entry.won) CorrectGreenSoft else SkyBlueSoft,
                                    contentColor = if (entry.won) CorrectGreen else SkyBlueDeep,
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(10.dp)) }
            }

            if (onSelectTab != null) {
                NoirZoneBottomBar(
                    selectedTab = NoirZoneTab.STATS,
                    onSelectTab = onSelectTab,
                )
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = CardWhite,
            title = { Text(AppStrings.pick(lang, "খেলোয়াড়ের নাম", "Edit Player Name"), style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { if (it.length <= 24) draftName = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(AppStrings.pick(lang, "আপনার নাম", "Your name")) },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.savePlayerName(draftName)
                        showEditName = false
                    },
                ) {
                    Text(AppStrings.confirm(lang), color = EmeraldDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) { Text(AppStrings.cancel(lang)) }
            },
        )
    }
}

@Composable
private fun StatSummaryTile(
    label: String,
    value: String,
    bg: Color,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    RoundedDeshiCard(containerColor = bg, borderColor = LightBorder, elevationDp = 1, modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondaryReadable)
        }
    }
}

@Composable
private fun GameStatRow(
    title: String,
    detail: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
) {
    RoundedDeshiCard(containerColor = CardWhite, borderColor = LightBorder, elevationDp = 1, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = TextSecondaryReadable)
            }
        }
    }
}
