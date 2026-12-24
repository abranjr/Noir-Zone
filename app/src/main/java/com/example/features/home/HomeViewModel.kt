package com.example.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.features.ludo.data.LudoRepository
import com.example.features.word.data.WordRepository
import com.example.shared.model.GameConstants
import com.example.shared.repository.SettingsRepository
import com.example.shared.repository.WalletRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    walletRepository: WalletRepository,
    ludoRepository: LudoRepository,
    wordRepository: WordRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val coins: StateFlow<Int> = walletRepository.coins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameConstants.INITIAL_COINS)

    val gamesWon: StateFlow<Int> = walletRepository.gamesWon
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val hasSavedLudo: StateFlow<Boolean> = ludoRepository.hasSavedGame
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val wordCompletedCount: StateFlow<Int> = wordRepository.observeCompletedIds()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val dailyDoneToday: StateFlow<Boolean> = wordRepository.observeDailyCompletedToday()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { settingsRepository.setLanguage(lang) }
    }
}
