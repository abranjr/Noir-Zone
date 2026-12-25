package com.example.features.quiz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.features.quiz.domain.QuizCategory
import com.example.features.quiz.domain.QuizLevelDef
import com.example.features.quiz.domain.QuizLevels
import com.example.features.quiz.domain.QuizStage
import com.example.features.quiz.domain.QuizUiState
import com.example.shared.model.GameConstants
import com.example.shared.model.GameDifficulty
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
import com.example.shared.ui.formatCount
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.AltaTerracottaLight
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenSoft
import com.example.ui.theme.CourtyardBorder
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
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedSoft

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onBack: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    var showRulesDialog by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var pendingHintConfirm by remember { mutableStateOf<String?>(null) }

    val handleBack = {
        when (state.stage) {
            QuizStage.CATEGORY_PICKER -> onBack()
            QuizStage.PLAYING -> showExitConfirm = true
            QuizStage.SUMMARY -> viewModel.backToCategories()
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
                    state.stage == QuizStage.CATEGORY_PICKER -> AppStrings.quizTitle(lang)
                    state.stage == QuizStage.SUMMARY -> AppStrings.pick(lang, "ফলাফল", "Results")
                    state.activeLevelNumber != null -> AppStrings.pick(
                        lang,
                        "লেভেল ${formatCount(lang, state.activeLevelNumber!!)}",
                        "Level ${state.activeLevelNumber}",
                    )
                    state.isUnlimitedMode -> {
                        val cTitle = state.selectedCategory?.let {
                            if (lang == AppLanguage.BANGLA) it.title else it.englishTitle
                        }
                        if (cTitle != null) "$cTitle • ∞" else AppStrings.pick(lang, "আনলিমিটেড কুইজ", "Unlimited Quiz")
                    }
                    else -> state.selectedCategory?.let {
                        if (lang == AppLanguage.BANGLA) it.title else it.englishTitle
                    } ?: AppStrings.quizTitle(lang)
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
                            onClick = { showRulesDialog = true },
                            modifier = Modifier.testTag("quiz_rules_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = AppStrings.rules(lang),
                                tint = CourtyardInk,
                                modifier = Modifier.size(21.dp),
                            )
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
                    QuizStage.CATEGORY_PICKER -> QuizCategoryContent(
                        state = state,
                        onSelectDifficulty = viewModel::setDifficulty,
                        onResumeSaved = viewModel::resumeSavedRound,
                        onStartLevel = viewModel::startLevel,
                        onStartUnlimitedMix = { viewModel.startUnlimited(null) },
                        onStartUnlimitedCategory = { viewModel.startUnlimited(it) },
                        onPickCategory = viewModel::startCategory,
                    )
                    QuizStage.PLAYING -> QuizPlayingContent(
                        state = state,
                        onSelectOption = viewModel::selectOption,
                        onRequestFiftyFifty = {
                            if (state.freeQuizHints > 0) viewModel.useFiftyFiftyConfirmed()
                            else pendingHintConfirm = "5050"
                        },
                        onRequestClue = { pendingHintConfirm = "clue" },
                        onNext = viewModel::nextQuestion,
                        onEndUnlimited = viewModel::endUnlimitedAndShowSummary,
                    )
                    QuizStage.SUMMARY -> QuizSummaryContent(
                        state = state,
                        onAcceptSuggestion = { nextDiff ->
                            viewModel.setDifficulty(nextDiff)
                            viewModel.backToCategories()
                        },
                        onReplay = {
                            val lvl = state.activeLevelNumber?.let { n -> QuizLevels.all.firstOrNull { it.levelNumber == n } }
                            when {
                                lvl != null -> viewModel.startLevel(lvl)
                                state.isUnlimitedMode -> viewModel.startUnlimited(state.selectedCategory)
                                else -> viewModel.startCategory(state.selectedCategory ?: QuizCategory.BANGLADESH)
                            }
                        },
                        onPickAnother = viewModel::backToCategories,
                    )
                }
            }
        }
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            containerColor = CourtyardCard,
            title = { Text(AppStrings.rules(lang), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (lang == AppLanguage.BANGLA) "১. সহজ, মাঝারি ও কঠিন — প্রতিটিতে আলাদা পুরস্কার পান।"
                        else "1. Choose Easy, Medium, or Hard for scaled coin rewards.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        if (lang == AppLanguage.BANGLA) "২. ৫০:৫০ হিন্ট দুটি ভুল উত্তর বাদ দেয়; ক্লু হিন্ট আপনাকে বুদ্ধিদীপ্ত ইঙ্গিত দেয়।"
                        else "2. 50:50 removes two wrong options; Clue Hint gives a helpful hint.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        if (lang == AppLanguage.BANGLA) "৩. কুইজ লেভেলগুলো একের পর এক সম্পন্ন করে বোনাস কয়েন জিতুন।"
                        else "3. Clear progressive Quiz Levels in order to unlock bonus rewards.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showRulesDialog = false }) {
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
                        viewModel.backToCategories()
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

    pendingHintConfirm?.let { kind ->
        val cost = if (kind == "5050") GameConstants.QUIZ_FIFTY_FIFTY_COST else GameConstants.QUIZ_CLUE_COST
        AlertDialog(
            onDismissRequest = { pendingHintConfirm = null },
            containerColor = CourtyardCard,
            title = {
                Text(
                    if (kind == "5050") AppStrings.pick(lang, "৫০:৫০ হিন্ট নেবেন?", "Use 50:50 Hint?")
                    else AppStrings.pick(lang, "ক্লু হিন্ট নেবেন?", "Use Clue Hint?"),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    AppStrings.pick(
                        lang,
                        "এটির জন্য আপনার ${formatCount(lang, cost)} কয়েন খরচ হবে।",
                        "This will deduct $cost coins from your wallet.",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingHintConfirm = null
                        if (kind == "5050") viewModel.useFiftyFiftyConfirmed()
                        else viewModel.useClueHintConfirmed()
                    },
                ) {
                    Text(AppStrings.confirm(lang), color = JamunaTeal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingHintConfirm = null }) {
                    Text(AppStrings.cancel(lang))
                }
            },
        )
    }
}

@Composable
private fun QuizCategoryContent(
    state: QuizUiState,
    onSelectDifficulty: (GameDifficulty) -> Unit,
    onResumeSaved: () -> Unit,
    onStartLevel: (QuizLevelDef) -> Unit,
    onStartUnlimitedMix: () -> Unit,
    onStartUnlimitedCategory: (QuizCategory) -> Unit,
    onPickCategory: (QuizCategory) -> Unit,
) {
    val lang = LocalAppLanguage.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_quiz_card) else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundedDeshiCard(elevationDp = 4) {
            AsyncImage(
                model = R.drawable.img_quiz_card,
                contentDescription = AppStrings.quizTitle(lang),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
        }

        state.loadError?.let { err ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WrongRedSoft,
                border = BorderStroke(1.dp, WrongRed),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(err, color = WrongRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        if (state.hasSavedRound) {
            RoundedDeshiCard(
                containerColor = MarigoldLight,
                borderColor = MarigoldGold,
                onClick = onResumeSaved,
                modifier = Modifier.fillMaxWidth().testTag("quiz_resume_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MarigoldDeep)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = AppStrings.pick(lang, "অসমাপ্ত কুইজ রাউন্ড চালু করুন", "Resume unfinished Quiz round"),
                        style = MaterialTheme.typography.titleSmall,
                        color = CourtyardInk,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Difficulty Tier selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = AppStrings.pick(lang, "কঠিন্যের মাত্রা", "Difficulty Level"),
                style = MaterialTheme.typography.titleMedium,
                color = CourtyardInk,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GameDifficulty.entries.forEach { diff ->
                    val selected = state.difficulty == diff
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) JamunaTeal else CourtyardCard,
                        border = BorderStroke(1.5.dp, if (selected) JamunaTeal else CourtyardBorder),
                        onClick = { onSelectDifficulty(diff) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quiz_diff_${diff.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp),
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
                                text = "+${formatCount(lang, diff.quizCoinsPerCorrect)}/${AppStrings.pick(lang, "প্রশ্ন", "Q")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White.copy(alpha = 0.85f) else CourtyardInkSoft,
                            )
                        }
                    }
                }
            }
        }

        // Featured Unlimited Endless Quiz Card
        RoundedDeshiCard(
            containerColor = JamunaTeal,
            borderColor = MarigoldGold,
            elevationDp = 5,
            onClick = onStartUnlimitedMix,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quiz_unlimited_mix_card"),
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
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = CourtyardInk, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.pick(lang, "আনলিমিটেড কুইজ", "Unlimited Quiz"),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                    Text(
                        text = if (state.bestUnlimitedStreak > 0) {
                            AppStrings.pick(
                                lang,
                                "সেরা স্ট্রিক ${formatCount(lang, state.bestUnlimitedStreak)} • +${formatCount(lang, state.difficulty.quizCoinsPerCorrect)} কয়েন/সঠিক",
                                "Best streak ${state.bestUnlimitedStreak} • +${state.difficulty.quizCoinsPerCorrect} coins/correct",
                            )
                        } else {
                            AppStrings.pick(
                                lang,
                                "অফুরন্ত প্রশ্ন • +${formatCount(lang, state.difficulty.quizCoinsPerCorrect)} কয়েন/সঠিক",
                                "Endless questions • +${state.difficulty.quizCoinsPerCorrect} coins/correct",
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = AppStrings.playNow(lang), tint = Color.White)
                    }
                }
            }
        }

        // Progressive Quiz Levels strip (10 levels)
        Text(
            text = AppStrings.pick(lang, "লেভেল চ্যালেঞ্জ (১–১০)", "Progressive Levels (1–10)"),
            style = MaterialTheme.typography.titleMedium,
            color = CourtyardInk,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuizLevels.all.forEach { lvl ->
                val done = lvl.levelNumber in state.completedLevels
                val unlocked = lvl.levelNumber == 1 || (lvl.levelNumber - 1) in state.completedLevels || done
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        done -> CorrectGreenSoft
                        unlocked -> CourtyardCard
                        else -> CourtyardBorder.copy(alpha = 0.35f)
                    },
                    border = BorderStroke(
                        1.5.dp,
                        when {
                            done -> CorrectGreen
                            unlocked -> JamunaTeal.copy(alpha = 0.55f)
                            else -> CourtyardBorder
                        },
                    ),
                    onClick = { if (unlocked) onStartLevel(lvl) },
                    enabled = unlocked,
                    modifier = Modifier
                        .width(102.dp)
                        .testTag("quiz_level_${lvl.levelNumber}"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${AppStrings.pick(lang, "লেভেল", "Lv")} ${formatCount(lang, lvl.levelNumber)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (unlocked) CourtyardInk else CourtyardInkSoft,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(3.dp))
                            if (done) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectGreen, modifier = Modifier.size(14.dp))
                            } else if (!unlocked) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = CourtyardInkSoft, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = "+${formatCount(lang, lvl.coinReward)} ${AppStrings.coinsLabel(lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MarigoldDeep,
                        )
                    }
                }
            }
        }

        Text(
            text = AppStrings.pick(lang, "বিভাগ অনুযায়ী খেলুন", "Play by Category"),
            style = MaterialTheme.typography.titleMedium,
            color = CourtyardInk,
        )

        QuizCategory.entries.forEach { cat ->
            val (accent, softBg, icon) = categoryTheme(cat)
            val best = state.bestScores[cat] ?: 0
            RoundedDeshiCard(
                containerColor = CourtyardCard,
                borderColor = accent.copy(alpha = 0.35f),
                onClick = { onPickCategory(cat) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_cat_${cat.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = softBg,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(25.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLanguage.BANGLA) cat.title else cat.englishTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = CourtyardInk,
                            )
                            Text(
                                text = if (lang == AppLanguage.BANGLA) cat.subtitle else cat.englishSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = CourtyardInkSoft,
                            )
                        }
                        if (best > 0) {
                            DeshiBadge(
                                text = "${AppStrings.pick(lang, "সেরা", "Best")} ${formatCount(lang, best)}",
                                containerColor = softBg,
                                contentColor = accent,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = softBg,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            onClick = { onPickCategory(cat) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("quiz_classic_${cat.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = AppStrings.pick(
                                        lang,
                                        "${formatCount(lang, state.configuredQuestionCount)} প্রশ্ন রাউন্ড",
                                        "${state.configuredQuestionCount}-Q Round",
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent,
                            onClick = { onStartUnlimitedCategory(cat) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("quiz_unlimited_${cat.name.lowercase()}"),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(AppStrings.unlimited(lang), style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun QuizPlayingContent(
    state: QuizUiState,
    onSelectOption: (Int) -> Unit,
    onRequestFiftyFifty: () -> Unit,
    onRequestClue: () -> Unit,
    onNext: () -> Unit,
    onEndUnlimited: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val question = state.currentQuestion ?: return
    val timerFraction by animateFloatAsState(
        targetValue = state.remainingSeconds / QuizUiState.QUESTION_TIME_SECONDS.toFloat(),
        animationSpec = tween(durationMillis = 300),
        label = "quiz_timer_bar",
    )
    val timerColor = when {
        !state.timerEnabled -> JamunaTeal
        state.remainingSeconds <= 4 -> WrongRed
        state.remainingSeconds <= 8 -> MarigoldGold
        else -> PaddyGreen
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DeshiBadge(
                    text = if (state.isUnlimitedMode) {
                        "${AppStrings.pick(lang, "প্রশ্ন", "Q")} ${formatCount(lang, state.currentIndex + 1)} • ∞"
                    } else {
                        "${AppStrings.pick(lang, "প্রশ্ন", "Q")} ${formatCount(lang, state.currentIndex + 1)}/${formatCount(lang, state.questions.size)}"
                    },
                    containerColor = JamunaTealLight,
                    contentColor = JamunaTeal,
                )
                if (state.isUnlimitedMode) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MarigoldLight,
                        border = BorderStroke(1.dp, MarigoldGold.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AltaTerracotta, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(formatCount(lang, state.currentStreak), style = MaterialTheme.typography.labelSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (state.timerEnabled) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = timerColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, timerColor.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${formatCount(lang, state.remainingSeconds)} ${AppStrings.pick(lang, "সে.", "s")}",
                            style = MaterialTheme.typography.labelLarge,
                            color = timerColor,
                        )
                    }
                }
            }
        }

        if (state.timerEnabled) {
            LinearProgressIndicator(
                progress = { timerFraction },
                color = timerColor,
                trackColor = CourtyardBorder,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
            )
        }

        RoundedDeshiCard(
            elevationDp = 4,
            borderColor = JamunaTeal.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeshiBadge(
                    text = "${if (lang == AppLanguage.BANGLA) question.category.title else question.category.englishTitle} • ${if (lang == AppLanguage.BANGLA) state.difficulty.bnLabel else state.difficulty.enLabel}",
                    containerColor = categoryTheme(question.category).second,
                    contentColor = categoryTheme(question.category).first,
                )
                AnimatedContent(targetState = question.question, label = "quiz_q_text") { qText ->
                    Text(
                        text = qText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = CourtyardInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                state.clueText?.let { clue ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MarigoldLight,
                        border = BorderStroke(1.dp, MarigoldGold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = clue,
                            style = MaterialTheme.typography.bodySmall,
                            color = CourtyardInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        }

        val optionLabels = if (lang == AppLanguage.BANGLA) listOf("ক", "খ", "গ", "ঘ") else listOf("A", "B", "C", "D")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            question.options.forEachIndexed { idx, optText ->
                val isEliminated = idx in state.eliminatedOptions
                val isSelected = idx == state.selectedOptionIndex
                val isCorrect = idx == question.answerIndex

                val bg = when {
                    !state.isAnswerRevealed -> CourtyardCard
                    isCorrect -> CorrectGreenSoft
                    isSelected -> WrongRedSoft
                    else -> CourtyardCard
                }
                val border = when {
                    !state.isAnswerRevealed -> CourtyardBorder
                    isCorrect -> CorrectGreen
                    isSelected -> WrongRed
                    else -> CourtyardBorder.copy(alpha = 0.6f)
                }
                val textColor = when {
                    !state.isAnswerRevealed -> CourtyardInk
                    isCorrect -> CorrectGreen
                    isSelected -> WrongRed
                    else -> CourtyardInkSoft
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = bg,
                    border = BorderStroke(if (state.isAnswerRevealed && (isCorrect || isSelected)) 2.dp else 1.4.dp, border),
                    shadowElevation = if (isEliminated) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .alpha(if (isEliminated) 0.32f else 1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !state.isAnswerRevealed && !isEliminated) { onSelectOption(idx) }
                        .testTag("quiz_option_$idx"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        state.isAnswerRevealed && isCorrect -> CorrectGreen
                                        state.isAnswerRevealed && isSelected -> WrongRed
                                        else -> JamunaTealLight
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = optionLabels.getOrElse(idx) { "" },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (state.isAnswerRevealed && (isCorrect || isSelected)) Color.White else JamunaTeal,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(optText, style = MaterialTheme.typography.titleMedium, color = textColor, modifier = Modifier.weight(1f))
                        if (state.isAnswerRevealed && isCorrect) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectGreen)
                        } else if (state.isAnswerRevealed && isSelected) {
                            Icon(Icons.Rounded.HighlightOff, contentDescription = null, tint = WrongRed)
                        }
                    }
                }
            }
        }

        state.statusNotice?.let { notice ->
            Text(
                text = notice,
                style = MaterialTheme.typography.titleSmall,
                color = when {
                    notice.contains("সঠিক উত্তর!") -> CorrectGreen
                    notice.contains("ভুল") || notice.contains("সময়") || notice.contains("নেই") -> WrongRed
                    else -> MarigoldDeep
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!state.isAnswerRevealed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MarigoldLight,
                    border = BorderStroke(1.5.dp, MarigoldGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .alpha(if (state.usedFiftyFifty) 0.45f else 1f)
                        .clickable(enabled = !state.usedFiftyFifty, onClick = onRequestFiftyFifty)
                        .testTag("quiz_fifty_fifty_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MarigoldDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = when {
                                state.usedFiftyFifty -> "${AppStrings.pick(lang, "৫০:৫০", "50:50")} ✓"
                                state.freeQuizHints > 0 -> "${AppStrings.pick(lang, "৫০:৫০", "50:50")} (${AppStrings.pick(lang, "ফ্রি", "Free")} ${formatCount(lang, state.freeQuizHints)})"
                                else -> "${AppStrings.pick(lang, "৫০:৫০", "50:50")} (${formatCount(lang, GameConstants.QUIZ_FIFTY_FIFTY_COST)})"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = CourtyardInk,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = JamunaTealLight,
                    border = BorderStroke(1.5.dp, JamunaTeal.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .alpha(if (state.usedClueHint) 0.45f else 1f)
                        .clickable(enabled = !state.usedClueHint, onClick = onRequestClue)
                        .testTag("quiz_clue_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.TipsAndUpdates, contentDescription = null, tint = JamunaTeal, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (state.usedClueHint) AppStrings.pick(lang, "ক্লু ✓", "Clue ✓")
                            else "${AppStrings.pick(lang, "ক্লু", "Clue")} (${formatCount(lang, GameConstants.QUIZ_CLUE_COST)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = JamunaTeal,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        } else {
            TactileActionButton(
                text = if (!state.isUnlimitedMode && state.currentIndex + 1 >= state.questions.size) {
                    AppStrings.pick(lang, "ফলাফল দেখুন", "View Results")
                } else {
                    AppStrings.pick(lang, "পরের প্রশ্ন", "Next Question")
                },
                onClick = onNext,
                containerColor = JamunaTeal,
                icon = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().testTag("quiz_next_button"),
            )
        }

        if (state.isUnlimitedMode && state.answeredCount > 0) {
            TextButton(
                onClick = onEndUnlimited,
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag("quiz_end_unlimited_button"),
            ) {
                Text(
                    text = AppStrings.pick(
                        lang,
                        "শেষ করে ফলাফল দেখুন (${formatCount(lang, state.correctCount)}/${formatCount(lang, state.answeredCount)})",
                        "Finish & View Score (${state.correctCount}/${state.answeredCount})",
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = CourtyardInkSoft,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun QuizSummaryContent(
    state: QuizUiState,
    onAcceptSuggestion: (GameDifficulty) -> Unit,
    onReplay: () -> Unit,
    onPickAnother: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val total = if (state.isUnlimitedMode) state.answeredCount else state.questions.size
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        RoundedDeshiCard(
            elevationDp = 6,
            borderColor = MarigoldGold.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MarigoldGold, modifier = Modifier.size(60.dp))
                Text(
                    text = when {
                        state.activeLevelNumber != null && state.levelPassed ->
                            AppStrings.pick(lang, "লেভেল সম্পন্ন!", "Level Cleared!")
                        state.correctCount * 10 >= total * 8 ->
                            AppStrings.pick(lang, "অসাধারণ!", "Outstanding!")
                        state.correctCount * 10 >= total * 4 ->
                            AppStrings.pick(lang, "খুব ভালো!", "Great Job!")
                        else -> AppStrings.pick(lang, "ভালো চেষ্টা!", "Nice Try!")
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = CourtyardInk,
                )
                Text(
                    text = "${AppStrings.pick(lang, "স্কোর", "Score")}: ${formatCount(lang, state.correctCount)} / ${formatCount(lang, total)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = JamunaTeal,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MarigoldLight,
                    border = BorderStroke(1.dp, MarigoldGold),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = MarigoldDeep, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "+${formatCount(lang, state.coinsEarned)} ${AppStrings.coinsLabel(lang)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CourtyardInk,
                        )
                    }
                }
                state.suggestedDifficulty?.let { nextDiff ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = JamunaTealLight,
                        border = BorderStroke(1.dp, JamunaTeal.copy(alpha = 0.45f)),
                        onClick = { onAcceptSuggestion(nextDiff) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = AppStrings.pick(
                                lang,
                                "পরামর্শ: '${nextDiff.bnLabel}' মাত্রা চেষ্টা করুন (ট্যাপ করুন)",
                                "Suggestion: Try '${nextDiff.enLabel}' difficulty (tap)",
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = JamunaTeal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                TactileActionButton(
                    text = AppStrings.pick(lang, "আবার খেলুন", "Play Again"),
                    onClick = onReplay,
                    containerColor = PaddyGreen,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onPickAnother) {
                    Text(
                        AppStrings.pick(lang, "অন্য বিভাগ বা লেভেল বেছে নিন", "Choose another category or level"),
                        color = CourtyardInkSoft,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }
}

private fun categoryTheme(cat: QuizCategory): Triple<Color, Color, ImageVector> = when (cat) {
    QuizCategory.BANGLADESH -> Triple(PaddyGreen, PaddyGreenLight, Icons.Rounded.Flag)
    QuizCategory.GENERAL -> Triple(JamunaTeal, JamunaTealLight, Icons.Rounded.Public)
    QuizCategory.SCIENCE -> Triple(AltaTerracotta, AltaTerracottaLight, Icons.Rounded.Science)
    QuizCategory.SPORTS -> Triple(MarigoldDeep, MarigoldLight, Icons.Rounded.SportsCricket)
}
