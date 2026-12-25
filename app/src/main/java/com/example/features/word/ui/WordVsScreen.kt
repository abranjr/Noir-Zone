package com.example.features.word.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.StitchedActionButton
import com.example.shared.ui.StitchedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.DarkWoodBrown
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.RiverBlue
import com.example.ui.theme.TerracottaRed

@Composable
fun WordVsScreen(
    viewModel: WordVsViewModel,
    coins: Int,
    onBack: () -> Unit,
    onOpenMultiplayer: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    BackHandler {
        if (state.phase != WordVsPhase.SETUP) viewModel.backToSetup() else onBack()
    }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = AppStrings.pick(lang, "শব্দ ধাঁধা VS", "Word Riddle VS"),
                coins = coins,
                onBack = { if (state.phase != WordVsPhase.SETUP) viewModel.backToSetup() else onBack() },
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (state.phase) {
                    WordVsPhase.SETUP -> WordVsSetupCard(
                        onStart = { players, timer, speed, penalty ->
                            viewModel.startMatch(players, 6, timer, speed, penalty)
                        },
                        onOpenMultiplayer = onOpenMultiplayer,
                    )
                    WordVsPhase.PLAYING, WordVsPhase.ROUND_RESULT -> {
                        val riddle = state.currentRiddle
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.players.forEach { p ->
                                val active = p.index == state.activePlayerIndex
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) MarigoldLight else CourtyardCard,
                                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) MarigoldYellow else DarkWoodBrown.copy(alpha = 0.25f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(AppStrings.pick(lang, p.nameBn, p.nameEn), style = MaterialTheme.typography.labelSmall, color = CourtyardInkSoft, maxLines = 1)
                                        Text(formatCount(lang, p.score), style = MaterialTheme.typography.titleMedium, color = MarigoldDeep, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        StitchedDeshiCard(
                            containerColor = MarigoldLight,
                            borderColor = MarigoldYellow,
                            stitchColor = TerracottaRed.copy(alpha = 0.5f),
                            cornerRadius = 16.dp,
                            elevationDp = 2,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = AppStrings.pick(
                                        lang,
                                        "ধাঁধা ${formatCount(lang, state.currentRoundIndex + 1)}/${formatCount(lang, state.riddles.size)} • ${state.activePlayer?.nameBn ?: ""}",
                                        "Riddle ${state.currentRoundIndex + 1}/${state.riddles.size} • ${state.activePlayer?.nameEn ?: ""}",
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CourtyardInk,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = TerracottaRed, modifier = Modifier.size(18.dp))
                                    Text(formatCount(lang, state.remainingSeconds), style = MaterialTheme.typography.titleMedium, color = TerracottaRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (riddle != null) {
                            StitchedDeshiCard(
                                containerColor = CourtyardCard,
                                borderColor = MarigoldYellow,
                                stitchColor = TerracottaRed.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = riddle.category,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TerracottaRed,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = riddle.hint,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = CourtyardInk,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        if (state.phase == WordVsPhase.PLAYING) {
                            OutlinedTextField(
                                value = state.inputText,
                                onValueChange = { viewModel.updateInput(it) },
                                label = { Text(AppStrings.pick(lang, "বাংলা উত্তর লিখুন", "Type Bangla answer")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("word_vs_input"),
                            )
                            StitchedActionButton(
                                text = AppStrings.pick(lang, "উত্তর জমা দিন", "Submit Answer"),
                                onClick = { viewModel.submitAnswer() },
                                containerColor = PaddyGreen,
                                modifier = Modifier.fillMaxWidth().testTag("word_vs_submit"),
                            )
                        } else {
                            Text(
                                text = AppStrings.pick(lang, state.statusBn, state.statusEn),
                                style = MaterialTheme.typography.titleMedium,
                                color = CourtyardInk,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            StitchedActionButton(
                                text = AppStrings.pick(lang, "পরবর্তী পালা", "Next Turn"),
                                onClick = { viewModel.nextTurnOrRound() },
                                containerColor = MarigoldDeep,
                                modifier = Modifier.fillMaxWidth().testTag("word_vs_next"),
                            )
                        }
                    }
                    WordVsPhase.FINISHED -> {
                        val standings = state.sortedStandings
                        StitchedDeshiCard(
                            containerColor = CourtyardCard,
                            borderColor = PaddyGreen,
                            stitchColor = MarigoldYellow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MarigoldYellow, modifier = Modifier.size(44.dp))
                                Text(
                                    text = AppStrings.pick(lang, "বিজয়ী: ${standings.firstOrNull()?.nameBn ?: ""}!", "Winner: ${standings.firstOrNull()?.nameEn ?: ""}!"),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = CourtyardInk,
                                    fontWeight = FontWeight.Bold,
                                )
                                standings.forEachIndexed { rank, p ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (rank == 0) MarigoldLight else CourtyardCard,
                                        border = BorderStroke(1.dp, DarkWoodBrown.copy(alpha = 0.2f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text("${formatCount(lang, rank + 1)}. ${AppStrings.pick(lang, p.nameBn, p.nameEn)}", fontWeight = FontWeight.Bold, color = CourtyardInk)
                                            Text("${formatCount(lang, p.score)} pts", fontWeight = FontWeight.Bold, color = MarigoldDeep)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StitchedActionButton(
                                        text = AppStrings.pick(lang, "আবার খেলুন", "Rematch"),
                                        onClick = { viewModel.rematch() },
                                        containerColor = TerracottaRed,
                                        icon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                                    )
                                    StitchedActionButton(
                                        text = AppStrings.pick(lang, "নতুন ম্যাচ", "Setup"),
                                        onClick = { viewModel.backToSetup() },
                                        containerColor = DarkWoodBrown,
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

@Composable
private fun WordVsSetupCard(
    onStart: (Int, Int, Boolean, Int) -> Unit,
    onOpenMultiplayer: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    var players by remember { mutableIntStateOf(2) }
    var timerSec by remember { mutableIntStateOf(25) }
    var speedBonus by remember { mutableStateOf(true) }
    var wrongPenalty by remember { mutableIntStateOf(0) }

    StitchedDeshiCard(
        containerColor = CourtyardCard,
        borderColor = MarigoldYellow,
        stitchColor = TerracottaRed.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(AppStrings.pick(lang, "খেলোয়াড় সংখ্যা", "Players"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 3, 4).forEach { n ->
                    val active = players == n
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) TerracottaRed else CourtyardCard,
                        border = BorderStroke(1.3.dp, if (active) TerracottaRed else DarkWoodBrown.copy(alpha = 0.28f)),
                        onClick = { players = n },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(AppStrings.pick(lang, "${formatCount(lang, n)} জন", "$n"), color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text(AppStrings.pick(lang, "সময় (সেকেন্ড)", "Timer (sec)"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 35).forEach { t ->
                    val active = timerSec == t
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) PaddyGreen else CourtyardCard,
                        border = BorderStroke(1.3.dp, if (active) PaddyGreen else DarkWoodBrown.copy(alpha = 0.28f)),
                        onClick = { timerSec = t },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(formatCount(lang, t), color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Text(AppStrings.pick(lang, "ভুল উত্তরে কাটা নম্বর", "Wrong Penalty"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 2, 3).forEach { pen ->
                    val active = wrongPenalty == pen
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) DarkWoodBrown else CourtyardCard,
                        border = BorderStroke(1.3.dp, if (active) DarkWoodBrown else DarkWoodBrown.copy(alpha = 0.28f)),
                        onClick = { wrongPenalty = pen },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(if (pen == 0) AppStrings.pick(lang, "নেই", "Off") else "-${formatCount(lang, pen)}", color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(AppStrings.pick(lang, "স্পিড বোনাস", "Speed Bonus"), style = MaterialTheme.typography.bodyLarge, color = CourtyardInk)
                Switch(checked = speedBonus, onCheckedChange = { speedBonus = it })
            }
        }
    }

    StitchedActionButton(
        text = AppStrings.pick(lang, "শব্দ ধাঁধা VS শুরু করুন", "Start Word Riddle VS"),
        onClick = { onStart(players, timerSec, speedBonus, wrongPenalty) },
        containerColor = MarigoldDeep,
        icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White) },
        modifier = Modifier.fillMaxWidth().testTag("word_vs_start"),
    )
    StitchedActionButton(
        text = AppStrings.pick(lang, "অফলাইন মাল্টিপ্লেয়ার রুম", "Offline Multiplayer Room"),
        onClick = onOpenMultiplayer,
        containerColor = RiverBlue,
        icon = { Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) },
        modifier = Modifier.fillMaxWidth(),
    )
}
