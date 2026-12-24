package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.core.di.AppContainer
import com.example.core.i18n.LocalAppLanguage
import com.example.navigation.NoirZoneNavHost
import com.example.shared.model.AppSettings
import com.example.ui.theme.NoirZoneTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = AppContainer(applicationContext)

        // Keep synthesized sound/music/vibration manager synced with persisted user settings
        lifecycleScope.launch {
            container.hubRepository.refresh()
            container.settingsRepository.settings.collect { prefs ->
                container.soundManager.updateSettings(
                    sound = prefs.soundEnabled,
                    music = prefs.musicEnabled,
                    vibration = prefs.vibrationEnabled,
                )
            }
        }

        enableEdgeToEdge()
        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
            )
            CompositionLocalProvider(LocalAppLanguage provides settings.language) {
                NoirZoneTheme {
                    NoirZoneNavHost(container = container)
                }
            }
        }
    }

    override fun onPause() {
        container.soundManager.stopAmbientMusic()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val music = container.storage.getString(com.example.shared.model.GameConstants.KEY_MUSIC)
                ?.toBooleanStrictOrNull() ?: false
            val sound = container.storage.getString(com.example.shared.model.GameConstants.KEY_SOUND)
                ?.toBooleanStrictOrNull() ?: true
            val vib = container.storage.getString(com.example.shared.model.GameConstants.KEY_VIBRATION)
                ?.toBooleanStrictOrNull() ?: true
            container.soundManager.updateSettings(sound, music, vib)
        }
    }

    override fun onDestroy() {
        container.soundManager.release()
        super.onDestroy()
    }
}
