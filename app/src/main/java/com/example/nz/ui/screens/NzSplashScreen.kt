package com.example.nz.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nz.ui.components.NzBackdrop
import com.example.nz.ui.theme.LocalNzPalette
import kotlinx.coroutines.delay

@Composable
fun NzSplashScreen(
    animationsEnabled: Boolean,
    onDone: () -> Unit,
) {
    val p = LocalNzPalette.current
    val alpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val scale = remember { Animatable(if (animationsEnabled) 0.86f else 1f) }

    LaunchedEffect(Unit) {
        if (animationsEnabled) {
            alpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            scale.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            delay(420L)
        } else {
            delay(180L)
        }
        onDone()
    }

    NzBackdrop {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.alpha(alpha.value).scale(scale.value),
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.Transparent,
                    shadowElevation = 14.dp,
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.size(92.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(p.primary, p.accent))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "NZ",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "NOIR ZONE",
                    style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 2.5.sp),
                    color = p.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Play. Progress. Achieve.",
                    style = MaterialTheme.typography.bodyMedium.copy(letterSpacing = 0.8.sp),
                    color = p.textSecondary,
                )
            }
        }
    }
}
