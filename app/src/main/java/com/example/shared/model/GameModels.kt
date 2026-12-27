package com.example.shared.model

import com.example.core.i18n.AppLanguage
import com.example.core.theme.SeasonalThemeId

enum class GameDifficulty(
    val bnLabel: String,
    val enLabel: String,
    val quizCoinsPerCorrect: Int,
    val wordCoinsPerLevel: Int,
) {
    EASY("সহজ", "Easy", 8, 15),
    MEDIUM("মাঝারি", "Medium", 12, 25),
    HARD("কঠিন", "Hard", 18, 40),
}

enum class LudoBoardTheme(val id: String, val bnLabel: String, val enLabel: String) {
    DESHI_COURTYARD("deshi_courtyard", "দেশি উঠোন", "Village Courtyard"),
    ROYAL_OBSIDIAN("royal_obsidian", "কালো-সোনালি", "Black & Gold"),
    ;

    companion object {
        fun fromId(raw: String?): LudoBoardTheme =
            entries.firstOrNull { it.id == raw } ?: DESHI_COURTYARD
    }
}

data class AppSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.BANGLA,
    val quizTimerEnabled: Boolean = true,
    val quizQuestionCount: Int = 10,
    val wordTimerEnabled: Boolean = false,
    val playerName: String = "খেলোয়াড়",
    val ludoBoardTheme: LudoBoardTheme = LudoBoardTheme.DESHI_COURTYARD,
    val autoSeasonalTheme: Boolean = true,
    val seasonalThemeId: SeasonalThemeId = SeasonalThemeId.AUTO,
)

enum class TxStatus { SUCCESS, FAILED }

data class CoinTransaction(
    val id: String,
    val amount: Int, // positive = earn, negative = spend
    val sourceBn: String,
    val sourceEn: String,
    val status: TxStatus,
    val timestamp: Long,
)

data class StoreItem(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val descBn: String,
    val descEn: String,
    val price: Int,
    val category: String,
)

object StoreCatalog {
    val items: List<StoreItem> = listOf(
        StoreItem("dice_royal", "রয়্যাল গোল্ড পাশা", "Royal Gold Dice", "লুডুতে উজ্জ্বল সোনালি পাশা ফ্রেম", "Golden frame for your Ludo dice", 120, "ludo"),
        StoreItem("board_bamboo", "বাঁশের নকশা বোর্ড", "Bamboo Trim Board", "উষ্ণ গ্রাম্য বাঁশ রঙের লুডু বর্ডার", "Warm village bamboo Ludo border", 150, "ludo"),
        StoreItem("badge_star", "সোনালি তারকা ব্যাজ", "Golden Star Badge", "প্রোফাইলে বিশেষ তারকা চিহ্ন", "Special star badge on your profile", 100, "profile"),
        StoreItem("badge_crown", "চ্যাম্পিয়ন মুকুট", "Champion Crown", "শীর্ষ খেলোয়াড়দের রাজকীয় ব্যাজ", "Royal crown badge for champions", 220, "profile"),
        StoreItem("quiz_hint_pack", "কুইজ হিন্ট প্যাক (৩টি)", "Quiz Hint Pack (3x)", "৩টি ফ্রি ৫০:৫০ কুইজ হিন্ট", "3 free 50:50 Quiz hints", 90, "quiz"),
        StoreItem("word_hint_pack", "ধাঁধা হিন্ট প্যাক (৩টি)", "Word Hint Pack (3x)", "৩টি ফ্রি শব্দ ধাঁধার অক্ষর হিন্ট", "3 free Word Puzzle letter hints", 90, "word"),
    )
}

data class DailyLoginState(
    val streakDay: Int = 0, // 1..7
    val lastClaimDate: String = "",
    val claimedToday: Boolean = false,
) {
    companion object {
        val rewardsByDay = listOf(25, 35, 50, 65, 80, 100, 150)
    }
}

data class DailyMission(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val target: Int,
    val progress: Int,
    val reward: Int,
    val claimed: Boolean,
)

data class AchievementDef(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val descBn: String,
    val descEn: String,
    val target: Int,
    val reward: Int,
)

object AchievementCatalog {
    val all: List<AchievementDef> = listOf(
        AchievementDef("first_win", "প্রথম বিজয়", "First Victory", "যেকোনো ১টি খেলা জিতুন", "Win any 1 game", 1, 30),
        AchievementDef("quiz_master", "কুইজ মাস্টার", "Quiz Master", "মোট ২০টি কুইজ প্রশ্নের সঠিক উত্তর দিন", "Answer 20 quiz questions correctly", 20, 60),
        AchievementDef("ludo_champ", "লুডু চ্যাম্পিয়ন", "Ludo Champion", "৩টি লুডু খেলায় জয়ী হন", "Win 3 Ludo matches", 3, 75),
        AchievementDef("puzzle_expert", "ধাঁধা বিশারদ", "Puzzle Expert", "১০টি বাংলা শব্দ ধাঁধা সমাধান করুন", "Solve 10 Word Puzzles", 10, 60),
        AchievementDef("games_10", "নিয়মিত খেলোয়াড়", "Dedicated Player", "মোট ১০টি খেলা খেলুন", "Play 10 games total", 10, 50),
        AchievementDef("levels_15", "লেভেল অভিযাত্রী", "Level Explorer", "মোট ১৫টি লেভেল সম্পন্ন করুন", "Complete 15 levels total", 15, 90),
        AchievementDef("streak_7", "৭ দিনের সাথী", "7-Day Streak", "৭ দিন ডেইলি রিওয়ার্ড নিন", "Claim 7 daily login rewards", 7, 100),
        AchievementDef("shopper", "স্মার্ট ক্রেতা", "Smart Shopper", "স্টোর থেকে ১টি আইটেম কিনুন", "Purchase 1 item from the Store", 1, 40),
    )
}

data class GameHistoryEntry(
    val id: String,
    val game: String, // LUDO, QUIZ, WORD
    val summaryBn: String,
    val summaryEn: String,
    val scoreValue: Int,
    val won: Boolean,
    val dateKey: String,
    val timestamp: Long,
)

data class SpecialEventState(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val descBn: String,
    val descEn: String,
    val durationBn: String,
    val durationEn: String,
    val target: Int,
    val progress: Int,
    val reward: Int,
    val claimed: Boolean,
)

data class PlayerStatsSnapshot(
    val playerName: String = "খেলোয়াড়",
    val totalGamesPlayed: Int = 0,
    val totalWins: Int = 0,
    val totalLosses: Int = 0,
    val totalCoinsEarned: Int = 0,
    val ludoMatches: Int = 0,
    val ludoWins: Int = 0,
    val quizAnswered: Int = 0,
    val quizCorrect: Int = 0,
    val wordSolved: Int = 0,
    val carromMatches: Int = 0,
    val carromWins: Int = 0,
    val snakesMatches: Int = 0,
    val snakesWins: Int = 0,
    val freeQuizHints: Int = 0,
    val freeWordHints: Int = 0,
    val dailyLogin: DailyLoginState = DailyLoginState(),
    val lastSpinDate: String = "",
    val ownedItemIds: Set<String> = emptySet(),
    val equippedItemIds: Set<String> = emptySet(),
    val unlockedAchievementIds: Set<String> = emptySet(),
    val claimedAchievementIds: Set<String> = emptySet(),
    val history: List<GameHistoryEntry> = emptyList(),
    val transactions: List<CoinTransaction> = emptyList(),
    val missions: List<DailyMission> = emptyList(),
    val events: List<SpecialEventState> = emptyList(),
)

object GameConstants {
    const val INITIAL_COINS = 120
    const val QUIZ_FIFTY_FIFTY_COST = 20
    const val QUIZ_CLUE_COST = 10
    const val QUIZ_REWARD_PER_CORRECT = 10
    const val QUIZ_PERFECT_BONUS = 50
    const val WORD_HINT_COST = 25
    const val WORD_LEVEL_REWARD = 25
    const val WORD_DAILY_REWARD = 45
    const val LUDO_WIN_REWARD_CLASSIC = 60
    const val LUDO_WIN_REWARD_QUICK = 35

    // Existing keys — NEVER rename or reset!
    const val KEY_COINS = "wallet_coins"
    const val KEY_SOUND = "setting_sound"
    const val KEY_MUSIC = "setting_music"
    const val KEY_VIBRATION = "setting_vibration"
    const val KEY_LUDO_SAVE = "ludo_saved_state_json"
    const val KEY_QUIZ_BEST_PREFIX = "quiz_best_"
    const val KEY_WORD_COMPLETED = "word_completed_ids"
    const val KEY_WORD_DAILY_DATE = "word_daily_completed_date"
    const val KEY_GAMES_WON = "stats_games_won"

    // New additive keys
    const val KEY_LANGUAGE = "setting_language"
    const val KEY_ANIMATIONS = "setting_animations"
    const val KEY_QUIZ_TIMER = "setting_quiz_timer"
    const val KEY_QUIZ_COUNT = "setting_quiz_count"
    const val KEY_WORD_TIMER = "setting_word_timer"
    const val KEY_PLAYER_NAME = "profile_player_name"
    const val KEY_TRANSACTIONS = "wallet_transactions_json"
    const val KEY_OWNED_ITEMS = "store_owned_items"
    const val KEY_EQUIPPED_ITEMS = "store_equipped_items"
    const val KEY_DAILY_STREAK = "daily_login_streak"
    const val KEY_DAILY_LAST_DATE = "daily_login_last_date"
    const val KEY_DAILY_MISSIONS_DATE = "daily_missions_date"
    const val KEY_DAILY_MISSIONS_JSON = "daily_missions_json"
    const val KEY_ACHIEVEMENTS_CLAIMED = "achievements_claimed_ids"
    const val KEY_STATS_JSON = "player_stats_summary_json"
    const val KEY_HISTORY_JSON = "player_game_history_json"
    const val KEY_SPIN_LAST_DATE = "lucky_spin_last_date"
    const val KEY_PENDING_SPIN_JSON = "lucky_spin_pending_json"
    const val KEY_SPIN_HISTORY = "lucky_spin_history_json"
    const val KEY_FREE_QUIZ_HINTS = "hints_free_quiz"
    const val KEY_FREE_WORD_HINTS = "hints_free_word"
    const val KEY_EVENTS_CLAIMED = "events_claimed_ids"
    const val KEY_QUIZ_LEVELS_COMPLETED = "quiz_levels_completed"
    const val KEY_TUTORIAL_SEEN_PREFIX = "tutorial_seen_"
    const val KEY_CLAIMED_REWARD_IDS = "integrity_claimed_rewards"
    const val KEY_LUDO_BOARD_THEME = "setting_ludo_board_theme"
    const val KEY_AUTO_SEASONAL_THEME = "setting_auto_seasonal_theme"
    const val KEY_SEASONAL_THEME_ID = "setting_seasonal_theme_id"
}
