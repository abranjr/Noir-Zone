package com.example.features.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.theme.SeasonalThemeId
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.NoirZoneBottomBar
import com.example.shared.ui.NoirZoneTab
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
import com.example.ui.theme.JamunaTeal
import com.example.ui.theme.JamunaTealLight
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.PaddyGreen
import com.example.ui.theme.PaddyGreenLight
import com.example.ui.theme.WrongRed
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenTransactions: () -> Unit,
    onSelectTab: ((NoirZoneTab) -> Unit)? = null,
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val gamesWon by viewModel.gamesWon.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()

    var showConfirmReset by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var backupText by remember { mutableStateOf("") }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(title = AppStrings.settings(lang), coins = coins, onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatMiniCard(AppStrings.coinsLabel(lang), formatCount(lang, coins), Icons.Rounded.MonetizationOn, MarigoldDeep, MarigoldLight, Modifier.weight(1f))
                    StatMiniCard(AppStrings.pick(lang, "মোট জয়", "Total Wins"), formatCount(lang, gamesWon), Icons.Rounded.EmojiEvents, PaddyGreen, PaddyGreenLight, Modifier.weight(1f))
                }

                // Language switcher
                RoundedDeshiCard(elevationDp = 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = RoundedCornerShape(12.dp), color = JamunaTealLight, modifier = Modifier.size(42.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Language, contentDescription = null, tint = JamunaTeal) }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(AppStrings.pick(lang, "ভাষা", "Language"), style = MaterialTheme.typography.titleMedium, color = CourtyardInk, modifier = Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLanguage.entries.forEach { option ->
                                val active = settings.language == option
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) PaddyGreen else CourtyardCard,
                                    border = BorderStroke(1.2.dp, if (active) PaddyGreen else CourtyardBorder),
                                    onClick = { viewModel.setLanguage(option) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_lang_${option.code}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Text(option.label, style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else CourtyardInk)
                                    }
                                }
                            }
                        }
                    }
                }

                // Audio, Haptics & Animations
                RoundedDeshiCard(elevationDp = 3) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ToggleRow(AppStrings.pick(lang, "সাউন্ড এফেক্ট", "Sound Effects"), AppStrings.pick(lang, "পাশা, চাল ও জয়ের শব্দ", "Dice, moves & victory chimes"), Icons.Rounded.VolumeUp, AltaTerracotta, AltaTerracottaLight, settings.soundEnabled, viewModel::toggleSound, "settings_sound_switch")
                        HorizontalDivider(color = CourtyardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ToggleRow(AppStrings.pick(lang, "ব্যাকগ্রাউন্ড মিউজিক", "Background Music"), AppStrings.pick(lang, "কোমল দেশি সুর", "Soft village ambient tune"), Icons.Rounded.MusicNote, JamunaTeal, JamunaTealLight, settings.musicEnabled, viewModel::toggleMusic, "settings_music_switch")
                        HorizontalDivider(color = CourtyardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ToggleRow(AppStrings.pick(lang, "ভাইব্রেশন", "Vibration"), AppStrings.pick(lang, "ট্যাপ ও কাটায় হালকা কম্পন", "Haptic tap & capture feedback"), Icons.Rounded.Vibration, PaddyGreen, PaddyGreenLight, settings.vibrationEnabled, viewModel::toggleVibration, "settings_vibration_switch")
                        HorizontalDivider(color = CourtyardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ToggleRow(AppStrings.pick(lang, "অ্যানিমেশন", "Animations"), AppStrings.pick(lang, "স্মুথ চাকা, পাশা ও ইফেক্ট", "Smooth wheel, dice & effects"), Icons.Rounded.Animation, MarigoldDeep, MarigoldLight, settings.animationsEnabled, viewModel::toggleAnimations, "settings_anim_switch")
                    }
                }

                // Seasonal Themes (Optional date-based Deshi festival trims)
                RoundedDeshiCard(elevationDp = 3) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        ToggleRow(
                            AppStrings.pick(lang, "স্বয়ংক্রিয় উৎসবের সাজ", "Auto Seasonal Themes"),
                            AppStrings.pick(lang, "বৈশাখ, বর্ষা, পিঠা উৎসব, ঈদ ও বিজয় দিবস", "Boishakh, Rainy, Winter Pitha, Eid & Victory Day"),
                            Icons.Rounded.EmojiEvents,
                            AltaTerracotta,
                            AltaTerracottaLight,
                            settings.autoSeasonalTheme,
                            viewModel::toggleAutoSeasonalTheme,
                            "settings_auto_seasonal_switch",
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SeasonalThemeId.entries.forEach { t ->
                                val active = settings.seasonalThemeId == t
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) t.accent else CourtyardCard,
                                    border = BorderStroke(1.3.dp, if (active) t.accent else CourtyardBorder),
                                    onClick = { viewModel.setSeasonalThemeId(t) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("settings_season_${t.id}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Text(
                                            text = AppStrings.pick(lang, t.bnLabel, t.enLabel),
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

                // Assets & Audio Licences transparency note
                RoundedDeshiCard(elevationDp = 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = PaddyGreen, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = AppStrings.pick(
                                lang,
                                "অডিও ও নকশা: সকল সাউন্ড এফেক্ট ও বোর্ডের নকশা সম্পূর্ণ মৌলিক এবং অ্যাপের ভেতরেই তৈরি (কোনো কপিরাইটযুক্ত ফাইল নেই)।",
                                "Assets & Audio: All sound effects and board illustrations are original in-app synthesized/vector assets (no external copyrighted media).",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CourtyardInkSoft,
                        )
                    }
                }

                // Custom Game Settings (Quiz count/timer, Word timer)
                RoundedDeshiCard(elevationDp = 3) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ToggleRow(AppStrings.pick(lang, "কুইজ টাইমার", "Quiz Timer"), AppStrings.pick(lang, "প্রতি প্রশ্নে ১৫ সেকেন্ড সময়", "15s countdown per question"), Icons.Rounded.Timer, JamunaTeal, JamunaTealLight, settings.quizTimerEnabled, viewModel::toggleQuizTimer, "settings_quiz_timer_switch")
                        HorizontalDivider(color = CourtyardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(AppStrings.pick(lang, "কুইজ রাউন্ডে প্রশ্ন", "Questions per round"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, modifier = Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(5, 10, 15).forEach { count ->
                                    val active = settings.quizQuestionCount == count
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) JamunaTeal else CourtyardCard,
                                        border = BorderStroke(1.2.dp, if (active) JamunaTeal else CourtyardBorder),
                                        onClick = { viewModel.setQuizQuestionCount(count) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("settings_qcount_$count"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                            Text(formatCount(lang, count), style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else CourtyardInk)
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = CourtyardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ToggleRow(AppStrings.pick(lang, "শব্দ ধাঁধা টাইমার", "Word Puzzle Timer"), AppStrings.pick(lang, "ঐচ্ছিক সময় গণনা", "Optional elapsed timer"), Icons.Rounded.Timer, PaddyGreen, PaddyGreenLight, settings.wordTimerEnabled, viewModel::toggleWordTimer, "settings_word_timer_switch")
                    }
                }

                // Transaction history & Local Backup/Restore
                RoundedDeshiCard(elevationDp = 2) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TactileActionButton(
                            text = AppStrings.pick(lang, "কয়েন লেনদেন ইতিহাস", "Coin Transaction History"),
                            onClick = onOpenTransactions,
                            containerColor = JamunaTeal,
                            icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth().testTag("settings_transactions_button"),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TactileActionButton(
                                text = AppStrings.pick(lang, "ব্যাকআপ কপি", "Export Backup"),
                                onClick = {
                                    scope.launch {
                                        val json = viewModel.exportBackup()
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("NoirZoneBackup", json))
                                        backupText = json
                                        showBackupDialog = true
                                    }
                                },
                                containerColor = PaddyGreen,
                                icon = { Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f).testTag("settings_export_backup_button"),
                            )
                            TactileActionButton(
                                text = AppStrings.pick(lang, "রিস্টোর", "Restore"),
                                onClick = { backupText = ""; showBackupDialog = true },
                                containerColor = MarigoldDeep,
                                icon = { Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f).testTag("settings_restore_backup_button"),
                            )
                        }
                        Text(
                            text = AppStrings.pick(lang, "অফলাইন লোকাল ব্যাকআপ নিরাপত্তা চেকসাম দ্বারা সুরক্ষিত।", "Local backups are verified with SHA-256 checksums and won't downgrade coins."),
                            style = MaterialTheme.typography.bodySmall,
                            color = CourtyardInkSoft,
                        )
                    }
                }

                statusMsg?.let { (bn, en) ->
                    Surface(shape = RoundedCornerShape(14.dp), color = PaddyGreenLight, border = BorderStroke(1.dp, PaddyGreen), modifier = Modifier.fillMaxWidth()) {
                        Text(if (lang == AppLanguage.BANGLA) bn else en, color = PaddyGreen, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(12.dp))
                    }
                }

                // Reset progress card
                RoundedDeshiCard(elevationDp = 2, borderColor = WrongRed.copy(alpha = 0.35f)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(AppStrings.pick(lang, "ডেটা রিসেট", "Reset Progress"), style = MaterialTheme.typography.titleMedium, color = CourtyardInk)
                        Text(
                            AppStrings.pick(
                                lang,
                                "সব সংরক্ষিত খেলা, স্কোর ও কয়েন নতুন করে শুরু হবে (ভাষা ও সাউন্ড সেটিংস অক্ষত থাকবে)।",
                                "Clears saved games, scores, and coins while keeping language and audio settings.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CourtyardInkSoft,
                        )
                        TactileActionButton(
                            text = AppStrings.pick(lang, "সব অগ্রগতি মুছুন", "Reset All Progress"),
                            onClick = { showConfirmReset = true },
                            containerColor = WrongRed,
                            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth().testTag("settings_reset_button"),
                        )
                    }
                }

                RoundedDeshiCard(elevationDp = 1, onClick = { showRulesDialog = true }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(14.dp), color = JamunaTealLight, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Info, contentDescription = null, tint = JamunaTeal) }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(AppStrings.pick(lang, "খেলার নিয়ম ও সহায়তা", "Game Rules & Help"), style = MaterialTheme.typography.titleSmall, color = CourtyardInk, fontWeight = FontWeight.Bold)
                            Text(AppStrings.pick(lang, "লুডু, কুইজ, শব্দ ধাঁধা, ক্যারম ও সাপ-মই", "Ludo, Quiz, Word, Carrom & Snakes"), style = MaterialTheme.typography.bodySmall, color = CourtyardInkSoft)
                        }
                    }
                }

                RoundedDeshiCard(elevationDp = 1) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(14.dp), color = PaddyGreenLight, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.OfflinePin, contentDescription = null, tint = PaddyGreen) }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.pick(
                                    lang,
                                    "NOIR ZONE (সংস্করণ ${BuildConfig.VERSION_NAME})",
                                    "NOIR ZONE (v${BuildConfig.VERSION_NAME})",
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = CourtyardInk,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(AppStrings.offlineBadge(lang), style = MaterialTheme.typography.bodySmall, color = CourtyardInkSoft)
                        }
                    }
                }
            }

            if (onSelectTab != null) {
                NoirZoneBottomBar(
                    selectedTab = NoirZoneTab.SETTINGS,
                    onSelectTab = onSelectTab,
                )
            }
        }
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            containerColor = CourtyardCard,
            title = { Text(AppStrings.pick(lang, "খেলার নিয়মাবলি", "Game Rules & Info"), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(AppStrings.pick(lang, "• লুডু: ৬ পড়লে এবং বেসে গুটি থাকলে বের করা বাধ্যতামূলক। তারা ও শুরুর ঘর নিরাপদ।", "• Ludo: Rolling 6 makes leaving base compulsory. Star and start squares are safe."), style = MaterialTheme.typography.bodySmall, color = CourtyardInk)
                    Text(AppStrings.pick(lang, "• কুইজ: সঠিক উত্তরে কয়েন জিতুন এবং ৫০:৫০ হিন্ট ব্যবহার করুন।", "• Quiz: Earn coins for right answers and use 50:50 hints when stuck."), style = MaterialTheme.typography.bodySmall, color = CourtyardInk)
                    Text(AppStrings.pick(lang, "• শব্দ ধাঁধা: অক্ষর মিলিয়ে বাংলা শব্দ তৈরি করুন; প্রতিদিন নতুন চ্যালেঞ্জ।", "• Word Puzzle: Form Bangla words from clues; fresh daily challenge included."), style = MaterialTheme.typography.bodySmall, color = CourtyardInk)
                    Text(AppStrings.pick(lang, "• ক্যারম: স্ট্রাইকার টেনে শক্তি ঠিক করে ছাড়ুন। লাল কুইন কভার করলে বোনাস।", "• Carrom: Drag and release striker to aim; cover the Queen for bonus points."), style = MaterialTheme.typography.bodySmall, color = CourtyardInk)
                    Text(AppStrings.pick(lang, "• সাপ-মই: মইয়ে উঠুন, সাপ এড়িয়ে প্রথম ১০০ ঘরে পৌঁছান।", "• Snakes & Ladders: Climb ladders, avoid snakes, and reach 100 first."), style = MaterialTheme.typography.bodySmall, color = CourtyardInk)
                }
            },
            confirmButton = {
                TextButton(onClick = { showRulesDialog = false }) {
                    Text(AppStrings.close(lang), color = PaddyGreen, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = CourtyardCard,
            title = { Text(AppStrings.pick(lang, "লোকাল ব্যাকআপ ও রিস্টোর", "Local Backup & Restore"), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        AppStrings.pick(
                            lang,
                            "ব্যাকআপ কপি করা হয়েছে অথবা নিচে সংরক্ষিত ব্যাকআপ লেখা পেস্ট করে রিস্টোর করুন:",
                            "Backup JSON (copied to clipboard on export) or paste saved JSON below to restore:",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = backupText,
                        onValueChange = { backupText = it },
                        maxLines = 6,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(130.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (backupText.isNotBlank()) viewModel.importBackup(backupText.trim())
                        showBackupDialog = false
                    },
                ) {
                    Text(AppStrings.pick(lang, "রিস্টোর করুন", "Restore"), color = PaddyGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text(AppStrings.close(lang)) }
            },
        )
    }

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            containerColor = CourtyardCard,
            title = { Text(AppStrings.pick(lang, "সব অগ্রগতি মুছে ফেলবেন?", "Reset all progress?"), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    AppStrings.pick(
                        lang,
                        "এটি পূর্বাবস্থায় ফেরানো যাবে না। আপনার কয়েন পুনরায় ১২০-এ সেট হবে এবং সব ধাঁধা ও স্কোর মুছে যাবে।",
                        "This cannot be undone. Coins reset to 120 and all scores/levels are cleared.",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showConfirmReset = false; viewModel.resetProgress() }) {
                    Text(AppStrings.pick(lang, "মুছে ফেলুন", "Delete"), color = WrongRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReset = false }) { Text(AppStrings.cancel(lang), color = CourtyardInkSoft) }
            },
        )
    }
}

@Composable
private fun StatMiniCard(title: String, value: String, icon: ImageVector, accent: Color, softBg: Color, modifier: Modifier = Modifier) {
    RoundedDeshiCard(containerColor = softBg, borderColor = accent.copy(alpha = 0.3f), elevationDp = 2, modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(value, style = MaterialTheme.typography.headlineMedium, color = CourtyardInk)
                Text(title, style = MaterialTheme.typography.labelSmall, color = CourtyardInkSoft)
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, icon: ImageVector, accent: Color, softBg: Color, checked: Boolean, onCheckedChange: (Boolean) -> Unit, testTag: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(12.dp), color = softBg, modifier = Modifier.size(42.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp)) }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = CourtyardInk)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CourtyardInkSoft)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PaddyGreen),
            modifier = Modifier.testTag(testTag),
        )
    }
}
