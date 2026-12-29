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
 * Live backdrop capture holder so the floating nav bar can apply a real blur
 * of the content directly behind it without blurring scrolling lists.
 * Includes non-reentrant recording guards to prevent RenderThread cycles.
 */
class NzBackdropCapture(
    val layer: GraphicsLayer,
) {
    var rootOffset by mutableStateOf(Offset.Zero)
    var isRecording: Boolean = false
    var hasRecorded: Boolean = false
}

val LocalNzBackdropCapture = staticCompositionLocalOf<NzBackdropCapture?> { null }
val LocalInsideBackdropCapture = staticCompositionLocalOf { false }

@Composable
fun rememberNzBackdropCapture(): NzBackdropCapture {
    val layer = rememberGraphicsLayer()
    return remember(layer) { NzBackdropCapture(layer) }
}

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
 * Live flat-radius blur slice for the floating tab bar (zero distortion, zero gradient).
 */
@Composable
fun NzLiveBlurBackdrop(
    blurRadiusDp: Float = 20f,
    overlayColor: Color,
    modifier: Modifier = Modifier,
) {
    val glass = LocalNzGlass.current
    val capture = LocalNzBackdropCapture.current
    val insideCapture = LocalInsideBackdropCapture.current
    val density = LocalDensity.current

    val blurPx = with(density) { blurRadiusDp.dp.toPx() }.coerceIn(1f, 64f)
    var myRootPos by remember { mutableStateOf(Offset.Zero) }
    var hasValidSize by remember { mutableStateOf(false) }

    val canUseRealBlur = capture != null &&
        !insideCapture &&
        glass.qualityTier != NzGlassQualityTier.LIGHTWEIGHT &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val blurEffect = remember(blurPx, canUseRealBlur) {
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
                renderEffect = if (hasValidSize && canUseRealBlur) blurEffect else null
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
                }
                drawRect(color = overlayColor)
            },
    )
}

/**
 * Compatibility wrapper for existing top pills without touching other screens yet.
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
    NzLiveBlurBackdrop(
        blurRadiusDp = 20f,
        overlayColor = adaptiveTint.copy(alpha = tintAlpha),
        modifier = modifier,
    )
}
