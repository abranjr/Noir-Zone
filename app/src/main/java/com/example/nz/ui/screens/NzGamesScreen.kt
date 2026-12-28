package com.example.nz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nz.core.GameId
import com.example.nz.core.GameOptions
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzCoinPill
import com.example.nz.ui.components.NzGameEmblem
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzLiquidSegmentBar
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.theme.LocalNzPalette

/**
 * Clean iOS Games screen: 5 large cards (Ludo, Snake Ludo, Carrom, Quiz, Word Puzzle).
 * One tap on Play launches immediately with the last-used settings.
 * Options opens a draggable bottom sheet. First-time players see a short How-to guide.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NzGamesScreen(
    snap: NzSnapshot,
    onPlayGame: (GameId, GameOptions) -> Unit,
    onSaveOptions: (GameId, GameOptions) -> Unit,
    onMarkHowToSeen: (GameId) -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    var optionsGame by remember { mutableStateOf<GameId?>(null) }
    var howToGame by remember { mutableStateOf<GameId?>(null) }
    var pendingLaunch by remember { mutableStateOf<Pair<GameId, GameOptions>?>(null) }

    fun launchWithHowToCheck(game: GameId) {
        val opts = snap.gameOptions[game] ?: GameOptions()
        if (game !in snap.seenHowToGames) {
            pendingLaunch = game to opts
            howToGame = game
        } else {
            onPlayGame(game, opts)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = NzStrings.tabGames(lang),
                            style = MaterialTheme.typography.displaySmall,
                            color = p.textPrimary,
                        )
                        Text(
                            text = NzStrings.pick(
                                lang,
                                "${snap.rankPosition.labelEn} difficulty tier",
                                "${snap.rankPosition.labelBn} স্তরের কঠিনতা",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                    NzCoinPill(coins = snap.coins)
                }
            }

            items(GameId.entries, key = { it.id }) { game ->
                val accent = Color(game.accentHex)
                val gs = snap.gameStats[game]
                val opts = snap.gameOptions[game] ?: GameOptions()
                val supportsPlayers = game == GameId.LUDO || game == GameId.SNAKES || game == GameId.CARROM

                NzGlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("games_card_${game.id}"),
                    cornerRadius = 24.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NzGameEmblem(game = game, size = 60.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = NzStrings.gameTitle(lang, game),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = p.textPrimary,
                                )
                                Text(
                                    text = buildString {
                                        append(NzStrings.gameTag(lang, game))
                                        if (supportsPlayers) {
                                            append(" • ")
                                            append(if (opts.vsAi) "VS AI" else "Local")
                                            append(" ${opts.playerCount}P")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textSecondary,
                                )
                                Text(
                                    text = NzStrings.pick(
                                        lang,
                                        "${gs?.wins ?: 0} wins • ${gs?.winRatePercent ?: 0}% win rate",
                                        "${NzStrings.num(lang, gs?.wins ?: 0)} জয় • ${NzStrings.num(lang, gs?.winRatePercent ?: 0)}%",
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            IconButton(onClick = { howToGame = game }) {
                                Icon(Icons.Outlined.HelpOutline, contentDescription = "How to play", tint = p.textMuted)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NzTactileButton(
                                text = NzStrings.play(lang),
                                onClick = { launchWithHowToCheck(game) },
                                icon = Icons.Rounded.PlayArrow,
                                containerColor = accent,
                                modifier = Modifier.weight(1f).testTag("play_game_${game.id}"),
                            )
                            Surface(
                                onClick = { optionsGame = game },
                                shape = RoundedCornerShape(14.dp),
                                color = p.surfaceElevated,
                                border = BorderStroke(0.8.dp, p.glassBorder),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Tune, null, tint = p.textPrimary, modifier = Modifier.size(18.dp))
                                    Text(
                                        NzStrings.pick(lang, "Options", "অপশন"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = p.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Draggable iOS Options Bottom Sheet
    optionsGame?.let { game ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draft by remember(game) { mutableStateOf(snap.gameOptions[game] ?: GameOptions()) }
        val supportsMulti = game == GameId.LUDO || game == GameId.SNAKES || game == GameId.CARROM
        val maxP = if (game == GameId.CARROM) 2 else 4

        ModalBottomSheet(
            onDismissRequest = { optionsGame = null },
            sheetState = sheetState,
            containerColor = p.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NzGameEmblem(game = game, size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(NzStrings.gameTitle(lang, game), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                        Text(
                            NzStrings.pick(
                                lang,
                                "Rank tier: ${snap.rankPosition.labelEn} (${snap.rankDifficulty.difficulty.labelEn})",
                                "র‍্যাঙ্ক স্তর: ${snap.rankPosition.labelBn}",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                }

                if (supportsMulti) {
                    NzLiquidSegmentBar(
                        options = listOf(NzStrings.vsAi(lang), NzStrings.sameDevice(lang)),
                        selectedIndex = if (draft.vsAi) 0 else 1,
                        onSelect = { draft = draft.copy(vsAi = it == 0) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (maxP > 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(2, 3, 4).forEach { count ->
                                val active = draft.playerCount == count
                                Surface(
                                    onClick = { draft = draft.copy(playerCount = count) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) p.primarySoft else p.surfaceElevated,
                                    border = BorderStroke(1.dp, if (active) p.primary else p.glassBorder),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        "${count}P",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) p.primary else p.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (game == GameId.QUIZ) {
                            NzStrings.pick(
                                lang,
                                "Timer: ${snap.rankDifficulty.quizSecondsPerQuestion}s/question • Target: ${snap.rankDifficulty.quizTargetCorrect}/5 right to win (+1★).",
                                "সময়: ${NzStrings.num(lang, snap.rankDifficulty.quizSecondsPerQuestion)} সে./প্রশ্ন • ৫টির মধ্যে ${NzStrings.num(lang, snap.rankDifficulty.quizTargetCorrect)}টি সঠিক হলে জয় (+১★)।",
                            )
                        } else {
                            NzStrings.pick(
                                lang,
                                "Time limit: ${snap.rankDifficulty.wordSecondsLimit}s to solve the puzzle (+1★ win, -1★ timeout).",
                                "সময়সীমা: ${NzStrings.num(lang, snap.rankDifficulty.wordSecondsLimit)} সেকেন্ডের মধ্যে সমাধান করলে জয় (+১★)।",
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textSecondary,
                    )
                }

                NzTactileButton(
                    text = NzStrings.pick(lang, "Save & Play", "সংরক্ষণ ও খেলুন"),
                    onClick = {
                        onSaveOptions(game, draft)
                        optionsGame = null
                        onPlayGame(game, draft)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    // Short First-Time How-To Alert
    howToGame?.let { game ->
        val (en, bn) = howToCopy(game)
        AlertDialog(
            onDismissRequest = {
                howToGame = null
                pendingLaunch = null
            },
            containerColor = p.surface,
            title = { Text(NzStrings.gameTitle(lang, game), color = p.textPrimary) },
            text = { Text(NzStrings.pick(lang, en, bn), color = p.textSecondary) },
            confirmButton = {
                NzTactileButton(
                    text = if (pendingLaunch != null) NzStrings.pick(lang, "Got it, Play!", "বুঝেছি, খেলুন!") else NzStrings.close(lang),
                    onClick = {
                        onMarkHowToSeen(game)
                        val launch = pendingLaunch
                        howToGame = null
                        pendingLaunch = null
                        if (launch != null) onPlayGame(launch.first, launch.second)
                    },
                )
            },
            dismissButton = if (pendingLaunch != null) {
                { TextButton(onClick = { howToGame = null; pendingLaunch = null }) { Text(NzStrings.cancel(lang)) } }
            } else null,
        )
    }
}

private fun howToCopy(game: GameId): Pair<String, String> = when (game) {
    GameId.LUDO -> "Roll the die and race all 4 tokens home. Rolling a 6 lets you enter a base token manually. Safe rings protect you from captures. Win = +1★." to
        "ছক্কা চালিয়ে ৪টি গুটি ঘরে পৌঁছান। ৬ পড়লে বেস থেকে গুটি বের করতে পারবেন। সেফ ঘরে গুটি কাটা যায় না। জয় = +১★।"
    GameId.SNAKES -> "Roll to climb from 1 to exact 100. Ladders boost you up, snakes slide you down. Higher ranks add snakes equally for both sides. Win = +1★." to
        "১ থেকে ঠিক ১০০-তে পৌঁছান। মই উপরে তোলে, সাপ নিচে নামায়। উচ্চ র‍্যাঙ্কে উভয় পক্ষের জন্যই বেশি সাপ থাকে। জয় = +১★।"
    GameId.CARROM -> "Slide the striker on the baseline, then pull back and release to flick. Pocket your coins (and cover the Queen) to beat the opponent. Win = +1★." to
        "স্ট্রাইকার বসিয়ে পিছনে টেনে ছেড়ে শট নিন। নিজের সব গুটি পকেটে ফেলে জয়ী হোন। জয় = +১★।"
    GameId.QUIZ -> "Answer questions before the timer runs out. Reach the rank target to earn +1★; missing it loses 1★. Use lifelines from the Store if needed." to
        "সময় শেষ হওয়ার আগে প্রশ্নের উত্তর দিন। লক্ষ্য পূরণ করলে +১★, না পারলে -১★।"
    GameId.WORD -> "Tap scrambled letter tiles to spell the clue word before the timer ends. Use lifelines (Reveal, Hint, Shuffle, Extra Time) anytime. Win = +1★." to
        "সময় শেষ হওয়ার আগে অক্ষর সাজিয়ে সঠিক শব্দ তৈরি করুন। প্রয়োজনে হিন্ট ও অতিরিক্ত সময় ব্যবহার করুন।"
}
