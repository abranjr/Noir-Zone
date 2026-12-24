package com.example.shared.repository

import com.example.core.data.GameStorageRepository
import com.example.shared.model.AppSettings
import com.example.shared.model.GameConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setMusicEnabled(enabled: Boolean)
    suspend fun setVibrationEnabled(enabled: Boolean)
    suspend fun resetAllProgress()
}

class LocalSettingsRepository(
    private val storage: GameStorageRepository,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = combine(
        storage.observeString(GameConstants.KEY_SOUND),
        storage.observeString(GameConstants.KEY_MUSIC),
        storage.observeString(GameConstants.KEY_VIBRATION),
    ) { sound, music, vibration ->
        AppSettings(
            soundEnabled = sound?.toBooleanStrictOrNull() ?: true,
            musicEnabled = music?.toBooleanStrictOrNull() ?: false,
            vibrationEnabled = vibration?.toBooleanStrictOrNull() ?: true,
        )
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        storage.putString(GameConstants.KEY_SOUND, enabled.toString())
    }

    override suspend fun setMusicEnabled(enabled: Boolean) {
        storage.putString(GameConstants.KEY_MUSIC, enabled.toString())
    }

    override suspend fun setVibrationEnabled(enabled: Boolean) {
        storage.putString(GameConstants.KEY_VIBRATION, enabled.toString())
    }

    override suspend fun resetAllProgress() {
        val sound = storage.getString(GameConstants.KEY_SOUND) ?: "true"
        val music = storage.getString(GameConstants.KEY_MUSIC) ?: "false"
        val vibration = storage.getString(GameConstants.KEY_VIBRATION) ?: "true"
        storage.clearAll()
        storage.putString(GameConstants.KEY_COINS, GameConstants.INITIAL_COINS.toString())
        storage.putString(GameConstants.KEY_SOUND, sound)
        storage.putString(GameConstants.KEY_MUSIC, music)
        storage.putString(GameConstants.KEY_VIBRATION, vibration)
    }
}
