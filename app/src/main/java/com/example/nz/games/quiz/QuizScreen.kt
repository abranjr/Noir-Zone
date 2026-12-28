package com.example.nz.games.quiz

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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.audio.SoundFeedbackManager
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzProgressBar
import com.example.nz.ui.components.NzStarRow
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.components.NzTopBar
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun QuizScreen(
    snapshot: NzSnapshot,
    level: Int,
    isDaily: Boolean,
    sound: SoundFeedbackManager,
    onConsumeLifeline: suspend (String) -> Boolean,
    onSpendHint: suspend () -> Boolean,
    onFinished: (won: Boolean, stars: Int, score: Int, coins: Int, xp: Int, correct: Int, answered: Int, perfect: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val scope = rememberCoroutineScope()
    val rCfg = snapshot.rankDifficulty
    val timerEnabled = snapshot.settings.quizTimerEnabled
    val secondsPerQ = rCfg.quizSecondsPerQuestion
    val targetCorrect = rCfg.quizTargetCorrect

    val questions = remember(level, isDaily) {
        if (isDaily) QuizBank.dailyChallengeQuestions(5) else QuizBank.questionsForLevel(level, 5)
    }

    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var hiddenIndices by remember { mutableStateOf(emptySet<Int>()) }
    var correctCount by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(secondsPerQ) }
    var finished by remember { mutableStateOf(false) }
    var reported by remember { mutableStateOf(false) }

    // Per-match lifeline usage caps (each lifeline usable at most once per match!)
    var used5050Match by remember { mutableStateOf(false) }
    var usedTimeMatch by remember { mutableStateOf(false) }
    var usedSkipMatch by remember { mutableStateOf(false) }

    val current = questions.getOrNull(index)

    LaunchedEffect(index, finished, timerEnabled) {
        if (!timerEnabled || finished || current == null) return@LaunchedEffect
        timeLeft = secondsPerQ
    }

    LaunchedEffect(index, selected, finished, timerEnabled) {
        if (!timerEnabled || finished || selected != -1 || current == null) return@LaunchedEffect
        while (timeLeft > 0 && selected == -1 && !finished) {
            delay(1000)
            timeLeft--
        }
        if (timeLeft == 0 && selected == -1) {
            selected = -2
            sound.playWrong()
        }
    }

    LaunchedEffect(finished) {
        if (finished && !reported) {
            reported = true
            val accuracy = if (questions.isEmpty()) 0 else (correctCount * 100) / questions.size
            val won = correctCount >= targetCorrect
            val perfect = correctCount == questions.size
            val stars = when {
                perfect -> 3
                won && correctCount >= targetCorrect + 1 -> 2
                won -> 1
                else -> 0
            }
            val coins = if (won) (if (isDaily) 65 else 30 + stars * 10) else 8
            val xp = if (won) 50 else 15
            if (won) sound.playVictory() else sound.playWrong()
            onFinished(won, stars, accuracy, coins, xp, correctCount, questions.size, perfect)
        }
    }

    fun resetQuiz() {
        index = 0
        selected = -1
        hiddenIndices = emptySet()
        correctCount = 0
        timeLeft = secondsPerQ
        finished = false
        reported = false
        used5050Match = false
        usedTimeMatch = false
        usedSkipMatch = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            NzTopBar(
                title = if (isDaily) NzStrings.pick(lang, "Daily Quiz", "ডেইলি কুইজ")
                else "${NzStrings.gameTitle(lang, GameId.QUIZ)} • ${snapshot.rankPosition.labelEn}",
                coins = snapshot.coins,
                onBack = onBack,
            )

            if (finished) {
                val accuracy = if (questions.isEmpty()) 0 else (correctCount * 100) / questions.size
                val won = correctCount >= targetCorrect
                val stars = when {
                    correctCount == questions.size -> 3
                    won && correctCount >= targetCorrect + 1 -> 2
                    won -> 1
                    else -> 0
                }
                NzGlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = if (won) NzStrings.winner(lang) else NzStrings.pick(lang, "Need $targetCorrect/5 to Win", "জিততে $targetCorrect/৫ সঠিক উত্তর চাই"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (won) p.success else p.danger,
                            textAlign = TextAlign.Center,
                        )
                        NzStarRow(stars = stars, size = 30.dp)
                        Text(
                            text = "${NzStrings.num(lang, correctCount)} / ${NzStrings.num(lang, questions.size)} (${NzStrings.num(lang, accuracy)}%)",
                            style = MaterialTheme.typography.displaySmall,
                            color = p.textPrimary,
                        )
                        Text(
                            text = if (won) NzStrings.pick(lang, "+1★ earned in ranked ladder!", "র‍্যাঙ্কে +১★ অর্জিত!")
                            else NzStrings.pick(lang, "Missed rank target (-1★ unless protected).", "লক্ষ্য পূরণ হয়নি (-১★)।"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NzTactileButton(NzStrings.replay(lang), onClick = { resetQuiz() }, modifier = Modifier.weight(1f))
                            NzTactileButton(NzStrings.back(lang), onClick = onBack, containerColor = p.surfaceElevated, contentColor = p.textPrimary, modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else if (current != null) {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = p.primarySoft, border = BorderStroke(0.8.dp, p.primary.copy(alpha = 0.45f))) {
                            Text(
                                text = "Target $targetCorrect/5 • Q${index + 1}/${questions.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        if (timerEnabled) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Timer, null, tint = if (timeLeft <= 4) p.danger else p.textSecondary, modifier = Modifier.size(18.dp))
                                Text("${timeLeft}s", style = MaterialTheme.typography.titleSmall, color = if (timeLeft <= 4) p.danger else p.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    NzProgressBar(fraction = (index + 1).toFloat() / questions.size, color = p.primary, height = 8.dp)
                }

                NzGlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(
                        text = NzStrings.pick(lang, current.questionEn, current.questionBn),
                        style = MaterialTheme.typography.titleLarge,
                        color = p.textPrimary,
                        modifier = Modifier.padding(20.dp),
                    )
                }

                val options = if (lang.code == "bn") current.optionsBn else current.optionsEn
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    options.forEachIndexed { idx, opt ->
                        if (idx in hiddenIndices) return@forEachIndexed
                        val answered = selected != -1
                        val isCorrect = idx == current.correctIndex
                        val isChosen = idx == selected
                        val bg = when {
                            answered && isCorrect -> p.success.copy(alpha = 0.22f)
                            answered && isChosen && !isCorrect -> p.danger.copy(alpha = 0.22f)
                            else -> p.surface
                        }
                        val border = when {
                            answered && isCorrect -> p.success
                            answered && isChosen && !isCorrect -> p.danger
                            else -> p.glassBorder
                        }
                        Surface(
                            onClick = {
                                if (answered) return@Surface
                                selected = idx
                                if (idx == current.correctIndex) {
                                    correctCount++
                                    sound.playCorrect()
                                } else {
                                    sound.playWrong()
                                }
                            },
                            enabled = !answered,
                            shape = RoundedCornerShape(18.dp),
                            color = bg,
                            border = BorderStroke(if (answered && (isCorrect || isChosen)) 1.8.dp else 1.dp, border),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("quiz_option_$idx"),
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(10.dp), color = if (answered && isCorrect) p.success else p.surfaceElevated) {
                                    Text(
                                        text = listOf("A", "B", "C", "D").getOrElse(idx) { "" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (answered && isCorrect) Color.White else p.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(opt, style = MaterialTheme.typography.bodyLarge, color = p.textPrimary, modifier = Modifier.weight(1f))
                                if (answered && isCorrect) Icon(Icons.Rounded.CheckCircle, null, tint = p.success, modifier = Modifier.size(20.dp))
                                else if (answered && isChosen && !isCorrect) Icon(Icons.Rounded.Close, null, tint = p.danger, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    if (selected == -1) {
                        val c5050 = snapshot.lifelineCount("quiz_5050")
                        val cTime = snapshot.lifelineCount("quiz_time")
                        val cSkip = snapshot.lifelineCount("quiz_skip")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NzTactileButton(
                                text = "50:50 ($c5050)",
                                enabled = !used5050Match && hiddenIndices.isEmpty() && (c5050 > 0 || snapshot.freeHints > 0 || snapshot.coins >= 25),
                                onClick = {
                                    scope.launch {
                                        val ok = if (c5050 > 0) onConsumeLifeline("quiz_5050") else onSpendHint()
                                        if (ok) {
                                            used5050Match = true
                                            hiddenIndices = (0..3).filter { it != current.correctIndex }.shuffled().take(2).toSet()
                                            sound.playHint()
                                        }
                                    }
                                },
                                icon = Icons.Rounded.Lightbulb,
                                containerColor = p.primary,
                                modifier = Modifier.weight(1f).testTag("quiz_hint_btn"),
                            )
                            NzTactileButton(
                                text = "+10s ($cTime)",
                                enabled = timerEnabled && !usedTimeMatch && cTime > 0,
                                onClick = {
                                    scope.launch {
                                        if (onConsumeLifeline("quiz_time")) {
                                            usedTimeMatch = true
                                            timeLeft += 10
                                            sound.playHint()
                                        }
                                    }
                                },
                                icon = Icons.Rounded.Timer,
                                containerColor = p.success,
                                modifier = Modifier.weight(1f).testTag("quiz_time_btn"),
                            )
                            NzTactileButton(
                                text = "Skip ($cSkip)",
                                enabled = !usedSkipMatch && cSkip > 0,
                                onClick = {
                                    scope.launch {
                                        if (onConsumeLifeline("quiz_skip")) {
                                            usedSkipMatch = true
                                            correctCount++
                                            selected = current.correctIndex
                                            sound.playCorrect()
                                        }
                                    }
                                },
                                icon = Icons.Rounded.SkipNext,
                                containerColor = p.wordViolet,
                                modifier = Modifier.weight(1f).testTag("quiz_skip_btn"),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = p.surfaceElevated,
                                border = BorderStroke(0.8.dp, p.glassBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = p.primary, modifier = Modifier.size(18.dp))
                                    Text(NzStrings.pick(lang, current.explanationEn, current.explanationBn), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                                }
                            }
                            NzTactileButton(
                                text = if (index < questions.lastIndex) NzStrings.next(lang) else NzStrings.pick(lang, "Finish Quiz", "ফলাফল দেখুন"),
                                onClick = {
                                    if (index < questions.lastIndex) {
                                        index++
                                        selected = -1
                                        hiddenIndices = emptySet()
                                    } else {
                                        finished = true
                                    }
                                },
                                containerColor = p.primary,
                                modifier = Modifier.fillMaxWidth().testTag("quiz_next_btn"),
                            )
                        }
                    }
                }
            }
        }
    }
}
