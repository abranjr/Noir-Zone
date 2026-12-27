package com.example.features.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppLanguage
import com.example.shared.ui.DeshiCourtyardBackground
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MintGreen
import com.example.ui.theme.MintSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondaryReadable
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    animationsEnabled: Boolean,
    onFinished: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val scale = remember { Animatable(if (animationsEnabled) 0.86f else 1f) }
    val alpha = remember { Animatable(if (animationsEnabled) 0f else 1f) }

    LaunchedEffect(Unit) {
        if (animationsEnabled) {
            alpha.animateTo(1f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
            scale.animateTo(1f, animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing))
            delay(420L)
        } else {
            delay(180L)
        }
        onFinished()
    }

    DeshiCourtyardBackground {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .alpha(alpha.value)
                    .scale(scale.value),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MintSoft,
                    border = BorderStroke(2.dp, MintGreen),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(112.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldGreen,
                            modifier = Modifier.size(80.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = stringResource(R.string.app_name),
                                    tint = Color.White,
                                    modifier = Modifier.size(42.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = AppStrings.pick(lang, "প্রিমিয়াম অফলাইন গেমস", "Offline Games Collection"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondaryReadable,
                )
            }
        }
    }
}
