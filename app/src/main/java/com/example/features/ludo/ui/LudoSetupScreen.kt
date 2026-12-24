package com.example.features.ludo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Groups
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.core.util.BanglaUtils
import com.example.features.ludo.domain.BotDifficulty
import com.example.features.ludo.domain.LudoMode
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.AltaTerracottaLight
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
    onBack: () -> Unit,
    onStartGame: () -> Unit,
) {
    BackHandler { onBack() }

    val config by viewModel.config.collectAsStateWithLifecycle()
    val hasSaved by viewModel.hasSavedGame.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_ludo_banner) else null

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = stringResource(R.string.ludo_title),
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
                                    contentDescription = stringResource(R.string.resume_game),
                                    tint = Color.White,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.resume_game),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PaddyGreen,
                                )
                                Text(
                                    text = "আপনার অসমাপ্ত খেলা সংরক্ষিত আছে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CourtyardInkSoft,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.play_now),
                                tint = PaddyGreen,
                            )
                        }
                    }
                }

                // Mode selection
                SetupSectionCard(title = "খেলার ধরন") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SelectableOptionTile(
                            label = "কম্পিউটার",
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
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ludo_mode_bot"),
                        )
                        SelectableOptionTile(
                            label = "পাস-অ্যান্ড-প্লে",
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
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ludo_mode_pass"),
                        )
                    }
                }

                // Player count
                SetupSectionCard(title = "খেলোয়াড় সংখ্যা") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        listOf(2, 3, 4).forEach { count ->
                            SelectablePillButton(
                                text = "${BanglaUtils.toBanglaDigits(count)} জন",
                                selected = config.playerCount == count,
                                accent = AltaTerracotta,
                                softBg = AltaTerracottaLight,
                                onClick = { viewModel.setPlayerCount(count) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ludo_players_$count"),
                            )
                        }
                    }
                }

                // Classic vs Quick Mode
                SetupSectionCard(title = "গুটির সংখ্যা") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SelectableOptionTile(
                            label = "ক্লাসিক (৪ গুটি)",
                            selected = !config.quickMode,
                            accent = PaddyGreen,
                            softBg = PaddyGreenLight,
                            icon = {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (!config.quickMode) PaddyGreen else CourtyardInkSoft,
                                )
                            },
                            onClick = { viewModel.setQuickMode(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ludo_classic_mode"),
                        )
                        SelectableOptionTile(
                            label = "দ্রুত (২ গুটি)",
                            selected = config.quickMode,
                            accent = MarigoldDeep,
                            softBg = MarigoldLight,
                            icon = {
                                Icon(
                                    Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (config.quickMode) MarigoldDeep else CourtyardInkSoft,
                                )
                            },
                            onClick = { viewModel.setQuickMode(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ludo_quick_mode"),
                        )
                    }
                }

                // Bot difficulty (when vs computer)
                if (config.mode == LudoMode.VS_BOT) {
                    SetupSectionCard(title = "কম্পিউটারের দক্ষতা") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BotDifficulty.entries.forEach { diff ->
                                SelectablePillButton(
                                    text = diff.label,
                                    selected = config.botDifficulty == diff,
                                    accent = MarigoldDeep,
                                    softBg = MarigoldLight,
                                    onClick = { viewModel.setBotDifficulty(diff) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ludo_diff_${diff.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                TactileActionButton(
                    text = "নতুন খেলা শুরু করুন",
                    onClick = {
                        viewModel.startNewGame()
                        onStartGame()
                    },
                    containerColor = AltaTerracotta,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ludo_start_button"),
                )

                // Rules summary strip
                Text(
                    text = "নিয়ম: ৬ না পড়লে গুটি বের হবে না • পরপর তিনবার ৬ পড়লে তৃতীয়টি বাতিল • তারা ও শুরুর ঘর নিরাপদ • ঘরে পৌঁছাতে সঠিক সংখ্যা দরকার",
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = CourtyardInk,
                fontWeight = FontWeight.Bold,
            )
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
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) softBg else CourtyardCard,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.2.dp,
            color = if (selected) accent else CourtyardBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            icon()
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else CourtyardInk,
                fontWeight = FontWeight.Bold,
            )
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
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) softBg else CourtyardCard,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.2.dp,
            color = if (selected) accent else CourtyardBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else CourtyardInk,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
