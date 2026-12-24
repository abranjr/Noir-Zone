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
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.util.BanglaUtils
import com.example.features.word.domain.WordLevel
import com.example.features.word.domain.WordStage
import com.example.features.word.domain.WordTile
import com.example.features.word.domain.WordUiState
import com.example.shared.model.GameConstants
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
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
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()

    LaunchedEffect(startInDaily, state.dailyLevel) {
        if (startInDaily && state.stage == WordStage.LEVEL_PICKER && state.dailyLevel != null) {
            viewModel.openDailyPuzzle()
        }
    }

    BackHandler {
        if (state.stage == WordStage.LEVEL_PICKER) onBack() else viewModel.backToLevels()
    }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = when {
                    state.stage == WordStage.LEVEL_PICKER -> stringResource(R.string.word_title)
                    state.isUnlimitedMode -> "আনলিমিটেড ধাঁধা"
                    state.isDailyMode -> stringResource(R.string.daily_puzzle)
                    else -> "ধাঁধা ${BanglaUtils.toBanglaDigits(state.currentLevel?.levelNumber ?: 1)}"
                },
                coins = coins,
                onBack = {
                    if (state.stage == WordStage.LEVEL_PICKER) onBack() else viewModel.backToLevels()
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
                        onOpenUnlimited = viewModel::openUnlimitedPuzzle,
                        onOpenDaily = viewModel::openDailyPuzzle,
                        onOpenLevel = { viewModel.openLevel(it, isDaily = false, isUnlimited = false) },
                    )
                    WordStage.PLAYING -> WordPlayingContent(
                        state = state,
                        onBankTileTap = viewModel::onBankTileTapped,
                        onPlacedSlotTap = viewModel::onPlacedSlotTapped,
                        onShuffle = viewModel::shuffleBank,
                        onClear = viewModel::clearUnlocked,
                        onHint = viewModel::useHint,
                        onNext = viewModel::openNextLevel,
                        onBackToLevels = viewModel::backToLevels,
                    )
                }
            }
        }
    }
}

@Composable
private fun WordLevelPickerContent(
    state: WordUiState,
    onOpenUnlimited: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenLevel: (WordLevel) -> Unit,
) {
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
                    contentDescription = stringResource(R.string.word_banner_cd),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                )
            }
        }

        // Featured Unlimited Word Puzzle Card
        item(span = { GridItemSpan(5) }) {
            RoundedDeshiCard(
                containerColor = PaddyGreen,
                borderColor = MarigoldGold,
                elevationDp = 5,
                onClick = onOpenUnlimited,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .testTag("word_unlimited_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MarigoldGold,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AllInclusive,
                                contentDescription = "আনলিমিটেড",
                                tint = CourtyardInk,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "আনলিমিটেড শব্দ ধাঁধা",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "${BanglaUtils.toBanglaDigits(state.totalPoolCount.coerceAtLeast(200))}+ বাংলা শব্দ • সমাধান: ${BanglaUtils.toBanglaDigits(state.unlimitedSolvedCount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "খেলুন", tint = Color.White)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .testTag("word_daily_puzzle_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MarigoldGold,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = CourtyardInk)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "আজকের বিশেষ ধাঁধা",
                            style = MaterialTheme.typography.titleMedium,
                            color = CourtyardInk,
                        )
                        Text(
                            text = "${BanglaUtils.formatBanglaDateToday()} • পুরস্কার ${BanglaUtils.toBanglaDigits(GameConstants.WORD_DAILY_REWARD)} কয়েন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MarigoldDeep,
                        )
                    }
                    if (state.dailyCompletedToday) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "সম্পন্ন", tint = CorrectGreen)
                    }
                }
            }
        }

        item(span = { GridItemSpan(5) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ক্লাসিক লেভেল (৫০টি)",
                    style = MaterialTheme.typography.titleLarge,
                    color = CourtyardInk,
                )
                DeshiBadge(
                    text = "সম্পন্ন ${BanglaUtils.toBanglaDigits(state.completedIds.size)}/${BanglaUtils.toBanglaDigits(state.allLevels.size)}",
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
                        text = BanglaUtils.toBanglaDigits(level.levelNumber),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (done) PaddyGreen else CourtyardInk,
                        fontWeight = FontWeight.Bold,
                    )
                    if (done) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "সম্পন্ন",
                            tint = PaddyGreen,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(14.dp),
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(5) }) {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordPlayingContent(
    state: WordUiState,
    onBankTileTap: (WordTile) -> Unit,
    onPlacedSlotTap: (Int) -> Unit,
    onShuffle: () -> Unit,
    onClear: () -> Unit,
    onHint: () -> Unit,
    onNext: () -> Unit,
    onBackToLevels: () -> Unit,
) {
    val level = state.currentLevel ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.isUnlimitedMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DeshiBadge(
                    text = "মোট সমাধান: ${BanglaUtils.toBanglaDigits(state.unlimitedSolvedCount)} • ∞",
                    containerColor = PaddyGreenLight,
                    contentColor = PaddyGreen,
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MarigoldLight,
                    border = BorderStroke(1.dp, MarigoldGold.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = "স্ট্রিক",
                            tint = AltaTerracotta,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "স্ট্রিক ${BanglaUtils.toBanglaDigits(state.unlimitedStreak)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CourtyardInk,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Clue card
        RoundedDeshiCard(
            elevationDp = 3,
            borderColor = MarigoldGold.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeshiBadge(
                    text = level.category,
                    containerColor = MarigoldLight,
                    contentColor = MarigoldDeep,
                )
                Text(
                    text = level.hint,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CourtyardInk,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "${BanglaUtils.toBanglaDigits(state.targetClusters.size)}টি অক্ষর গুছিয়ে শব্দ তৈরি করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = CourtyardInkSoft,
                )
            }
        }

        // Target answer slots (preserving grapheme clusters cleanly!)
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
                        .clickable(enabled = tile != null && !tile.isHintLocked && !state.isSolved) {
                            onPlacedSlotTap(idx)
                        }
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

        // Notice banner
        state.statusNotice?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    state.isSolved -> CorrectGreenSoft
                    state.isWrongAttempt || msg.contains("নেই") -> WrongRedSoft
                    else -> MarigoldLight
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.isSolved && state.coinsRewarded > 0) {
                        Icon(
                            Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = MarigoldDeep,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = if (state.isSolved && state.coinsRewarded > 0) {
                            "$msg (+${BanglaUtils.toBanglaDigits(state.coinsRewarded)} কয়েন)"
                        } else {
                            msg
                        },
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

        // Shuffled tile bank
        if (!state.isSolved) {
            RoundedDeshiCard(
                elevationDp = 2,
                containerColor = CourtyardCard.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                                Text(
                                    text = tile.grapheme,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CourtyardInk,
                                )
                            }
                        }
                    }
                }
            }

            // Action row: Shuffle, Clear, Hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionChipButton(
                    label = "উলোটপালোট",
                    icon = Icons.Rounded.Shuffle,
                    bg = CourtyardCard,
                    border = CourtyardBorder,
                    contentColor = CourtyardInk,
                    onClick = onShuffle,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("word_shuffle_button"),
                )
                ActionChipButton(
                    label = "মুছুন",
                    icon = Icons.Rounded.Backspace,
                    bg = CourtyardCard,
                    border = CourtyardBorder,
                    contentColor = CourtyardInkSoft,
                    onClick = onClear,
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("word_clear_button"),
                )
                ActionChipButton(
                    label = "হিন্ট (${BanglaUtils.toBanglaDigits(GameConstants.WORD_HINT_COST)})",
                    icon = Icons.Rounded.Lightbulb,
                    bg = MarigoldLight,
                    border = MarigoldGold,
                    contentColor = MarigoldDeep,
                    onClick = onHint,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("word_hint_button"),
                )
            }
        } else {
            TactileActionButton(
                text = when {
                    state.isDailyMode -> "তালিকায় ফিরুন"
                    state.isUnlimitedMode -> "পরের আনলিমিটেড ধাঁধা"
                    else -> "পরের ধাঁধা"
                },
                onClick = { if (state.isDailyMode) onBackToLevels() else onNext() },
                containerColor = PaddyGreen,
                icon = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("word_next_button"),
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
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.4.dp, border),
        shadowElevation = 2.dp,
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}
