package com.example.core.data

import kotlinx.coroutines.flow.Flow

/**
 * Storage repository interface abstracting local persistence (Room) so cloud sync
 * can be plugged in later without modifying game logic or ViewModels.
 */
interface GameStorageRepository {
    fun observeString(key: String): Flow<String?>
    suspend fun getString(key: String): String?
    suspend fun putString(key: String, value: String)
    suspend fun remove(key: String)
    suspend fun clearAll()
}

class RoomGameStorageRepository(
    private val dao: KeyValueDao,
) : GameStorageRepository {
    override fun observeString(key: String): Flow<String?> = dao.observeValue(key)

    override suspend fun getString(key: String): String? = dao.getValue(key)

    override suspend fun putString(key: String, value: String) {
        dao.putValue(KeyValueEntity(key = key, value = value))
    }

    override suspend fun remove(key: String) {
        dao.deleteValue(key)
    }

    override suspend fun clearAll() {
        dao.clearAll()
    }
}
