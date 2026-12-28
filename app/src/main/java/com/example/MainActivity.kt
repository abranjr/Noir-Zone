package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.nz.core.LocalNzLang
import com.example.nz.core.NzAppContainer
import com.example.nz.core.StoreSlot
import com.example.nz.ui.NzNavHost
import com.example.nz.ui.theme.NoirZonePlatformTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var container: NzAppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = NzAppContainer(applicationContext)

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

        enableEdgeToEdge()
        setContent {
            val snap by container.repo.snapshot.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalNzLang provides snap.settings.language) {
                NoirZonePlatformTheme(
                    themeId = snap.settings.activeThemeId,
                    lang = snap.settings.language,
                    isDarkMode = snap.settings.isDarkMode,
                    reduceMotion = snap.settings.reduceMotion,
                    accentItemId = snap.equippedId(StoreSlot.THEME),
                ) {
                    NzNavHost(container = container)
                }
            }
        }
    }

    override fun onPause() {
        container.sound.stopAmbientMusic()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        val s = container.repo.snapshot.value.settings
        container.sound.updateSettings(s.soundEnabled, s.musicEnabled, s.vibrationEnabled)
    }

    override fun onDestroy() {
        container.sound.release()
        super.onDestroy()
    }
}
