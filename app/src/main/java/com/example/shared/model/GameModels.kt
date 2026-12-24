package com.example.shared.model

data class AppSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
)

object GameConstants {
    const val INITIAL_COINS = 120
    const val QUIZ_FIFTY_FIFTY_COST = 20
    const val QUIZ_REWARD_PER_CORRECT = 10
    const val QUIZ_PERFECT_BONUS = 50
    const val WORD_HINT_COST = 25
    const val WORD_LEVEL_REWARD = 25
    const val WORD_DAILY_REWARD = 45
    const val LUDO_WIN_REWARD_CLASSIC = 60
    const val LUDO_WIN_REWARD_QUICK = 35

    const val KEY_COINS = "wallet_coins"
    const val KEY_SOUND = "setting_sound"
    const val KEY_MUSIC = "setting_music"
    const val KEY_VIBRATION = "setting_vibration"
    const val KEY_LUDO_SAVE = "ludo_saved_state_json"
    const val KEY_QUIZ_BEST_PREFIX = "quiz_best_"
    const val KEY_WORD_COMPLETED = "word_completed_ids"
    const val KEY_WORD_DAILY_DATE = "word_daily_completed_date"
    const val KEY_GAMES_WON = "stats_games_won"
}
