package com.example

import com.example.core.data.GameStorageRepository
import com.example.shared.model.GameConstants
import com.example.shared.model.LudoBoardTheme
import com.example.shared.repository.HubRepository
import com.example.shared.repository.LocalSettingsRepository
import com.example.shared.repository.LocalWalletRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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
    fun deferredLuckySpinPersistsBeforeGrantAndSettlesExactlyOnce() = runBlocking {
        val storage = FakeStorageRepository()
        val wallet = LocalWalletRepository(storage)
        val hub = HubRepository(storage, wallet)

        val startCoins = wallet.getCoins()
        val started = hub.startDailySpin(listOf(25, 50, 75))
        assertTrue(started != null)
        val expectedReward = started!!.second

        // Coins must NOT be granted while wheel is still spinning.
        assertEquals(startCoins, wallet.getCoins())

        // Second spin attempt on the same day must be blocked without premature payout.
        assertEquals(null, hub.startDailySpin(listOf(25, 50, 75)))
        assertEquals(startCoins, wallet.getCoins())

        // Settling grants exactly once; repeated settle returns 0.
        assertEquals(expectedReward, hub.settlePendingSpin())
        assertEquals(startCoins + expectedReward, wallet.getCoins())
        assertEquals(0, hub.settlePendingSpin())
        assertEquals(startCoins + expectedReward, wallet.getCoins())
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

    @Test
    fun ludoBoardThemeDefaultsSafelyPersistsAndSurvivesReset() = runBlocking {
        assertEquals(LudoBoardTheme.DESHI_COURTYARD, LudoBoardTheme.fromId(null))
        assertEquals(LudoBoardTheme.DESHI_COURTYARD, LudoBoardTheme.fromId("unknown_theme"))
        assertEquals(LudoBoardTheme.DESHI_COURTYARD, LudoBoardTheme.fromId(LudoBoardTheme.DESHI_COURTYARD.id))
        assertEquals(LudoBoardTheme.ROYAL_OBSIDIAN, LudoBoardTheme.fromId(LudoBoardTheme.ROYAL_OBSIDIAN.id))

        val storage = FakeStorageRepository()
        val settingsRepo = LocalSettingsRepository(storage)

        assertEquals(LudoBoardTheme.DESHI_COURTYARD, settingsRepo.settings.first().ludoBoardTheme)

        settingsRepo.setLudoBoardTheme(LudoBoardTheme.ROYAL_OBSIDIAN)
        assertEquals(LudoBoardTheme.ROYAL_OBSIDIAN, settingsRepo.settings.first().ludoBoardTheme)

        settingsRepo.resetAllProgress()
        assertEquals(LudoBoardTheme.ROYAL_OBSIDIAN, settingsRepo.settings.first().ludoBoardTheme)
    }

    @Test
    fun carromAndSnakesStatsTrackSeparatelyAndAccurately() = runBlocking {
        val storage = FakeStorageRepository()
        val wallet = LocalWalletRepository(storage)
        val hub = HubRepository(storage, wallet)

        hub.recordGameResult("CARROM", won = true, scoreValue = 50, summaryBn = "ক্যারম জয়", summaryEn = "Carrom win")
        hub.recordGameResult("CARROM", won = false, scoreValue = 10, summaryBn = "ক্যারম শেষ", summaryEn = "Carrom played")
        hub.recordGameResult("SNAKES", won = true, scoreValue = 100, summaryBn = "সাপ-মই জয়", summaryEn = "Snakes win")

        val snap = hub.snapshot.first()
        assertEquals(3, snap.totalGamesPlayed)
        assertEquals(2, snap.totalWins)
        assertEquals(1, snap.totalLosses)
        assertEquals(2, snap.carromMatches)
        assertEquals(1, snap.carromWins)
        assertEquals(1, snap.snakesMatches)
        assertEquals(1, snap.snakesWins)
    }
}

