package com.example.nz.core

enum class AppLang(val code: String, val nativeName: String) {
    ENGLISH("en", "English"),
    BANGLA("bn", "বাংলা"),
    ;

    companion object {
        fun fromCode(raw: String?): AppLang = entries.firstOrNull { it.code == raw } ?: ENGLISH
    }
}

enum class GameId(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val shortEn: String,
    val shortBn: String,
    val accentHex: Long,
    val totalLevels: Int = 10,
) {
    LUDO("ludo", "Ludo", "লুডু", "Board Race", "বোর্ড রেস", 0xFF34C759, 10),
    SNAKES("snakes", "Snake Ludo", "সাপ ও মই", "Climb to 100", "১০০-তে ওঠা", 0xFFFF3B30, 10),
    CARROM("carrom", "Carrom", "ক্যারম", "Flick Arena", "ফ্লিক অ্যারেনা", 0xFFFF9500, 10),
    QUIZ("quiz", "Quiz", "কুইজ", "Timed Trivia", "মেধা চ্যালেঞ্জ", 0xFF007AFF, 10),
    WORD("word", "Word Puzzle", "শব্দ ধাঁধা", "Shobdo Dhadha", "শব্দ খেলা", 0xFFAF52DE, 10),
    ;

    companion object {
        fun fromId(raw: String?): GameId = entries.firstOrNull { it.id == raw } ?: LUDO
    }
}

enum class Difficulty(val id: String, val labelEn: String, val labelBn: String, val coinMultiplier: Float) {
    EASY("easy", "Easy", "সহজ", 1.0f),
    MEDIUM("medium", "Medium", "মাঝারি", 1.35f),
    HARD("hard", "Hard", "কঠিন", 1.75f),
    ;

    companion object {
        fun fromId(raw: String?): Difficulty = entries.firstOrNull { it.id == raw } ?: EASY
    }
}

/**
 * Legacy enum retained for source compatibility; new screens use NzRankBand / NzRankPosition.
 */
enum class RankTier(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val minPoints: Int,
    val colorHex: Long,
    val secondaryHex: Long,
) {
    BRONZE("bronze", "Bronze", "ব্রোঞ্জ", 0, 0xFFCD7F32, 0xFF8C531E),
    SILVER("silver", "Silver", "সিলভার", 120, 0xFFB8C4D4, 0xFF7B8899),
    GOLD("gold", "Gold", "গোল্ড", 320, 0xFFF8C146, 0xFFC78A10),
    PLATINUM("platinum", "Platinum", "প্ল্যাটিনাম", 650, 0xFF5DE2E7, 0xFF1F9AA3),
    DIAMOND("diamond", "Diamond", "ডায়মন্ড", 1100, 0xFF8E9EFF, 0xFF4F5FE8),
    LEGEND("legend", "Legend", "লিজেন্ড", 1800, 0xFFFF6E91, 0xFFD93B6A),
    ;

    companion object {
        fun fromPoints(points: Int): RankTier = entries.lastOrNull { points >= it.minPoints } ?: BRONZE
        fun nextTier(current: RankTier): RankTier? = entries.getOrNull(entries.indexOf(current) + 1)
    }
}

enum class MissionPeriod { DAILY, WEEKLY, SPECIAL }

data class MissionDef(
    val id: String,
    val period: MissionPeriod,
    val titleEn: String,
    val titleBn: String,
    val descEn: String,
    val descBn: String,
    val target: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val gameFilter: GameId? = null,
)

data class MissionState(
    val def: MissionDef,
    val progress: Int,
    val claimed: Boolean,
) {
    val isComplete: Boolean get() = progress >= def.target
    val fraction: Float get() = if (def.target <= 0) 0f else (progress.toFloat() / def.target).coerceIn(0f, 1f)
}

data class AchievementDef(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val descEn: String,
    val descBn: String,
    val target: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val accentHex: Long,
)

data class AchievementState(
    val def: AchievementDef,
    val progress: Int,
    val claimed: Boolean,
) {
    val isUnlocked: Boolean get() = progress >= def.target
    val fraction: Float get() = if (def.target <= 0) 0f else (progress.toFloat() / def.target).coerceIn(0f, 1f)
}

data class AvatarDef(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val price: Int,
    val primaryHex: Long,
    val secondaryHex: Long,
    val glyph: String,
)

data class ThemeSkinDef(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val price: Int,
    val isLight: Boolean,
    val primaryHex: Long,
    val accentHex: Long,
    val bgHex: Long,
    val surfaceHex: Long,
)

data class LevelState(
    val level: Int,
    val unlocked: Boolean,
    val stars: Int,
    val bestScore: Int = 0,
    val unlockCost: Int = 60,
    val difficulty: Difficulty = when {
        level <= 3 -> Difficulty.EASY
        level <= 7 -> Difficulty.MEDIUM
        else -> Difficulty.HARD
    },
)

data class GameStats(
    val played: Int = 0,
    val wins: Int = 0,
    val bestScore: Int = 0,
    val totalCorrect: Int = 0,
    val totalAnswered: Int = 0,
    val levels: List<LevelState> = (1..10).map { LevelState(it, unlocked = it == 1, stars = 0, unlockCost = 40 + it * 20) },
) {
    val totalStars: Int get() = levels.sumOf { it.stars }
    val completedLevels: Int get() = levels.count { it.stars > 0 }
    val unlockedCount: Int get() = levels.count { it.unlocked }
    val winRatePercent: Int get() = if (played == 0) 0 else (wins * 100) / played
}

data class GameOptions(
    val vsAi: Boolean = true,
    val playerCount: Int = 2,
)

data class RecentPlayEntry(
    val gameId: GameId,
    val level: Int,
    val won: Boolean,
    val stars: Int,
    val score: Int,
    val timestamp: Long,
    val starDelta: Int = 0,
    val protectionUsed: Boolean = false,
)

data class CoinTx(
    val id: String,
    val delta: Int,
    val reasonEn: String,
    val reasonBn: String,
    val timestamp: Long,
    val success: Boolean = true,
)

data class DailyStreakState(
    val streakDays: Int = 0,
    val cycleDay: Int = 0,
    val lastClaimDate: String = "",
    val claimedToday: Boolean = false,
    val weeklyBonusClaimedWeek: String = "",
    val chestClaimedDate: String = "",
    val chestReady: Boolean = false,
    val lastSpinDate: String = "",
) {
    val canSpinToday: Boolean get() = lastSpinDate.isEmpty() || !spinClaimedTodayFlag
    var spinClaimedTodayFlag: Boolean = false

    companion object {
        val cycleRewards = listOf(40, 55, 70, 90, 110, 140, 220)
        const val WEEKLY_BONUS_COINS = 180
        const val CHEST_REWARD_COINS = 90
        const val DAILY_FREE_GIFT_COINS = 50
    }
}

data class DynamicIslandEvent(
    val id: Long = System.nanoTime(),
    val glyph: String,
    val title: String,
    val subtitle: String,
    val accentHex: Long = 0xFF007AFF,
)

data class MysteryBoxResult(
    val wonItem: StoreItem?,
    val coinsFallback: Int,
    val rarity: ItemRarity,
    val alreadyOwned: Boolean,
)

data class NzSettings(
    val language: AppLang = AppLang.ENGLISH,
    val isDarkMode: Boolean = false, // Light Mode by default as requested!
    val reduceMotion: Boolean = false,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val quizTimerEnabled: Boolean = true,
    val activeThemeId: String = "pearl_daylight",
    val activeAvatarId: String = "av_leaf",
    val glassTintLevel: Float = 0.5f, // 0f = Clear, 0.5f = balanced default, 1f = Tinted
    val glassQualityOverride: String = "auto", // auto | ultra | balanced | light
)

data class NzSnapshot(
    val playerName: String = "Player One",
    val profilePhotoPath: String? = null,
    val coins: Int = 250,
    val xp: Int = 0,
    val totalMatches: Int = 0,
    val totalWins: Int = 0,
    val totalPerfects: Int = 0,
    val totalCoinsEarned: Int = 0,
    val totalCoinsSpent: Int = 0,
    val freeHints: Int = 2,
    // New shared 17-rank / 600-star competitive system
    val rankStarsTotal: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val highestRankStars: Int = 0,
    val seasonId: Int = NzRankSystem.currentSeasonId(),
    val legendPrizeActive: Boolean = false,
    // Anti-rollback date protection
    val highestSeenEpochMs: Long = 0L,
    val highestSeenDateKey: String = "",
    val clockRollbackDetected: Boolean = false,
    // Daily mission 7-day streak & daily gift
    val dailyMissionStreakDays: Int = 0,
    val lastDailyMissionStreakDate: String = "",
    val lastDailyGiftDate: String = "",
    // Protection card (1 star-loss save per day)
    val protectionUsedDate: String = "",
    // Store & cosmetics
    val ownedStoreItems: Set<String> = NzStoreCatalog.defaultOwnedIds,
    val equippedItems: Map<StoreSlot, String> = NzStoreCatalog.defaultEquipped,
    val lifelineCounts: Map<String, Int> = mapOf(
        "quiz_5050" to 2,
        "quiz_time" to 2,
        "quiz_skip" to 1,
        "word_reveal" to 2,
        "word_hint" to 2,
        "word_shuffle" to 2,
        "word_time" to 2,
        "protection_card" to 1,
    ),
    // Per-game last used options & onboarding
    val lastPlayedGame: GameId = GameId.LUDO,
    val gameOptions: Map<GameId, GameOptions> = GameId.entries.associateWith { GameOptions() },
    val seenHowToGames: Set<GameId> = emptySet(),
    // Preserved legacy fields
    val settings: NzSettings = NzSettings(),
    val streak: DailyStreakState = DailyStreakState(),
    val gameStats: Map<GameId, GameStats> = GameId.entries.associateWith { GameStats() },
    val missions: List<MissionState> = emptyList(),
    val achievements: List<AchievementState> = emptyList(),
    val ownedAvatars: Set<String> = setOf("av_spark"),
    val ownedThemes: Set<String> = setOf("noir_obsidian", "pearl_daylight"),
    val recentPlays: List<RecentPlayEntry> = emptyList(),
    val transactions: List<CoinTx> = emptyList(),
    val lastDailyQuizDate: String = "",
    val lastDailyWordDate: String = "",
    val pendingSpinReward: Int = 0,
) {
    val playerLevel: Int get() = (xp / 120) + 1
    val xpInCurrentLevel: Int get() = xp % 120
    val xpForNextLevel: Int get() = 120
    val totalStars: Int get() = gameStats.values.sumOf { it.totalStars }
    val totalCompletedLevels: Int get() = gameStats.values.sumOf { it.completedLevels }
    val winRatePercent: Int get() = if (totalMatches == 0) 0 else (totalWins * 100) / totalMatches

    // Shared 17-rank computed from rankStarsTotal (0..600)
    val rankPosition: NzRankPosition get() = NzRankSystem.fromTotalStars(rankStarsTotal)
    val highestRankPosition: NzRankPosition get() = NzRankSystem.fromTotalStars(highestRankStars)
    val rankDifficulty: NzRankDifficultyConfig get() = NzRankSystem.difficultyFor(rankPosition.band)

    // Backwards-compatible convenience helpers
    val rankPoints: Int get() = rankStarsTotal * 3
    val rank: RankTier get() = RankTier.fromPoints(rankPoints)
    val nextRank: RankTier? get() = RankTier.nextTier(rank)

    fun equippedId(slot: StoreSlot): String =
        equippedItems[slot] ?: NzStoreCatalog.defaultEquipped[slot].orEmpty()

    fun lifelineCount(key: String): Int = lifelineCounts[key] ?: 0
    val protectionCards: Int get() = lifelineCount("protection_card")

    val canClaimDailyGiftToday: Boolean
        get() = !clockRollbackDetected && lastDailyGiftDate != highestSeenDateKey.ifEmpty { "" }

    val canUseProtectionToday: Boolean
        get() = protectionCards > 0 && !clockRollbackDetected && protectionUsedDate != highestSeenDateKey.ifEmpty { "" }
}

object NzCatalog {
    val avatars = listOf(
        AvatarDef("av_leaf", "Leaf", "পাতা", 0, 0xFF34C759, 0xFF248A3D, "🍃"),
        AvatarDef("av_flower", "Blossom", "ফুল", 0, 0xFFFFCC00, 0xFFFF9500, "🌼"),
        AvatarDef("av_sun", "Sun", "সূর্য", 0, 0xFFFFB703, 0xFFFB8500, "☀️"),
        AvatarDef("av_moon", "Moon", "চাঁদ", 0, 0xFF5E5CE6, 0xFF3634A3, "🌙"),
        AvatarDef("av_tree", "Tree", "গাছ", 0, 0xFF2D6A4F, 0xFF52B788, "🌳"),
        AvatarDef("av_cloud", "Cloud", "মেঘ", 0, 0xFF64D2FF, 0xFF0A84FF, "☁️"),
        AvatarDef("av_butterfly", "Butterfly", "প্রজাপতি", 0, 0xFF5AC8FA, 0xFFAF52DE, "🦋"),
        AvatarDef("av_bird", "Bird", "পাখি", 0, 0xFF007AFF, 0xFF5AC8FA, "🐦"),
    )

    val themes = listOf(
        ThemeSkinDef("pearl_daylight", "iOS Daylight", "আইওএস লাইট", 0, true, 0xFF007AFF, 0xFF34C759, 0xFFF2F2F7, 0xFFFFFFFF),
        ThemeSkinDef("noir_obsidian", "iOS Midnight", "আইওএস ডার্ক", 0, false, 0xFF0A84FF, 0xFF30D158, 0xFF000000, 0xFF1C1C1E),
        ThemeSkinDef("emerald_velvet", "Mint Emerald", "মিন্ট সবুজ", 180, true, 0xFF28A745, 0xFF34C759, 0xFFF2F7F4, 0xFFFFFFFF),
        ThemeSkinDef("royal_twilight", "Iris Violet", "বেগুনি", 190, false, 0xFF7C4DFF, 0xFFBF5AF2, 0xFF0D0B14, 0xFF1B1629),
    )

    // Daily Missions give COINS ONLY (zero stars!), per requirement.
    val dailyMissions = listOf(
        MissionDef("d_play_any", MissionPeriod.DAILY, "Play 2 Matches", "২টি ম্যাচ খেলুন", "Play any 2 games today (coins only)", "আজ যেকোনো ২টি গেম খেলুন", 2, 60, 0),
        MissionDef("d_win_1", MissionPeriod.DAILY, "Claim a Victory", "১টি জয় পান", "Win 1 match in any game", "যেকোনো গেমে ১টি ম্যাচ জিতুন", 1, 75, 0),
        MissionDef("d_quiz", MissionPeriod.DAILY, "Quiz Warm-Up", "কুইজ প্রস্তুতি", "Answer 5 Quiz questions right", "কুইজে ৫টি সঠিক উত্তর দিন", 5, 65, 0, GameId.QUIZ),
        MissionDef("d_word", MissionPeriod.DAILY, "Word Solver", "শব্দ সমাধান", "Complete 1 Word Puzzle", "১টি শব্দ ধাঁধা সমাধান করুন", 1, 60, 0, GameId.WORD),
        MissionDef("d_board", MissionPeriod.DAILY, "Board Master", "বোর্ড খেলা", "Finish 1 Ludo, Snake or Carrom match", "লুডু, সাপ-মই বা ক্যারম খেলুন", 1, 70, 0),
    )

    val weeklyMissions = listOf(
        MissionDef("w_play_10", MissionPeriod.WEEKLY, "Dedicated Player", "নিয়মিত খেলোয়াড়", "Play 10 matches this week", "এই সপ্তাহে ১০টি ম্যাচ খেলুন", 10, 160, 0),
        MissionDef("w_win_5", MissionPeriod.WEEKLY, "Streak Hunter", "জয়ের ধারা", "Win 5 matches this week", "এই সপ্তাহে ৫টি ম্যাচ জিতুন", 5, 220, 0),
        MissionDef("w_ludo_2", MissionPeriod.WEEKLY, "Ludo Tactician", "লুডু কৌশলবিদ", "Win 2 Ludo matches", "২টি লুডু ম্যাচ জিতুন", 2, 180, 0, GameId.LUDO),
    )

    val specialChallenges = listOf(
        MissionDef("s_all_5", MissionPeriod.SPECIAL, "All-Rounder", "অলরাউন্ডার", "Win in 3 different games", "৩টি ভিন্ন গেমে জয়ী হন", 3, 280, 0),
        MissionDef("s_quiz_perf", MissionPeriod.SPECIAL, "Quiz Ace", "কুইজ এস", "Score 100% on a Quiz", "কুইজে ১০০% স্কোর করুন", 1, 220, 0, GameId.QUIZ),
    )

    val allMissions: List<MissionDef> = dailyMissions + weeklyMissions + specialChallenges

    val achievements = listOf(
        AchievementDef("first_win", "First Victory", "প্রথম বিজয়", "Win your very first match", "আপনার প্রথম ম্যাচটি জিতুন", 1, 50, 40, 0xFF34C759),
        AchievementDef("ludo_champ", "Ludo Champion", "লুডু চ্যাম্পিয়ন", "Win 5 Ludo matches", "৫টি লুডু ম্যাচ জিতুন", 5, 140, 80, 0xFF34C759),
        AchievementDef("carrom_expert", "Carrom Expert", "ক্যারম এক্সপার্ট", "Win 5 Carrom matches", "৫টি ক্যারম ম্যাচ জিতুন", 5, 140, 80, 0xFFFF9500),
        AchievementDef("snake_climber", "Sky Climber", "স্কাই ক্লাইম্বার", "Win 3 Snake Ludo matches", "৩টি সাপ-মই ম্যাচ জিতুন", 3, 120, 70, 0xFFFF3B30),
        AchievementDef("quiz_master", "Quiz Master", "কুইজ মাস্টার", "Answer 25 quiz questions right", "২৫টি কুইজ প্রশ্নের সঠিক উত্তর দিন", 25, 160, 90, 0xFF007AFF),
        AchievementDef("word_genius", "Word Genius", "শব্দ প্রতিভা", "Solve 10 Word Puzzles", "১০টি শব্দ ধাঁধা সমাধান করুন", 10, 160, 90, 0xFFAF52DE),
        AchievementDef("coin_collector", "Coin Collector", "কয়েন সংগ্রাহক", "Earn 1,500 lifetime coins", "মোট ১,৫০০ কয়েন অর্জন করুন", 1500, 200, 100, 0xFFFF9500),
        AchievementDef("streak_master", "Mission Streak", "স্ট্রিক মাস্টার", "Reach a 7-day mission streak", "টানা ৭ দিন মিশন পূরণ করুন", 7, 240, 120, 0xFFFF2D55),
    )

    val spinWheelRewards = listOf(20, 40, 60, 30, 100, 25, 80, 150)

    const val HINT_PACK_PRICE = 75
    const val HINT_PACK_COUNT = 3
    const val SINGLE_HINT_COST = 25
    const val INITIAL_COINS = 250
}
