package com.example.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.shared.model.AppSettings
import com.example.shared.model.GameConstants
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
    private val soundManager: SoundFeedbackManager,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val coins: StateFlow<Int> = walletRepository.coins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConstants.INITIAL_COINS)

    val gamesWon: StateFlow<Int> = walletRepository.gamesWon
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _resetMessage = MutableStateFlow<String?>(null)
    val resetMessage: StateFlow<String?> = _resetMessage.asStateFlow()

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(enabled)
            if (enabled) soundManager.playTap()
        }
    }

    fun toggleMusic(enabled: Boolean) {
        soundManager.playTap()
        viewModelScope.launch {
            settingsRepository.setMusicEnabled(enabled)
        }
    }

    fun toggleVibration(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setVibrationEnabled(enabled)
            soundManager.playTap()
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            settingsRepository.resetAllProgress()
            soundManager.playTap()
            _resetMessage.value = "সব অগ্রগতি সফলভাবে মুছে ফেলা হয়েছে।"
        }
    }

    fun clearResetMessage() {
        _resetMessage.value = null
    }
}
