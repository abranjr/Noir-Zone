package com.example.nz.ui.glass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.PowerManager
import android.view.Choreographer
import android.view.Display
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs

/**
 * Automatic rendering tier tuned for Snapdragon 695 (OnePlus Nord CE4 Lite 5G, 120Hz AMOLED):
 * - ULTRA: live AGSL lens refraction + real blur + tilt specular + metaball merging.
 * - BALANCED: live GPU blur + lightweight rim specular + metaball merging (no shader refraction).
 * - LIGHTWEIGHT: zero RenderEffect blur; layered translucent gradient + highlight + soft shadow (steady 60-120fps).
 */
enum class NzGlassQualityTier(val id: String, val label: String) {
    ULTRA("ultra", "Ultra"),
    BALANCED("balanced", "Balanced"),
    LIGHTWEIGHT("light", "Light"),
    ;

    companion object {
        fun fromOverride(raw: String): NzGlassQualityTier? = entries.firstOrNull { it.id == raw }
    }
}

/**
 * Pure, testable decision rules for automatic thermal/frame-rate degradation.
 */
object NzGlassGovernorMath {
    fun evaluateTier(
        supportsAgsl: Boolean,
        supportsBlur: Boolean,
        thermalStatus: Int,
        avgFrameMs: Float,
        overrideTier: NzGlassQualityTier? = null,
    ): NzGlassQualityTier {
        if (overrideTier != null) {
            return when {
                overrideTier == NzGlassQualityTier.ULTRA && !supportsAgsl ->
                    if (supportsBlur) NzGlassQualityTier.BALANCED else NzGlassQualityTier.LIGHTWEIGHT
                overrideTier == NzGlassQualityTier.BALANCED && !supportsBlur ->
                    NzGlassQualityTier.LIGHTWEIGHT
                else -> overrideTier
            }
        }
        // Step down immediately when device heats up (PowerManager.THERMAL_STATUS_MODERATE = 2, SEVERE = 3)
        if (thermalStatus >= 3) return NzGlassQualityTier.LIGHTWEIGHT
        if (thermalStatus == 2) return if (supportsBlur) NzGlassQualityTier.BALANCED else NzGlassQualityTier.LIGHTWEIGHT

        // Step down smoothly if frame times exceed ~60fps budget (18.5ms) or stay between 120Hz/60Hz spikes
        return when {
            !supportsBlur -> NzGlassQualityTier.LIGHTWEIGHT
            avgFrameMs > 20.0f -> NzGlassQualityTier.LIGHTWEIGHT
            avgFrameMs > 13.5f || !supportsAgsl -> NzGlassQualityTier.BALANCED
            else -> NzGlassQualityTier.ULTRA
        }
    }

    /**
     * Computes guaranteed-readable glass fill alpha for any slider value (0f Clear .. 1f Tinted)
     * while preserving maximum transparency at 0f and crisp frost at 1f.
     */
    fun glassFillAlpha(tintLevel: Float, isDark: Boolean, isFloatingBar: Boolean): Float {
        val t = tintLevel.coerceIn(0f, 1f)
        return when {
            isDark && isFloatingBar -> 0.24f + t * 0.56f   // 0.24 (clear crystal) .. 0.80 (tinted AMOLED)
            !isDark && isFloatingBar -> 0.28f + t * 0.58f  // 0.28 (clear crystal) .. 0.86 (frosted milk)
            isDark -> 0.34f + t * 0.50f
            else -> 0.42f + t * 0.48f
        }
    }

    /**
     * Ensures readable foreground text/icon color on top of any adaptive glass tint + background luminance.
     */
    fun readableContentColor(
        effectiveBackgroundLuminance: Float,
        tintLevel: Float,
        isDarkMode: Boolean,
    ): Color {
        // When user chooses high tint, mode polarity strongly dominates the glass surface.
        return if (tintLevel >= 0.42f) {
            if (isDarkMode) Color(0xFFFFFFFF) else Color(0xFF0A0A0D)
        } else {
            // In very clear glass, adapt directly to the sampled backdrop luminance behind the bar!
            if (effectiveBackgroundLuminance > 0.52f) Color(0xFF0A0A0D) else Color(0xFFFFFFFF)
        }
    }

    fun readableSecondaryColor(
        effectiveBackgroundLuminance: Float,
        tintLevel: Float,
        isDarkMode: Boolean,
    ): Color {
        val base = readableContentColor(effectiveBackgroundLuminance, tintLevel, isDarkMode)
        return if (base.luminance() < 0.2f) Color(0xFF3A3A40) else Color(0xFFE0E0E8)
    }

    fun adaptiveSurfaceTint(
        sampledBehind: Color,
        tintLevel: Float,
        isDarkMode: Boolean,
    ): Color {
        val t = tintLevel.coerceIn(0f, 1f)
        val anchor = if (isDarkMode) Color(0xFF0E0E12) else Color(0xFFFDFDFF)
        // Gently absorb behind-color hue without ever hurting contrast
        val absorb = (0.34f - t * 0.16f).coerceIn(0.10f, 0.36f)
        return lerp(anchor, sampledBehind, absorb)
    }

    fun blurRadiusDp(tier: NzGlassQualityTier, tintLevel: Float): Float {
        val t = tintLevel.coerceIn(0f, 1f)
        return when (tier) {
            NzGlassQualityTier.ULTRA -> 14f + t * 14f     // 14dp..28dp live blur
            NzGlassQualityTier.BALANCED -> 9f + t * 9f    // 9dp..18dp lighter blur
            NzGlassQualityTier.LIGHTWEIGHT -> 0f
        }
    }
}

@Immutable
data class NzGlassState(
    val isDarkMode: Boolean = false,
    val tintLevel: Float = 0.5f,
    val reduceMotion: Boolean = false,
    val qualityTier: NzGlassQualityTier = NzGlassQualityTier.ULTRA,
    val qualityOverride: String = "auto",
    val liveFps: Int = 120,
    val avgFrameMs: Float = 8.3f,
    val thermalStatus: Int = 0,
    val tiltX: Float = 0f, // -1f..1f (phone roll)
    val tiltY: Float = 0f, // -1f..1f (phone pitch)
    val isResumed: Boolean = true,
) {
    val thermalLabel: String
        get() = when (thermalStatus) {
            0 -> "Cool"
            1 -> "Warm"
            2 -> "Moderate"
            3 -> "Hot"
            else -> if (thermalStatus >= 4) "Critical" else "Cool"
        }

    val effectiveBlurDp: Float
        get() = NzGlassGovernorMath.blurRadiusDp(qualityTier, tintLevel)
}

@Stable
class NzGlassController {
    var liveFps by mutableIntStateOf(120)
        private set
    var avgFrameMs by mutableFloatStateOf(8.3f)
        private set
    var thermalStatus by mutableIntStateOf(0)
        private set
    var tiltX by mutableFloatStateOf(0f)
        private set
    var tiltY by mutableFloatStateOf(0f)
        private set
    var isResumed by mutableStateOf(true)
        private set

    private var lastFrameNanos = 0L
    private var frameAccumulator = 0f
    private var frameCount = 0
    private var smoothedMs = 8.3f

    fun updateResumed(resumed: Boolean) {
        isResumed = resumed
        if (!resumed) {
            lastFrameNanos = 0L
        }
    }

    fun onFrame(frameTimeNanos: Long) {
        if (!isResumed) return
        if (lastFrameNanos != 0L) {
            val deltaMs = ((frameTimeNanos - lastFrameNanos) / 1_000_000f).coerceIn(1f, 80f)
            smoothedMs = smoothedMs * 0.88f + deltaMs * 0.12f
            frameAccumulator += deltaMs
            frameCount++
            if (frameAccumulator >= 350f && frameCount > 0) {
                avgFrameMs = smoothedMs
                liveFps = (1000f / smoothedMs).toInt().coerceIn(1, 144)
                frameAccumulator = 0f
                frameCount = 0
            }
        }
        lastFrameNanos = frameTimeNanos
    }

    fun onThermalChanged(status: Int) {
        thermalStatus = status
    }

    fun onTiltSample(rawX: Float, rawY: Float) {
        // Gentle low-pass smoothing for buttery 120Hz specular highlights
        val clampedX = rawX.coerceIn(-1f, 1f)
        val clampedY = rawY.coerceIn(-1f, 1f)
        if (abs(clampedX - tiltX) > 0.004f) tiltX = tiltX * 0.82f + clampedX * 0.18f
        if (abs(clampedY - tiltY) > 0.004f) tiltY = tiltY * 0.82f + clampedY * 0.18f
    }
}

val LocalNzGlass = staticCompositionLocalOf { NzGlassState() }

@Composable
fun NzGlassProvider(
    isDarkMode: Boolean,
    tintLevel: Float,
    reduceMotion: Boolean,
    qualityOverride: String = "auto",
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = remember { NzGlassController() }

    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val supportsAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    // Pause frame monitor & sensors completely when app is hidden/backgrounded
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            controller.updateResumed(event == Lifecycle.Event.ON_RESUME)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Track real frame rate via Choreographer only while resumed
    DisposableEffect(controller.isResumed) {
        if (!controller.isResumed) return@DisposableEffect onDispose {}
        val choreographer = Choreographer.getInstance()
        val cb = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                controller.onFrame(frameTimeNanos)
                if (controller.isResumed) {
                    choreographer.postFrameCallback(this)
                }
            }
        }
        choreographer.postFrameCallback(cb)
        onDispose { choreographer.removeFrameCallback(cb) }
    }

    // Listen to Android thermal status (API 29+) to step down blur automatically if warm/hot
    DisposableEffect(context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@DisposableEffect onDispose {}
        val pm = context.getSystemService(PowerManager::class.java) ?: return@DisposableEffect onDispose {}
        controller.onThermalChanged(pm.currentThermalStatus)
        val listener = PowerManager.OnThermalStatusChangedListener { status ->
            controller.onThermalChanged(status)
        }
        pm.addThermalStatusListener(listener)
        onDispose {
            runCatching { pm.removeThermalStatusListener(listener) }
        }
    }

    // Tilt-reactive specular highlights via gravity/accelerometer remapped via DisplayManager
    DisposableEffect(context, controller.isResumed, reduceMotion) {
        if (!controller.isResumed || reduceMotion) return@DisposableEffect onDispose {}
        val sm = context.getSystemService(SensorManager::class.java) ?: return@DisposableEffect onDispose {}
        val dm = context.getSystemService(DisplayManager::class.java)
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose {}

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null || event.values.size < 2) return
                val rawX = event.values[0] / 9.81f
                val rawY = event.values[1] / 9.81f
                val rotation = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                val (rx, ry) = when (rotation) {
                    Surface.ROTATION_90 -> -rawY to rawX
                    Surface.ROTATION_180 -> -rawX to -rawY
                    Surface.ROTATION_270 -> rawY to -rawX
                    else -> rawX to rawY
                }
                controller.onTiltSample(rx, ry)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    var stableTier by remember { mutableStateOf(NzGlassQualityTier.ULTRA) }
    val overrideTier = NzGlassQualityTier.fromOverride(qualityOverride)
    LaunchedEffect(controller.thermalStatus, controller.avgFrameMs, overrideTier) {
        stableTier = NzGlassGovernorMath.evaluateTier(
            supportsAgsl = supportsAgsl,
            supportsBlur = supportsBlur,
            thermalStatus = controller.thermalStatus,
            avgFrameMs = controller.avgFrameMs,
            overrideTier = overrideTier,
        )
    }

    val glassState = NzGlassState(
        isDarkMode = isDarkMode,
        tintLevel = tintLevel.coerceIn(0f, 1f),
        reduceMotion = reduceMotion,
        qualityTier = stableTier,
        qualityOverride = qualityOverride,
        liveFps = controller.liveFps,
        avgFrameMs = controller.avgFrameMs,
        thermalStatus = controller.thermalStatus,
        tiltX = controller.tiltX,
        tiltY = controller.tiltY,
        isResumed = controller.isResumed,
    )

    CompositionLocalProvider(LocalNzGlass provides glassState) {
        content()
    }
}
