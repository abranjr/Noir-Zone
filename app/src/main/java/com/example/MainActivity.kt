package com.example

import android.graphics.Color as AndroidColor
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzAppContainer
import com.example.nz.core.StoreSlot
import com.example.nz.ui.NzNavHost
import com.example.nz.ui.glass.NzGlassProvider
import com.example.nz.ui.theme.NoirZonePlatformTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var container: NzAppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = NzAppContainer(applicationContext)

        // Enable highest refresh rate matching native resolution (120Hz on OnePlus Nord CE4 Lite 5G)
        requestPreferred120HzDisplayMode()

        // Allow content to render safely around punch-hole camera cutout
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
            }
        }

        // Load persistent state and keep sound/music/vibration synced with user preferences
        lifecycleScope.launch {
            container.repo.load()
            container.repo.snapshot.collect { snap ->
                container.sound.updateSettings(
                    sound = snap.settings.soundEnabled,
                    music = snap.settings.musicEnabled,
                    vibration = snap.settings.vibrationEnabled,
                )
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            val snap by container.repo.snapshot.collectAsStateWithLifecycle()

            // Keep status & gesture bar icon contrast matched to Light / True-Black AMOLED Dark mode
            LaunchedEffect(snap.settings.isDarkMode) {
                enableEdgeToEdge(
                    statusBarStyle = if (snap.settings.isDarkMode) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (snap.settings.isDarkMode) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
            }

            CompositionLocalProvider(LocalNzLang provides snap.settings.language) {
                NoirZonePlatformTheme(
                    themeId = snap.settings.activeThemeId,
                    lang = snap.settings.language,
                    isDarkMode = snap.settings.isDarkMode,
                    reduceMotion = snap.settings.reduceMotion,
                    accentItemId = snap.equippedId(StoreSlot.THEME),
                ) {
                    NzGlassProvider(
                        isDarkMode = snap.settings.isDarkMode,
                        tintLevel = snap.settings.glassTintLevel,
                        reduceMotion = snap.settings.reduceMotion,
                        qualityOverride = snap.settings.glassQualityOverride,
                    ) {
                        NzNavHost(container = container)
                    }
                }
            }
        }
    }

    /**
     * Selects the highest supported refresh rate matching the display's native pixel dimensions
     * (targets 120Hz on OnePlus Nord CE4 Lite 5G's 1080×2400 AMOLED panel).
     */
    private fun requestPreferred120HzDisplayMode() {
        val dm = getSystemService(DisplayManager::class.java) ?: return
        val display = dm.getDisplay(Display.DEFAULT_DISPLAY) ?: return
        val current = display.mode ?: return
        val best = display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate }
            ?: display.supportedModes.maxByOrNull { it.refreshRate }
            ?: return

        window.attributes = window.attributes.apply {
            preferredDisplayModeId = best.modeId
            preferredRefreshRate = best.refreshRate
        }
    }

    override fun onPause() {
        container.sound.stopAmbientMusic()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        requestPreferred120HzDisplayMode()
        val s = container.repo.snapshot.value.settings
        container.sound.updateSettings(s.soundEnabled, s.musicEnabled, s.vibrationEnabled)
    }

    override fun onDestroy() {
        container.sound.release()
        super.onDestroy()
    }
}
