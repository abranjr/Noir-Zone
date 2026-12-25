package com.example.core.di

import android.content.Context
import androidx.room.Room
import com.example.core.audio.SoundFeedbackManager
import com.example.core.data.AppDatabase
import com.example.core.data.GameStorageRepository
import com.example.core.data.RoomGameStorageRepository
import com.example.core.multiplayer.MultiplayerRoomManager
import com.example.features.ludo.data.LocalLudoRepository
import com.example.features.ludo.data.LudoRepository
import com.example.features.quiz.data.LocalQuizRepository
import com.example.features.quiz.data.QuizRepository
import com.example.features.word.data.LocalWordRepository
import com.example.features.word.data.WordRepository
import com.example.shared.repository.HubRepository
import com.example.shared.repository.LocalSettingsRepository
import com.example.shared.repository.LocalWalletRepository
import com.example.shared.repository.SettingsRepository
import com.example.shared.repository.WalletRepository

/**
 * Manual dependency container keeping all repositories and game services cleanly decoupled
 * from UI composables so storage backends can be swapped in the future.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            AppDatabase::class.java,
            "noir_zone_offline.db",
        ).build()
    }

    val storage: GameStorageRepository by lazy {
        RoomGameStorageRepository(database.keyValueDao())
    }

    val soundManager: SoundFeedbackManager by lazy {
        SoundFeedbackManager(appContext)
    }

    val walletRepository: WalletRepository by lazy {
        LocalWalletRepository(storage)
    }

    val settingsRepository: SettingsRepository by lazy {
        LocalSettingsRepository(storage)
    }

    val hubRepository: HubRepository by lazy {
        HubRepository(storage, walletRepository)
    }

    val ludoRepository: LudoRepository by lazy {
        LocalLudoRepository(storage)
    }

    val quizRepository: QuizRepository by lazy {
        LocalQuizRepository(appContext, storage)
    }

    val wordRepository: WordRepository by lazy {
        LocalWordRepository(appContext, storage)
    }

    val roomManager: MultiplayerRoomManager by lazy {
        MultiplayerRoomManager(appContext)
    }
}
