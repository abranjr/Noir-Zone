package com.example.nz.core

import android.content.Context
import androidx.room.Room
import com.example.core.audio.SoundFeedbackManager
import com.example.core.data.AppDatabase
import com.example.core.data.GameStorageRepository
import com.example.core.data.RoomGameStorageRepository
import com.example.core.multiplayer.MultiplayerRoomManager

class NzAppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: AppDatabase = Room.databaseBuilder(
        appContext,
        AppDatabase::class.java,
        "noir_zone_db",
    ).fallbackToDestructiveMigration().build()

    val storage: GameStorageRepository = RoomGameStorageRepository(database.keyValueDao())
    val sound: SoundFeedbackManager = SoundFeedbackManager(appContext)
    val repo: NzRepository = NzRepository(storage)
    val roomManager: MultiplayerRoomManager = MultiplayerRoomManager(appContext)
}
