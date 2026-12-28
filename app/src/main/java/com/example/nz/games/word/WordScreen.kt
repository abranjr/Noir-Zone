package com.example.nz.games.word

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.audio.SoundFeedbackManager
import com.example.nz.core.AppLang
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzLiquidSegmentBar
import com.example.nz.ui.components.NzProgressBar
import com.example.nz.ui.components.NzStarRow
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.components.NzTopBar
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordScreen(
    snapshot: NzSnapshot,
    level: Int,
    isDaily: Boolean,
    sound: SoundFeedbackManager,
    onConsumeLifeline: suspend (String) -> Boolean,
    onSpendHint: suspend () -> Boolean,
    onFinished: (won: Boolean, stars: Int, score: Int, coins: Int, xp: Int, perfect: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalNzPalette.current
    val appLang = LocalNzLang.current
    val scope = rememberCoroutineScope()
    val rCfg = snapshot.rankDifficulty
    val timeLimit = rCfg.wordSecondsLimit

    var puzzleLang by remember { mutableStateOf(appLang) }
    val puzzle = remember(puzzleLang, level, isDaily) {
        if (isDaily) WordBank.dailyPuzzle(puzzleLang) else WordBank.puzzleForLevel(puzzleLang, level)
    }
    val targetTiles = remember(puzzle) { WordBank.clusterTiles(puzzle) }

    var bank by remember(puzzle) {
        mutableStateOf(
            targetTiles.mapIndexed { idx, ch -> idx to ch }.shuffled().let { s ->
                if (s.map { it.second } == targetTiles && s.size > 1) s.reversed() else s
            },
        )
    }
    var picked by remember(puzzle) { mutableStateOf(emptyList<Pair<Int, String>>()) }
    var hintsUsed by remember(puzzle) { mutableIntStateOf(0) }
    var mistakes by remember(puzzle) { mutableIntStateOf(0) }
    var solved by remember(puzzle) { mutableStateOf(false) }
    var timedOut by remember(puzzle) { mutableStateOf(false) }
    var timeLeft by remember(puzzle) { mutableIntStateOf(timeLimit) }
    var wordHintBanner by remember(puzzle) { mutableStateOf<String?>(null) }
    var wrongFlash by remember(puzzle) { mutableStateOf(false) }
    var reported by remember(puzzle) { mutableStateOf(false) }

    // Per-match lifeline usage caps
    var revealsUsedMatch by remember(puzzle) { mutableIntStateOf(0) }
    var usedHintMatch by remember(puzzle) { mutableStateOf(false) }
    var usedShuffleMatch by remember(puzzle) { mutableStateOf(false) }
    var usedTimeMatch by remember(puzzle) { mutableStateOf(false) }

    LaunchedEffect(puzzle, solved, timedOut) {
        if (solved || timedOut) return@LaunchedEffect
        while (timeLeft > 0 && !solved && !timedOut) {
            delay(1000)
            timeLeft--
        }
        if (timeLeft == 0 && !solved) {
            timedOut = true
            sound.playWrong()
        }
    }

    LaunchedEffect(solved, timedOut) {
        if ((solved || timedOut) && !reported) {
            reported = true
            if (solved) {
                val stars = when {
                    hintsUsed == 0 && mistakes == 0 -> 3
                    hintsUsed <= 1 && mistakes <= 1 -> 2
                    else -> 1
                }
                val coins = if (isDaily) 60 else 28 + stars * 10
                sound.playVictory()
                onFinished(true, stars, stars * 100 + timeLeft * 2, coins, 45, stars == 3)
            } else {
                onFinished(false, 0, 0, 8, 15, false)
            }
        }
    }

    fun checkAnswer(nextPicked: List<Pair<Int, String>>) {
        if (nextPicked.size == targetTiles.size) {
            val attempt = nextPicked.joinToString("") { it.second }
            if (attempt == puzzle.word) {
                solved = true
            } else {
                mistakes++
                wrongFlash = true
                sound.playWrong()
            }
        } else {
            wrongFlash = false
        }
    }

    fun replay() {
        picked = emptyList()
        hintsUsed = 0
        mistakes = 0
        solved = false
        timedOut = false
        timeLeft = timeLimit
        wordHintBanner = null
        wrongFlash = false
        reported = false
        revealsUsedMatch = 0
        usedHintMatch = false
        usedShuffleMatch = false
        usedTimeMatch = false
        bank = targetTiles.mapIndexed { i, ch -> i to ch }.shuffled()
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
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            NzTopBar(
                title = if (isDaily) NzStrings.pick(appLang, "Daily Word", "ডেইলি শব্দ")
                else "${NzStrings.gameTitle(appLang, GameId.WORD)} • ${snapshot.rankPosition.labelEn}",
                coins = snapshot.coins,
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 0.dp),
            )

            NzLiquidSegmentBar(
                options = listOf("English", "বাংলা"),
                selectedIndex = if (puzzleLang == AppLang.ENGLISH) 0 else 1,
                onSelect = { puzzleLang = if (it == 0) AppLang.ENGLISH else AppLang.BANGLA },
                modifier = Modifier.fillMaxWidth(),
            )

            // Countdown timer strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        NzStrings.pick(appLang, "Solve before time runs out (+1★)", "সময় শেষের আগে সমাধান করুন (+১★)"),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textSecondary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Timer, null, tint = if (timeLeft <= 10) p.danger else p.primary, modifier = Modifier.size(16.dp))
                        Text("${timeLeft}s", style = MaterialTheme.typography.titleSmall, color = if (timeLeft <= 10) p.danger else p.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                NzProgressBar(
                    fraction = (timeLeft.toFloat() / timeLimit.coerceAtLeast(1)).coerceIn(0f, 1f),
                    color = if (timeLeft <= 10) p.danger else p.wordViolet,
                    height = 6.dp,
                )
            }

            // Clue Card
            NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(shape = RoundedCornerShape(50), color = p.wordViolet.copy(alpha = 0.16f)) {
                        Text(
                            text = NzStrings.diffLabel(appLang, puzzle.difficulty),
                            style = MaterialTheme.typography.labelMedium,
                            color = p.wordViolet,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Text(puzzle.clue, style = MaterialTheme.typography.titleLarge, color = p.textPrimary, textAlign = TextAlign.Center)
                    wordHintBanner?.let { banner ->
                        Surface(shape = RoundedCornerShape(10.dp), color = p.gold.copy(alpha = 0.18f)) {
                            Text(banner, style = MaterialTheme.typography.labelMedium, color = p.goldDeep, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }
            }

            // Answer slots
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                targetTiles.forEachIndexed { slotIdx, _ ->
                    val filled = picked.getOrNull(slotIdx)
                    val border = when {
                        solved -> p.success
                        timedOut || wrongFlash -> p.danger
                        filled != null -> p.wordViolet
                        else -> p.glassBorder
                    }
                    Surface(
                        onClick = {
                            if (solved || timedOut || filled == null) return@Surface
                            picked = picked.toMutableList().apply { removeAt(slotIdx) }
                            wrongFlash = false
                            sound.playTap()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (filled != null) p.wordViolet.copy(alpha = 0.22f) else p.surfaceElevated,
                        border = BorderStroke(1.6.dp, border),
                        modifier = Modifier.size(width = 52.dp, height = 56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(filled?.second ?: "", style = MaterialTheme.typography.titleLarge, color = p.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (wrongFlash && !solved && !timedOut) {
                Text(
                    NzStrings.pick(appLang, "Not quite! Tap a tile or undo to retry.", "মেলেনি! অক্ষর বদলে আবার চেষ্টা করুন।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.danger,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (solved || timedOut) {
                val stars = if (!solved) 0 else when {
                    hintsUsed == 0 && mistakes == 0 -> 3
                    hintsUsed <= 1 && mistakes <= 1 -> 2
                    else -> 1
                }
                NzGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = if (solved) p.success else p.danger) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            if (solved) NzStrings.winner(appLang) else NzStrings.pick(appLang, "Time's Up!", "সময় শেষ!"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (solved) p.success else p.danger,
                        )
                        if (solved) NzStarRow(stars = stars, size = 28.dp)
                        Text(puzzle.word, style = MaterialTheme.typography.headlineMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NzTactileButton(NzStrings.replay(appLang), onClick = { replay() }, modifier = Modifier.weight(1f))
                            NzTactileButton(NzStrings.back(appLang), onClick = onBack, containerColor = p.surfaceElevated, contentColor = p.textPrimary, modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Scrambled tile bank
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    bank.forEach { item ->
                        val used = picked.any { it.first == item.first }
                        Surface(
                            onClick = {
                                if (used || picked.size >= targetTiles.size) return@Surface
                                val next = picked + item
                                picked = next
                                sound.playTap()
                                checkAnswer(next)
                            },
                            enabled = !used,
                            shape = RoundedCornerShape(14.dp),
                            color = if (used) p.glassBorder.copy(alpha = 0.25f) else p.surface,
                            border = BorderStroke(1.dp, if (used) p.glassBorder else p.wordViolet.copy(alpha = 0.55f)),
                            modifier = Modifier.size(width = 52.dp, height = 56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(if (used) "" else item.second, style = MaterialTheme.typography.titleLarge, color = p.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Undo & Clear
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NzTactileButton(
                        text = NzStrings.pick(appLang, "Undo", "মুছুন"),
                        enabled = picked.isNotEmpty(),
                        onClick = { picked = picked.dropLast(1); wrongFlash = false },
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        containerColor = p.surfaceElevated,
                        contentColor = p.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    NzTactileButton(
                        text = NzStrings.pick(appLang, "Clear", "সব"),
                        enabled = picked.isNotEmpty(),
                        onClick = { picked = emptyList(); wrongFlash = false },
                        icon = Icons.Rounded.Refresh,
                        containerColor = p.surfaceElevated,
                        contentColor = p.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Real Store Lifelines (Reveal, Hint, Smart Shuffle, +20s Time)
                val cRev = snapshot.lifelineCount("word_reveal")
                val cHint = snapshot.lifelineCount("word_hint")
                val cShuf = snapshot.lifelineCount("word_shuffle")
                val cTime = snapshot.lifelineCount("word_time")

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NzTactileButton(
                        text = "Reveal ($cRev)",
                        enabled = revealsUsedMatch < 2 && picked.size < targetTiles.size && (cRev > 0 || snapshot.freeHints > 0 || snapshot.coins >= 25),
                        onClick = {
                            scope.launch {
                                val ok = if (cRev > 0) onConsumeLifeline("word_reveal") else onSpendHint()
                                if (ok) {
                                    revealsUsedMatch++
                                    hintsUsed++
                                    var matchLen = 0
                                    while (matchLen < picked.size && picked[matchLen].second == targetTiles[matchLen]) matchLen++
                                    val prefix = picked.take(matchLen)
                                    val needed = targetTiles[matchLen]
                                    val tile = bank.firstOrNull { cand -> cand.second == needed && prefix.none { it.first == cand.first } }
                                    if (tile != null) {
                                        val next = prefix + tile
                                        picked = next
                                        sound.playHint()
                                        checkAnswer(next)
                                    }
                                }
                            }
                        },
                        icon = Icons.Rounded.Lightbulb,
                        containerColor = p.wordViolet,
                        modifier = Modifier.weight(1f).testTag("word_hint_btn"),
                    )
                    NzTactileButton(
                        text = "Hint ($cHint)",
                        enabled = !usedHintMatch && cHint > 0,
                        onClick = {
                            scope.launch {
                                if (onConsumeLifeline("word_hint")) {
                                    usedHintMatch = true
                                    hintsUsed++
                                    wordHintBanner = "Starts with '${targetTiles.first()}' • Ends with '${targetTiles.last()}'"
                                    sound.playHint()
                                }
                            }
                        },
                        containerColor = p.goldDeep,
                        modifier = Modifier.weight(1f).testTag("word_clue_btn"),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NzTactileButton(
                        text = "Shuffle ($cShuf)",
                        enabled = !usedShuffleMatch && cShuf > 0,
                        onClick = {
                            scope.launch {
                                if (onConsumeLifeline("word_shuffle")) {
                                    usedShuffleMatch = true
                                    bank = bank.shuffled()
                                    sound.playTap()
                                }
                            }
                        },
                        icon = Icons.Rounded.Shuffle,
                        containerColor = p.primary,
                        modifier = Modifier.weight(1f).testTag("word_shuffle_btn"),
                    )
                    NzTactileButton(
                        text = "+20s ($cTime)",
                        enabled = !usedTimeMatch && cTime > 0,
                        onClick = {
                            scope.launch {
                                if (onConsumeLifeline("word_time")) {
                                    usedTimeMatch = true
                                    timeLeft += 20
                                    sound.playHint()
                                }
                            }
                        },
                        icon = Icons.Rounded.Timer,
                        containerColor = p.success,
                        modifier = Modifier.weight(1f).testTag("word_time_btn"),
                    )
                }
            }
        }
    }
}
