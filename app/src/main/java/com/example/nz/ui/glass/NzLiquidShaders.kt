package com.example.nz.ui.glass

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Lightweight live backdrop capture layer so ONLY floating iOS glass chrome
 * (nav bar, top buttons, sheets, popups) renders real background blur of the
 * content passing behind it. Content cards and scrolling lists remain solid.
 *
 * Includes non-reentrant recording guards to prevent RenderThread SIGSEGV cycles.
 */
class NzBackdropCapture(
    val layer: GraphicsLayer,
) {
    var rootOffset by mutableStateOf(Offset.Zero)
    var isRecording: Boolean = false
    var hasRecorded: Boolean = false
}

val LocalNzBackdropCapture = staticCompositionLocalOf<NzBackdropCapture?> { null }

/**
 * True inside any content subtree recorded into [NzBackdropCapture], preventing
 * any nested control from sampling the backdrop layer containing itself.
 */
val LocalInsideBackdropCapture = staticCompositionLocalOf { false }

@Composable
fun rememberNzBackdropCapture(): NzBackdropCapture {
    val layer = rememberGraphicsLayer()
    return remember(layer) { NzBackdropCapture(layer) }
}

/**
 * Records sibling scrolling content once into a GPU GraphicsLayer without blurring the list itself.
 */
@Composable
fun Modifier.nzCaptureBackdrop(capture: NzBackdropCapture): Modifier = this
    .onGloballyPositioned { coords ->
        capture.rootOffset = coords.positionInRoot()
    }
    .drawWithContent {
        if (size.width > 0f && size.height > 0f && !capture.isRecording) {
            capture.isRecording = true
            try {
                capture.layer.record {
                    this@drawWithContent.drawContent()
                }
                capture.hasRecorded = true
            } finally {
                capture.isRecording = false
            }
        }
        if (capture.hasRecorded) {
            drawLayer(capture.layer)
        } else {
            drawContent()
        }
    }

/**
 * Restrained iOS frosted glass backdrop slice:
 * - Real light Gaussian blur (`RenderEffect.createBlurEffect`) on Android 12+ (API 31+)
 * - Zero warping distortion, zero chromatic/rainbow dispersion, zero glowing tint
 * - Clean translucent iOS material fallback on API < 31 or thermal throttle
 */
@Composable
fun NzLiquidGlassSurfaceSlice(
    cornerRadiusDp: Float,
    adaptiveTint: Color,
    tintAlpha: Float,
    scrollPhase: Float = 0f,
    modifier: Modifier = Modifier,
    refractionStrength: Float = 0f,
    chromaStrength: Float = 0f,
    isFloatingBar: Boolean = true,
) {
    val glass = LocalNzGlass.current
    val capture = LocalNzBackdropCapture.current
    val insideCapture = LocalInsideBackdropCapture.current
    val density = LocalDensity.current

    // Light, clean iOS blur radius (restrained: never soupy or heavy)
    val blurDp = when (glass.qualityTier) {
        NzGlassQualityTier.ULTRA -> 16f + glass.tintLevel * 8f     // 16..24dp subtle frost
        NzGlassQualityTier.BALANCED -> 12f + glass.tintLevel * 6f  // 12..18dp
        NzGlassQualityTier.LIGHTWEIGHT -> 0f
    }
    val blurPx = with(density) { blurDp.dp.toPx() }.coerceIn(0f, 48f)

    var myRootPos by remember { mutableStateOf(Offset.Zero) }
    var hasValidSize by remember { mutableStateOf(false) }

    val canUseRealBlur = capture != null &&
        !insideCapture &&
        glass.qualityTier != NzGlassQualityTier.LIGHTWEIGHT &&
        blurPx >= 1f &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val cachedBlur = remember(blurPx, canUseRealBlur) {
        if (canUseRealBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                AndroidRenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }.getOrNull()
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                myRootPos = coords.positionInRoot()
                hasValidSize = coords.size.width >= 4 && coords.size.height >= 4
            }
            .graphicsLayer {
                renderEffect = if (hasValidSize && canUseRealBlur) cachedBlur else null
                clip = true
            }
            .drawBehind {
                val safeDraw = canUseRealBlur &&
                    capture != null &&
                    !insideCapture &&
                    !capture.isRecording &&
                    capture.hasRecorded

                if (safeDraw && capture != null) {
                    val dx = capture.rootOffset.x - myRootPos.x
                    val dy = capture.rootOffset.y - myRootPos.y
                    withTransform({ translate(left = dx, top = dy) }) {
                        drawLayer(capture.layer)
                    }
                    // Subtle iOS material fill on top of blurred content
                    drawRect(color = adaptiveTint.copy(alpha = tintAlpha.coerceIn(0.50f, 0.88f)))
                } else {
                    // Clean translucent frosted fallback (matches native iOS bar without shader)
                    drawRect(color = adaptiveTint.copy(alpha = (tintAlpha + 0.14f).coerceIn(0.76f, 0.94f)))
                }
            },
    )
}
