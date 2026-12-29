package com.example.nz.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.delay

@Composable
fun NzSplashScreen(
    animationsEnabled: Boolean,
    onDone: () -> Unit,
) {
    val p = LocalNzPalette.current
    val alpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val scale = remember { Animatable(if (animationsEnabled) 0.90f else 1f) }

    LaunchedEffect(Unit) {
        if (animationsEnabled) {
            alpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
            scale.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 360f))
            delay(360L)
        } else {
            delay(160L)
        }
        onDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgDeep),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(alpha.value)
                .scale(scale.value),
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = Color.Black.copy(alpha = 0.10f),
                        spotColor = Color.Black.copy(alpha = 0.12f),
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (p.isLight) Color.White else Color(0xFF1C1C1E))
                    .drawBehind {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.40f),
                            topLeft = Offset(0.5f, 0.5f),
                            size = Size((size.width - 1f).coerceAtLeast(0f), (size.height - 1f).coerceAtLeast(0f)),
                            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                            style = Stroke(width = 1f),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "NZ",
                    fontSize = 32.sp,
                    color = p.primary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Noir Zone",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 30.sp,
                    letterSpacing = (-0.6).sp,
                ),
                color = p.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Play · Progress · Achieve",
                style = MaterialTheme.typography.bodyMedium,
                color = p.textSecondary,
            )
        }
    }
}
