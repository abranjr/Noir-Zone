package com.example.features.hub

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.shared.model.TxStatus
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiBadge
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.formatCount
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenSoft
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedSoft

@Composable
fun TransactionsScreen(
    viewModel: HubViewModel,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current
    val snap by viewModel.snapshot.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(
                title = AppStrings.pick(lang, "কয়েন লেনদেন ইতিহাস", "Coin Transactions"),
                coins = coins,
                onBack = onBack,
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (snap.transactions.isEmpty()) {
                    item {
                        RoundedDeshiCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = AppStrings.pick(lang, "এখনো কোনো লেনদেন হয়নি। খেলা খেললে বা স্টোর ব্যবহার করলে এখানে তালিকা দেখা যাবে।", "No transactions yet. Play games or use the Store to see your coin ledger."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CourtyardInkSoft,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                    }
                } else {
                    items(snap.transactions, key = { it.id }) { tx ->
                        val isEarn = tx.amount >= 0
                        RoundedDeshiCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lang == AppLanguage.BANGLA) BanglaUtils.toBanglaDigits(tx.sourceBn) else tx.sourceEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CourtyardInk,
                                    )
                                    DeshiBadge(
                                        text = if (tx.status == TxStatus.SUCCESS) AppStrings.pick(lang, "সফল", "Success")
                                        else AppStrings.pick(lang, "ব্যর্থ", "Failed"),
                                        containerColor = if (tx.status == TxStatus.SUCCESS) CorrectGreenSoft else WrongRedSoft,
                                        contentColor = if (tx.status == TxStatus.SUCCESS) CorrectGreen else WrongRed,
                                    )
                                }
                                Text(
                                    text = "${if (isEarn) "+" else ""}${formatCount(lang, tx.amount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isEarn && tx.status == TxStatus.SUCCESS) CorrectGreen else WrongRed,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
