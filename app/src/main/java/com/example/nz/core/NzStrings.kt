package com.example.nz.core

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.core.util.BanglaUtils

val LocalNzLang = staticCompositionLocalOf { AppLang.ENGLISH }

object NzStrings {
    fun pick(lang: AppLang, en: String, bn: String): String =
        if (lang == AppLang.BANGLA) bn else en

    fun num(lang: AppLang, value: Int): String =
        if (lang == AppLang.BANGLA) BanglaUtils.toBanglaDigits(value) else value.toString()

    fun gameTitle(lang: AppLang, game: GameId): String =
        if (lang == AppLang.BANGLA) game.titleBn else game.titleEn

    fun gameTag(lang: AppLang, game: GameId): String =
        if (lang == AppLang.BANGLA) game.shortBn else game.shortEn

    fun diffLabel(lang: AppLang, diff: Difficulty): String =
        if (lang == AppLang.BANGLA) diff.labelBn else diff.labelEn

    fun rankTitle(lang: AppLang, rank: RankTier): String =
        if (lang == AppLang.BANGLA) rank.titleBn else rank.titleEn

    // Primary navigation tabs
    fun tabHome(lang: AppLang) = pick(lang, "Home", "হোম")
    fun tabGames(lang: AppLang) = pick(lang, "Games", "গেমস")
    fun tabMissions(lang: AppLang) = pick(lang, "Missions", "মিশন")
    fun tabRewards(lang: AppLang) = pick(lang, "Rewards", "রিওয়ার্ড")
    fun tabProfile(lang: AppLang) = pick(lang, "Profile", "প্রোফাইল")

    // Common actions
    fun play(lang: AppLang) = pick(lang, "Play", "খেলুন")
    fun replay(lang: AppLang) = pick(lang, "Replay", "আবার খেলুন")
    fun claim(lang: AppLang) = pick(lang, "Claim", "সংগ্রহ")
    fun claimed(lang: AppLang) = pick(lang, "Claimed", "নেওয়া হয়েছে")
    fun unlock(lang: AppLang) = pick(lang, "Unlock", "আনলক")
    fun equip(lang: AppLang) = pick(lang, "Equip", "ব্যবহার")
    fun equipped(lang: AppLang) = pick(lang, "Equipped", "ব্যবহৃত")
    fun next(lang: AppLang) = pick(lang, "Next", "পরবর্তী")
    fun back(lang: AppLang) = pick(lang, "Back", "পিছনে")
    fun close(lang: AppLang) = pick(lang, "Close", "বন্ধ করুন")
    fun cancel(lang: AppLang) = pick(lang, "Cancel", "বাতিল")
    fun confirm(lang: AppLang) = pick(lang, "Confirm", "নিশ্চিত")
    fun coins(lang: AppLang) = pick(lang, "Coins", "কয়েন")
    fun level(lang: AppLang) = pick(lang, "Level", "লেভেল")
    fun hint(lang: AppLang) = pick(lang, "Hint", "হিন্ট")
    fun winner(lang: AppLang) = pick(lang, "Victory!", "বিজয়!")
    fun tryAgain(lang: AppLang) = pick(lang, "Try Again", "আবার চেষ্টা")
    fun levels(lang: AppLang) = pick(lang, "Levels", "লেভেলসমূহ")
    fun multiplayer(lang: AppLang) = pick(lang, "Local Room", "লোকাল রুম")
    fun sameDevice(lang: AppLang) = pick(lang, "Pass & Play", "একই ডিভাইস")
    fun vsAi(lang: AppLang) = pick(lang, "VS AI", "কম্পিউটার")
    fun restart(lang: AppLang) = pick(lang, "Restart", "নতুন শুরু")
    fun sound(lang: AppLang) = pick(lang, "Sound", "সাউন্ড")
    fun music(lang: AppLang) = pick(lang, "Music", "মিউজিক")
    fun haptics(lang: AppLang) = pick(lang, "Haptics", "ভাইব্রেশন")
    fun animations(lang: AppLang) = pick(lang, "Animations", "অ্যানিমেশন")
    fun language(lang: AppLang) = pick(lang, "Language", "ভাষা")
}
