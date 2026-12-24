package com.example.features.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.util.BanglaUtils
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.AltaTerracottaLight
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CourtyardBorder
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.JamunaTeal
import com.example.ui.theme.JamunaTealLight
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight
import com.example.ui.theme.WrongRed

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val gamesWon by viewModel.gamesWon.collectAsStateWithLifecycle()
    val resetMessage by viewModel.resetMessage.collectAsStateWithLifecycle()

    var showConfirmReset by remember { mutableStateOf(false) }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = stringResource(R.string.settings_title),
                coins = coins,
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Summary Stats Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatMiniCard(
                        title = "মোট কয়েন",
                        value = BanglaUtils.toBanglaDigits(coins),
                        icon = Icons.Rounded.MonetizationOn,
                        accent = MarigoldDeep,
                        softBg = MarigoldLight,
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniCard(
                        title = "মোট জয়",
                        value = BanglaUtils.toBanglaDigits(gamesWon),
                        icon = Icons.Rounded.EmojiEvents,
                        accent = PaddyGreen,
                        softBg = PaddyGreenLight,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Audio & Haptic toggles
                RoundedDeshiCard(elevationDp = 3) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ToggleRow(
                            title = stringResource(R.string.sound_effects),
                            subtitle = "পাশা, চাল ও জয়ের শব্দ",
                            icon = Icons.Rounded.VolumeUp,
                            accent = AltaTerracotta,
                            softBg = AltaTerracottaLight,
                            checked = settings.soundEnabled,
                            onCheckedChange = viewModel::toggleSound,
                            testTag = "settings_sound_switch",
                        )
                        HorizontalDivider(color = CourtyardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ToggleRow(
                            title = stringResource(R.string.background_music),
                            subtitle = "কোমল দেশি সুর",
                            icon = Icons.Rounded.MusicNote,
                            accent = JamunaTeal,
                            softBg = JamunaTealLight,
                            checked = settings.musicEnabled,
                            onCheckedChange = viewModel::toggleMusic,
                            testTag = "settings_music_switch",
                        )
                        HorizontalDivider(color = CourtyardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ToggleRow(
                            title = stringResource(R.string.vibration),
                            subtitle = "ট্যাপ ও কাটায় হালকা কম্পন",
                            icon = Icons.Rounded.Vibration,
                            accent = PaddyGreen,
                            softBg = PaddyGreenLight,
                            checked = settings.vibrationEnabled,
                            onCheckedChange = viewModel::toggleVibration,
                            testTag = "settings_vibration_switch",
                        )
                    }
                }

                // Reset progress card
                RoundedDeshiCard(
                    elevationDp = 2,
                    borderColor = WrongRed.copy(alpha = 0.35f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "ডেটা ব্যবস্থাপনা",
                            style = MaterialTheme.typography.titleMedium,
                            color = CourtyardInk,
                        )
                        Text(
                            text = "সব সংরক্ষিত লুডু খেলা, কুইজের সেরা স্কোর, শব্দ ধাঁধার অগ্রগতি ও কয়েন নতুন করে শুরু হবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = CourtyardInkSoft,
                        )
                        TactileActionButton(
                            text = stringResource(R.string.reset_progress),
                            onClick = { showConfirmReset = true },
                            containerColor = WrongRed,
                            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_reset_button"),
                        )
                        resetMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelLarge,
                                color = CorrectGreen,
                            )
                        }
                    }
                }

                // App Info
                RoundedDeshiCard(elevationDp = 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PaddyGreenLight,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = PaddyGreen)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Noir Zone (সংস্করণ ১.০)",
                                style = MaterialTheme.typography.titleSmall,
                                color = CourtyardInk,
                            )
                            Text(
                                text = stringResource(R.string.offline_badge),
                                style = MaterialTheme.typography.bodySmall,
                                color = CourtyardInkSoft,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            containerColor = CourtyardCard,
            title = { Text("সব অগ্রগতি মুছে ফেলবেন?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "এটি পূর্বাবস্থায় ফেরানো যাবে না। আপনার কয়েন পুনরায় ১২০-এ সেট হবে এবং সব ধাঁধা ও সেরা স্কোর মুছে যাবে।",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmReset = false
                        viewModel.resetProgress()
                    },
                ) {
                    Text("মুছে ফেলুন", color = WrongRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReset = false }) {
                    Text("বাতিল", color = CourtyardInkSoft)
                }
            },
        )
    }
}

@Composable
private fun StatMiniCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    modifier: Modifier = Modifier,
) {
    RoundedDeshiCard(
        containerColor = softBg,
        borderColor = accent.copy(alpha = 0.3f),
        elevationDp = 2,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(text = value, style = MaterialTheme.typography.headlineMedium, color = CourtyardInk)
                Text(text = title, style = MaterialTheme.typography.labelSmall, color = CourtyardInkSoft)
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = softBg,
            modifier = Modifier.size(42.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = CourtyardInk)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = CourtyardInkSoft)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PaddyGreen,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
