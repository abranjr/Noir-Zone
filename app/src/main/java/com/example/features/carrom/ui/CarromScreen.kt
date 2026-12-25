package com.example.features.carrom.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.features.carrom.domain.CarromConstants
import com.example.features.carrom.domain.CarromDifficulty
import com.example.features.carrom.domain.CarromMode
import com.example.features.carrom.domain.CarromPhase
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.StitchedActionButton
import com.example.shared.ui.StitchedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.DarkWoodBrown
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.MarigoldYellow
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight
import com.example.ui.theme.RiverBlue
import com.example.ui.theme.TerracottaRed

@Composable
fun CarromScreen(
    viewModel: CarromViewModel,
    coins: Int,
    onBack: () -> Unit,
    onOpenMultiplayer: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    BackHandler {
        if (state.phase != CarromPhase.SETUP) {
            viewModel.returnToSetup()
        } else {
            onBack()
        }
    }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = AppStrings.pick(lang, "ক্যারম", "Carrom"),
                coins = coins,
                onBack = {
                    if (state.phase != CarromPhase.SETUP) viewModel.returnToSetup() else onBack()
                },
            )

            if (state.phase == CarromPhase.SETUP) {
                CarromSetupContent(
                    onStart = { mode, diff -> viewModel.startMatch(mode, diff) },
                    onOpenMultiplayer = onOpenMultiplayer,
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Scoreboard card
                    StitchedDeshiCard(
                        containerColor = CourtyardCard,
                        borderColor = DarkWoodBrown.copy(alpha = 0.35f),
                        stitchColor = TerracottaRed.copy(alpha = 0.45f),
                        cornerRadius = 18.dp,
                        elevationDp = 3,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ScoreBadge(
                                label = AppStrings.pick(lang, "সাদা", "White"),
                                score = state.teamScore(0),
                                remaining = state.whiteRemaining,
                                active = state.currentPlayer.teamIndex == 0 && state.phase != CarromPhase.FINISHED,
                                accent = PaddyGreen,
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = AppStrings.pick(lang, "কুইন", "Queen"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TerracottaRed,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = when {
                                        state.queenOwnerTeam == 0 -> AppStrings.pick(lang, "সাদা ✓", "White ✓")
                                        state.queenOwnerTeam == 1 -> AppStrings.pick(lang, "কালো ✓", "Black ✓")
                                        state.queenPendingCoverByTeam != null -> AppStrings.pick(lang, "কভার!", "Cover!")
                                        else -> "●"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (state.queenOwnerTeam != null) PaddyGreen else TerracottaRed,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            ScoreBadge(
                                label = AppStrings.pick(lang, "কালো", "Black"),
                                score = state.teamScore(1),
                                remaining = state.blackRemaining,
                                active = state.currentPlayer.teamIndex == 1 && state.phase != CarromPhase.FINISHED,
                                accent = DarkWoodBrown,
                            )
                        }
                    }

                    // Fixed-height turn banner so the board never shifts
                    StitchedDeshiCard(
                        containerColor = MarigoldLight,
                        borderColor = MarigoldYellow,
                        stitchColor = TerracottaRed.copy(alpha = 0.55f),
                        cornerRadius = 16.dp,
                        elevationDp = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = AppStrings.pick(lang, state.statusBn, state.statusEn),
                                style = MaterialTheme.typography.titleSmall,
                                color = CourtyardInk,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // Handcrafted Carrom Board
                    CarromBoardCanvas(
                        state = state,
                        canInteract = !state.currentPlayer.isBot && state.phase == CarromPhase.AIMING,
                        onShoot = { viewModel.shootFromUser(it) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (state.phase == CarromPhase.FINISHED) {
                        StitchedDeshiCard(
                            containerColor = PaddyGreenLight,
                            borderColor = PaddyGreen,
                            stitchColor = PaddyGreen.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MarigoldYellow, modifier = Modifier.size(36.dp))
                                Text(
                                    text = AppStrings.pick(lang, "সাবাশ! ${state.winnerLabelBn} জিতেছে!", "${state.winnerLabelEn} Wins!"),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = CourtyardInk,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    StitchedActionButton(
                                        text = AppStrings.pick(lang, "আবার খেলুন", "Rematch"),
                                        onClick = { viewModel.rematch() },
                                        containerColor = TerracottaRed,
                                        icon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                                        modifier = Modifier.testTag("carrom_rematch_button"),
                                    )
                                    StitchedActionButton(
                                        text = AppStrings.pick(lang, "নতুন ম্যাচ", "Setup"),
                                        onClick = { viewModel.returnToSetup() },
                                        containerColor = DarkWoodBrown,
                                    )
                                }
                            }
                        }
                    } else {
                        // Baseline striker slide control
                        StitchedDeshiCard(
                            containerColor = CourtyardCard,
                            borderColor = DarkWoodBrown.copy(alpha = 0.35f),
                            stitchColor = DarkWoodBrown.copy(alpha = 0.25f),
                            cornerRadius = 18.dp,
                            elevationDp = 2,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = AppStrings.pick(
                                        lang,
                                        "স্ট্রাইকার সরান • তারপর বোর্ডে পেছনে টেনে ছেড়ে শট দিন",
                                        "Slide striker • then pull back on board to shoot",
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CourtyardInkSoft,
                                )
                                Slider(
                                    value = state.striker.x,
                                    onValueChange = { viewModel.moveStriker(it) },
                                    valueRange = CarromConstants.BASELINE_MIN_X..CarromConstants.BASELINE_MAX_X,
                                    enabled = !state.currentPlayer.isBot && state.phase == CarromPhase.AIMING,
                                    colors = SliderDefaults.colors(
                                        thumbColor = TerracottaRed,
                                        activeTrackColor = DarkWoodBrown,
                                        inactiveTrackColor = MarigoldLight,
                                    ),
                                    modifier = Modifier.testTag("carrom_striker_slider"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CarromSetupContent(
    onStart: (CarromMode, CarromDifficulty) -> Unit,
    onOpenMultiplayer: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    var selectedMode by remember { mutableStateOf(CarromMode.VS_BOT) }
    var selectedDiff by remember { mutableStateOf(CarromDifficulty.MEDIUM) }

    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StitchedDeshiCard(
            containerColor = CourtyardCard,
            borderColor = DarkWoodBrown.copy(alpha = 0.4f),
            stitchColor = TerracottaRed.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = AppStrings.pick(lang, "খেলার ধরন বেছে নিন", "Select Game Mode"),
                    style = MaterialTheme.typography.titleMedium,
                    color = CourtyardInk,
                    fontWeight = FontWeight.Bold,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CarromMode.entries.forEach { mode ->
                        val active = selectedMode == mode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) TerracottaRed else CourtyardCard,
                            border = BorderStroke(1.4.dp, if (active) TerracottaRed else DarkWoodBrown.copy(alpha = 0.35f)),
                            onClick = { selectedMode = mode },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                                Text(
                                    text = AppStrings.pick(lang, mode.bnLabel, mode.enLabel),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) Color.White else CourtyardInk,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                if (selectedMode == CarromMode.VS_BOT) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = AppStrings.pick(lang, "কম্পিউটারের মান", "Bot Difficulty"),
                        style = MaterialTheme.typography.titleSmall,
                        color = CourtyardInk,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CarromDifficulty.entries.forEach { diff ->
                            val active = selectedDiff == diff
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) PaddyGreen else CourtyardCard,
                                border = BorderStroke(1.4.dp, if (active) PaddyGreen else DarkWoodBrown.copy(alpha = 0.3f)),
                                onClick = { selectedDiff = diff },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                    Text(
                                        text = AppStrings.pick(lang, diff.bnLabel, diff.enLabel),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) Color.White else CourtyardInk,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        StitchedActionButton(
            text = AppStrings.pick(lang, "ক্যারম শুরু করুন", "Start Carrom"),
            onClick = { onStart(selectedMode, selectedDiff) },
            containerColor = TerracottaRed,
            icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("carrom_start_button"),
        )

        StitchedActionButton(
            text = AppStrings.pick(lang, "অফলাইন মাল্টিপ্লেয়ার রুম", "Offline Multiplayer Room"),
            onClick = onOpenMultiplayer,
            containerColor = RiverBlue,
            icon = { Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("carrom_multiplayer_button"),
        )
    }
}

@Composable
private fun ScoreBadge(
    label: String,
    score: Int,
    remaining: Int,
    active: Boolean,
    accent: Color,
) {
    val lang = LocalAppLanguage.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) accent.copy(alpha = 0.14f) else Color.Transparent,
        border = if (active) BorderStroke(1.5.dp, accent) else null,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(
                text = "${formatCount(lang, score)} • ${AppStrings.pick(lang, "বাকি", "Left")} ${formatCount(lang, remaining)}",
                style = MaterialTheme.typography.labelSmall,
                color = CourtyardInk,
            )
        }
    }
}
