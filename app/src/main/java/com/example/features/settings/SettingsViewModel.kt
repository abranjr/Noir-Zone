package com.example.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.core.i18n.AppLanguage
import com.example.core.theme.SeasonalThemeId
import com.example.shared.model.AppSettings
import com.example.shared.model.GameConstants
import com.example.shared.repository.HubRepository
import com.example.shared.repository.SettingsRepository
import com.example.shared.repository.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    walletRepository: WalletRepository,
    private val hubRepository: HubRepository,
    private val soundManager: SoundFeedbackManager,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val coins: StateFlow<Int> = walletRepository.coins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConstants.INITIAL_COINS)

    val gamesWon: StateFlow<Int> = walletRepository.gamesWon
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _statusMessage = MutableStateFlow<Pair<String, String>?>(null)
    val statusMessage: StateFlow<Pair<String, String>?> = _statusMessage.asStateFlow()

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(enabled)
            if (enabled) soundManager.playTap()
        }
    }

    fun toggleMusic(enabled: Boolean) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setMusicEnabled(enabled) }
    }

    fun toggleVibration(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setVibrationEnabled(enabled)
            soundManager.playTap()
        }
    }

    fun toggleAnimations(enabled: Boolean) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setAnimationsEnabled(enabled) }
    }

    fun setLanguage(lang: AppLanguage) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setLanguage(lang) }
    }

    fun toggleQuizTimer(enabled: Boolean) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setQuizTimerEnabled(enabled) }
    }

    fun setQuizQuestionCount(count: Int) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setQuizQuestionCount(count) }
    }

    fun toggleWordTimer(enabled: Boolean) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setWordTimerEnabled(enabled) }
    }

    fun toggleAutoSeasonalTheme(enabled: Boolean) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setAutoSeasonalTheme(enabled) }
    }

    fun setSeasonalThemeId(theme: SeasonalThemeId) {
        soundManager.playTap()
        viewModelScope.launch { settingsRepository.setSeasonalThemeId(theme) }
    }

    suspend fun exportBackup(): String = hubRepository.exportBackupJson()

    fun importBackup(json: String) {
        viewModelScope.launch {
            val ok = hubRepository.importBackupJson(json)
            if (ok) {
                soundManager.playVictory()
                _statusMessage.value = "ব্যাকআপ সফলভাবে রিস্টোর হয়েছে!" to "Backup restored safely with checksum verified!"
            } else {
                soundManager.playWrong()
                _statusMessage.value = "অবৈধ বা পরিবর্তিত ব্যাকআপ ডেটা।" to "Invalid or corrupted backup data (checksum mismatch)."
            }
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            settingsRepository.resetAllProgress()
            hubRepository.refresh()
            soundManager.playTap()
            _statusMessage.value = "সব অগ্রগতি সফলভাবে মুছে ফেলা হয়েছে।" to "All progress has been reset."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
