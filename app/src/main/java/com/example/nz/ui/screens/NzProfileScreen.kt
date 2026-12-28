package com.example.nz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nz.core.AchievementState
import com.example.nz.core.AppLang
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzCatalog
import com.example.nz.core.NzSettings
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.core.RankTier
import com.example.nz.ui.components.NzCoinPill
import com.example.nz.ui.components.NzGameEmblem
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzProgressBar
import com.example.nz.ui.components.NzRankBadge
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.launch

@Composable
fun NzProfileScreen(
    snapshot: NzSnapshot,
    onRename: (String) -> Unit,
    onClaimAchievement: (String) -> Unit,
    onUpdateSettings: ((NzSettings) -> NzSettings) -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: suspend (String) -> Boolean,
    onResetData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var showEditName by remember { mutableStateOf(false) }
    var nameDraft by remember(snapshot.playerName) { mutableStateOf(snapshot.playerName) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupText by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLedgerDialog by remember { mutableStateOf(false) }

    val avatar = remember(snapshot.settings.activeAvatarId) {
        NzCatalog.avatars.firstOrNull { it.id == snapshot.settings.activeAvatarId } ?: NzCatalog.avatars.first()
    }
    val nextRank = snapshot.nextRank
    val rankFraction = if (nextRank == null) {
        1f
    } else {
        val span = (nextRank.minPoints - snapshot.rank.minPoints).coerceAtLeast(1)
        ((snapshot.rankPoints - snapshot.rank.minPoints).toFloat() / span).coerceIn(0f, 1f)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Player identity header
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(avatar.primaryHex), Color(avatar.secondaryHex)))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(avatar.glyph, fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        snapshot.playerName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = p.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    IconButton(onClick = { showEditName = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Name", tint = p.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    NzRankBadge(rank = snapshot.rank)
                                    Text(
                                        "Lv ${NzStrings.num(lang, snapshot.playerLevel)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = p.accent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            NzCoinPill(coins = snapshot.coins, onClick = { showLedgerDialog = true })
                        }

                        // XP bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    NzStrings.pick(lang, "Level Progress", "লেভেল অগ্রগতি"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = p.textSecondary,
                                )
                                Text(
                                    "${NzStrings.num(lang, snapshot.xpInCurrentLevel)} / ${NzStrings.num(lang, snapshot.xpForNextLevel)} XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = p.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            NzProgressBar(
                                fraction = snapshot.xpInCurrentLevel.toFloat() / snapshot.xpForNextLevel,
                                color = p.primary,
                                height = 8.dp,
                            )
                        }
                    }
                }
            }

            // Genuine-play-only Rank ladder
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                NzStrings.pick(lang, "Competitive Rank", "র‍্যাঙ্ক অগ্রগতি"),
                                style = MaterialTheme.typography.titleLarge,
                                color = p.textPrimary,
                            )
                            Text(
                                "${NzStrings.num(lang, snapshot.rankPoints)} pts",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(snapshot.rank.colorHex),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        NzProgressBar(fraction = rankFraction, color = Color(snapshot.rank.colorHex), height = 8.dp)
                        Text(
                            if (nextRank != null) {
                                NzStrings.pick(
                                    lang,
                                    "${nextRank.minPoints - snapshot.rankPoints} pts to ${nextRank.titleEn} • Earned strictly by playing (never purchasable)",
                                    "${NzStrings.rankTitle(lang, nextRank)} হতে আরও ${NzStrings.num(lang, nextRank.minPoints - snapshot.rankPoints)} পয়েন্ট • শুধু খেলেই অর্জিত",
                                )
                            } else {
                                NzStrings.pick(lang, "Maximum Legend rank reached!", "সর্বোচ্চ লিজেন্ড র‍্যাঙ্ক অর্জিত!")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RankTier.entries.forEach { tier ->
                                val reached = snapshot.rankPoints >= tier.minPoints
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (reached) Color(tier.colorHex).copy(alpha = 0.22f) else p.surfaceElevated,
                                    border = BorderStroke(1.dp, if (reached) Color(tier.colorHex) else p.glassBorder),
                                ) {
                                    Text(
                                        text = tier.titleEn.take(3).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (reached) Color(tier.colorHex) else p.textMuted,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 6.dp).fillMaxWidth(),
                                        maxLines = 1,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Overall Stats strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(NzStrings.pick(lang, "Matches", "ম্যাচ"), NzStrings.num(lang, snapshot.totalMatches), p.primary, Modifier.weight(1f))
                    StatTile(NzStrings.pick(lang, "Wins", "জয়"), NzStrings.num(lang, snapshot.totalWins), p.success, Modifier.weight(1f))
                    StatTile(NzStrings.pick(lang, "Stars", "স্টার"), NzStrings.num(lang, snapshot.totalStars), p.gold, Modifier.weight(1f))
                    StatTile(NzStrings.pick(lang, "Levels", "লেভেল"), NzStrings.num(lang, snapshot.totalCompletedLevels), p.accent, Modifier.weight(1f))
                }
            }

            // Per-game breakdown
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            NzStrings.pick(lang, "Game Statistics", "গেম পরিসংখ্যান"),
                            style = MaterialTheme.typography.titleLarge,
                            color = p.textPrimary,
                        )
                        GameId.entries.forEach { game ->
                            val gs = snapshot.gameStats[game]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                NzGameEmblem(game = game, size = 38.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(NzStrings.gameTitle(lang, game), style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                                    Text(
                                        NzStrings.pick(
                                            lang,
                                            "${gs?.wins ?: 0}W / ${gs?.played ?: 0}P • ${gs?.completedLevels ?: 0}/10 levels",
                                            "${NzStrings.num(lang, gs?.wins ?: 0)} জয় / ${NzStrings.num(lang, gs?.played ?: 0)} ম্যাচ • ${NzStrings.num(lang, gs?.completedLevels ?: 0)}/১০ লেভেল",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textSecondary,
                                    )
                                }
                                Text(
                                    "${NzStrings.num(lang, gs?.totalStars ?: 0)} ★",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (p.isLight) p.goldDeep else p.gold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // Achievements
            item {
                Text(
                    NzStrings.pick(lang, "Achievements", "অর্জনসমূহ"),
                    style = MaterialTheme.typography.titleLarge,
                    color = p.textPrimary,
                )
            }
            items(snapshot.achievements, key = { it.def.id }) { ach ->
                AchievementRow(ach = ach, onClaim = { onClaimAchievement(ach.def.id) })
            }

            // Settings
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            NzStrings.pick(lang, "Preferences", "সেটিংস"),
                            style = MaterialTheme.typography.titleLarge,
                            color = p.textPrimary,
                        )
                        Spacer(Modifier.height(6.dp))

                        // Language row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable {
                                    val nextLang = if (snapshot.settings.language == AppLang.ENGLISH) AppLang.BANGLA else AppLang.ENGLISH
                                    onUpdateSettings { it.copy(language = nextLang) }
                                }
                                .testTag("settings_language_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Language, null, tint = p.primary, modifier = Modifier.size(21.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(NzStrings.language(lang), style = MaterialTheme.typography.bodyLarge, color = p.textPrimary, modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = p.primarySoft,
                                border = BorderStroke(1.dp, p.primary.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    snapshot.settings.language.nativeName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = p.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }

                        SettingSwitchRow(Icons.Rounded.VolumeUp, NzStrings.sound(lang), snapshot.settings.soundEnabled) { on ->
                            onUpdateSettings { it.copy(soundEnabled = on) }
                        }
                        SettingSwitchRow(Icons.Rounded.MusicNote, NzStrings.music(lang), snapshot.settings.musicEnabled) { on ->
                            onUpdateSettings { it.copy(musicEnabled = on) }
                        }
                        SettingSwitchRow(Icons.Rounded.Vibration, NzStrings.haptics(lang), snapshot.settings.vibrationEnabled) { on ->
                            onUpdateSettings { it.copy(vibrationEnabled = on) }
                        }
                        SettingSwitchRow(Icons.Rounded.Waves, NzStrings.animations(lang), snapshot.settings.animationsEnabled) { on ->
                            onUpdateSettings { it.copy(animationsEnabled = on) }
                        }
                        SettingSwitchRow(Icons.Rounded.Timer, NzStrings.pick(lang, "Quiz Timer (15s)", "কুইজ টাইমার (১৫ সে.)"), snapshot.settings.quizTimerEnabled) { on ->
                            onUpdateSettings { it.copy(quizTimerEnabled = on) }
                        }
                    }
                }
            }

            // Data, Ledger & Reset
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            NzStrings.pick(lang, "Data & Backup", "ডেটা ও ব্যাকআপ"),
                            style = MaterialTheme.typography.titleLarge,
                            color = p.textPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NzTactileButton(
                                text = NzStrings.pick(lang, "Coin Ledger", "কয়েন হিসাব"),
                                onClick = { showLedgerDialog = true },
                                icon = Icons.Rounded.History,
                                containerColor = p.surfaceElevated,
                                contentColor = p.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            NzTactileButton(
                                text = NzStrings.pick(lang, "Backup", "ব্যাকআপ"),
                                onClick = {
                                    backupStatus = ""
                                    showBackupDialog = true
                                },
                                icon = Icons.Rounded.Backup,
                                containerColor = p.primary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        NzTactileButton(
                            text = NzStrings.pick(lang, "Reset All Progress", "সব ডেটা রিসেট"),
                            onClick = { showResetConfirm = true },
                            icon = Icons.Rounded.DeleteForever,
                            containerColor = p.danger.copy(alpha = 0.16f),
                            contentColor = p.danger,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Honest offline / sync note
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.surfaceElevated,
                    border = BorderStroke(1.dp, p.glassBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = p.textMuted, modifier = Modifier.size(18.dp))
                        Text(
                            NzStrings.pick(
                                lang,
                                "NOIR ZONE runs 100% offline with local Room storage and SHA-256 JSON backups. Cross-device cloud sync and online matchmaking require a dedicated backend server.",
                                "NOIR ZONE সম্পূর্ণ অফলাইনে স্থানীয় স্টোরেজ ও SHA-256 ব্যাকআপ সহ চলে। ক্লাউড সিঙ্ক ও অনলাইন ম্যাচমেকিংয়ের জন্য আলাদা সার্ভার প্রয়োজন।",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                }
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = p.surface,
            title = { Text(NzStrings.pick(lang, "Player Name", "খেলোয়াড়ের নাম"), color = p.textPrimary) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it.take(20) },
                    singleLine = true,
                    label = { Text(NzStrings.pick(lang, "Display name", "নাম লিখুন")) },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(nameDraft)
                    showEditName = false
                }) { Text(NzStrings.confirm(lang)) }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) { Text(NzStrings.cancel(lang)) }
            },
        )
    }

    if (showLedgerDialog) {
        AlertDialog(
            onDismissRequest = { showLedgerDialog = false },
            containerColor = p.surface,
            title = { Text(NzStrings.pick(lang, "Coin History", "কয়েন লেনদেনের ইতিহাস"), color = p.textPrimary) },
            text = {
                if (snapshot.transactions.isEmpty()) {
                    Text(
                        NzStrings.pick(lang, "No transactions yet.", "এখনো কোনো লেনদেন নেই।"),
                        color = p.textSecondary,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(snapshot.transactions, key = { it.id }) { tx ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    NzStrings.pick(lang, tx.reasonEn, tx.reasonBn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (tx.delta >= 0) "+${NzStrings.num(lang, tx.delta)}" else NzStrings.num(lang, tx.delta),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (tx.delta >= 0) p.success else p.danger,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLedgerDialog = false }) { Text(NzStrings.close(lang)) }
            },
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = p.surface,
            title = { Text(NzStrings.pick(lang, "SHA-256 Backup & Restore", "ব্যাকআপ ও রিস্টোর"), color = p.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = backupText,
                        onValueChange = { backupText = it },
                        label = { Text(NzStrings.pick(lang, "Backup JSON", "ব্যাকআপ JSON")) },
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                    )
                    if (backupStatus.isNotEmpty()) {
                        Text(backupStatus, style = MaterialTheme.typography.bodySmall, color = p.accent)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NzTactileButton(
                            text = NzStrings.pick(lang, "Export", "এক্সপোর্ট"),
                            onClick = {
                                scope.launch {
                                    val json = onExportBackup()
                                    backupText = json
                                    clipboard.setText(AnnotatedString(json))
                                    backupStatus = NzStrings.pick(lang, "Exported & copied!", "এক্সপোর্ট ও কপি হয়েছে!")
                                }
                            },
                            icon = Icons.Rounded.Backup,
                            modifier = Modifier.weight(1f),
                        )
                        NzTactileButton(
                            text = NzStrings.pick(lang, "Restore", "রিস্টোর"),
                            onClick = {
                                scope.launch {
                                    val ok = onImportBackup(backupText)
                                    backupStatus = if (ok) {
                                        NzStrings.pick(lang, "Backup restored!", "সফলভাবে রিস্টোর হয়েছে!")
                                    } else {
                                        NzStrings.pick(lang, "Invalid or tampered JSON.", "অবৈধ ব্যাকআপ ফাইল।")
                                    }
                                }
                            },
                            icon = Icons.Rounded.Restore,
                            containerColor = p.accent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text(NzStrings.close(lang)) }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = p.surface,
            title = { Text(NzStrings.pick(lang, "Reset All Data?", "সব ডেটা মুছে ফেলবেন?"), color = p.textPrimary) },
            text = {
                Text(
                    NzStrings.pick(
                        lang,
                        "This permanently resets coins, levels, missions, achievements, and history on this device.",
                        "এটি এই ডিভাইসের কয়েন, লেভেল, মিশন, অর্জন ও ইতিহাস স্থায়ীভাবে মুছে ফেলবে।",
                    ),
                    color = p.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onResetData()
                    showResetConfirm = false
                }) { Text(NzStrings.confirm(lang), color = p.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(NzStrings.cancel(lang)) }
            },
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    NzGlassCard(modifier = modifier, cornerRadius = 18.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.textSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun AchievementRow(
    ach: AchievementState,
    onClaim: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val accent = Color(ach.def.accentHex)
    NzGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (ach.isUnlocked && !ach.claimed) accent.copy(alpha = 0.65f) else p.glassBorder,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = if (ach.isUnlocked) 0.24f else 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.EmojiEvents, null, tint = if (ach.isUnlocked) accent else p.textMuted, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(NzStrings.pick(lang, ach.def.titleEn, ach.def.titleBn), style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                Text(NzStrings.pick(lang, ach.def.descEn, ach.def.descBn), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                NzProgressBar(fraction = ach.fraction, color = accent, height = 5.dp)
            }
            when {
                ach.claimed -> Icon(Icons.Rounded.CheckCircle, null, tint = p.success, modifier = Modifier.size(22.dp))
                ach.isUnlocked -> NzTactileButton(
                    text = "+${NzStrings.num(lang, ach.def.rewardCoins)}",
                    onClick = onClaim,
                    containerColor = p.success,
                )
                else -> Text(
                    "${NzStrings.num(lang, ach.progress)}/${NzStrings.num(lang, ach.def.target)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val p = LocalNzPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = p.textSecondary, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = p.textPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
