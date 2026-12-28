package com.example.nz.games.word

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.example.nz.core.AppLang
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzLiquidSegmentBar
import com.example.nz.ui.components.NzStarRow
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.components.NzTopBar
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordScreen(
    snapshot: NzSnapshot,
    level: Int,
    isDaily: Boolean,
    sound: SoundFeedbackManager,
    onSpendHint: suspend () -> Boolean,
    onFinished: (won: Boolean, stars: Int, score: Int, coins: Int, xp: Int, perfect: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalNzPalette.current
    val appLang = LocalNzLang.current
    val scope = rememberCoroutineScope()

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
    var wrongFlash by remember(puzzle) { mutableStateOf(false) }
    var reported by remember(puzzle) { mutableStateOf(false) }

    LaunchedEffect(solved) {
        if (solved && !reported) {
            reported = true
            val stars = when {
                hintsUsed == 0 && mistakes == 0 -> 3
                hintsUsed <= 1 && mistakes <= 1 -> 2
                else -> 1
            }
            val coins = if (isDaily) 60 else 28 + stars * 10
            sound.playVictory()
            onFinished(true, stars, stars * 100, coins, 45, stars == 3)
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
                title = if (isDaily) {
                    NzStrings.pick(appLang, "Daily Word", "ডেইলি শব্দ")
                } else {
                    "${NzStrings.gameTitle(appLang, GameId.WORD)} • L${NzStrings.num(appLang, level)}"
                },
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

            // Clue Card
            NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = p.wordViolet.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = NzStrings.diffLabel(appLang, puzzle.difficulty),
                            style = MaterialTheme.typography.labelMedium,
                            color = p.wordViolet,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = puzzle.clue,
                        style = MaterialTheme.typography.titleLarge,
                        color = p.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${NzStrings.num(appLang, targetTiles.size)} " +
                            NzStrings.pick(appLang, "tiles", "টি অক্ষর"),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary,
                    )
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
                        wrongFlash -> p.danger
                        filled != null -> p.wordViolet
                        else -> p.glassBorder
                    }
                    Surface(
                        onClick = {
                            if (solved || filled == null) return@Surface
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
                            Text(
                                text = filled?.second ?: "",
                                style = MaterialTheme.typography.titleLarge,
                                color = p.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (wrongFlash && !solved) {
                Text(
                    text = NzStrings.pick(appLang, "Not quite! Tap a tile or backspace to retry.", "মেলেনি! অক্ষর বদলে আবার চেষ্টা করুন।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.danger,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (solved) {
                val stars = when {
                    hintsUsed == 0 && mistakes == 0 -> 3
                    hintsUsed <= 1 && mistakes <= 1 -> 2
                    else -> 1
                }
                NzGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = p.success,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(NzStrings.winner(appLang), style = MaterialTheme.typography.headlineSmall, color = p.success)
                        NzStarRow(stars = stars, size = 28.dp)
                        Text(puzzle.word, style = MaterialTheme.typography.headlineMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NzTactileButton(
                                text = NzStrings.replay(appLang),
                                onClick = {
                                    picked = emptyList()
                                    hintsUsed = 0
                                    mistakes = 0
                                    solved = false
                                    wrongFlash = false
                                    reported = false
                                    bank = targetTiles.mapIndexed { i, ch -> i to ch }.shuffled()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            NzTactileButton(
                                text = NzStrings.back(appLang),
                                onClick = onBack,
                                containerColor = p.surfaceElevated,
                                contentColor = p.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            } else {
                // Scrambled grapheme tile bank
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
                                Text(
                                    text = if (used) "" else item.second,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = p.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Controls: Shuffle, Backspace, Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NzTactileButton(
                        text = NzStrings.pick(appLang, "Shuffle", "মিশান"),
                        onClick = {
                            bank = bank.shuffled()
                            sound.playTap()
                        },
                        icon = Icons.Rounded.Shuffle,
                        containerColor = p.surfaceElevated,
                        contentColor = p.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    NzTactileButton(
                        text = NzStrings.pick(appLang, "Undo", "মুছুন"),
                        enabled = picked.isNotEmpty(),
                        onClick = {
                            picked = picked.dropLast(1)
                            wrongFlash = false
                        },
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        containerColor = p.surfaceElevated,
                        contentColor = p.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    NzTactileButton(
                        text = NzStrings.pick(appLang, "Clear", "সব"),
                        enabled = picked.isNotEmpty(),
                        onClick = {
                            picked = emptyList()
                            wrongFlash = false
                        },
                        icon = Icons.Rounded.Refresh,
                        containerColor = p.surfaceElevated,
                        contentColor = p.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Reveal-next-letter hint
                NzTactileButton(
                    text = if (snapshot.freeHints > 0) {
                        NzStrings.pick(appLang, "Reveal Letter (${snapshot.freeHints} free)", "অক্ষর দেখুন (${NzStrings.num(appLang, snapshot.freeHints)} ফ্রি)")
                    } else {
                        NzStrings.pick(appLang, "Reveal Letter (25 coins)", "অক্ষর দেখুন (২৫ কয়েন)")
                    },
                    onClick = {
                        scope.launch {
                            if (picked.size >= targetTiles.size) return@launch
                            if (onSpendHint()) {
                                hintsUsed++
                                // Find first position where current answer doesn't match target
                                var matchLen = 0
                                while (matchLen < picked.size && picked[matchLen].second == targetTiles[matchLen]) {
                                    matchLen++
                                }
                                val prefix = picked.take(matchLen)
                                val neededChar = targetTiles[matchLen]
                                val tile = bank.firstOrNull { cand ->
                                    cand.second == neededChar && prefix.none { it.first == cand.first }
                                }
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
                    containerColor = p.goldDeep,
                    modifier = Modifier.fillMaxWidth().testTag("word_hint_btn"),
                )
            }
        }
    }
}
