package com.example.core.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    BANGLA("bn", "বাংলা"),
    ENGLISH("en", "English"),
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.BANGLA }

/**
 * Lightweight, instant-switching localization helper supporting Bangla and English
 * across every screen, dialog, notification, and game mode.
 */
object AppStrings {
    fun pick(lang: AppLanguage, bn: String, en: String): String =
        if (lang == AppLanguage.BANGLA) bn else en

    fun appSubtitle(lang: AppLanguage) = pick(lang, "দেশি খেলাঘর • অফলাইন", "Village Arcade • Offline")
    fun offlineBadge(lang: AppLanguage) = pick(lang, "১০০% অফলাইন • কোনো ইন্টারনেট লাগে না", "100% Offline • No internet required")
    fun coinsLabel(lang: AppLanguage) = pick(lang, "কয়েন", "Coins")
    fun playNow(lang: AppLanguage) = pick(lang, "খেলুন", "Play")
    fun resume(lang: AppLanguage) = pick(lang, "চালু করুন", "Resume")
    fun back(lang: AppLanguage) = pick(lang, "পিছনে যান", "Back")
    fun cancel(lang: AppLanguage) = pick(lang, "বাতিল", "Cancel")
    fun confirm(lang: AppLanguage) = pick(lang, "নিশ্চিত করুন", "Confirm")
    fun close(lang: AppLanguage) = pick(lang, "বন্ধ করুন", "Close")
    fun rules(lang: AppLanguage) = pick(lang, "নিয়ম ও টিউটোরিয়াল", "Rules & Tutorial")
    fun settings(lang: AppLanguage) = pick(lang, "সেটিংস", "Settings")
    fun store(lang: AppLanguage) = pick(lang, "স্টোর", "Store")
    fun profile(lang: AppLanguage) = pick(lang, "প্রোফাইল", "Profile")
    fun dailyRewards(lang: AppLanguage) = pick(lang, "ডেইলি", "Daily")
    fun missions(lang: AppLanguage) = pick(lang, "মিশন", "Missions")
    fun achievements(lang: AppLanguage) = pick(lang, "অর্জন", "Awards")
    fun spin(lang: AppLanguage) = pick(lang, "স্পিন", "Spin")
    fun events(lang: AppLanguage) = pick(lang, "ইভেন্ট", "Events")
    fun leaderboard(lang: AppLanguage) = pick(lang, "র‍্যাংকিং", "Ranks")
    fun history(lang: AppLanguage) = pick(lang, "ইতিহাস", "History")
    fun backup(lang: AppLanguage) = pick(lang, "ব্যাকআপ", "Backup")
    fun easy(lang: AppLanguage) = pick(lang, "সহজ", "Easy")
    fun medium(lang: AppLanguage) = pick(lang, "মাঝারি", "Medium")
    fun hard(lang: AppLanguage) = pick(lang, "কঠিন", "Hard")
    fun ludoTitle(lang: AppLanguage) = pick(lang, "লুডু খেলা", "Ludo")
    fun shortLudoTitle(lang: AppLanguage) = pick(lang, "শর্ট লুডু", "Short Ludo")
    fun quizTitle(lang: AppLanguage) = pick(lang, "কুইজ", "Quiz")
    fun wordTitle(lang: AppLanguage) = pick(lang, "শব্দ ধাঁধা", "Word Puzzle")
    fun unlimited(lang: AppLanguage) = pick(lang, "আনলিমিটেড", "Unlimited")
    fun dailyPuzzle(lang: AppLanguage) = pick(lang, "আজকের ধাঁধা", "Daily Puzzle")
    fun exitConfirmTitle(lang: AppLanguage) = pick(lang, "খেলা থেকে বের হবেন?", "Leave current game?")
    fun exitConfirmBody(lang: AppLanguage) = pick(lang, "আপনার অগ্রগতি স্বয়ংক্রিয়ভাবে সংরক্ষিত থাকবে এবং পরে চালু করতে পারবেন।", "Your progress is saved automatically so you can resume later.")
    fun stay(lang: AppLanguage) = pick(lang, "খেলতে থাকুন", "Keep Playing")
    fun leave(lang: AppLanguage) = pick(lang, "বের হন", "Exit")
    fun insufficientCoins(lang: AppLanguage, needed: Int) = pick(
        lang,
        "পর্যাপ্ত কয়েন নেই (দরকার ${com.example.core.util.BanglaUtils.toBanglaDigits(needed)} কয়েন)",
        "Not enough coins (need $needed coins)",
    )
    fun soundOnVisual(lang: AppLanguage) = pick(lang, "শব্দ বন্ধ — ভিজ্যুয়াল ফিডব্যাক সক্রিয়", "Sound muted — visual feedback active")
    fun yes(lang: AppLanguage) = pick(lang, "হ্যাঁ", "Yes")
    fun no(lang: AppLanguage) = pick(lang, "না", "No")
    fun completed(lang: AppLanguage) = pick(lang, "সম্পন্ন", "Done")
    fun locked(lang: AppLanguage) = pick(lang, "তালাবদ্ধ", "Locked")
    fun unlocked(lang: AppLanguage) = pick(lang, "খোলা", "Unlocked")
    fun claim(lang: AppLanguage) = pick(lang, "সংগ্রহ করুন", "Claim")
    fun claimed(lang: AppLanguage) = pick(lang, "সংগৃহীত", "Claimed")
}
