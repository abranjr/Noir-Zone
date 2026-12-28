package com.example.nz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nz.core.GameId
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzSnapshot
import com.example.nz.core.NzStrings
import com.example.nz.ui.components.NzCoinPill
import com.example.nz.ui.components.NzGameEmblem
import com.example.nz.ui.components.NzGlassCard
import com.example.nz.ui.components.NzProgressBar
import com.example.nz.ui.components.NzTactileButton
import com.example.nz.ui.theme.LocalNzPalette

@Composable
fun NzGamesScreen(
    snap: NzSnapshot,
    onOpenLevels: (GameId) -> Unit,
    onOpenMultiplayer: (GameId?) -> Unit,
) {
    val p = LocalNzPalette.current
    val lang = LocalNzLang.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(NzStrings.tabGames(lang), style = MaterialTheme.typography.headlineMedium, color = p.textPrimary)
                    Text(
                        NzStrings.pick(lang, "5 games • Independent 10-level progression", "৫টি গেম • প্রতিটি গেমে ১০টি করে লেভেল"),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary,
                    )
                }
                NzCoinPill(coins = snap.coins)
            }
        }

        // Local Multiplayer Hub Banner
        item {
            NzGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderColor = p.accent.copy(alpha = 0.4f),
                onClick = { onOpenMultiplayer(null) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = p.accent.copy(alpha = 0.18f),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Wifi, contentDescription = null, tint = p.accent, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            NzStrings.pick(lang, "Local Multiplayer Lobby", "লোকাল মাল্টিপ্লেয়ার রুম"),
                            style = MaterialTheme.typography.titleSmall,
                            color = p.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            NzStrings.pick(lang, "Wi-Fi • Hotspot • Wi-Fi Direct • Bluetooth", "ওয়াই-ফাই • হটস্পট • ডাইরেক্ট • ব্লুটুথ"),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.textSecondary,
                        )
                    }
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = p.accent, modifier = Modifier.size(22.dp))
                }
            }
        }

        items(GameId.entries, key = { it.id }) { game ->
            val stats = snap.gameStats[game]
            val accent = Color(game.accentHex)
            val completed = stats?.completedLevels ?: 0
            val totalStars = stats?.totalStars ?: 0
            NzGlassCard(
                modifier = Modifier.fillMaxWidth().testTag("games_card_${game.id}"),
                cornerRadius = 22.dp,
                borderColor = accent.copy(alpha = 0.30f),
                onClick = { onOpenLevels(game) },
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NzGameEmblem(game = game, size = 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    NzStrings.gameTitle(lang, game),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = p.textPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                ) {
                                    Text(
                                        NzStrings.gameTag(lang, game),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "${NzStrings.pick(lang, "Stages", "লেভেল")} ${NzStrings.num(lang, completed)}/${NzStrings.num(lang, game.totalLevels)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textSecondary,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = p.gold, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        "${NzStrings.num(lang, totalStars)}/${NzStrings.num(lang, game.totalLevels * 3)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.gold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    NzProgressBar(
                        fraction = completed.toFloat() / game.totalLevels,
                        color = accent,
                        height = 6.dp,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NzTactileButton(
                            text = NzStrings.play(lang),
                            onClick = { onOpenLevels(game) },
                            containerColor = accent,
                            contentColor = Color.White,
                            icon = Icons.Rounded.PlayArrow,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = { onOpenMultiplayer(game) },
                            shape = RoundedCornerShape(16.dp),
                            color = p.surfaceElevated,
                            border = BorderStroke(1.dp, p.glassBorder),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = NzStrings.multiplayer(lang), tint = p.textPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(NzStrings.multiplayer(lang), style = MaterialTheme.typography.labelLarge, color = p.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
