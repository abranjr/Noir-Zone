package com.example.nz.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.nz.core.AchievementState
import com.example.nz.core.AppLang
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzLeaderboard
import com.example.nz.core.NzRankBand
import com.example.nz.core.NzRankSystem
import com.example.nz.core.NzSettings
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStoreCatalog
import com.example.nz.core.NzStrings
import com.example.nz.core.StoreItem
import com.example.nz.core.StoreSlot
import com.example.nz.ui.components.NzAvatarView
import com.example.nz.ui.components.NzCoinPill
import com.example.nz.ui.components.NzGameEmblem
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzProgressBar
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.glass.NzIosAlertDialog
import com.example.nz.ui.glass.NzIosDivider
import com.example.nz.ui.glass.NzIosGroupedSection
import com.example.nz.ui.glass.NzIosSettingsRow
import com.example.nz.ui.glass.NzIosSheetHandle
import com.example.nz.ui.glass.NzIosSlider
import com.example.nz.ui.glass.NzIosSwitch
import com.example.nz.ui.glass.NzIosTextField
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Native iOS-style Profile & Settings screen:
 *  - Editable display name, equipped Profile BG / Frame / Title / Name Color
 *  - Gallery photo (zero-permission PickVisualMedia) & Camera photo (runtime CAMERA permission)
 *    with interactive circular Crop & Zoom saved offline to filesDir/profile_photo.jpg
 *  - All 25 built-in nature avatars (Free 8, Store 8, Rank 6, 7-Day Streak 2, Legend Phoenix 1)
 *  - Shared 17-rank / 600-star ladder, Season timer/reset info, Protection Card status
 *  - Match History (win rate, best streak, highest rank), Offline Leaderboard with bot rivals
 *  - Light/Dark mode switch, Reduce Motion switch, Audio/Language toggles, Backup/Restore
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NzProfileScreen(
    snapshot: NzSnapshot,
    onRename: (String) -> Unit,
    onPhotoSaved: (String?) -> Unit,
    onEquipOrBuyAvatar: (String) -> Unit,
    onClaimAchievement: (String) -> Unit,
    onUpdateSettings: ((NzSettings) -> NzSettings) -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: suspend (String) -> Boolean,
    onResetData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var showEditName by remember { mutableStateOf(false) }
    var nameDraft by remember(snapshot.playerName) { mutableStateOf(snapshot.playerName) }
    var showPhotoSheet by remember { mutableStateOf(false) }
    var showAvatarSheet by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cameraNotice by remember { mutableStateOf<String?>(null) }
    var showLeaderboardSheet by remember { mutableStateOf(false) }
    var showRankLadderSheet by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupText by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLedgerDialog by remember { mutableStateOf(false) }

    // Zero-permission Photo Picker (Play Policy compliant)
    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = decodeBitmapFromUri(context, uri)
                if (bmp != null) pendingCropBitmap = bmp
            }
        }
    }

    // Camera capture preview (uses runtime CAMERA permission)
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bmp: Bitmap? ->
        if (bmp != null) pendingCropBitmap = bmp
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            cameraNotice = null
            cameraLauncher.launch(null)
        } else {
            cameraNotice = NzStrings.pick(
                lang,
                "Camera permission denied. You can still pick a photo from Gallery or use a nature avatar.",
                "ক্যামেরা অনুমতি দেওয়া হয়নি। আপনি গ্যালারি থেকে ছবি বা অ্যাভাটার ব্যবহার করতে পারেন।",
            )
        }
    }

    val profileBgItem = NzStoreCatalog.byId[snapshot.equippedId(StoreSlot.PROFILE_BG)]
    val titleItem = NzStoreCatalog.byId[snapshot.equippedId(StoreSlot.TITLE)]
    val nameColorItem = NzStoreCatalog.byId[snapshot.equippedId(StoreSlot.NAME_COLOR)]
    val displayNameColor = if (nameColorItem != null && nameColorItem.id != "nc_default") {
        Color(nameColorItem.primaryHex)
    } else {
        p.textPrimary
    }

    val rank = snapshot.rankPosition
    val bandColor = Color(rank.band.colorHex)
    val leaderboardPreview = remember(snapshot.rankStarsTotal, snapshot.playerName, snapshot.profilePhotoPath, snapshot.equippedItems) {
        NzLeaderboard.build(snapshot)
    }
    val playerRankIdx = leaderboardPreview.firstOrNull { it.isPlayer }?.rankIndex ?: 1

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = NzStrings.tabProfile(lang),
                    style = MaterialTheme.typography.displaySmall,
                    color = p.textPrimary,
                )
            }

            // Player Identity Card with equipped profile BG, Frame, Title, Name Color & Photo/Avatar
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    val headerBrush = if (profileBgItem != null && profileBgItem.id != "pb_clean") {
                        Brush.linearGradient(
                            listOf(
                                Color(profileBgItem.primaryHex).copy(alpha = if (p.isLight) 0.90f else 0.30f),
                                Color(profileBgItem.secondaryHex).copy(alpha = if (p.isLight) 0.90f else 0.22f),
                            ),
                        )
                    } else {
                        Brush.linearGradient(listOf(p.surface, p.surface))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerBrush)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clickable { showPhotoSheet = true }
                                    .testTag("profile_avatar_btn"),
                            ) {
                                NzAvatarView(
                                    avatarItemId = snapshot.equippedId(StoreSlot.AVATAR),
                                    photoPath = snapshot.profilePhotoPath,
                                    frameItemId = snapshot.equippedId(StoreSlot.FRAME),
                                    rankBand = rank.band,
                                    size = 76.dp,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        snapshot.playerName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = displayNameColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    IconButton(onClick = { showEditName = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Name", tint = p.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = "${NzStrings.pick(lang, rank.labelEn, rank.labelBn)} • ${titleItem?.let { NzStrings.pick(lang, it.nameEn, it.nameBn) } ?: "Player"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = bandColor,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = NzStrings.pick(lang, "Leaderboard #$playerRankIdx (offline)", "র‍্যাঙ্কিং #$playerRankIdx (অফলাইন)"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textSecondary,
                                )
                            }
                            NzCoinPill(coins = snapshot.coins, onClick = { showLedgerDialog = true })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NzTactileButton(
                                text = NzStrings.pick(lang, "Photo", "ছবি"),
                                icon = Icons.Rounded.CameraAlt,
                                containerColor = p.primary,
                                onClick = { showPhotoSheet = true },
                                modifier = Modifier.weight(1f).testTag("profile_photo_btn"),
                            )
                            NzTactileButton(
                                text = NzStrings.pick(lang, "Avatars (25)", "অ্যাভাটার (২৫)"),
                                icon = Icons.Rounded.EmojiEvents,
                                containerColor = p.surfaceElevated,
                                contentColor = p.textPrimary,
                                onClick = { showAvatarSheet = true },
                                modifier = Modifier.weight(1f).testTag("profile_avatars_btn"),
                            )
                        }

                        cameraNotice?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = p.danger)
                        }
                    }
                }
            }

            // Rank & Season Progress Card
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(rank.band.glyph, fontSize = 24.sp)
                                Column {
                                    Text(
                                        NzStrings.pick(lang, rank.labelEn, rank.labelBn),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = bandColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        NzStrings.pick(
                                            lang,
                                            "Season ${NzRankSystem.seasonLabel(snapshot.seasonId)} • Resets every 3 months",
                                            "সিজন ${NzRankSystem.seasonLabel(snapshot.seasonId)} • প্রতি ৩ মাসে রিসেট",
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.textSecondary,
                                    )
                                }
                            }
                            TextButton(onClick = { showRankLadderSheet = true }) {
                                Text(NzStrings.pick(lang, "All 17", "সব ১৭"))
                            }
                        }

                        NzProgressBar(
                            fraction = snapshot.rankStarsTotal.toFloat() / NzRankSystem.TOTAL_STARS_TO_LEGEND,
                            color = bandColor,
                            height = 9.dp,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "${NzStrings.num(lang, snapshot.rankStarsTotal)} / ${NzStrings.num(lang, NzRankSystem.TOTAL_STARS_TO_LEGEND)} ★",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                NzStrings.pick(
                                    lang,
                                    "Peak: ${snapshot.highestRankPosition.labelEn}",
                                    "সর্বোচ্চ: ${snapshot.highestRankPosition.labelBn}",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textSecondary,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = p.primarySoft,
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Shield, null, tint = p.primary, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text(
                                            NzStrings.pick(lang, "Protection Cards", "প্রোটেকশন কার্ড"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.textSecondary,
                                        )
                                        Text(
                                            if (snapshot.canUseProtectionToday) "${snapshot.protectionCards} ready today" else "${snapshot.protectionCards} (1/day max)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = p.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = if (snapshot.legendPrizeActive) p.gold.copy(alpha = 0.18f) else p.surfaceElevated,
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        NzStrings.pick(lang, "Legend Prize", "লিজেন্ড পুরস্কার"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.textSecondary,
                                    )
                                    Text(
                                        if (snapshot.legendPrizeActive) "👑 Active!" else "Seasonal Exclusive",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (snapshot.legendPrizeActive) p.goldDeep else p.textMuted,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        if (snapshot.clockRollbackDetected) {
                            Text(
                                NzStrings.pick(
                                    lang,
                                    "Warning: Device clock moved backwards. Season/daily resets & protection cards are paused.",
                                    "সতর্কতা: ফোনের তারিখ পিছিয়ে গেছে। সিজন ও দৈনিক পুরস্কার স্থগিত।",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.danger,
                            )
                        }
                    }
                }
            }

            // Stats Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(NzStrings.pick(lang, "Win Rate", "জয়ের হার"), "${snapshot.winRatePercent}%", p.success, Modifier.weight(1f))
                    StatTile(NzStrings.pick(lang, "Best Streak", "সেরা ধারা"), "${snapshot.bestWinStreak}", p.carromAmber, Modifier.weight(1f))
                    StatTile(NzStrings.pick(lang, "Matches", "ম্যাচ"), "${snapshot.totalMatches}", p.primary, Modifier.weight(1f))
                    StatTile(NzStrings.pick(lang, "Wins", "জয়"), "${snapshot.totalWins}", p.wordViolet, Modifier.weight(1f))
                }
            }

            // Offline Leaderboard button card
            item {
                NzGlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("profile_leaderboard_btn"),
                    cornerRadius = 20.dp,
                    onClick = { showLeaderboardSheet = true },
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.gold.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Leaderboard, null, tint = p.goldDeep, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(NzStrings.pick(lang, "Offline Leaderboard", "অফলাইন লিডারবোর্ড"), style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                            Text(NzStrings.pick(lang, "You are #$playerRankIdx vs local rivals", "স্থানীয় প্রতিযোগীদের মধ্যে আপনি #$playerRankIdx"), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                        }
                        Text(NzStrings.pick(lang, "View", "দেখুন"), style = MaterialTheme.typography.labelLarge, color = p.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Recent Match History
            if (snapshot.recentPlays.isNotEmpty()) {
                item {
                    NzGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(NzStrings.pick(lang, "Recent Match History", "সাম্প্রতিক ম্যাচ"), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                            snapshot.recentPlays.take(6).forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    NzGameEmblem(game = entry.gameId, size = 34.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            NzStrings.gameTitle(lang, entry.gameId),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = p.textPrimary,
                                        )
                                        Text(
                                            if (entry.won) NzStrings.pick(lang, "Victory • Score ${entry.score}", "জয় • স্কোর ${entry.score}")
                                            else NzStrings.pick(lang, "Defeat • Score ${entry.score}", "পরাজয় • স্কোর ${entry.score}"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.textSecondary,
                                        )
                                    }
                                    val deltaLabel = when {
                                        entry.protectionUsed -> "Protected"
                                        entry.starDelta > 0 -> "+${entry.starDelta}★"
                                        entry.starDelta < 0 -> "${entry.starDelta}★"
                                        else -> "0★"
                                    }
                                    val deltaColor = when {
                                        entry.protectionUsed -> p.primary
                                        entry.starDelta > 0 -> p.success
                                        entry.starDelta < 0 -> p.danger
                                        else -> p.textMuted
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = deltaColor.copy(alpha = 0.14f)) {
                                        Text(
                                            deltaLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = deltaColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Per-game breakdown
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(NzStrings.pick(lang, "Game Breakdown", "গেম পরিসংখ্যান"), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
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
                                        "${gs?.wins ?: 0}W / ${gs?.played ?: 0}P • ${gs?.winRatePercent ?: 0}% win rate",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textSecondary,
                                    )
                                }
                                Text(
                                    "Best ${gs?.bestScore ?: 0}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = p.primary,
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

            // Settings (Authentic iOS Inset Grouped section with tinted icons & iOS switches)
            item {
                NzIosGroupedSection(title = NzStrings.pick(lang, "Settings", "সেটিংস")) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        iconBg = Color(0xFF5856D6),
                        label = NzStrings.pick(lang, "Dark Mode", "ডার্ক মোড"),
                        checked = snapshot.settings.isDarkMode,
                        testTag = "settings_dark_mode_switch",
                    ) { on ->
                        onUpdateSettings { it.copy(isDarkMode = on) }
                    }
                    NzIosDivider(indentStart = 58.dp)

                    SettingSwitchRow(
                        icon = Icons.Rounded.MotionPhotosOff,
                        iconBg = Color(0xFF8E8E93),
                        label = NzStrings.pick(lang, "Reduce Motion", "অ্যানিমেশন কমান"),
                        checked = snapshot.settings.reduceMotion,
                        testTag = "settings_reduce_motion_switch",
                    ) { on ->
                        onUpdateSettings { it.copy(reduceMotion = on) }
                    }
                    NzIosDivider(indentStart = 58.dp)

                    Box(modifier = Modifier.testTag("settings_language_toggle")) {
                        NzIosSettingsRow(
                            title = NzStrings.language(lang),
                            icon = Icons.Rounded.Language,
                            iconTint = p.primary,
                            trailingText = snapshot.settings.language.nativeName,
                            showChevron = true,
                            onClick = {
                                val nextLang = if (snapshot.settings.language == AppLang.ENGLISH) AppLang.BANGLA else AppLang.ENGLISH
                                onUpdateSettings { it.copy(language = nextLang) }
                            },
                        )
                    }
                    NzIosDivider(indentStart = 58.dp)

                    SettingSwitchRow(
                        icon = Icons.Rounded.VolumeUp,
                        iconBg = Color(0xFFFF9500),
                        label = NzStrings.sound(lang),
                        checked = snapshot.settings.soundEnabled,
                    ) { on ->
                        onUpdateSettings { it.copy(soundEnabled = on) }
                    }
                    NzIosDivider(indentStart = 58.dp)

                    SettingSwitchRow(
                        icon = Icons.Rounded.MusicNote,
                        iconBg = Color(0xFFFF2D55),
                        label = NzStrings.music(lang),
                        checked = snapshot.settings.musicEnabled,
                    ) { on ->
                        onUpdateSettings { it.copy(musicEnabled = on) }
                    }
                    NzIosDivider(indentStart = 58.dp)

                    SettingSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        iconBg = Color(0xFF34C759),
                        label = NzStrings.haptics(lang),
                        checked = snapshot.settings.vibrationEnabled,
                    ) { on ->
                        onUpdateSettings { it.copy(vibrationEnabled = on) }
                    }
                    NzIosDivider(indentStart = 58.dp)

                    SettingSwitchRow(
                        icon = Icons.Rounded.Waves,
                        iconBg = Color(0xFF32ADE6),
                        label = NzStrings.animations(lang),
                        checked = snapshot.settings.animationsEnabled,
                    ) { on ->
                        onUpdateSettings { it.copy(animationsEnabled = on) }
                    }
                    NzIosDivider(indentStart = 58.dp)

                    SettingSwitchRow(
                        icon = Icons.Rounded.Timer,
                        iconBg = Color(0xFFAF52DE),
                        label = NzStrings.pick(lang, "Quiz Timer", "কুইজ টাইমার"),
                        checked = snapshot.settings.quizTimerEnabled,
                    ) { on ->
                        onUpdateSettings { it.copy(quizTimerEnabled = on) }
                    }
                }
            }

            // Data, Ledger & Backup
            item {
                NzGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(NzStrings.pick(lang, "Data & Backup", "ডেটা ও ব্যাকআপ"), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                onClick = { backupStatus = ""; showBackupDialog = true },
                                icon = Icons.Rounded.Backup,
                                containerColor = p.primary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        NzTactileButton(
                            text = NzStrings.pick(lang, "Reset All Progress", "সব ডেটা রিসেট"),
                            onClick = { showResetConfirm = true },
                            icon = Icons.Rounded.DeleteForever,
                            containerColor = p.danger.copy(alpha = 0.14f),
                            contentColor = p.danger,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.surfaceElevated,
                    border = BorderStroke(0.8.dp, p.glassBorder),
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
                                "Noir Zone runs 100% offline. Photos, avatars, ranks, coins, and SHA-256 backups stay private on your device.",
                                "Noir Zone ১০০% অফলাইনে চলে। ছবি, অ্যাভাটার, র‍্যাঙ্ক, কয়েন ও ব্যাকআপ সম্পূর্ণ আপনার ফোনেই সংরক্ষিত থাকে।",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                }
            }
        }
    }

    // ── Profile Photo Source Sheet ──
    if (showPhotoSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPhotoSheet = false },
            sheetState = sheetState,
            containerColor = if (p.isLight) Color(0xFFF2F2F7) else Color(0xFF1C1C1E),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { NzIosSheetHandle() },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(NzStrings.pick(lang, "Profile Photo", "প্রোফাইল ছবি"), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                NzTactileButton(
                    text = NzStrings.pick(lang, "Choose from Gallery", "গ্যালারি থেকে নিন"),
                    icon = Icons.Rounded.PhotoLibrary,
                    onClick = {
                        showPhotoSheet = false
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                NzTactileButton(
                    text = NzStrings.pick(lang, "Take Photo with Camera", "ক্যামেরায় ছবি তুলুন"),
                    icon = Icons.Rounded.CameraAlt,
                    containerColor = p.surfaceElevated,
                    contentColor = p.textPrimary,
                    onClick = {
                        showPhotoSheet = false
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            cameraLauncher.launch(null)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!snapshot.profilePhotoPath.isNullOrBlank()) {
                    NzTactileButton(
                        text = NzStrings.pick(lang, "Remove Photo (Use Avatar)", "ছবি সরিয়ে অ্যাভাটার ব্যবহার করুন"),
                        icon = Icons.Rounded.DeleteForever,
                        containerColor = p.danger.copy(alpha = 0.14f),
                        contentColor = p.danger,
                        onClick = {
                            showPhotoSheet = false
                            runCatching { File(snapshot.profilePhotoPath).delete() }
                            onPhotoSaved(null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    // ── Circular Crop & Zoom Dialog ──
    pendingCropBitmap?.let { sourceBmp ->
        PhotoCropZoomDialog(
            bitmap = sourceBmp,
            onDismiss = { pendingCropBitmap = null },
            onSave = { cropped ->
                pendingCropBitmap = null
                scope.launch {
                    val savedPath = withContext(Dispatchers.IO) {
                        val outFile = File(context.filesDir, "profile_photo_${System.currentTimeMillis()}.jpg")
                        // Clean older photo files
                        context.filesDir.listFiles { f -> f.name.startsWith("profile_photo") && f.name != outFile.name }?.forEach { it.delete() }
                        FileOutputStream(outFile).use { fos ->
                            cropped.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                        }
                        outFile.absolutePath
                    }
                    onPhotoSaved(savedPath)
                }
            },
        )
    }

    // ── 25 Nature Avatars Picker Bottom Sheet ──
    if (showAvatarSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAvatarSheet = false },
            sheetState = sheetState,
            containerColor = if (p.isLight) Color(0xFFF2F2F7) else Color(0xFF1C1C1E),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { NzIosSheetHandle() },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(NzStrings.pick(lang, "Nature Avatars (25)", "প্রকৃতি অ্যাভাটার (২৫)"), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                Text(
                    NzStrings.pick(lang, "8 free • 8 store • 6 rank • 2 streak • 1 seasonal Legend Phoenix", "৮ ফ্রি • ৮ স্টোর • ৬ র‍্যাঙ্ক • ২ স্ট্রিক • ১ লিজেন্ড ফিনিক্স"),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textSecondary,
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.heightIn(max = 380.dp),
                ) {
                    items(NzStoreCatalog.allNatureAvatars, key = { it.id }) { av ->
                        val owned = av.id in snapshot.ownedStoreItems
                        val active = snapshot.equippedId(StoreSlot.AVATAR) == av.id && snapshot.profilePhotoPath.isNullOrBlank()
                        AvatarPickerTile(
                            item = av,
                            owned = owned,
                            active = active,
                            onClick = {
                                if (owned) {
                                    onPhotoSaved(null)
                                    onEquipOrBuyAvatar(av.id)
                                    showAvatarSheet = false
                                } else if (!av.isRankReward && !av.isStreakReward && !av.isLegendExclusive) {
                                    onEquipOrBuyAvatar(av.id)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    // ── Offline Leaderboard Modal Sheet ──
    if (showLeaderboardSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLeaderboardSheet = false },
            sheetState = sheetState,
            containerColor = if (p.isLight) Color(0xFFF2F2F7) else Color(0xFF1C1C1E),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { NzIosSheetHandle() },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(NzStrings.pick(lang, "Offline Leaderboard", "অফলাইন লিডারবোর্ড"), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                Text(NzStrings.pick(lang, "Season ${NzRankSystem.seasonLabel(snapshot.seasonId)} • Local bot rivals", "সিজন ${NzRankSystem.seasonLabel(snapshot.seasonId)} • অফলাইন প্রতিযোগী"), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(leaderboardPreview, key = { "${it.rankIndex}_${it.name}" }) { entry ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (entry.isPlayer) p.primarySoft else p.surfaceElevated,
                            border = BorderStroke(if (entry.isPlayer) 1.2.dp else 0.6.dp, if (entry.isPlayer) p.primary else p.glassBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    "#${entry.rankIndex}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (entry.rankIndex <= 3) p.goldDeep else p.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(30.dp),
                                )
                                if (entry.isPlayer) {
                                    NzAvatarView(
                                        avatarItemId = snapshot.equippedId(StoreSlot.AVATAR),
                                        photoPath = entry.photoPath,
                                        frameItemId = entry.frameId,
                                        rankBand = entry.rankPos.band,
                                        size = 40.dp,
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(entry.avatarColorHex)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(entry.avatarGlyph, fontSize = 20.sp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (entry.isPlayer) "${entry.name} (You)" else entry.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = p.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${entry.rankPos.labelEn} • ${entry.winRatePercent}% WR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(entry.rankPos.band.colorHex),
                                    )
                                }
                                Text(
                                    "${entry.totalStars}★",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = p.goldDeep,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ── All 17 Ranks Sheet ──
    if (showRankLadderSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRankLadderSheet = false },
            sheetState = sheetState,
            containerColor = if (p.isLight) Color(0xFFF2F2F7) else Color(0xFF1C1C1E),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { NzIosSheetHandle() },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(NzStrings.pick(lang, "17 Ranks • 600 Stars Total", "১৭টি র‍্যাঙ্ক • মোট ৬০০ স্টার"), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                Text(NzStrings.pick(lang, "3-win bonus applies only in Bronze–Gold.", "৩-জয়ের বোনাস শুধু ব্রোঞ্জ থেকে গোল্ড পর্যন্ত।"), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(NzRankBand.entries, key = { it.id }) { b ->
                        val active = b == rank.band
                        val reached = rank.band.ordinal >= b.ordinal
                        val c = Color(b.colorHex)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) c.copy(alpha = 0.20f) else p.surfaceElevated,
                            border = BorderStroke(if (active) 1.4.dp else 0.5.dp, if (active) c else p.glassBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(b.glyph, fontSize = 20.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        NzStrings.pick(lang, b.titleEn, b.titleBn),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (reached) c else p.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        if (b.isFinal) "600 stars • Seasonal Grand Prize" else "5 levels × ${b.starsPerLevel} stars/level",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.textSecondary,
                                    )
                                }
                                Text("+${b.rankUpCoins}", style = MaterialTheme.typography.labelMedium, color = p.goldDeep, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditName) {
        NzIosAlertDialog(
            onDismissRequest = { showEditName = false },
            title = NzStrings.pick(lang, "Player Name", "খেলোয়াড়ের নাম"),
            confirmText = NzStrings.confirm(lang),
            onConfirm = { onRename(nameDraft); showEditName = false },
            dismissText = NzStrings.cancel(lang),
            onDismiss = { showEditName = false },
            bodyContent = {
                NzIosTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it.take(20) },
                    placeholder = NzStrings.pick(lang, "Display name", "নাম লিখুন"),
                    singleLine = true,
                )
            },
        )
    }

    if (showLedgerDialog) {
        NzIosAlertDialog(
            onDismissRequest = { showLedgerDialog = false },
            title = NzStrings.pick(lang, "Coin History", "কয়েন লেনদেনের ইতিহাস"),
            message = if (snapshot.transactions.isEmpty()) NzStrings.pick(lang, "No transactions yet.", "এখনো কোনো লেনদেন নেই।") else null,
            confirmText = NzStrings.close(lang),
            onConfirm = { showLedgerDialog = false },
            bodyContent = if (snapshot.transactions.isEmpty()) null else {
                {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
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
                                    if (tx.delta >= 0) "+${tx.delta}" else "${tx.delta}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (tx.delta >= 0) p.success else p.danger,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            },
        )
    }

    if (showBackupDialog) {
        NzIosAlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = NzStrings.pick(lang, "SHA-256 Backup & Restore", "ব্যাকআপ ও রিস্টোর"),
            confirmText = NzStrings.close(lang),
            onConfirm = { showBackupDialog = false },
            bodyContent = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NzIosTextField(
                        value = backupText,
                        onValueChange = { backupText = it },
                        placeholder = "Backup JSON",
                        singleLine = false,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().height(112.dp),
                    )
                    if (backupStatus.isNotEmpty()) {
                        Text(
                            backupStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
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
                                    backupStatus = if (ok) NzStrings.pick(lang, "Restored!", "রিস্টোর হয়েছে!") else NzStrings.pick(lang, "Invalid backup.", "অবৈধ ফাইল।")
                                }
                            },
                            icon = Icons.Rounded.Restore,
                            containerColor = p.accent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            },
        )
    }

    if (showResetConfirm) {
        NzIosAlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = NzStrings.pick(lang, "Reset All Data?", "সব ডেটা মুছে ফেলবেন?"),
            message = NzStrings.pick(lang, "This clears local coins, ranks, levels, and purchases.", "এটি স্থানীয় সব ডেটা মুছে ফেলবে।"),
            confirmText = NzStrings.confirm(lang),
            onConfirm = { onResetData(); showResetConfirm = false },
            dismissText = NzStrings.cancel(lang),
            onDismiss = { showResetConfirm = false },
            isDestructive = true,
        )
    }
}

@Composable
private fun AvatarPickerTile(
    item: StoreItem,
    owned: Boolean,
    active: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalNzPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(item.primaryHex), Color(item.secondaryHex))))
                    .then(
                        if (active) Modifier.background(Color.Transparent) else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(item.glyph, fontSize = 27.sp)
            }
            if (active) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color.Transparent),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(p.primary, style = Stroke(3.dp.toPx()))
                    }
                }
            }
            if (!owned) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        Text(
            item.nameEn,
            style = MaterialTheme.typography.labelSmall,
            color = p.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            when {
                active -> "Active"
                owned -> "Owned"
                item.isLegendExclusive -> "Legend"
                item.isRankReward -> item.requiredRank?.titleEn ?: "Rank"
                item.isStreakReward -> "7d Streak"
                else -> "${item.price}c"
            },
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = if (owned) p.primary else p.textMuted,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun PhotoCropZoomDialog(
    bitmap: Bitmap,
    onDismiss: () -> Unit,
    onSave: (Bitmap) -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    NzIosAlertDialog(
        onDismissRequest = onDismiss,
        title = NzStrings.pick(lang, "Crop & Zoom Photo", "ছবি ক্রপ ও জুম করুন"),
        confirmText = NzStrings.pick(lang, "Save Photo", "সংরক্ষণ করুন"),
        onConfirm = {
            val out = cropCenterSquare(bitmap, zoom, offsetX, offsetY)
            onSave(out)
        },
        dismissText = NzStrings.cancel(lang),
        onDismiss = onDismiss,
        bodyContent = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                offsetX = (offsetX + drag.x).coerceIn(-160f, 160f)
                                offsetY = (offsetY + drag.y).coerceIn(-160f, 160f)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Crop preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = offsetX
                                translationY = offsetY
                            },
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(Color.White.copy(alpha = 0.85f), style = Stroke(3.dp.toPx()))
                    }
                }
                Text(
                    NzStrings.pick(lang, "Drag to reposition, slide to zoom", "টেনে সরান, স্লাইডারে জুম করুন"),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textSecondary,
                    textAlign = TextAlign.Center,
                )
                NzIosSlider(
                    value = zoom,
                    onValueChange = { zoom = it },
                    valueRange = 1f..3f,
                )
            }
        },
    )
}

private suspend fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val raw = BitmapFactory.decodeStream(stream) ?: return@runCatching null
            val maxDim = 960
            val scale = min(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
            if (scale < 1f) {
                Bitmap.createScaledBitmap(raw, (raw.width * scale).roundToInt(), (raw.height * scale).roundToInt(), true)
            } else {
                raw
            }
        }
    }.getOrNull()
}

private fun cropCenterSquare(src: Bitmap, zoom: Float, panX: Float, panY: Float): Bitmap {
    val baseSize = min(src.width, src.height).toFloat()
    val cropSize = (baseSize / zoom.coerceAtLeast(1f)).roundToInt().coerceIn(32, min(src.width, src.height))
    val factor = baseSize / 220f
    val cx = (src.width / 2f) - (panX * factor / zoom)
    val cy = (src.height / 2f) - (panY * factor / zoom)
    val left = (cx - cropSize / 2f).roundToInt().coerceIn(0, (src.width - cropSize).coerceAtLeast(0))
    val top = (cy - cropSize / 2f).roundToInt().coerceIn(0, (src.height - cropSize).coerceAtLeast(0))
    val cropped = Bitmap.createBitmap(src, left, top, cropSize, cropSize)
    return Bitmap.createScaledBitmap(cropped, 384, 384, true)
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalNzPalette.current
    NzGlassCard(modifier = modifier, cornerRadius = 18.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.textSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun AchievementRow(ach: AchievementState, onClaim: () -> Unit) {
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
                    .background(accent.copy(alpha = if (ach.isUnlocked) 0.20f else 0.08f)),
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
                ach.isUnlocked -> NzTactileButton(text = "+${ach.def.rewardCoins}", onClick = onClaim, containerColor = p.success)
                else -> Text("${ach.progress}/${ach.def.target}", style = MaterialTheme.typography.labelSmall, color = p.textMuted, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconBg: Color,
    label: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    NzIosSettingsRow(
        title = label,
        icon = icon,
        iconTint = iconBg,
        trailing = {
            NzIosSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
            )
        },
    )
}
