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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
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
fun EventsAndRanksScreen(
    viewModel: HubViewModel,
    startOnRanks: Boolean = false,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current
    val snap by viewModel.snapshot.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(if (startOnRanks) 1 else 0) }
    var selectedGame by remember { mutableStateOf("ALL") } // ALL, LUDO, QUIZ, WORD
    var timeFilter by remember { mutableStateOf("ALL") } // WEEK, MONTH, ALL

    val now = System.currentTimeMillis()
    val filteredHistory = remember(snap.history, selectedGame, timeFilter) {
        snap.history.filter { entry ->
            val gameOk = selectedGame == "ALL" || entry.game == selectedGame
            val timeOk = when (timeFilter) {
                "WEEK" -> now - entry.timestamp <= 7L * 24 * 3600 * 1000
                "MONTH" -> now - entry.timestamp <= 30L * 24 * 3600 * 1000
                else -> true
            }
            gameOk && timeOk
        }.sortedByDescending { it.scoreValue }
    }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = if (tab == 0) AppStrings.events(lang) else AppStrings.pick(lang, "লোকাল র‍্যাংকিং", "Local Ranks"),
                coins = coins,
                onBack = onBack,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        AppStrings.events(lang),
                        AppStrings.pick(lang, "লোকাল স্কোরবোর্ড", "Local Board"),
                    ).forEachIndexed { idx, label ->
                        val active = tab == idx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) JamunaTeal else CourtyardCard,
                            border = BorderStroke(1.5.dp, if (active) JamunaTeal else CourtyardBorder),
                            onClick = { tab = idx },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("events_tab_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else CourtyardInk, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                feedback?.let { (bn, en) ->
                    Surface(shape = RoundedCornerShape(12.dp), color = CorrectGreenSoft, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(
                            text = if (lang == AppLanguage.BANGLA) bn else en,
                            color = CorrectGreen,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (tab == 0) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                        items(snap.events, key = { it.id }) { ev ->
                            val ready = !ev.claimed && ev.progress >= ev.target
                            RoundedDeshiCard(
                                borderColor = if (ready) MarigoldGold else CourtyardBorder,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(if (lang == AppLanguage.BANGLA) ev.titleBn else ev.titleEn, style = MaterialTheme.typography.titleMedium, color = CourtyardInk)
                                        DeshiBadge(
                                            text = if (lang == AppLanguage.BANGLA) ev.durationBn else ev.durationEn,
                                            containerColor = MarigoldLight,
                                            contentColor = MarigoldDeep,
                                        )
                                    }
                                    Text(if (lang == AppLanguage.BANGLA) ev.descBn else ev.descEn, style = MaterialTheme.typography.bodySmall, color = CourtyardInkSoft)
                                    LinearProgressIndicator(
                                        progress = { (ev.progress.toFloat() / ev.target.toFloat()).coerceIn(0f, 1f) },
                                        color = if (ev.claimed) CorrectGreen else AltaTerracotta,
                                        trackColor = CourtyardBorder,
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${formatCount(lang, ev.progress)}/${formatCount(lang, ev.target)} • +${formatCount(lang, ev.reward)} ${AppStrings.coinsLabel(lang)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MarigoldDeep,
                                        )
                                        when {
                                            ev.claimed -> DeshiBadge(AppStrings.claimed(lang), CorrectGreenSoft, CorrectGreen)
                                            ready -> Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = PaddyGreen,
                                                onClick = { viewModel.claimEvent(ev.id) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                                    Text(AppStrings.claim(lang), color = Color.White, style = MaterialTheme.typography.labelLarge)
                                                }
                                            }
                                            else -> DeshiBadge(AppStrings.pick(lang, "চলমান", "Active"), JamunaTealLight, JamunaTeal)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(12.dp)) }
                    }
                } else {
                    // Explicit Offline/Local Leaderboard Notice
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MarigoldLight,
                        border = BorderStroke(1.dp, MarigoldGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = AppStrings.pick(
                                lang,
                                "অফলাইন লোকাল স্কোরবোর্ড: আপনার এই ডিভাইসের আসল খেলার রেকর্ড দেখানো হচ্ছে (কোনো ফেক অনলাইন র‍্যাংক নেই)।",
                                "Offline Local Leaderboard: Showing your real on-device records only (no fake online rankings).",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = CourtyardInk,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "ALL" to AppStrings.pick(lang, "সব", "All"),
                            "LUDO" to AppStrings.pick(lang, "লুডু", "Ludo"),
                            "QUIZ" to AppStrings.pick(lang, "কুইজ", "Quiz"),
                            "WORD" to AppStrings.pick(lang, "শব্দ", "Word"),
                        ).forEach { (k, label) ->
                            val sel = selectedGame == k
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) PaddyGreen else CourtyardCard,
                                border = BorderStroke(1.dp, if (sel) PaddyGreen else CourtyardBorder),
                                onClick = { selectedGame = k },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) Color.White else CourtyardInk, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "WEEK" to AppStrings.pick(lang, "সাপ্তাহিক", "Weekly"),
                            "MONTH" to AppStrings.pick(lang, "মাসিক", "Monthly"),
                            "ALL" to AppStrings.pick(lang, "সর্বকালীন", "All-Time"),
                        ).forEach { (k, label) ->
                            val sel = timeFilter == k
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) JamunaTealLight else CourtyardCard,
                                border = BorderStroke(1.dp, if (sel) JamunaTeal else CourtyardBorder),
                                onClick = { timeFilter = k },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) JamunaTeal else CourtyardInkSoft, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (filteredHistory.isEmpty()) {
                        RoundedDeshiCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = AppStrings.pick(lang, "এখনো কোনো রেকর্ড নেই — খেলা শেষ করলে এখানে আপনার সেরা স্কোর দেখা যাবে!", "No local records yet — finish a match to climb your personal board!"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CourtyardInkSoft,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            itemsIndexed(filteredHistory.take(25)) { idx, entry ->
                                RoundedDeshiCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        DeshiBadge(
                                            text = "#${formatCount(lang, idx + 1)}",
                                            containerColor = if (idx < 3) MarigoldLight else PaddyGreenLight,
                                            contentColor = if (idx < 3) MarigoldDeep else PaddyGreen,
                                        )
                                        Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                            Text(snap.playerName, style = MaterialTheme.typography.labelLarge, color = CourtyardInk)
                                            Text(
                                                if (lang == AppLanguage.BANGLA) BanglaUtils.toBanglaDigits(entry.summaryBn) else entry.summaryEn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CourtyardInkSoft,
                                            )
                                        }
                                        Text(
                                            text = formatCount(lang, entry.scoreValue),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = JamunaTeal,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(12.dp)) }
                        }
                    }
                }
            }
        }
    }
}
