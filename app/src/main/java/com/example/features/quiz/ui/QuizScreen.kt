package com.example.features.quiz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HighlightOff
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.util.BanglaUtils
import com.example.features.quiz.domain.QuizCategory
import com.example.features.quiz.domain.QuizStage
import com.example.features.quiz.domain.QuizUiState
import com.example.shared.model.GameConstants
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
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
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()

    BackHandler {
        if (state.stage == QuizStage.CATEGORY_PICKER) onBack() else viewModel.backToCategories()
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
                    state.stage == QuizStage.CATEGORY_PICKER -> stringResource(R.string.quiz_title)
                    state.stage == QuizStage.SUMMARY -> "ফলাফল"
                    state.isUnlimitedMode -> state.selectedCategory?.title?.let { "$it • ∞" } ?: "আনলিমিটেড কুইজ"
                    else -> state.selectedCategory?.title ?: stringResource(R.string.quiz_title)
                },
                coins = coins,
                onBack = {
                    if (state.stage == QuizStage.CATEGORY_PICKER) onBack() else viewModel.backToCategories()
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
                        bestScores = state.bestScores,
                        bestUnlimitedStreak = state.bestUnlimitedStreak,
                        onStartUnlimitedMix = { viewModel.startUnlimited(null) },
                        onStartUnlimitedCategory = { viewModel.startUnlimited(it) },
                        onPickCategory = viewModel::startCategory,
                    )
                    QuizStage.PLAYING -> QuizPlayingContent(
                        state = state,
                        onSelectOption = viewModel::selectOption,
                        onUseFiftyFifty = viewModel::useFiftyFifty,
                        onNext = viewModel::nextQuestion,
                        onEndUnlimited = viewModel::endUnlimitedAndShowSummary,
                    )
                    QuizStage.SUMMARY -> QuizSummaryContent(
                        state = state,
                        onReplay = {
                            if (state.isUnlimitedMode) {
                                viewModel.startUnlimited(state.selectedCategory)
                            } else {
                                viewModel.startCategory(state.selectedCategory ?: QuizCategory.BANGLADESH)
                            }
                        },
                        onPickAnother = viewModel::backToCategories,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizCategoryContent(
    bestScores: Map<QuizCategory, Int>,
    bestUnlimitedStreak: Int,
    onStartUnlimitedMix: () -> Unit,
    onStartUnlimitedCategory: (QuizCategory) -> Unit,
    onPickCategory: (QuizCategory) -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_quiz_card) else null
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RoundedDeshiCard(elevationDp = 4) {
            AsyncImage(
                model = R.drawable.img_quiz_card,
                contentDescription = stringResource(R.string.quiz_banner_cd),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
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
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "আনলিমিটেড কুইজ",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                    Text(
                        text = if (bestUnlimitedStreak > 0) {
                            "সব বিভাগ মিলিয়ে অফুরন্ত প্রশ্ন • সেরা স্ট্রিক ${BanglaUtils.toBanglaDigits(bestUnlimitedStreak)}"
                        } else {
                            "অফুরন্ত প্রশ্ন • প্রতি সঠিক উত্তরে +১০ কয়েন"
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
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "খেলুন", tint = Color.White)
                    }
                }
            }
        }

        Text(
            text = "বিভাগ অনুযায়ী খেলুন",
            style = MaterialTheme.typography.titleLarge,
            color = CourtyardInk,
        )

        QuizCategory.entries.forEach { cat ->
            val (accent, softBg, icon) = categoryTheme(cat)
            val best = bestScores[cat] ?: 0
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
                            modifier = Modifier.size(50.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = cat.title,
                                    tint = accent,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = CourtyardInk,
                            )
                            Text(
                                text = cat.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = CourtyardInkSoft,
                            )
                        }
                        if (best > 0) {
                            DeshiBadge(
                                text = "সেরা ${BanglaUtils.toBanglaDigits(best)}/১০",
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
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Text(
                                    text = "১০ প্রশ্ন রাউন্ড",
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
                                Icon(
                                    Icons.Rounded.AllInclusive,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "আনলিমিটেড",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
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
    onUseFiftyFifty: () -> Unit,
    onNext: () -> Unit,
    onEndUnlimited: () -> Unit,
) {
    val question = state.currentQuestion ?: return
    val timerFraction by animateFloatAsState(
        targetValue = state.remainingSeconds / QuizUiState.QUESTION_TIME_SECONDS.toFloat(),
        animationSpec = tween(durationMillis = 300),
        label = "quiz_timer_bar",
    )
    val timerColor = when {
        state.remainingSeconds <= 4 -> WrongRed
        state.remainingSeconds <= 8 -> MarigoldGold
        else -> PaddyGreen
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        // Progress + Streak + Timer strip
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
                        "প্রশ্ন ${BanglaUtils.toBanglaDigits(state.currentIndex + 1)} • ∞"
                    } else {
                        "প্রশ্ন ${BanglaUtils.toBanglaDigits(state.currentIndex + 1)} / ${BanglaUtils.toBanglaDigits(state.questions.size)}"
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
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = "স্ট্রিক",
                                tint = AltaTerracotta,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = BanglaUtils.toBanglaDigits(state.currentStreak),
                                style = MaterialTheme.typography.labelSmall,
                                color = CourtyardInk,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = timerColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, timerColor.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "সময়",
                        tint = timerColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${BanglaUtils.toBanglaDigits(state.remainingSeconds)} সে.",
                        style = MaterialTheme.typography.labelLarge,
                        color = timerColor,
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { timerFraction },
            color = timerColor,
            trackColor = CourtyardBorder,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
        )

        // Question card
        RoundedDeshiCard(
            elevationDp = 4,
            borderColor = JamunaTeal.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.isUnlimitedMode) {
                    DeshiBadge(
                        text = question.category.title,
                        containerColor = categoryTheme(question.category).second,
                        contentColor = categoryTheme(question.category).first,
                    )
                }
                AnimatedContent(
                    targetState = question.question,
                    label = "quiz_q_text",
                ) { qText ->
                    Text(
                        text = qText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = CourtyardInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Options
        val optionLabels = listOf("ক", "খ", "গ", "ঘ")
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
                        .clickable(enabled = !state.isAnswerRevealed && !isEliminated) {
                            onSelectOption(idx)
                        }
                        .testTag("quiz_option_$idx"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.titleMedium,
                            color = textColor,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.isAnswerRevealed && isCorrect) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "সঠিক", tint = CorrectGreen)
                        } else if (state.isAnswerRevealed && isSelected) {
                            Icon(Icons.Rounded.HighlightOff, contentDescription = "ভুল", tint = WrongRed)
                        }
                    }
                }
            }
        }

        // Notice message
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

        // Bottom Controls
        if (!state.isAnswerRevealed) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MarigoldLight,
                border = BorderStroke(1.5.dp, MarigoldGold.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .alpha(if (state.usedFiftyFifty) 0.45f else 1f)
                    .clickable(enabled = !state.usedFiftyFifty) { onUseFiftyFifty() }
                    .testTag("quiz_fifty_fifty_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MarigoldDeep)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.usedFiftyFifty) {
                            "৫০:৫০ ব্যবহার হয়েছে"
                        } else {
                            "৫০:৫০ হিন্ট (${BanglaUtils.toBanglaDigits(GameConstants.QUIZ_FIFTY_FIFTY_COST)} কয়েন)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = CourtyardInk,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        } else {
            TactileActionButton(
                text = if (!state.isUnlimitedMode && state.currentIndex + 1 >= state.questions.size) {
                    "ফলাফল দেখুন"
                } else {
                    "পরের প্রশ্ন"
                },
                onClick = onNext,
                containerColor = JamunaTeal,
                icon = {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_next_button"),
            )
        }

        if (state.isUnlimitedMode && state.answeredCount > 0) {
            TextButton(
                onClick = onEndUnlimited,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("quiz_end_unlimited_button"),
            ) {
                Text(
                    text = "শেষ করে ফলাফল দেখুন (সঠিক: ${BanglaUtils.toBanglaDigits(state.correctCount)}/${BanglaUtils.toBanglaDigits(state.answeredCount)})",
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
    onReplay: () -> Unit,
    onPickAnother: () -> Unit,
) {
    val total = if (state.isUnlimitedMode) state.answeredCount else state.questions.size
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        RoundedDeshiCard(
            elevationDp = 6,
            borderColor = MarigoldGold.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MarigoldGold,
                    modifier = Modifier.size(64.dp),
                )
                Text(
                    text = if (state.correctCount >= 8) "অসাধারণ!" else if (state.correctCount >= 4) "খুব ভালো!" else "ভালো চেষ্টা!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = CourtyardInk,
                )
                Text(
                    text = "স্কোর: ${BanglaUtils.toBanglaDigits(state.correctCount)} / ${BanglaUtils.toBanglaDigits(total)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = JamunaTeal,
                )
                if (state.isUnlimitedMode) {
                    Text(
                        text = "সেরা স্ট্রিক: ${BanglaUtils.toBanglaDigits(state.bestUnlimitedStreak)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = AltaTerracotta,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MarigoldLight,
                    border = BorderStroke(1.dp, MarigoldGold),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = MarigoldDeep,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "+${BanglaUtils.toBanglaDigits(state.coinsEarned)} কয়েন অর্জিত!",
                            style = MaterialTheme.typography.titleMedium,
                            color = CourtyardInk,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                TactileActionButton(
                    text = "আবার খেলুন",
                    onClick = onReplay,
                    containerColor = PaddyGreen,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onPickAnother) {
                    Text("অন্য বিভাগ বেছে নিন", color = CourtyardInkSoft, style = MaterialTheme.typography.titleSmall)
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
