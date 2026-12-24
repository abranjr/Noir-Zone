package com.example.shared.repository

import com.example.core.data.GameStorageRepository
import com.example.shared.model.GameConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Shared coin wallet repository used across Ludo, Quiz, and Bangla Word Puzzle.
 */
interface WalletRepository {
    val coins: Flow<Int>
    val gamesWon: Flow<Int>
    suspend fun getCoins(): Int
    suspend fun addCoins(amount: Int)
    suspend fun spendCoins(amount: Int): Boolean
    suspend fun incrementGamesWon()
}

class LocalWalletRepository(
    private val storage: GameStorageRepository,
) : WalletRepository {

    override val coins: Flow<Int> = storage.observeString(GameConstants.KEY_COINS)
        .map { it?.toIntOrNull() ?: GameConstants.INITIAL_COINS }

    override val gamesWon: Flow<Int> = storage.observeString(GameConstants.KEY_GAMES_WON)
        .map { it?.toIntOrNull() ?: 0 }

    override suspend fun getCoins(): Int {
        return storage.getString(GameConstants.KEY_COINS)?.toIntOrNull() ?: GameConstants.INITIAL_COINS
    }

    override suspend fun addCoins(amount: Int) {
        if (amount <= 0) return
        val current = getCoins()
        storage.putString(GameConstants.KEY_COINS, (current + amount).toString())
    }

    override suspend fun spendCoins(amount: Int): Boolean {
        if (amount <= 0) return true
        val current = getCoins()
        if (current < amount) return false
        storage.putString(GameConstants.KEY_COINS, (current - amount).toString())
        return true
    }

    override suspend fun incrementGamesWon() {
        val current = storage.getString(GameConstants.KEY_GAMES_WON)?.toIntOrNull() ?: 0
        storage.putString(GameConstants.KEY_GAMES_WON, (current + 1).toString())
    }
}
