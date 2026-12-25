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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenSoft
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
fun ProfileScreen(
    viewModel: HubViewModel,
    onBack: () -> Unit,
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
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(title = AppStrings.profile(lang), coins = coins, onBack = onBack)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    RoundedDeshiCard(containerColor = MarigoldLight, borderColor = MarigoldGold) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MarigoldGold,
                                modifier = Modifier.size(62.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = when {
                                            hasCrown -> Icons.Rounded.WorkspacePremium
                                            hasStar -> Icons.Rounded.Stars
                                            else -> Icons.Rounded.Person
                                        },
                                        contentDescription = null,
                                        tint = CourtyardInk,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.playerName, style = MaterialTheme.typography.headlineMedium, color = CourtyardInk)
                                Text(
                                    text = AppStrings.pick(
                                        lang,
                                        "মোট অর্জিত কয়েন: ${formatCount(lang, snap.totalCoinsEarned)}",
                                        "Total coins earned: ${snap.totalCoinsEarned}",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MarigoldDeep,
                                )
                                if (hasCrown || hasStar) {
                                    Spacer(Modifier.height(4.dp))
                                    DeshiBadge(
                                        text = if (hasCrown) AppStrings.pick(lang, "চ্যাম্পিয়ন মুকুট", "Champion Crown")
                                        else AppStrings.pick(lang, "তারকা ব্যাজ", "Star Badge"),
                                        containerColor = CourtyardCard,
                                        contentColor = MarigoldDeep,
                                    )
                                }
                            }
                            IconButton(onClick = { draftName = snap.playerName; showEditName = true }, modifier = Modifier.testTag("profile_edit_name_button")) {
                                Icon(Icons.Rounded.Edit, contentDescription = AppStrings.pick(lang, "নাম পরিবর্তন", "Edit name"), tint = CourtyardInk)
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniCard(
                            label = AppStrings.pick(lang, "মোট খেলা", "Played"),
                            value = formatCount(lang, snap.totalGamesPlayed),
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniCard(
                            label = AppStrings.pick(lang, "মোট জয়", "Wins"),
                            value = formatCount(lang, snap.totalWins),
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniCard(
                            label = AppStrings.pick(lang, "পরাজয়", "Losses"),
                            value = formatCount(lang, snap.totalLosses),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    RoundedDeshiCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(AppStrings.pick(lang, "গেমভিত্তিক পরিসংখ্যান", "Game Statistics"), style = MaterialTheme.typography.titleMedium, color = CourtyardInk)
                            Text(
                                text = AppStrings.pick(
                                    lang,
                                    "লুডু: ${formatCount(lang, snap.ludoMatches)} ম্যাচ • ${formatCount(lang, snap.ludoWins)} জয় (${formatCount(lang, ludoWinRate)}%)",
                                    "Ludo: ${snap.ludoMatches} matches • ${snap.ludoWins} wins ($ludoWinRate%)",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CourtyardInkSoft,
                            )
                            Text(
                                text = AppStrings.pick(
                                    lang,
                                    "কুইজ: ${formatCount(lang, snap.quizCorrect)}/${formatCount(lang, snap.quizAnswered)} সঠিক (${formatCount(lang, quizAccuracy)}% নির্ভুলতা)",
                                    "Quiz: ${snap.quizCorrect}/${snap.quizAnswered} correct ($quizAccuracy% accuracy)",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CourtyardInkSoft,
                            )
                            Text(
                                text = AppStrings.pick(
                                    lang,
                                    "শব্দ ধাঁধা: ${formatCount(lang, snap.wordSolved)}টি সমাধান",
                                    "Word Puzzle: ${snap.wordSolved} solved",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CourtyardInkSoft,
                            )
                        }
                    }
                }

                item {
                    Text(AppStrings.pick(lang, "সাম্প্রতিক খেলার ইতিহাস", "Recent Game History"), style = MaterialTheme.typography.titleMedium, color = CourtyardInk)
                }

                if (snap.history.isEmpty()) {
                    item {
                        RoundedDeshiCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                AppStrings.pick(lang, "এখনো কোনো খেলার ইতিহাস নেই।", "No matches played yet."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CourtyardInkSoft,
                                modifier = Modifier.padding(16.dp),
                            )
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
                                    Text(if (lang == AppLanguage.BANGLA) BanglaUtils.toBanglaDigits(entry.summaryBn) else entry.summaryEn, style = MaterialTheme.typography.titleSmall, color = CourtyardInk)
                                    Text(BanglaUtils.formatDateKey(entry.dateKey, lang == AppLanguage.BANGLA), style = MaterialTheme.typography.labelSmall, color = CourtyardInkSoft)
                                }
                                DeshiBadge(
                                    text = if (entry.won) AppStrings.pick(lang, "জয়", "Win") else AppStrings.pick(lang, "শেষ", "Played"),
                                    containerColor = if (entry.won) CorrectGreenSoft else JamunaTealLight,
                                    contentColor = if (entry.won) CorrectGreen else JamunaTeal,
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = CourtyardCard,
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
                    Text(AppStrings.confirm(lang), color = PaddyGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) { Text(AppStrings.cancel(lang)) }
            },
        )
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    RoundedDeshiCard(containerColor = PaddyGreenLight, borderColor = PaddyGreen.copy(alpha = 0.25f), modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = PaddyGreen, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = CourtyardInkSoft)
        }
    }
}
