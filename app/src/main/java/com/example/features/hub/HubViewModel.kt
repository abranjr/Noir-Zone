package com.example.features.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundFeedbackManager
import com.example.core.util.BanglaUtils
import com.example.shared.model.AppSettings
import com.example.shared.model.GameConstants
import com.example.shared.model.PlayerStatsSnapshot
import com.example.shared.repository.HubRepository
import com.example.shared.repository.SettingsRepository
import com.example.shared.repository.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HubViewModel(
    private val hubRepository: HubRepository,
    private val walletRepository: WalletRepository,
    private val settingsRepository: SettingsRepository,
    private val soundManager: SoundFeedbackManager,
) : ViewModel() {

    val snapshot: StateFlow<PlayerStatsSnapshot> = hubRepository.snapshot
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerStatsSnapshot())

    val coins: StateFlow<Int> = walletRepository.coins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConstants.INITIAL_COINS)

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _feedback = MutableStateFlow<Pair<String, String>?>(null)
    val feedback: StateFlow<Pair<String, String>?> = _feedback.asStateFlow()

    private val _pendingSpinPopup = MutableStateFlow<Int?>(null)
    val pendingSpinPopup: StateFlow<Int?> = _pendingSpinPopup.asStateFlow()

    init {
        viewModelScope.launch {
            val settled = hubRepository.settlePendingSpin()
            if (settled > 0) {
                _pendingSpinPopup.value = settled
            }
            hubRepository.refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            hubRepository.refresh()
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun clearSpinPopup() {
        _pendingSpinPopup.value = null
    }

    fun buyItem(itemId: String) {
        viewModelScope.launch {
            val ok = hubRepository.purchaseStoreItem(itemId)
            if (ok) {
                soundManager.playVictory()
                _feedback.value = "সফলভাবে কেনা হয়েছে!" to "Purchased successfully!"
            } else {
                soundManager.playWrong()
                _feedback.value = "পর্যাপ্ত কয়েন নেই বা আগেই কেনা আছে।" to "Insufficient coins or already owned."
            }
        }
    }

    fun toggleEquip(itemId: String) {
        soundManager.playTap()
        viewModelScope.launch { hubRepository.toggleEquipItem(itemId) }
    }

    fun claimDailyLogin() {
        viewModelScope.launch {
            val reward = hubRepository.claimDailyLoginReward()
            if (reward > 0) {
                soundManager.playVictory()
                _feedback.value = "+${BanglaUtils.toBanglaDigits(reward)} কয়েন সংগৃহীত হয়েছে!" to "+$reward coins claimed!"
            } else {
                _feedback.value = "আজকের পুরস্কার ইতিমধ্যে নেওয়া হয়েছে।" to "Today's reward is already claimed."
            }
        }
    }

    fun claimMission(missionId: String) {
        viewModelScope.launch {
            val ok = hubRepository.claimMission(missionId)
            if (ok) {
                soundManager.playVictory()
                _feedback.value = "মিশন পুরস্কার সংগৃহীত হয়েছে!" to "Mission reward claimed!"
            }
        }
    }

    fun claimAchievement(achId: String) {
        viewModelScope.launch {
            val ok = hubRepository.claimAchievement(achId)
            if (ok) {
                soundManager.playVictory()
                _feedback.value = "অর্জনের পুরস্কার সংগৃহীত হয়েছে!" to "Achievement reward claimed!"
            }
        }
    }

    fun claimEvent(eventId: String) {
        viewModelScope.launch {
            val ok = hubRepository.claimEvent(eventId)
            if (ok) {
                soundManager.playVictory()
                _feedback.value = "ইভেন্ট পুরস্কার সংগৃহীত হয়েছে!" to "Event reward claimed!"
            }
        }
    }

    suspend fun startSpin(rewards: List<Int>): Pair<Int, Int>? {
        return hubRepository.startDailySpin(rewards)
    }

    fun completeSpin(showPopup: Boolean = true) {
        viewModelScope.launch {
            val settled = hubRepository.settlePendingSpin()
            if (settled > 0) {
                soundManager.playVictory()
                if (showPopup) {
                    _pendingSpinPopup.value = settled
                }
            }
        }
    }

    suspend fun performSpin(rewards: List<Int>): Pair<Int, Int>? {
        val result = hubRepository.performDailySpin(rewards)
        if (result != null) {
            soundManager.playVictory()
        }
        return result
    }

    fun savePlayerName(name: String) {
        val trimmed = name.trim().take(24)
        if (trimmed.isEmpty()) return
        soundManager.playTap()
        viewModelScope.launch {
            settingsRepository.setPlayerName(trimmed)
            hubRepository.refresh()
            _feedback.value = "নাম আপডেট হয়েছে!" to "Player name updated!"
        }
    }
}
