package com.example.features.ludo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.features.ludo.domain.BotDifficulty
import com.example.features.ludo.domain.LudoMode
import com.example.features.ludo.domain.ShortLudoLevels
import com.example.shared.model.LudoBoardTheme
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
import com.example.shared.ui.formatCount
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.AltaTerracottaLight
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CourtyardBorder
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight

@Composable
fun LudoSetupScreen(
    viewModel: LudoViewModel,
    boardTheme: LudoBoardTheme = LudoBoardTheme.DESHI_COURTYARD,
    onBack: () -> Unit,
    onStartGame: () -> Unit,
) {
    BackHandler { onBack() }

    val lang = LocalAppLanguage.current
    val config by viewModel.config.collectAsStateWithLifecycle()
    val hasSaved by viewModel.hasSavedGame.collectAsStateWithLifecycle()
    val completedShort by viewModel.completedShortLevels.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_ludo_banner) else null

    var showShortTab by remember { mutableStateOf(false) }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = AppStrings.ludoTitle(lang),
                coins = coins,
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                RoundedDeshiCard(elevationDp = 5) {
                    AsyncImage(
                        model = R.drawable.img_ludo_banner,
                        contentDescription = stringResource(R.string.ludo_banner_cd),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    )
                }

                if (hasSaved) {
                    RoundedDeshiCard(
                        containerColor = PaddyGreenLight,
                        borderColor = PaddyGreen.copy(alpha = 0.55f),
                        onClick = { viewModel.resumeSavedGame(onLoaded = onStartGame) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ludo_resume_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PaddyGreen,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = AppStrings.resume(lang),
                                    tint = Color.White,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppStrings.pick(lang, "আগের খেলা চালু করুন", "Resume Saved Match"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PaddyGreen,
                                )
                                Text(
                                    text = AppStrings.pick(lang, "আপনার অসমাপ্ত খেলা সংরক্ষিত আছে", "Your interrupted match is saved"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CourtyardInkSoft,
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = PaddyGreen)
                        }
                    }
                }

                // Switcher: Regular Ludo vs Short Ludo Levels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SelectablePillButton(
                        text = AppStrings.pick(lang, "সাধারণ লুডু", "Classic Ludo"),
                        selected = !showShortTab,
                        accent = AltaTerracotta,
                        softBg = AltaTerracottaLight,
                        onClick = { showShortTab = false },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ludo_tab_regular"),
                    )
                    SelectablePillButton(
                        text = "${AppStrings.shortLudoTitle(lang)} (${formatCount(lang, completedShort.size)}/${formatCount(lang, ShortLudoLevels.all.size)})",
                        selected = showShortTab,
                        accent = PaddyGreen,
                        softBg = PaddyGreenLight,
                        onClick = { showShortTab = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ludo_tab_short"),
                    )
                }

                if (showShortTab) {
                    // Progressive Short Ludo Levels
                    ShortLudoLevels.all.forEach { lvl ->
                        val isDone = lvl.levelNumber in completedShort
                        val isUnlocked = lvl.levelNumber == 1 || (lvl.levelNumber - 1) in completedShort || isDone
                        RoundedDeshiCard(
                            containerColor = if (isDone) PaddyGreenLight else CourtyardCard,
                            borderColor = when {
                                isDone -> PaddyGreen
                                isUnlocked -> MarigoldGold
                                else -> CourtyardBorder
                            },
                            onClick = if (isUnlocked) {
                                {
                                    viewModel.startShortLevel(lvl)
                                    onStartGame()
                                }
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isUnlocked) 1f else 0.58f)
                                .testTag("short_ludo_level_${lvl.levelNumber}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        isDone -> PaddyGreen
                                        isUnlocked -> MarigoldGold
                                        else -> CourtyardBorder
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when {
                                            isDone -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White)
                                            !isUnlocked -> Icon(Icons.Rounded.Lock, contentDescription = null, tint = CourtyardInkSoft)
                                            else -> Text(
                                                text = formatCount(lang, lvl.levelNumber),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = CourtyardInk,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = AppStrings.pick(lang, lvl.titleBn, lvl.titleEn),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CourtyardInk,
                                    )
                                    Text(
                                        text = AppStrings.pick(lang, lvl.objectiveBn, lvl.objectiveEn),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CourtyardInkSoft,
                                    )
                                }
                                DeshiBadge(
                                    text = if (isDone) AppStrings.completed(lang) else "+${formatCount(lang, lvl.coinReward)}",
                                    containerColor = if (isDone) CorrectGreen.copy(alpha = 0.16f) else MarigoldLight,
                                    contentColor = if (isDone) CorrectGreen else MarigoldDeep,
                                )
                            }
                        }
                    }
                } else {
                    // Existing Regular Ludo setup preserved
                    SetupSectionCard(title = AppStrings.pick(lang, "খেলার ধরন", "Game Mode")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SelectableOptionTile(
                                label = AppStrings.pick(lang, "কম্পিউটার", "Computer"),
                                selected = config.mode == LudoMode.VS_BOT,
                                accent = AltaTerracotta,
                                softBg = AltaTerracottaLight,
                                icon = {
                                    Icon(
                                        Icons.Rounded.SmartToy,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                        tint = if (config.mode == LudoMode.VS_BOT) AltaTerracotta else CourtyardInkSoft,
                                    )
                                },
                                onClick = { viewModel.setMode(LudoMode.VS_BOT) },
                                modifier = Modifier.weight(1f).testTag("ludo_mode_bot"),
                            )
                            SelectableOptionTile(
                                label = AppStrings.pick(lang, "পাস-অ্যান্ড-প্লে", "Pass & Play"),
                                selected = config.mode == LudoMode.PASS_AND_PLAY,
                                accent = PaddyGreen,
                                softBg = PaddyGreenLight,
                                icon = {
                                    Icon(
                                        Icons.Rounded.Groups,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                        tint = if (config.mode == LudoMode.PASS_AND_PLAY) PaddyGreen else CourtyardInkSoft,
                                    )
                                },
                                onClick = { viewModel.setMode(LudoMode.PASS_AND_PLAY) },
                                modifier = Modifier.weight(1f).testTag("ludo_mode_pass"),
                            )
                        }
                    }

                    SetupSectionCard(title = AppStrings.pick(lang, "খেলোয়াড় সংখ্যা", "Players")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            listOf(2, 3, 4).forEach { count ->
                                SelectablePillButton(
                                    text = AppStrings.pick(lang, "${BanglaUtils.toBanglaDigits(count)} জন", "$count P"),
                                    selected = config.playerCount == count,
                                    accent = AltaTerracotta,
                                    softBg = AltaTerracottaLight,
                                    onClick = { viewModel.setPlayerCount(count) },
                                    modifier = Modifier.weight(1f).testTag("ludo_players_$count"),
                                )
                            }
                        }
                    }

                    SetupSectionCard(title = AppStrings.pick(lang, "গুটির সংখ্যা", "Tokens")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SelectableOptionTile(
                                label = AppStrings.pick(lang, "ক্লাসিক (৪)", "Classic (4)"),
                                selected = !config.quickMode,
                                accent = PaddyGreen,
                                softBg = PaddyGreenLight,
                                icon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (!config.quickMode) PaddyGreen else CourtyardInkSoft) },
                                onClick = { viewModel.setQuickMode(false) },
                                modifier = Modifier.weight(1f).testTag("ludo_classic_mode"),
                            )
                            SelectableOptionTile(
                                label = AppStrings.pick(lang, "দ্রুত (২)", "Quick (2)"),
                                selected = config.quickMode,
                                accent = MarigoldDeep,
                                softBg = MarigoldLight,
                                icon = { Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (config.quickMode) MarigoldDeep else CourtyardInkSoft) },
                                onClick = { viewModel.setQuickMode(true) },
                                modifier = Modifier.weight(1f).testTag("ludo_quick_mode"),
                            )
                        }
                    }

                    if (config.mode == LudoMode.VS_BOT) {
                        SetupSectionCard(title = AppStrings.pick(lang, "কম্পিউটারের দক্ষতা", "Bot Difficulty")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BotDifficulty.entries.forEach { diff ->
                                    SelectablePillButton(
                                        text = AppStrings.pick(lang, diff.label, diff.englishLabel),
                                        selected = config.botDifficulty == diff,
                                        accent = MarigoldDeep,
                                        softBg = MarigoldLight,
                                        onClick = { viewModel.setBotDifficulty(diff) },
                                        modifier = Modifier.weight(1f).testTag("ludo_diff_${diff.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }

                    SetupSectionCard(title = AppStrings.pick(lang, "বোর্ডের নকশা", "Board Style")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LudoBoardTheme.entries.forEach { theme ->
                                SelectablePillButton(
                                    text = AppStrings.pick(lang, theme.bnLabel, theme.enLabel),
                                    selected = boardTheme == theme,
                                    accent = if (theme == LudoBoardTheme.DESHI_COURTYARD) PaddyGreen else MarigoldDeep,
                                    softBg = if (theme == LudoBoardTheme.DESHI_COURTYARD) PaddyGreenLight else MarigoldLight,
                                    onClick = { viewModel.setBoardTheme(theme) },
                                    modifier = Modifier.weight(1f).testTag("ludo_board_theme_${theme.id}"),
                                )
                            }
                        }
                    }

                    TactileActionButton(
                        text = AppStrings.pick(lang, "নতুন খেলা শুরু করুন", "Start New Match"),
                        onClick = {
                            viewModel.startNewGame()
                            onStartGame()
                        },
                        containerColor = AltaTerracotta,
                        icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp)) },
                        modifier = Modifier.fillMaxWidth().testTag("ludo_start_button"),
                    )
                }

                Text(
                    text = AppStrings.pick(
                        lang,
                        "নিয়ম: বেসে গুটি থাকলে ৬ পড়লে বের করা বাধ্যতামূলক • পরপর তিনবার ৬ বাতিল • তারা ও শুরুর ঘর নিরাপদ",
                        "Rules: Rolling 6 makes leaving base compulsory • Three 6s cancel the 3rd • Star & start squares are safe",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = CourtyardInkSoft,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun SetupSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    RoundedDeshiCard(elevationDp = 2) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun SelectableOptionTile(
    label: String,
    selected: Boolean,
    accent: Color,
    softBg: Color,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier.heightIn(min = 48.dp).clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = if (selected) softBg else CourtyardCard,
        border = BorderStroke(if (selected) 2.dp else 1.2.dp, if (selected) accent else CourtyardBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            icon()
            Spacer(Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = if (selected) accent else CourtyardInk, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SelectablePillButton(
    text: String,
    selected: Boolean,
    accent: Color,
    softBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier.heightIn(min = 48.dp).clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = if (selected) softBg else CourtyardCard,
        border = BorderStroke(if (selected) 2.dp else 1.2.dp, if (selected) accent else CourtyardBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = text, style = MaterialTheme.typography.labelLarge, color = if (selected) accent else CourtyardInk, fontWeight = FontWeight.Bold)
        }
    }
}
