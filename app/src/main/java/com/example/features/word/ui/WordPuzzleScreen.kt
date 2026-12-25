package com.example.features.word.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.features.word.domain.WordLevel
import com.example.features.word.domain.WordStage
import com.example.features.word.domain.WordTile
import com.example.features.word.domain.WordUiState
import com.example.shared.model.GameConstants
import com.example.shared.model.GameDifficulty
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
import com.example.shared.ui.formatCount
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenSoft
import com.example.ui.theme.CourtyardBorder
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedSoft

@Composable
fun WordPuzzleScreen(
    viewModel: WordPuzzleViewModel,
    startInDaily: Boolean = false,
    onBack: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    var showRules by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showHintConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(startInDaily, state.dailyLevel) {
        if (startInDaily && state.stage == WordStage.LEVEL_PICKER && state.dailyLevel != null) {
            viewModel.openDailyPuzzle()
        }
    }

    val handleBack = {
        when {
            state.stage == WordStage.LEVEL_PICKER -> onBack()
            !state.isSolved -> showExitConfirm = true
            else -> viewModel.backToLevels()
        }
    }
    BackHandler(onBack = handleBack)

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = when {
                    state.stage == WordStage.LEVEL_PICKER -> AppStrings.wordTitle(lang)
                    state.isUnlimitedMode -> AppStrings.pick(lang, "আনলিমিটেড ধাঁধা", "Unlimited Puzzle")
                    state.isDailyMode -> AppStrings.dailyPuzzle(lang)
                    else -> "${AppStrings.pick(lang, "ধাঁধা", "Level")} ${formatCount(lang, state.currentLevel?.levelNumber ?: 1)}"
                },
                coins = coins,
                onBack = handleBack,
                trailing = {
                    Surface(
                        shape = CircleShape,
                        color = CourtyardCard,
                        border = BorderStroke(1.dp, CourtyardBorder),
                        shadowElevation = 2.dp,
                    ) {
                        IconButton(
                            onClick = { showRules = true },
                            modifier = Modifier.testTag("word_rules_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = AppStrings.rules(lang), tint = CourtyardInk, modifier = Modifier.size(21.dp))
                        }
                    }
                },
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                when (state.stage) {
                    WordStage.LEVEL_PICKER -> WordLevelPickerContent(
                        state = state,
                        onSelectDifficulty = viewModel::setDifficulty,
                        onResumeSaved = viewModel::resumeSavedPuzzle,
                        onOpenUnlimited = viewModel::openUnlimitedPuzzle,
                        onOpenDaily = viewModel::openDailyPuzzle,
                        onOpenLevel = { viewModel.openLevel(it, isDaily = false, isUnlimited = false) },
                    )
                    WordStage.PLAYING -> WordPlayingContent(
                        state = state,
                        onBankTileTap = viewModel::onBankTileTapped,
                        onPlacedSlotTap = viewModel::onPlacedSlotTapped,
                        onUndo = viewModel::undoLastTile,
                        onShuffle = viewModel::shuffleBank,
                        onClear = viewModel::clearUnlocked,
                        onRequestHint = {
                            if (state.freeWordHints > 0) viewModel.useHintConfirmed()
                            else showHintConfirm = true
                        },
                        onAcceptSuggestion = { nextDiff ->
                            viewModel.setDifficulty(nextDiff)
                            viewModel.openUnlimitedPuzzle()
                        },
                        onNext = viewModel::openNextLevel,
                        onBackToLevels = viewModel::backToLevels,
                    )
                }
            }
        }
    }

    if (showRules) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            containerColor = CourtyardCard,
            title = { Text(AppStrings.rules(lang), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (lang == AppLanguage.BANGLA) "১. এলোমেলো বাংলা অক্ষরগুলো সঠিক ক্রমে সাজিয়ে অর্থপূর্ণ শব্দ তৈরি করুন।"
                        else "1. Tap shuffled Bangla letter clusters in order to form the target word.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        if (lang == AppLanguage.BANGLA) "২. 'আন্ডু' বাটনে শেষ বসানো অক্ষরটি ফিরিয়ে নিতে পারবেন।"
                        else "2. Use Undo to take back your last placed tile, or tap any unlocked slot.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        if (lang == AppLanguage.BANGLA) "৩. হিন্ট নিলে একটি সঠিক অক্ষর স্বয়ংক্রিয়ভাবে তালাবদ্ধ হয়ে বসে যাবে।"
                        else "3. Hints lock one exact letter tile into its correct slot.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showRules = false }) {
                    Text(AppStrings.close(lang), color = PaddyGreen, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = CourtyardCard,
            title = { Text(AppStrings.exitConfirmTitle(lang), style = MaterialTheme.typography.titleLarge) },
            text = { Text(AppStrings.exitConfirmBody(lang), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        viewModel.backToLevels()
                    },
                ) {
                    Text(AppStrings.leave(lang), color = AltaTerracotta, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text(AppStrings.stay(lang), color = PaddyGreen, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showHintConfirm) {
        AlertDialog(
            onDismissRequest = { showHintConfirm = false },
            containerColor = CourtyardCard,
            title = { Text(AppStrings.pick(lang, "হিন্ট ব্যবহার করবেন?", "Use Letter Hint?"), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    AppStrings.pick(
                        lang,
                        "একটি সঠিক অক্ষর বসানোর জন্য ${formatCount(lang, GameConstants.WORD_HINT_COST)} কয়েন খরচ হবে।",
                        "This will deduct ${GameConstants.WORD_HINT_COST} coins to lock one correct letter.",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showHintConfirm = false
                        viewModel.useHintConfirmed()
                    },
                ) {
                    Text(AppStrings.confirm(lang), color = PaddyGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHintConfirm = false }) {
                    Text(AppStrings.cancel(lang))
                }
            },
        )
    }
}

@Composable
private fun WordLevelPickerContent(
    state: WordUiState,
    onSelectDifficulty: (GameDifficulty) -> Unit,
    onResumeSaved: () -> Unit,
    onOpenUnlimited: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenLevel: (WordLevel) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_word_card) else null

    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item(span = { GridItemSpan(5) }) {
            RoundedDeshiCard(elevationDp = 4, modifier = Modifier.padding(bottom = 4.dp)) {
                AsyncImage(
                    model = R.drawable.img_word_card,
                    contentDescription = AppStrings.wordTitle(lang),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                )
            }
        }

        if (state.hasSavedPuzzle) {
            item(span = { GridItemSpan(5) }) {
                RoundedDeshiCard(
                    containerColor = MarigoldLight,
                    borderColor = MarigoldGold,
                    onClick = onResumeSaved,
                    modifier = Modifier.fillMaxWidth().testTag("word_resume_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MarigoldDeep)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = AppStrings.pick(lang, "অসমাপ্ত ধাঁধাটি চালু করুন", "Resume unfinished puzzle"),
                            style = MaterialTheme.typography.titleSmall,
                            color = CourtyardInk,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(5) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GameDifficulty.entries.forEach { diff ->
                    val selected = state.difficulty == diff
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) PaddyGreen else CourtyardCard,
                        border = BorderStroke(1.5.dp, if (selected) PaddyGreen else CourtyardBorder),
                        onClick = { onSelectDifficulty(diff) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("word_diff_${diff.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = if (lang == AppLanguage.BANGLA) diff.bnLabel else diff.enLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else CourtyardInk,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "+${formatCount(lang, diff.wordCoinsPerLevel)} ${AppStrings.coinsLabel(lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White.copy(alpha = 0.85f) else CourtyardInkSoft,
                            )
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(5) }) {
            RoundedDeshiCard(
                containerColor = PaddyGreen,
                borderColor = MarigoldGold,
                elevationDp = 5,
                onClick = onOpenUnlimited,
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp).testTag("word_unlimited_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(shape = RoundedCornerShape(16.dp), color = MarigoldGold, modifier = Modifier.size(52.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = CourtyardInk, modifier = Modifier.size(28.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(AppStrings.pick(lang, "আনলিমিটেড শব্দ ধাঁধা", "Unlimited Word Puzzle"), style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            text = AppStrings.pick(
                                lang,
                                "${formatCount(lang, state.totalPoolCount.coerceAtLeast(200))}+ বাংলা শব্দ • সমাধান: ${formatCount(lang, state.unlimitedSolvedCount)}",
                                "${state.totalPoolCount.coerceAtLeast(200)}+ Bangla words • Solved: ${state.unlimitedSolvedCount}",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f),
                        )
                    }
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(5) }) {
            RoundedDeshiCard(
                containerColor = MarigoldLight,
                borderColor = MarigoldGold,
                onClick = onOpenDaily,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp).testTag("word_daily_puzzle_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MarigoldGold, modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = CourtyardInk)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(AppStrings.pick(lang, "আজকের বিশেষ ধাঁধা", "Daily Special Puzzle"), style = MaterialTheme.typography.titleMedium, color = CourtyardInk)
                        Text(
                            text = "${BanglaUtils.formatDateToday(lang == AppLanguage.BANGLA)} • +${formatCount(lang, GameConstants.WORD_DAILY_REWARD)} ${AppStrings.coinsLabel(lang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MarigoldDeep,
                        )
                    }
                    if (state.dailyCompletedToday) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = AppStrings.completed(lang), tint = CorrectGreen)
                    }
                }
            }
        }

        item(span = { GridItemSpan(5) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(AppStrings.pick(lang, "ক্লাসিক লেভেল (৫০টি)", "Classic Levels (50)"), style = MaterialTheme.typography.titleMedium, color = CourtyardInk)
                DeshiBadge(
                    text = "${formatCount(lang, state.completedIds.size)}/${formatCount(lang, state.allLevels.size)}",
                    containerColor = PaddyGreenLight,
                    contentColor = PaddyGreen,
                )
            }
        }

        items(state.allLevels, key = { it.id }) { level ->
            val done = level.id in state.completedIds
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (done) PaddyGreenLight else CourtyardCard,
                border = BorderStroke(1.5.dp, if (done) PaddyGreen else CourtyardBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenLevel(level) }
                    .testTag("word_level_${level.levelNumber}"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = formatCount(lang, level.levelNumber),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (done) PaddyGreen else CourtyardInk,
                        fontWeight = FontWeight.Bold,
                    )
                    if (done) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = AppStrings.completed(lang),
                            tint = PaddyGreen,
                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp),
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(5) }) { Spacer(Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordPlayingContent(
    state: WordUiState,
    onBankTileTap: (WordTile) -> Unit,
    onPlacedSlotTap: (Int) -> Unit,
    onUndo: () -> Unit,
    onShuffle: () -> Unit,
    onClear: () -> Unit,
    onRequestHint: () -> Unit,
    onAcceptSuggestion: (GameDifficulty) -> Unit,
    onNext: () -> Unit,
    onBackToLevels: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val level = state.currentLevel ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.isUnlimitedMode) {
                DeshiBadge(
                    text = "${AppStrings.pick(lang, "সমাধান", "Solved")} ${formatCount(lang, state.unlimitedSolvedCount)} • ∞",
                    containerColor = PaddyGreenLight,
                    contentColor = PaddyGreen,
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MarigoldLight,
                    border = BorderStroke(1.dp, MarigoldGold.copy(alpha = 0.6f)),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AltaTerracotta, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(formatCount(lang, state.unlimitedStreak), style = MaterialTheme.typography.labelSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (state.timerEnabled) {
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(50), color = CourtyardCard, border = BorderStroke(1.dp, CourtyardBorder)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = CourtyardInkSoft, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${formatCount(lang, state.elapsedSeconds)}${AppStrings.pick(lang, " সে.", "s")}", style = MaterialTheme.typography.labelSmall, color = CourtyardInk)
                    }
                }
            }
        }

        RoundedDeshiCard(elevationDp = 3, borderColor = MarigoldGold.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeshiBadge(
                    text = "${level.category} • ${if (lang == AppLanguage.BANGLA) state.difficulty.bnLabel else state.difficulty.enLabel}",
                    containerColor = MarigoldLight,
                    contentColor = MarigoldDeep,
                )
                Text(level.hint, style = MaterialTheme.typography.headlineMedium, color = CourtyardInk, textAlign = TextAlign.Center)
                Text(
                    text = AppStrings.pick(
                        lang,
                        "${formatCount(lang, state.targetClusters.size)}টি অক্ষর গুছিয়ে শব্দ তৈরি করুন",
                        "Arrange ${state.targetClusters.size} Bangla letters to solve",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = CourtyardInkSoft,
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.placedTiles.forEachIndexed { idx, tile ->
                val bg = when {
                    state.isSolved -> CorrectGreenSoft
                    state.isWrongAttempt -> WrongRedSoft
                    tile?.isHintLocked == true -> MarigoldLight
                    tile != null -> CourtyardCard
                    else -> CourtyardCard.copy(alpha = 0.65f)
                }
                val border = when {
                    state.isSolved -> CorrectGreen
                    state.isWrongAttempt -> WrongRed
                    tile?.isHintLocked == true -> MarigoldGold
                    tile != null -> AltaTerracotta
                    else -> CourtyardBorder
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    border = BorderStroke(2.dp, border),
                    shadowElevation = if (tile != null) 3.dp else 0.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = tile != null && !tile.isHintLocked && !state.isSolved) { onPlacedSlotTap(idx) }
                        .testTag("word_slot_$idx"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tile?.grapheme ?: "",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                state.isSolved -> CorrectGreen
                                state.isWrongAttempt -> WrongRed
                                else -> CourtyardInk
                            },
                        )
                    }
                }
            }
        }

        state.statusNotice?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    state.isSolved -> CorrectGreenSoft
                    state.isWrongAttempt || msg.contains("নেই") -> WrongRedSoft
                    else -> MarigoldLight
                },
            ) {
                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (state.isSolved && state.coinsRewarded > 0) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = MarigoldDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = if (state.isSolved && state.coinsRewarded > 0) "$msg (+${formatCount(lang, state.coinsRewarded)})" else msg,
                        style = MaterialTheme.typography.titleSmall,
                        color = when {
                            state.isSolved -> CorrectGreen
                            state.isWrongAttempt || msg.contains("নেই") -> WrongRed
                            else -> CourtyardInk
                        },
                    )
                }
            }
        }

        if (!state.isSolved) {
            RoundedDeshiCard(elevationDp = 2, containerColor = CourtyardCard.copy(alpha = 0.85f), modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    state.bankTiles.forEach { tile ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MarigoldLight,
                            border = BorderStroke(2.dp, MarigoldGold),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onBankTileTap(tile) }
                                .testTag("word_bank_tile_${tile.tileId}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(tile.grapheme, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = CourtyardInk)
                            }
                        }
                    }
                }
            }

            // Action row: Undo, Shuffle, Clear, Hint
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionChipButton(
                    label = AppStrings.pick(lang, "আন্ডু", "Undo"),
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    bg = CourtyardCard,
                    border = CourtyardBorder,
                    contentColor = CourtyardInk,
                    onClick = onUndo,
                    modifier = Modifier.weight(0.95f).testTag("word_undo_button"),
                )
                ActionChipButton(
                    label = AppStrings.pick(lang, "উলোট", "Mix"),
                    icon = Icons.Rounded.Shuffle,
                    bg = CourtyardCard,
                    border = CourtyardBorder,
                    contentColor = CourtyardInk,
                    onClick = onShuffle,
                    modifier = Modifier.weight(0.95f).testTag("word_shuffle_button"),
                )
                ActionChipButton(
                    label = AppStrings.pick(lang, "মুছুন", "Clear"),
                    icon = Icons.Rounded.Backspace,
                    bg = CourtyardCard,
                    border = CourtyardBorder,
                    contentColor = CourtyardInkSoft,
                    onClick = onClear,
                    modifier = Modifier.weight(0.9f).testTag("word_clear_button"),
                )
                ActionChipButton(
                    label = if (state.freeWordHints > 0) AppStrings.pick(lang, "ফ্রি (${formatCount(lang, state.freeWordHints)})", "Free ${state.freeWordHints}")
                    else "${formatCount(lang, GameConstants.WORD_HINT_COST)}",
                    icon = Icons.Rounded.Lightbulb,
                    bg = MarigoldLight,
                    border = MarigoldGold,
                    contentColor = MarigoldDeep,
                    onClick = onRequestHint,
                    modifier = Modifier.weight(1f).testTag("word_hint_button"),
                )
            }
        } else {
            state.suggestedDifficulty?.let { nextDiff ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaddyGreenLight,
                    border = BorderStroke(1.dp, PaddyGreen.copy(alpha = 0.5f)),
                    onClick = { onAcceptSuggestion(nextDiff) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = AppStrings.pick(
                            lang,
                            "চমৎকার স্ট্রিক! '${nextDiff.bnLabel}' মাত্রায় খেলতে ট্যাপ করুন",
                            "Nice streak! Tap to try '${nextDiff.enLabel}' words",
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = PaddyGreen,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
            TactileActionButton(
                text = when {
                    state.isDailyMode -> AppStrings.pick(lang, "তালিকায় ফিরুন", "Back to Levels")
                    state.isUnlimitedMode -> AppStrings.pick(lang, "পরের আনলিমিটেড ধাঁধা", "Next Unlimited Word")
                    else -> AppStrings.pick(lang, "পরের ধাঁধা", "Next Level")
                },
                onClick = { if (state.isDailyMode) onBackToLevels() else onNext() },
                containerColor = PaddyGreen,
                icon = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().testTag("word_next_button"),
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ActionChipButton(
    label: String,
    icon: ImageVector,
    bg: Color,
    border: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.4.dp, border),
        shadowElevation = 2.dp,
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = contentColor, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
