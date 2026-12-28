package com.example.nz.games.quiz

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
    onSpendHint: suspend () -> Boolean,
    onFinished: (won: Boolean, stars: Int, score: Int, coins: Int, xp: Int, correct: Int, answered: Int, perfect: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val scope = rememberCoroutineScope()
    val timerEnabled = snapshot.settings.quizTimerEnabled

    val questions = remember(level, isDaily) {
        if (isDaily) QuizBank.dailyChallengeQuestions(5) else QuizBank.questionsForLevel(level, 5)
    }

    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var hiddenIndices by remember { mutableStateOf(emptySet<Int>()) }
    var correctCount by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(15) }
    var finished by remember { mutableStateOf(false) }
    var reported by remember { mutableStateOf(false) }

    val current = questions.getOrNull(index)

    // Optional 15s countdown timer
    LaunchedEffect(index, selected, finished, timerEnabled) {
        if (!timerEnabled || finished || selected != -1 || current == null) return@LaunchedEffect
        timeLeft = 15
        while (timeLeft > 0 && selected == -1 && !finished) {
            delay(1000)
            timeLeft--
        }
        if (timeLeft == 0 && selected == -1) {
            selected = -2 // timeout sentinel
            sound.playWrong()
        }
    }

    // Report result once when finished
    LaunchedEffect(finished) {
        if (finished && !reported) {
            reported = true
            val accuracy = if (questions.isEmpty()) 0 else (correctCount * 100) / questions.size
            // Strict requirement: >=80% required to pass a Quiz level & unlock next
            val won = accuracy >= 80
            val perfect = correctCount == questions.size
            val stars = when {
                perfect -> 3
                accuracy >= 90 -> 2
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
        timeLeft = 15
        finished = false
        reported = false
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
                title = if (isDaily) {
                    NzStrings.pick(lang, "Daily Quiz", "ডেইলি কুইজ")
                } else {
                    "${NzStrings.gameTitle(lang, GameId.QUIZ)} • L${NzStrings.num(lang, level)}"
                },
                coins = snapshot.coins,
                onBack = onBack,
            )

            if (finished) {
                val accuracy = if (questions.isEmpty()) 0 else (correctCount * 100) / questions.size
                val won = accuracy >= 80
                val stars = when {
                    correctCount == questions.size -> 3
                    accuracy >= 90 -> 2
                    won -> 1
                    else -> 0
                }
                NzGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = if (won) NzStrings.winner(lang) else NzStrings.pick(lang, "Need 80% to Pass", "পাস করতে ৮০% প্রয়োজন"),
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
                            text = if (won) {
                                NzStrings.pick(lang, "Level cleared! Next stage unlocked.", "লেভেল সম্পন্ন! পরবর্তী ধাপ আনলক হয়েছে।")
                            } else {
                                NzStrings.pick(lang, "Review the explanations and try again.", "ব্যাখ্যাগুলো দেখে আবার চেষ্টা করুন।")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NzTactileButton(
                                text = NzStrings.replay(lang),
                                onClick = { resetQuiz() },
                                modifier = Modifier.weight(1f),
                            )
                            NzTactileButton(
                                text = NzStrings.back(lang),
                                onClick = onBack,
                                containerColor = p.surfaceElevated,
                                contentColor = p.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            } else if (current != null) {
                // Progress + Timer strip
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = p.quizCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, p.quizCyan.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "${NzStrings.pick(lang, current.categoryEn, current.categoryBn)} • ${NzStrings.num(lang, index + 1)}/${NzStrings.num(lang, questions.size)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.quizCyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        if (timerEnabled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = if (timeLeft <= 5) p.danger else p.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    "${NzStrings.num(lang, timeLeft)}s",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (timeLeft <= 5) p.danger else p.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    NzProgressBar(
                        fraction = (index + 1).toFloat() / questions.size,
                        color = p.quizCyan,
                        height = 8.dp,
                    )
                }

                // Question Card
                NzGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = NzStrings.pick(lang, current.questionEn, current.questionBn),
                        style = MaterialTheme.typography.titleLarge,
                        color = p.textPrimary,
                        modifier = Modifier.padding(20.dp),
                    )
                }

                // Answer Options
                val options = NzStrings.pick(lang, "en", "bn").let {
                    if (it == "bn") current.optionsBn else current.optionsEn
                }
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("quiz_option_$idx"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (answered && isCorrect) p.success else p.surfaceElevated,
                                ) {
                                    Text(
                                        text = listOf("A", "B", "C", "D").getOrElse(idx) { "" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (answered && isCorrect) Color.White else p.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = p.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (answered && isCorrect) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = p.success, modifier = Modifier.size(20.dp))
                                } else if (answered && isChosen && !isCorrect) {
                                    Icon(Icons.Rounded.Close, null, tint = p.danger, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                // Explanation + Next OR 50:50 Hint
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    if (selected == -1) {
                        val canHint = hiddenIndices.isEmpty()
                        NzTactileButton(
                            text = if (snapshot.freeHints > 0) {
                                NzStrings.pick(lang, "50:50 Hint (${snapshot.freeHints} free)", "৫০:৫০ হিন্ট (${NzStrings.num(lang, snapshot.freeHints)} ফ্রি)")
                            } else {
                                NzStrings.pick(lang, "50:50 Hint (25 coins)", "৫০:৫০ হিন্ট (২৫ কয়েন)")
                            },
                            enabled = canHint,
                            onClick = {
                                scope.launch {
                                    if (onSpendHint()) {
                                        val wrong = (0..3).filter { it != current.correctIndex }.shuffled().take(2).toSet()
                                        hiddenIndices = wrong
                                        sound.playHint()
                                    }
                                }
                            },
                            icon = Icons.Rounded.Lightbulb,
                            containerColor = p.goldDeep,
                            modifier = Modifier.fillMaxWidth().testTag("quiz_hint_btn"),
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = p.surfaceElevated,
                                border = BorderStroke(1.dp, p.glassBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = p.quizCyan, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = NzStrings.pick(lang, current.explanationEn, current.explanationBn),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textSecondary,
                                    )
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
                                containerColor = p.quizCyan,
                                modifier = Modifier.fillMaxWidth().testTag("quiz_next_btn"),
                            )
                        }
                    }
                }
            }
        }
    }
}
