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
    LUDO("ludo", "Ludo", "লুডু", "Board Race", "বোর্ড রেস", 0xFF22C58B, 10),
    CARROM("carrom", "Carrom", "ক্যারম", "Flick Arena", "ফ্লিক অ্যারেনা", 0xFFFFAE42, 10),
    SNAKES("snakes", "Snakes & Ladders", "সাপ ও মই", "Climb 100", "১০০-তে ওঠা", 0xFFFF5E6C, 10),
    QUIZ("quiz", "Quiz", "কুইজ", "Brain Arena", "মেধা চ্যালেঞ্জ", 0xFF2CB9FF, 10),
    WORD("word", "Shobdo Dhadha", "শব্দ ধাঁধা", "Word Puzzle", "শব্দ খেলা", 0xFFB47CFF, 10),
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
        /**
         * Rank is computed strictly from genuine gameplay achievements (wins, stars, levels, XP).
         * Coins can NEVER buy rank points.
         */
        fun fromPoints(points: Int): RankTier {
            return entries.lastOrNull { points >= it.minPoints } ?: BRONZE
        }

        fun nextTier(current: RankTier): RankTier? {
            val idx = entries.indexOf(current)
            return entries.getOrNull(idx + 1)
        }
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
    val stars: Int, // 0..3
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

data class RecentPlayEntry(
    val gameId: GameId,
    val level: Int,
    val won: Boolean,
    val stars: Int,
    val score: Int,
    val timestamp: Long,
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
    val cycleDay: Int = 0, // 0..6 (next claim index)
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
        val cycleRewards = listOf(30, 45, 60, 75, 100, 125, 200)
        const val WEEKLY_BONUS_COINS = 180
        const val CHEST_REWARD_COINS = 90
    }
}

data class NzSettings(
    val language: AppLang = AppLang.ENGLISH,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val quizTimerEnabled: Boolean = true,
    val activeThemeId: String = "noir_obsidian",
    val activeAvatarId: String = "av_spark",
)

data class NzSnapshot(
    val playerName: String = "Player One",
    val coins: Int = 150,
    val xp: Int = 0,
    val totalMatches: Int = 0,
    val totalWins: Int = 0,
    val totalPerfects: Int = 0,
    val totalCoinsEarned: Int = 0,
    val totalCoinsSpent: Int = 0,
    val freeHints: Int = 2,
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
    /** Player Level computed directly from XP (every 120 XP = +1 level). */
    val playerLevel: Int get() = (xp / 120) + 1
    val xpInCurrentLevel: Int get() = xp % 120
    val xpForNextLevel: Int get() = 120
    val totalStars: Int get() = gameStats.values.sumOf { it.totalStars }
    val totalCompletedLevels: Int get() = gameStats.values.sumOf { it.completedLevels }

    /** Genuine gameplay Rank points — strictly NEVER bought with coins. */
    val rankPoints: Int get() = (totalWins * 25) + (totalStars * 15) + (totalPerfects * 30) + (xp / 5)
    val rank: RankTier get() = RankTier.fromPoints(rankPoints)
    val nextRank: RankTier? get() = RankTier.nextTier(rank)
}

object NzCatalog {
    val avatars = listOf(
        AvatarDef("av_spark", "Nova Spark", "নোভা স্পার্ক", 0, 0xFF6E6BFF, 0xFF2CB9FF, "✦"),
        AvatarDef("av_jade", "Jade Ace", "জেড এস", 120, 0xFF22C58B, 0xFF0E7A57, "◆"),
        AvatarDef("av_amber", "Solar Striker", "সোলার স্ট্রাইকার", 160, 0xFFFFAE42, 0xFFD96D14, "▲"),
        AvatarDef("av_coral", "Crimson Fox", "ক্রিমসন ফক্স", 200, 0xFFFF5E6C, 0xFFB82A48, "❖"),
        AvatarDef("av_orchid", "Orbit Sage", "অরবিট সেজ", 240, 0xFFB47CFF, 0xFF6A38C2, "◉"),
        AvatarDef("av_crown", "Grand Crest", "গ্র্যান্ড ক্রেস্ট", 380, 0xFFF8C146, 0xFFC78A10, "♛"),
    )

    val themes = listOf(
        ThemeSkinDef("noir_obsidian", "Noir Obsidian", "নোয়ার অবসিডিয়ান", 0, false, 0xFF6E6BFF, 0xFF2CB9FF, 0xFF0B0E14, 0xFF161C29),
        ThemeSkinDef("pearl_daylight", "Pearl Daylight", "পার্ল ডেলাইট", 0, true, 0xFF5652E6, 0xFF189E72, 0xFFF4F6FB, 0xFFFFFFFF),
        ThemeSkinDef("emerald_velvet", "Emerald Velvet", "এমেরাল্ড ভেলভেট", 220, false, 0xFF22C58B, 0xFFF8C146, 0xFF0A1412, 0xFF12231F),
        ThemeSkinDef("royal_twilight", "Royal Twilight", "রয়্যাল টোয়াইলাইট", 280, false, 0xFFB47CFF, 0xFFFF6E91, 0xFF100C1A, 0xFF1C162B),
    )

    val dailyMissions = listOf(
        MissionDef("d_play_any", MissionPeriod.DAILY, "Warm-Up", "ওয়ার্ম-আপ", "Play any 2 matches today", "আজ যেকোনো ২টি ম্যাচ খেলুন", 2, 45, 35),
        MissionDef("d_win_1", MissionPeriod.DAILY, "First Taste", "প্রথম জয়", "Win 1 match today", "আজ ১টি ম্যাচ জিতুন", 1, 55, 40),
        MissionDef("d_quiz", MissionPeriod.DAILY, "Quick Thinker", "দ্রুত চিন্তা", "Answer 5 Quiz questions right", "কুইজে ৫টি সঠিক উত্তর দিন", 5, 50, 35, GameId.QUIZ),
        MissionDef("d_word", MissionPeriod.DAILY, "Word Hunter", "শব্দ শিকারী", "Solve 1 Word Puzzle", "১টি শব্দ ধাঁধা সমাধান করুন", 1, 45, 35, GameId.WORD),
        MissionDef("d_level", MissionPeriod.DAILY, "Level Climber", "লেভেল অভিযাত্রী", "Complete 2 game levels", "২টি লেভেল সম্পন্ন করুন", 2, 70, 50),
    )

    val weeklyMissions = listOf(
        MissionDef("w_play_10", MissionPeriod.WEEKLY, "Active Gamer", "নিয়মিত খেলোয়াড়", "Play 10 matches this week", "এই সপ্তাহে ১০টি ম্যাচ খেলুন", 10, 140, 110),
        MissionDef("w_win_5", MissionPeriod.WEEKLY, "Rising Star", "উদীয়মান তারকা", "Win 5 matches this week", "এই সপ্তাহে ৫টি ম্যাচ জিতুন", 5, 180, 130),
        MissionDef("w_levels_6", MissionPeriod.WEEKLY, "Stage Master", "স্টেজ মাস্টার", "Complete 6 levels across games", "মোট ৬টি লেভেল সম্পন্ন করুন", 6, 200, 150),
        MissionDef("w_ludo_2", MissionPeriod.WEEKLY, "Ludo Tactician", "লুডু কৌশলবিদ", "Win 2 Ludo matches", "২টি লুডু ম্যাচ জিতুন", 2, 160, 120, GameId.LUDO),
    )

    val specialChallenges = listOf(
        MissionDef("s_perfect", MissionPeriod.SPECIAL, "Flawless Run", "নিখুঁত খেলা", "Earn 3 stars on 2 levels", "২টি লেভেলে ৩ স্টার অর্জন করুন", 2, 220, 160),
        MissionDef("s_all_5", MissionPeriod.SPECIAL, "All-Rounder", "অলরাউন্ডার", "Win in 3 different games", "৩টি ভিন্ন গেমে জয়ী হন", 3, 250, 180),
        MissionDef("s_quiz_perf", MissionPeriod.SPECIAL, "Quiz Ace", "কুইজ এস", "Score 100% on a Quiz level", "কুইজ লেভেলে ১০০% স্কোর করুন", 1, 200, 150, GameId.QUIZ),
    )

    val allMissions: List<MissionDef> = dailyMissions + weeklyMissions + specialChallenges

    val achievements = listOf(
        AchievementDef("first_win", "First Victory", "প্রথম বিজয়", "Win your very first match", "আপনার প্রথম ম্যাচটি জিতুন", 1, 40, 50, 0xFF22C58B),
        AchievementDef("ludo_champ", "Ludo Champion", "লুডু চ্যাম্পিয়ন", "Win 5 Ludo matches", "৫টি লুডু ম্যাচ জিতুন", 5, 120, 100, 0xFF22C58B),
        AchievementDef("carrom_expert", "Carrom Expert", "ক্যারম এক্সপার্ট", "Win 5 Carrom matches", "৫টি ক্যারম ম্যাচ জিতুন", 5, 120, 100, 0xFFFFAE42),
        AchievementDef("snake_climber", "Sky Climber", "স্কাই ক্লাইম্বার", "Win 3 Snakes & Ladders matches", "৩টি সাপ-মই ম্যাচ জিতুন", 3, 100, 90, 0xFFFF5E6C),
        AchievementDef("quiz_master", "Quiz Master", "কুইজ মাস্টার", "Answer 25 quiz questions right", "২৫টি কুইজ প্রশ্নের সঠিক উত্তর দিন", 25, 130, 110, 0xFF2CB9FF),
        AchievementDef("word_genius", "Word Genius", "শব্দ প্রতিভা", "Solve 10 Shobdo Dhadha levels", "১০টি শব্দ ধাঁধা সমাধান করুন", 10, 130, 110, 0xFFB47CFF),
        AchievementDef("perfect_player", "Perfect Player", "পারফেক্ট প্লেয়ার", "Earn 5 three-star ratings", "৫টি লেভেলে ৩ স্টার পান", 5, 150, 120, 0xFFF8C146),
        AchievementDef("coin_collector", "Coin Collector", "কয়েন সংগ্রাহক", "Earn 1,000 lifetime coins", "মোট ১,০০০ কয়েন অর্জন করুন", 1000, 180, 120, 0xFFF8C146),
        AchievementDef("streak_master", "Daily Streak Master", "স্ট্রিক মাস্টার", "Reach a 7-day login streak", "টানা ৭ দিন লগইন করুন", 7, 200, 150, 0xFFFF6E91),
    )

    val spinWheelRewards = listOf(20, 40, 60, 30, 100, 25, 80, 150)

    const val HINT_PACK_PRICE = 75
    const val HINT_PACK_COUNT = 3
    const val SINGLE_HINT_COST = 25
    const val INITIAL_COINS = 150
}
