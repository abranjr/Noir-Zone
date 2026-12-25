package com.example.features.hub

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.shared.model.StoreCatalog
import com.example.shared.model.StoreItem
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.AltaTerracotta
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

@Composable
fun StoreScreen(
    viewModel: HubViewModel,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current
    val snap by viewModel.snapshot.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    var confirmItem by remember { mutableStateOf<StoreItem?>(null) }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(title = AppStrings.store(lang), coins = coins, onBack = onBack)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    RoundedDeshiCard(containerColor = MarigoldLight, borderColor = MarigoldGold, elevationDp = 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    AppStrings.pick(lang, "ফ্রি হিন্ট প্যাক মজুত", "Hint Packs Owned"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CourtyardInk,
                                )
                                Text(
                                    AppStrings.pick(
                                        lang,
                                        "কুইজ: ${formatCount(lang, snap.freeQuizHints)} • শব্দ ধাঁধা: ${formatCount(lang, snap.freeWordHints)}",
                                        "Quiz: ${snap.freeQuizHints} • Word: ${snap.freeWordHints}",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MarigoldDeep,
                                )
                            }
                            DeshiBadge(
                                text = AppStrings.pick(lang, "অফলাইন স্টোর", "Offline Shop"),
                                containerColor = CourtyardCard,
                                contentColor = CourtyardInk,
                            )
                        }
                    }
                }

                feedback?.let { (bn, en) ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PaddyGreenLight,
                            border = BorderStroke(1.dp, PaddyGreen.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(if (lang == AppLanguage.BANGLA) bn else en, style = MaterialTheme.typography.bodySmall, color = PaddyGreen, fontWeight = FontWeight.Bold)
                                TextButton(onClick = viewModel::clearFeedback) { Text(AppStrings.close(lang)) }
                            }
                        }
                    }
                }

                items(StoreCatalog.items, key = { it.id }) { item ->
                    val isPack = item.id == "quiz_hint_pack" || item.id == "word_hint_pack"
                    val owned = item.id in snap.ownedItemIds
                    val equipped = item.id in snap.equippedItemIds
                    val icon = when (item.id) {
                        "dice_royal" -> Icons.Rounded.Casino
                        "board_bamboo" -> Icons.Rounded.Palette
                        "badge_star" -> Icons.Rounded.Stars
                        "badge_crown" -> Icons.Rounded.WorkspacePremium
                        else -> Icons.Rounded.Lightbulb
                    }

                    RoundedDeshiCard(
                        borderColor = if (equipped) CorrectGreen else CourtyardBorder,
                        modifier = Modifier.fillMaxWidth().testTag("store_item_${item.id}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (equipped) CorrectGreenSoft else JamunaTealLight,
                                modifier = Modifier.size(50.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(icon, contentDescription = null, tint = if (equipped) CorrectGreen else JamunaTeal, modifier = Modifier.size(26.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (lang == AppLanguage.BANGLA) item.titleBn else item.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CourtyardInk,
                                )
                                Text(
                                    text = if (lang == AppLanguage.BANGLA) item.descBn else item.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CourtyardInkSoft,
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = MarigoldDeep, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${formatCount(lang, item.price)} ${AppStrings.coinsLabel(lang)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MarigoldDeep,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            if (!isPack && owned) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (equipped) CorrectGreenSoft else CourtyardCard,
                                    border = BorderStroke(1.5.dp, if (equipped) CorrectGreen else JamunaTeal),
                                    onClick = { viewModel.toggleEquip(item.id) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (equipped) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CorrectGreen, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = if (equipped) AppStrings.pick(lang, "সক্রিয়", "Active")
                                            else AppStrings.pick(lang, "ব্যবহার করুন", "Equip"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (equipped) CorrectGreen else JamunaTeal,
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (coins >= item.price) PaddyGreen else CourtyardBorder,
                                    onClick = { confirmItem = item },
                                    enabled = coins >= item.price,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                        Text(
                                            text = AppStrings.pick(lang, "কিনুন", "Buy"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (coins >= item.price) CourtyardCard else CourtyardInkSoft,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    confirmItem?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmItem = null },
            containerColor = CourtyardCard,
            title = { Text(if (lang == AppLanguage.BANGLA) item.titleBn else item.titleEn, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    AppStrings.pick(
                        lang,
                        "এই আইটেমটির জন্য ${formatCount(lang, item.price)} কয়েন খরচ করবেন?",
                        "Spend ${item.price} coins to buy this item?",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmItem = null
                        viewModel.buyItem(item.id)
                    },
                ) {
                    Text(AppStrings.confirm(lang), color = PaddyGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmItem = null }) {
                    Text(AppStrings.cancel(lang), color = AltaTerracotta)
                }
            },
        )
    }
}
