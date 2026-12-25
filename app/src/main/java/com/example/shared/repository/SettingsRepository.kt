package com.example.shared.repository

import com.example.core.data.GameStorageRepository
import com.example.core.i18n.AppLanguage
import com.example.core.theme.SeasonalThemeId
import com.example.shared.model.AppSettings
import com.example.shared.model.GameConstants
import com.example.shared.model.LudoBoardTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setMusicEnabled(enabled: Boolean)
    suspend fun setVibrationEnabled(enabled: Boolean)
    suspend fun setAnimationsEnabled(enabled: Boolean)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setQuizTimerEnabled(enabled: Boolean)
    suspend fun setQuizQuestionCount(count: Int)
    suspend fun setWordTimerEnabled(enabled: Boolean)
    suspend fun setPlayerName(name: String)
    suspend fun setLudoBoardTheme(theme: LudoBoardTheme)
    suspend fun setAutoSeasonalTheme(enabled: Boolean)
    suspend fun setSeasonalThemeId(theme: SeasonalThemeId)
    suspend fun resetAllProgress()
}

class LocalSettingsRepository(
    private val storage: GameStorageRepository,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = combine(
        combine(
            storage.observeString(GameConstants.KEY_SOUND),
            storage.observeString(GameConstants.KEY_MUSIC),
            storage.observeString(GameConstants.KEY_VIBRATION),
            storage.observeString(GameConstants.KEY_ANIMATIONS),
            storage.observeString(GameConstants.KEY_LUDO_BOARD_THEME),
        ) { s, m, v, a, theme -> listOf(s, m, v, a, theme) },
        combine(
            storage.observeString(GameConstants.KEY_LANGUAGE),
            storage.observeString(GameConstants.KEY_QUIZ_TIMER),
            storage.observeString(GameConstants.KEY_QUIZ_COUNT),
            storage.observeString(GameConstants.KEY_WORD_TIMER),
            storage.observeString(GameConstants.KEY_PLAYER_NAME),
        ) { lang, qt, qc, wt, name -> listOf(lang, qt, qc, wt, name) },
        combine(
            storage.observeString(GameConstants.KEY_AUTO_SEASONAL_THEME),
            storage.observeString(GameConstants.KEY_SEASONAL_THEME_ID),
        ) { autoS, sId -> autoS to sId },
    ) { part1, part2, seasonal ->
        AppSettings(
            soundEnabled = part1[0]?.toBooleanStrictOrNull() ?: true,
            musicEnabled = part1[1]?.toBooleanStrictOrNull() ?: false,
            vibrationEnabled = part1[2]?.toBooleanStrictOrNull() ?: true,
            animationsEnabled = part1[3]?.toBooleanStrictOrNull() ?: true,
            language = if (part2[0] == AppLanguage.ENGLISH.code) AppLanguage.ENGLISH else AppLanguage.BANGLA,
            quizTimerEnabled = part2[1]?.toBooleanStrictOrNull() ?: true,
            quizQuestionCount = part2[2]?.toIntOrNull()?.coerceIn(5, 15) ?: 10,
            wordTimerEnabled = part2[3]?.toBooleanStrictOrNull() ?: false,
            playerName = part2[4]?.takeIf { it.isNotBlank() } ?: "খেলোয়াড়",
            ludoBoardTheme = LudoBoardTheme.fromId(part1[4]),
            autoSeasonalTheme = seasonal.first?.toBooleanStrictOrNull() ?: true,
            seasonalThemeId = SeasonalThemeId.fromId(seasonal.second),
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

    override suspend fun setAnimationsEnabled(enabled: Boolean) {
        storage.putString(GameConstants.KEY_ANIMATIONS, enabled.toString())
    }

    override suspend fun setLanguage(language: AppLanguage) {
        storage.putString(GameConstants.KEY_LANGUAGE, language.code)
    }

    override suspend fun setQuizTimerEnabled(enabled: Boolean) {
        storage.putString(GameConstants.KEY_QUIZ_TIMER, enabled.toString())
    }

    override suspend fun setQuizQuestionCount(count: Int) {
        storage.putString(GameConstants.KEY_QUIZ_COUNT, count.coerceIn(5, 15).toString())
    }

    override suspend fun setWordTimerEnabled(enabled: Boolean) {
        storage.putString(GameConstants.KEY_WORD_TIMER, enabled.toString())
    }

    override suspend fun setPlayerName(name: String) {
        val cleaned = name.trim().take(24)
        if (cleaned.isNotEmpty()) {
            storage.putString(GameConstants.KEY_PLAYER_NAME, cleaned)
        }
    }

    override suspend fun setLudoBoardTheme(theme: LudoBoardTheme) {
        storage.putString(GameConstants.KEY_LUDO_BOARD_THEME, theme.id)
    }

    override suspend fun setAutoSeasonalTheme(enabled: Boolean) {
        storage.putString(GameConstants.KEY_AUTO_SEASONAL_THEME, enabled.toString())
    }

    override suspend fun setSeasonalThemeId(theme: SeasonalThemeId) {
        storage.putString(GameConstants.KEY_SEASONAL_THEME_ID, theme.id)
    }

    override suspend fun resetAllProgress() {
        val sound = storage.getString(GameConstants.KEY_SOUND) ?: "true"
        val music = storage.getString(GameConstants.KEY_MUSIC) ?: "false"
        val vibration = storage.getString(GameConstants.KEY_VIBRATION) ?: "true"
        val anim = storage.getString(GameConstants.KEY_ANIMATIONS) ?: "true"
        val lang = storage.getString(GameConstants.KEY_LANGUAGE) ?: AppLanguage.BANGLA.code
        val boardTheme = storage.getString(GameConstants.KEY_LUDO_BOARD_THEME) ?: LudoBoardTheme.DESHI_COURTYARD.id
        val autoSeasonal = storage.getString(GameConstants.KEY_AUTO_SEASONAL_THEME) ?: "true"
        val seasonalId = storage.getString(GameConstants.KEY_SEASONAL_THEME_ID) ?: SeasonalThemeId.AUTO.id
        storage.clearAll()
        storage.putString(GameConstants.KEY_COINS, GameConstants.INITIAL_COINS.toString())
        storage.putString(GameConstants.KEY_SOUND, sound)
        storage.putString(GameConstants.KEY_MUSIC, music)
        storage.putString(GameConstants.KEY_VIBRATION, vibration)
        storage.putString(GameConstants.KEY_ANIMATIONS, anim)
        storage.putString(GameConstants.KEY_LANGUAGE, lang)
        storage.putString(GameConstants.KEY_LUDO_BOARD_THEME, boardTheme)
        storage.putString(GameConstants.KEY_AUTO_SEASONAL_THEME, autoSeasonal)
        storage.putString(GameConstants.KEY_SEASONAL_THEME_ID, seasonalId)
    }
}
