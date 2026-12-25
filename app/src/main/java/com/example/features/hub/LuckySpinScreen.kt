package com.example.features.hub

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.core.util.BanglaUtils
import com.example.shared.ui.BanglaHeaderBar
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.shared.ui.RoundedDeshiCard
import com.example.shared.ui.TactileActionButton
import com.example.shared.ui.formatCount
import com.example.ui.theme.AltaTerracotta
import com.example.ui.theme.CourtyardCard
import com.example.ui.theme.CourtyardInk
import com.example.ui.theme.CourtyardInkSoft
import com.example.ui.theme.JamunaTeal
import com.example.ui.theme.MarigoldDeep
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.MarigoldLight
import com.example.ui.theme.PaddyGreen
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LuckySpinScreen(
    viewModel: HubViewModel,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val lang = LocalAppLanguage.current
    val snap by viewModel.snapshot.collectAsStateWithLifecycle()
    val coins by viewModel.coins.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val rewards = remember { listOf(15, 25, 40, 20, 60, 30, 80, 50) }
    val sliceColors = remember {
        listOf(AltaTerracotta, MarigoldGold, PaddyGreen, JamunaTeal, AltaTerracotta, MarigoldGold, PaddyGreen, JamunaTeal)
    }
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val wonReward by viewModel.pendingSpinPopup.collectAsStateWithLifecycle()
    var spinning by remember { mutableStateOf(false) }

    val spunToday = snap.lastSpinDate == BanglaUtils.todayDateKey() && !spinning

    DisposableEffect(Unit) {
        onDispose {
            // If user leaves mid-spin, ensure the persisted reward is settled exactly once.
            viewModel.completeSpin(showPopup = false)
        }
    }

    DeshiCourtyardBackground {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BanglaHeaderBar(title = AppStrings.pick(lang, "লাকি স্পিন হুইল", "Lucky Spin Wheel"), coins = coins, onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                RoundedDeshiCard(containerColor = MarigoldLight, borderColor = MarigoldGold) {
                    Text(
                        text = if (spunToday) AppStrings.pick(lang, "আজকের ফ্রি স্পিন শেষ — আগামীকাল আবার আসুন!", "Today's free spin used — come back tomorrow!")
                        else AppStrings.pick(lang, "প্রতিদিন ১টি ফ্রি স্পিন করে কয়েন জিতুন!", "Spin once free daily to win bonus coins!"),
                        style = MaterialTheme.typography.titleSmall,
                        color = CourtyardInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                    )
                }

                Box(
                    modifier = Modifier.fillMaxWidth(0.84f).aspectRatio(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(
                        modifier = Modifier.fillMaxSize().rotate(rotation.value),
                    ) {
                        val sweep = 360f / rewards.size
                        val radius = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        rewards.forEachIndexed { idx, value ->
                            val start = idx * sweep - 90f
                            drawArc(
                                color = sliceColors[idx].copy(alpha = 0.9f),
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = true,
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = true,
                                style = Stroke(width = 4f),
                            )
                            val midAngleRad = Math.toRadians((start + sweep / 2f).toDouble())
                            val tx = center.x + (cos(midAngleRad) * radius * 0.65f).toFloat()
                            val ty = center.y + (sin(midAngleRad) * radius * 0.65f).toFloat()
                            val paint = android.graphics.Paint().apply {
                                color = android.graphics.Color.WHITE
                                textSize = radius * 0.16f
                                textAlign = android.graphics.Paint.Align.CENTER
                                isFakeBoldText = true
                                isAntiAlias = true
                            }
                            val sliceLabel = "+${formatCount(lang, value)}"
                            drawContext.canvas.nativeCanvas.drawText(sliceLabel, tx, ty + paint.textSize * 0.35f, paint)
                        }
                        drawCircle(color = CourtyardCard, radius = radius * 0.14f, center = center)
                        drawCircle(color = MarigoldGold, radius = radius * 0.10f, center = center)
                    }
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = null,
                        tint = CourtyardInk,
                        modifier = Modifier.align(Alignment.TopCenter).size(50.dp),
                    )
                }

                TactileActionButton(
                    text = when {
                        spinning -> AppStrings.pick(lang, "ঘুরছে...", "Spinning...")
                        spunToday -> AppStrings.pick(lang, "আগামীকাল আবার স্পিন করুন", "Spin Again Tomorrow")
                        else -> AppStrings.pick(lang, "ফ্রি স্পিন করুন", "Spin Now (Free)")
                    },
                    enabled = !spinning && !spunToday,
                    containerColor = AltaTerracotta,
                    onClick = {
                        scope.launch {
                            val result = viewModel.startSpin(rewards) ?: return@launch
                            spinning = true
                            val (idx, _) = result
                            val sweep = 360f / rewards.size
                            val targetAngle = 360f * 5f + (360f - (idx * sweep + sweep / 2f))
                            var completed = false
                            try {
                                if (settings.animationsEnabled) {
                                    rotation.snapTo(0f)
                                    rotation.animateTo(targetAngle, tween(2800, easing = FastOutSlowInEasing))
                                } else {
                                    rotation.snapTo(targetAngle)
                                }
                                completed = true
                            } finally {
                                spinning = false
                                viewModel.completeSpin(showPopup = completed)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("lucky_spin_button"),
                )

                Text(
                    text = AppStrings.pick(lang, "প্রতিদিনের স্পিন সম্পূর্ণ ন্যায্য ও অফলাইনে সংরক্ষিত।", "Daily spin is fair and locked offline once per date."),
                    style = MaterialTheme.typography.bodySmall,
                    color = CourtyardInkSoft,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    wonReward?.let { amount ->
        AlertDialog(
            onDismissRequest = { viewModel.clearSpinPopup() },
            containerColor = CourtyardCard,
            icon = { Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = MarigoldDeep, modifier = Modifier.size(48.dp)) },
            title = { Text(AppStrings.pick(lang, "অভিনন্দন!", "Congratulations!"), style = MaterialTheme.typography.headlineMedium) },
            text = {
                Surface(shape = RoundedCornerShape(50), color = MarigoldLight, border = BorderStroke(1.dp, MarigoldGold)) {
                    Text(
                        text = AppStrings.pick(lang, "আপনি +${formatCount(lang, amount)} কয়েন জিতেছেন!", "You won +$amount coins!"),
                        style = MaterialTheme.typography.titleMedium,
                        color = CourtyardInk,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearSpinPopup() }) {
                    Text(AppStrings.close(lang), color = PaddyGreen, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}
