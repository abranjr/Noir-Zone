package com.example

import com.example.core.data.GameStorageRepository
import com.example.shared.model.GameConstants
import com.example.shared.repository.HubRepository
import com.example.shared.repository.LocalWalletRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class FakeStorageRepository : GameStorageRepository {
    private val map = MutableStateFlow<Map<String, String>>(emptyMap())

    override fun observeString(key: String): Flow<String?> = map.map { it[key] }
    override suspend fun getString(key: String): String? = map.value[key]
    override suspend fun putString(key: String, value: String) {
        map.value = map.value + (key to value)
    }
    override suspend fun remove(key: String) {
        map.value = map.value - key
    }
    override suspend fun clearAll() {
        map.value = emptyMap()
    }
}

@RunWith(RobolectricTestRunner::class)
class HubRepositoryTest {

    @Test
    fun grantRewardOncePreventsDuplicateClaims() = runBlocking {
        val storage = FakeStorageRepository()
        val wallet = LocalWalletRepository(storage)
        val hub = HubRepository(storage, wallet)

        assertTrue(hub.grantRewardOnce("bonus_key_1", 50, "টেস্ট", "Test"))
        assertFalse(hub.grantRewardOnce("bonus_key_1", 50, "টেস্ট", "Test"))
        assertEquals(GameConstants.INITIAL_COINS + 50, wallet.getCoins())
    }

    @Test
    fun storePurchaseDeductsOnceAndBlocksDuplicatePermanentBuy() = runBlocking {
        val storage = FakeStorageRepository()
        val wallet = LocalWalletRepository(storage)
        val hub = HubRepository(storage, wallet)

        // INITIAL_COINS is 120 -> dice_royal costs 120
        assertTrue(hub.purchaseStoreItem("dice_royal"))
        assertEquals(0, wallet.getCoins())
        assertFalse(hub.purchaseStoreItem("dice_royal"))

        // Cannot buy another item when coins = 0
        assertFalse(hub.purchaseStoreItem("board_bamboo"))
        assertEquals(0, wallet.getCoins())
    }

    @Test
    fun dailyLoginAndSpinClaimOnlyOncePerDay() = runBlocking {
        val storage = FakeStorageRepository()
        val wallet = LocalWalletRepository(storage)
        val hub = HubRepository(storage, wallet)

        val first = hub.claimDailyLoginReward()
        val second = hub.claimDailyLoginReward()
        assertTrue(first > 0)
        assertEquals(0, second)

        val spin1 = hub.performDailySpin(listOf(20, 30, 40))
        val spin2 = hub.performDailySpin(listOf(20, 30, 40))
        assertTrue(spin1 != null)
        assertTrue(spin2 == null)
    }

    @Test
    fun backupVerifiesChecksumAndNeverDowngradesCoins() = runBlocking {
        val storage = FakeStorageRepository()
        val wallet = LocalWalletRepository(storage)
        val hub = HubRepository(storage, wallet)

        wallet.addCoins(100) // now 220
        val validJson = hub.exportBackupJson()

        // Tampered JSON must fail
        assertFalse(hub.importBackupJson(validJson.replace("NoirZone", "Tampered")))

        // Higher current coins must NOT be downgraded by older backup
        wallet.addCoins(300) // now 520
        assertTrue(hub.importBackupJson(validJson))
        assertEquals(520, wallet.getCoins())
    }
}
