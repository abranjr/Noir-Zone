package com.example.features.quiz.ui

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
import com.example.features.quiz.domain.QuizCategory
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.StitchedActionButton
import com.example.shared.ui.StitchedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenSoft
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.DarkWoodBrown
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.RiverBlue
import com.example.ui.theme.RiverBlueLight
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedSoft

@Composable
fun QuizVsScreen(
    viewModel: QuizVsViewModel,
    coins: Int,
    onBack: () -> Unit,
    onOpenMultiplayer: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    BackHandler {
        if (state.phase != QuizVsPhase.SETUP) viewModel.backToSetup() else onBack()
    }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = AppStrings.pick(lang, "কুইজ VS", "Quiz VS"),
                coins = coins,
                onBack = { if (state.phase != QuizVsPhase.SETUP) viewModel.backToSetup() else onBack() },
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
                    QuizVsPhase.SETUP -> QuizVsSetupCard(
                        onStart = { cat, players, rounds, timer, speed, penalty ->
                            viewModel.startMatch(cat, players, rounds, timer, speed, penalty)
                        },
                        onOpenMultiplayer = onOpenMultiplayer,
                    )
                    QuizVsPhase.PLAYING, QuizVsPhase.ROUND_RESULT -> {
                        val q = state.currentQuestion
                        // Live Scoreboard strip
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.players.forEach { p ->
                                val active = p.index == state.activePlayerIndex
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) RiverBlueLight else CourtyardCard,
                                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) RiverBlue else DarkWoodBrown.copy(alpha = 0.25f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(AppStrings.pick(lang, p.nameBn, p.nameEn), style = MaterialTheme.typography.labelSmall, color = CourtyardInkSoft, maxLines = 1)
                                        Text(formatCount(lang, p.score), style = MaterialTheme.typography.titleMedium, color = RiverBlue, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Round & countdown header
                        StitchedDeshiCard(
                            containerColor = MarigoldLight,
                            borderColor = MarigoldYellow,
                            stitchColor = TerracottaRed.copy(alpha = 0.45f),
                            cornerRadius = 16.dp,
                            elevationDp = 2,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = AppStrings.pick(
                                        lang,
                                        "প্রশ্ন ${formatCount(lang, state.currentRoundIndex + 1)}/${formatCount(lang, state.questions.size)} • ${state.activePlayer?.nameBn ?: ""}",
                                        "Q${state.currentRoundIndex + 1}/${state.questions.size} • ${state.activePlayer?.nameEn ?: ""}",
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

                        if (q != null) {
                            StitchedDeshiCard(
                                containerColor = CourtyardCard,
                                borderColor = RiverBlue.copy(alpha = 0.45f),
                                stitchColor = RiverBlue.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = q.question,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CourtyardInk,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(18.dp),
                                )
                            }

                            q.options.forEachIndexed { idx, opt ->
                                val revealed = state.phase == QuizVsPhase.ROUND_RESULT
                                val isCorrectOpt = idx == q.answerIndex
                                val isPicked = idx == state.selectedOption
                                val bg = when {
                                    revealed && isCorrectOpt -> CorrectGreenSoft
                                    revealed && isPicked && !isCorrectOpt -> WrongRedSoft
                                    else -> CourtyardCard
                                }
                                val border = when {
                                    revealed && isCorrectOpt -> CorrectGreen
                                    revealed && isPicked && !isCorrectOpt -> WrongRed
                                    else -> DarkWoodBrown.copy(alpha = 0.30f)
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = bg,
                                    border = BorderStroke(1.5.dp, border),
                                    enabled = state.phase == QuizVsPhase.PLAYING,
                                    onClick = { viewModel.submitAnswer(idx) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .testTag("quiz_vs_opt_$idx"),
                                ) {
                                    Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                        Text(opt, style = MaterialTheme.typography.bodyLarge, color = CourtyardInk, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }

                        if (state.phase == QuizVsPhase.ROUND_RESULT) {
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
                                containerColor = RiverBlue,
                                modifier = Modifier.fillMaxWidth().testTag("quiz_vs_next"),
                            )
                        }
                    }
                    QuizVsPhase.FINISHED -> {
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
                                            Text("${formatCount(lang, p.score)} pts", fontWeight = FontWeight.Bold, color = RiverBlue)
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
private fun QuizVsSetupCard(
    onStart: (QuizCategory, Int, Int, Int, Boolean, Int) -> Unit,
    onOpenMultiplayer: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    var category by remember { mutableStateOf(QuizCategory.BANGLADESH) }
    var players by remember { mutableIntStateOf(2) }
    var timerSec by remember { mutableIntStateOf(15) }
    var speedBonus by remember { mutableStateOf(true) }
    var wrongPenalty by remember { mutableIntStateOf(0) }

    StitchedDeshiCard(
        containerColor = CourtyardCard,
        borderColor = RiverBlue.copy(alpha = 0.45f),
        stitchColor = RiverBlue.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(AppStrings.pick(lang, "বিভাগ নির্বাচন", "Category"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuizCategory.entries.take(2).forEach { cat ->
                    SelectableChip(AppStrings.pick(lang, cat.title, cat.englishTitle), category == cat, RiverBlue, { category = cat }, Modifier.weight(1f))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuizCategory.entries.drop(2).forEach { cat ->
                    SelectableChip(AppStrings.pick(lang, cat.title, cat.englishTitle), category == cat, RiverBlue, { category = cat }, Modifier.weight(1f))
                }
            }

            Text(AppStrings.pick(lang, "খেলোয়াড় সংখ্যা", "Players"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 3, 4).forEach { n ->
                    SelectableChip(AppStrings.pick(lang, "${formatCount(lang, n)} জন", "$n"), players == n, TerracottaRed, { players = n }, Modifier.weight(1f))
                }
            }

            Text(AppStrings.pick(lang, "সময় (সেকেন্ড)", "Timer (sec)"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 20, 30).forEach { t ->
                    SelectableChip(formatCount(lang, t), timerSec == t, PaddyGreen, { timerSec = t }, Modifier.weight(1f))
                }
            }

            Text(AppStrings.pick(lang, "ভুল উত্তরে কাটা নম্বর", "Wrong Penalty"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 2, 3).forEach { pen ->
                    SelectableChip(if (pen == 0) AppStrings.pick(lang, "নেই", "Off") else "-${formatCount(lang, pen)}", wrongPenalty == pen, DarkWoodBrown, { wrongPenalty = pen }, Modifier.weight(1f))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(AppStrings.pick(lang, "স্পিড বোনাস", "Speed Bonus"), style = MaterialTheme.typography.bodyLarge, color = CourtyardInk)
                Switch(checked = speedBonus, onCheckedChange = { speedBonus = it })
            }
        }
    }

    Spacer(Modifier.size(2.dp))
    StitchedActionButton(
        text = AppStrings.pick(lang, "কুইজ VS শুরু করুন", "Start Quiz VS"),
        onClick = { onStart(category, players, 8, timerSec, speedBonus, wrongPenalty) },
        containerColor = RiverBlue,
        icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White) },
        modifier = Modifier.fillMaxWidth().testTag("quiz_vs_start"),
    )
    StitchedActionButton(
        text = AppStrings.pick(lang, "অফলাইন মাল্টিপ্লেয়ার রুম", "Offline Multiplayer Room"),
        onClick = onOpenMultiplayer,
        containerColor = TerracottaRed,
        icon = { Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SelectableChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent else CourtyardCard,
        border = BorderStroke(1.3.dp, if (selected) accent else DarkWoodBrown.copy(alpha = 0.28f)),
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else CourtyardInk, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}
