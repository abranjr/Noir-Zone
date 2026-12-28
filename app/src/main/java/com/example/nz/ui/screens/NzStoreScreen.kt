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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nz.core.DailyStreakState
import com.example.nz.core.ItemRarity
import com.example.nz.core.LocalNzLang
import com.example.nz.core.MysteryBoxResult
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStoreCatalog
import com.example.nz.core.NzStrings
import com.example.nz.core.StoreCategory
import com.example.nz.core.StoreItem
import com.example.nz.core.StoreSlot
import com.example.nz.ui.components.NzCoinPill
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.launch

/**
 * Full 9-category offline Store featuring 127 working items:
 * Search bar, rarity badges, preview swatches, Confirm Buy dialogs,
 * Daily Free Gift, transparent Mystery Box odds, and Weekly Rotating Rare Items.
 */
@Composable
fun NzStoreScreen(
    snap: NzSnapshot,
    onBuyItem: (String) -> Unit,
    onEquipItem: (String) -> Unit,
    onClaimDailyGift: () -> Unit,
    onOpenMysteryBox: suspend () -> MysteryBoxResult?,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val scope = rememberCoroutineScope()

    var selectedCategory by remember { mutableStateOf(StoreCategory.LUDO) }
    var searchQuery by remember { mutableStateOf("") }
    var confirmBuyItem by remember { mutableStateOf<StoreItem?>(null) }
    var confirmMysteryOpen by remember { mutableStateOf(false) }
    var mysteryResult by remember { mutableStateOf<MysteryBoxResult?>(null) }
    var previewItem by remember { mutableStateOf<StoreItem?>(null) }

    val weeklyRare = remember { NzStoreCatalog.weeklyRotatingItems() }

    val trimmed = searchQuery.trim().lowercase()
    val displayItems = remember(selectedCategory, trimmed) {
        if (trimmed.isNotEmpty()) {
            NzStoreCatalog.allItems.filter {
                it.slot != StoreSlot.MYSTERY_BOX &&
                    it.slot != StoreSlot.DAILY_GIFT &&
                    (it.nameEn.lowercase().contains(trimmed) ||
                        it.nameBn.lowercase().contains(trimmed) ||
                        it.descEn.lowercase().contains(trimmed) ||
                        it.rarity.labelEn.lowercase().contains(trimmed) ||
                        it.category.labelEn.lowercase().contains(trimmed))
            }
        } else {
            NzStoreCatalog.allItems.filter {
                it.category == selectedCategory &&
                    it.slot != StoreSlot.MYSTERY_BOX &&
                    it.slot != StoreSlot.DAILY_GIFT
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = NzStrings.pick(lang, "Store", "স্টোর"),
                            style = MaterialTheme.typography.displaySmall,
                            color = p.textPrimary,
                        )
                        Text(
                            text = NzStrings.pick(
                                lang,
                                "${NzStoreCatalog.allItems.size} items • Coins only",
                                "${NzStrings.num(lang, NzStoreCatalog.allItems.size)}টি আইটেম • শুধু কয়েন",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                    NzCoinPill(coins = snap.coins)
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            NzStrings.pick(lang, "Search skins, avatars, lifelines...", "স্কিন, অ্যাভাটার, লাইফলাইন খুঁজুন..."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = p.textMuted) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = p.textMuted)
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = p.surface,
                        unfocusedContainerColor = p.surface,
                        focusedBorderColor = p.primary,
                        unfocusedBorderColor = p.glassBorder,
                        focusedTextColor = p.textPrimary,
                        unfocusedTextColor = p.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("store_search_input"),
                )
            }

            // 9-Category horizontal chips
            if (trimmed.isEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(StoreCategory.entries, key = { it.id }) { cat ->
                            val active = cat == selectedCategory
                            Surface(
                                onClick = { selectedCategory = cat },
                                shape = RoundedCornerShape(50),
                                color = if (active) p.primary else p.surface,
                                border = BorderStroke(0.8.dp, if (active) p.primary else p.glassBorder),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("store_cat_${cat.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(cat.icon, fontSize = 15.sp)
                                    Text(
                                        text = NzStrings.pick(lang, cat.labelEn, cat.labelBn),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) Color.White else p.textPrimary,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Special featured cards (Daily Free Gift, Mystery Box + odds, Weekly Rotating Rare Items)
            if (trimmed.isEmpty() && selectedCategory == StoreCategory.SPECIAL) {
                item {
                    DailyFreeGiftCard(
                        canClaim = snap.canClaimDailyGiftToday,
                        rollbackDetected = snap.clockRollbackDetected,
                        onClaim = onClaimDailyGift,
                    )
                }
                item {
                    MysteryBoxCard(
                        coins = snap.coins,
                        onOpenClick = { confirmMysteryOpen = true },
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Schedule, null, tint = p.carromAmber, modifier = Modifier.size(18.dp))
                            Text(
                                NzStrings.pick(lang, "Weekly Rotating Rare Items", "সাপ্তাহিক বিশেষ আইটেম"),
                                style = MaterialTheme.typography.titleMedium,
                                color = p.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(weeklyRare, key = { "wk_${it.id}" }) { item ->
                                WeeklyRareTile(
                                    item = item,
                                    owned = item.id in snap.ownedStoreItems,
                                    equipped = snap.equippedId(item.slot) == item.id,
                                    onClick = {
                                        if (item.id in snap.ownedStoreItems) {
                                            onEquipItem(item.id)
                                        } else {
                                            confirmBuyItem = item
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (displayItems.isEmpty()) {
                item {
                    NzGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("🔍", fontSize = 32.sp)
                            Text(
                                NzStrings.pick(lang, "No matching items", "কোনো আইটেম পাওয়া যায়নি"),
                                style = MaterialTheme.typography.titleMedium,
                                color = p.textPrimary,
                            )
                            Text(
                                NzStrings.pick(lang, "Try a different search term or category.", "অন্য কিছু লিখে খুঁজুন।"),
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textSecondary,
                            )
                        }
                    }
                }
            }

            items(displayItems, key = { it.id }) { item ->
                val owned = item.id in snap.ownedStoreItems
                val equipped = !item.isConsumable && snap.equippedId(item.slot) == item.id
                val lifelineCount = item.lifelineKey?.let { snap.lifelineCount(it) } ?: 0
                val locked = !owned && (item.isLegendExclusive || item.isRankReward || item.isStreakReward)
                StoreItemCard(
                    item = item,
                    owned = owned,
                    equipped = equipped,
                    locked = locked,
                    lifelineCount = lifelineCount,
                    onPreview = { previewItem = item },
                    onAction = {
                        when {
                            locked -> previewItem = item
                            equipped -> Unit
                            owned && !item.isConsumable -> onEquipItem(item.id)
                            else -> confirmBuyItem = item
                        }
                    },
                )
            }
        }
    }

    // Confirm Buy Dialog
    confirmBuyItem?.let { item ->
        val canAfford = snap.coins >= item.price
        AlertDialog(
            onDismissRequest = { confirmBuyItem = null },
            containerColor = p.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ItemPreviewSwatch(item = item, size = 44.dp)
                    Column {
                        Text(NzStrings.pick(lang, item.nameEn, item.nameBn), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                        RarityPill(item.rarity)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(NzStrings.pick(lang, item.descEn, item.descBn), style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
                    Text(
                        NzStrings.pick(
                            lang,
                            if (item.isConsumable) {
                                "Adds ×${item.packSize} to your inventory for ${item.price} coins."
                            } else {
                                "Buy & equip for ${item.price} coins? Skins never affect dice or physics."
                            },
                            if (item.isConsumable) {
                                "${NzStrings.num(lang, item.price)} কয়েনে ×${NzStrings.num(lang, item.packSize)}টি যোগ হবে।"
                            } else {
                                "${NzStrings.num(lang, item.price)} কয়েনে কিনে ব্যবহার করবেন?"
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (canAfford) p.textPrimary else p.danger,
                        fontWeight = if (canAfford) FontWeight.Normal else FontWeight.SemiBold,
                    )
                    if (!canAfford) {
                        Text(
                            NzStrings.pick(
                                lang,
                                "Need ${item.price - snap.coins} more coins. Play games or claim daily missions!",
                                "আরও ${NzStrings.num(lang, item.price - snap.coins)} কয়েন প্রয়োজন।",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.danger,
                        )
                    }
                }
            },
            confirmButton = {
                NzTactileButton(
                    text = NzStrings.pick(lang, "Buy (${item.price})", "কিনুন (${NzStrings.num(lang, item.price)})"),
                    enabled = canAfford,
                    onClick = {
                        onBuyItem(item.id)
                        confirmBuyItem = null
                    },
                    modifier = Modifier.testTag("store_confirm_buy_btn"),
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmBuyItem = null }) { Text(NzStrings.cancel(lang)) }
            },
        )
    }

    // Preview / Locked requirement dialog
    previewItem?.let { item ->
        val owned = item.id in snap.ownedStoreItems
        AlertDialog(
            onDismissRequest = { previewItem = null },
            containerColor = p.surface,
            title = { Text(NzStrings.pick(lang, item.nameEn, item.nameBn), color = p.textPrimary) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ItemPreviewSwatch(item = item, size = 84.dp)
                    RarityPill(item.rarity)
                    Text(
                        NzStrings.pick(lang, item.descEn, item.descBn),
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textSecondary,
                    )
                    if (!owned && item.unlockHintEn != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = p.surfaceElevated,
                            border = BorderStroke(0.8.dp, p.glassBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Lock, null, tint = p.textMuted, modifier = Modifier.size(16.dp))
                                Text(item.unlockHintEn, style = MaterialTheme.typography.labelMedium, color = p.textPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val locked = !owned && (item.isLegendExclusive || item.isRankReward || item.isStreakReward)
                if (!locked && !owned) {
                    NzTactileButton(
                        text = NzStrings.pick(lang, "Buy (${item.price})", "কিনুন"),
                        onClick = {
                            previewItem = null
                            confirmBuyItem = item
                        },
                    )
                } else {
                    TextButton(onClick = { previewItem = null }) { Text(NzStrings.close(lang)) }
                }
            },
            dismissButton = {
                if (owned && !item.isConsumable) {
                    TextButton(onClick = { onEquipItem(item.id); previewItem = null }) { Text(NzStrings.equip(lang)) }
                }
            },
        )
    }

    // Confirm Mystery Box open
    if (confirmMysteryOpen) {
        val price = NzStoreCatalog.byId["spec_mystery"]?.price ?: 150
        AlertDialog(
            onDismissRequest = { confirmMysteryOpen = false },
            containerColor = p.surface,
            title = { Text(NzStrings.pick(lang, "Open Mystery Box?", "মিস্ট্রি বক্স খুলবেন?"), color = p.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        NzStrings.pick(lang, "Spend $price coins for one random reward with transparent odds:", "$price কয়েন খরচ করে একটি পুরস্কার পান:"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textSecondary,
                    )
                    NzStoreCatalog.mysteryBoxOdds.forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(row.rarity.labelEn, color = Color(row.rarity.colorHex), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("${row.percent}% (fallback ${row.fallbackCoins} coins)", color = p.textPrimary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                NzTactileButton(
                    text = NzStrings.pick(lang, "Open ($price)", "খুলুন ($price)"),
                    enabled = snap.coins >= price,
                    onClick = {
                        confirmMysteryOpen = false
                        scope.launch {
                            mysteryResult = onOpenMysteryBox()
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmMysteryOpen = false }) { Text(NzStrings.cancel(lang)) }
            },
        )
    }

    // Mystery Box Result dialog
    mysteryResult?.let { res ->
        AlertDialog(
            onDismissRequest = { mysteryResult = null },
            containerColor = p.surface,
            title = {
                Text(
                    NzStrings.pick(lang, "${res.rarity.labelEn} Pull!", "${res.rarity.labelBn} পুরস্কার!"),
                    color = Color(res.rarity.colorHex),
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (res.wonItem != null) {
                        ItemPreviewSwatch(item = res.wonItem, size = 76.dp)
                        Text(NzStrings.pick(lang, res.wonItem.nameEn, res.wonItem.nameBn), style = MaterialTheme.typography.titleLarge, color = p.textPrimary)
                        Text(NzStrings.pick(lang, res.wonItem.descEn, res.wonItem.descBn), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    } else {
                        Text("🪙", fontSize = 48.sp)
                        Text("+${res.coinsFallback} coins", style = MaterialTheme.typography.headlineSmall, color = p.goldDeep, fontWeight = FontWeight.Bold)
                        Text(
                            NzStrings.pick(lang, "All items of this rarity owned — converted to coins.", "এই স্তরের সব আইটেম আপনার আছে, তাই কয়েন দেওয়া হলো।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary,
                        )
                    }
                }
            },
            confirmButton = {
                if (res.wonItem != null) {
                    NzTactileButton(
                        text = NzStrings.equip(lang),
                        onClick = {
                            onEquipItem(res.wonItem.id)
                            mysteryResult = null
                        },
                    )
                } else {
                    NzTactileButton(text = NzStrings.close(lang), onClick = { mysteryResult = null })
                }
            },
            dismissButton = if (res.wonItem != null) {
                { TextButton(onClick = { mysteryResult = null }) { Text(NzStrings.close(lang)) } }
            } else null,
        )
    }
}

@Composable
private fun StoreItemCard(
    item: StoreItem,
    owned: Boolean,
    equipped: Boolean,
    locked: Boolean,
    lifelineCount: Int,
    onPreview: () -> Unit,
    onAction: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    NzGlassCard(
        modifier = Modifier.fillMaxWidth().testTag("store_item_${item.id}"),
        cornerRadius = 20.dp,
        borderColor = if (equipped) p.primary.copy(alpha = 0.6f) else p.glassBorder,
        onClick = onPreview,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ItemPreviewSwatch(item = item, size = 54.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = NzStrings.pick(lang, item.nameEn, item.nameBn),
                        style = MaterialTheme.typography.titleSmall,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    RarityPill(item.rarity)
                }
                Text(
                    text = NzStrings.pick(lang, item.descEn, item.descBn),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.isConsumable && lifelineCount > 0) {
                    Text(
                        text = NzStrings.pick(lang, "Owned: ×$lifelineCount", "আছে: ×${NzStrings.num(lang, lifelineCount)}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.success,
                        fontWeight = FontWeight.Bold,
                    )
                } else if (locked && item.unlockHintEn != null) {
                    Text(
                        text = item.unlockHintEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = p.textMuted,
                    )
                }
            }

            when {
                locked -> Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = p.surfaceElevated,
                    onClick = onAction,
                ) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = p.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
                equipped -> Surface(
                    shape = RoundedCornerShape(50),
                    color = p.primarySoft,
                    border = BorderStroke(1.dp, p.primary.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = p.primary, modifier = Modifier.size(15.dp))
                        Text(NzStrings.equipped(lang), style = MaterialTheme.typography.labelSmall, color = p.primary, fontWeight = FontWeight.Bold)
                    }
                }
                owned && !item.isConsumable -> Surface(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    color = p.surfaceElevated,
                    border = BorderStroke(0.8.dp, p.glassBorder),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(NzStrings.equip(lang), style = MaterialTheme.typography.labelLarge, color = p.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                else -> Surface(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    color = p.primary,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = Color(0xFFFFD166), modifier = Modifier.size(15.dp))
                        Text(
                            NzStrings.num(lang, item.price),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemPreviewSwatch(item: StoreItem, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.linearGradient(
                    listOf(Color(item.primaryHex), Color(item.secondaryHex)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = item.glyph, fontSize = (size.value * 0.44f).sp, color = Color.White)
    }
}

@Composable
private fun RarityPill(rarity: ItemRarity) {
    val c = Color(rarity.colorHex)
    Surface(
        shape = RoundedCornerShape(50),
        color = c.copy(alpha = 0.14f),
    ) {
        Text(
            text = rarity.labelEn,
            style = MaterialTheme.typography.labelSmall,
            color = c,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun DailyFreeGiftCard(
    canClaim: Boolean,
    rollbackDetected: Boolean,
    onClaim: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    NzGlassCard(
        modifier = Modifier.fillMaxWidth().testTag("store_daily_gift_card"),
        cornerRadius = 22.dp,
        borderColor = if (canClaim) p.success.copy(alpha = 0.55f) else p.glassBorder,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF34C759), Color(0xFFFFD166)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.CardGiftcard, null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(NzStrings.pick(lang, "Daily Free Gift", "দৈনিক ফ্রি উপহার"), style = MaterialTheme.typography.titleMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                Text(
                    text = if (rollbackDetected) {
                        NzStrings.pick(lang, "Paused (clock moved backwards)", "তারিখ পিছিয়ে যাওয়ায় স্থগিত")
                    } else if (canClaim) {
                        NzStrings.pick(lang, "+${DailyStreakState.DAILY_FREE_GIFT_COINS} free coins ready!", "+${DailyStreakState.DAILY_FREE_GIFT_COINS} ফ্রি কয়েন নিন!")
                    } else {
                        NzStrings.pick(lang, "Claimed today • Come back tomorrow", "আজ নেওয়া হয়েছে • কাল আবার আসুন")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (rollbackDetected) p.danger else p.textSecondary,
                )
            }
            NzTactileButton(
                text = if (canClaim) NzStrings.claim(lang) else NzStrings.pick(lang, "Claimed", "নেওয়া হয়েছে"),
                enabled = canClaim,
                containerColor = p.success,
                onClick = onClaim,
            )
        }
    }
}

@Composable
private fun MysteryBoxCard(
    coins: Int,
    onOpenClick: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    val price = NzStoreCatalog.byId["spec_mystery"]?.price ?: 150
    NzGlassCard(
        modifier = Modifier.fillMaxWidth().testTag("store_mystery_box_card"),
        cornerRadius = 22.dp,
        borderColor = p.wordViolet.copy(alpha = 0.45f),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFAF52DE), Color(0xFFFF9500)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🎁", fontSize = 28.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(NzStrings.pick(lang, "Mystery Box", "মিস্ট্রি বক্স"), style = MaterialTheme.typography.titleMedium, color = p.textPrimary, fontWeight = FontWeight.Bold)
                    Text(NzStrings.pick(lang, "Transparent odds • Random cosmetic or coins", "সত্যিকারের সম্ভাবনা • র‍্যান্ডম পুরস্কার"), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                }
                NzTactileButton(
                    text = "$price",
                    enabled = coins >= price,
                    containerColor = p.wordViolet,
                    onClick = onOpenClick,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NzStoreCatalog.mysteryBoxOdds.forEach { row ->
                    val c = Color(row.rarity.colorHex)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = c.copy(alpha = 0.12f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("${row.percent}%", style = MaterialTheme.typography.labelLarge, color = c, fontWeight = FontWeight.Bold)
                            Text(row.rarity.labelEn, style = MaterialTheme.typography.labelSmall, color = p.textSecondary, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyRareTile(
    item: StoreItem,
    owned: Boolean,
    equipped: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current
    NzGlassCard(
        modifier = Modifier.width(156.dp).clickable(onClick = onClick),
        cornerRadius = 18.dp,
        borderColor = Color(item.rarity.colorHex).copy(alpha = 0.45f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ItemPreviewSwatch(item = item, size = 54.dp)
            Text(
                NzStrings.pick(lang, item.nameEn, item.nameBn),
                style = MaterialTheme.typography.labelLarge,
                color = p.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            RarityPill(item.rarity)
            Text(
                text = when {
                    equipped -> NzStrings.equipped(lang)
                    owned -> NzStrings.equip(lang)
                    else -> "${item.price} coins"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (owned) p.primary else p.goldDeep,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
