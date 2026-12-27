package com.example.core.theme

import androidx.compose.ui.graphics.Color
import java.util.Calendar

enum class SeasonalThemeId(
    val id: String,
    val bnLabel: String,
    val enLabel: String,
    val accent: Color,
    val softTint: Color,
    val motifHintBn: String,
    val motifHintEn: String,
) {
    AUTO(
        id = "auto",
        bnLabel = "স্বয়ংক্রিয়",
        enLabel = "Automatic",
        accent = Color(0xFFC84B24),
        softTint = Color(0xFFFFF4E3),
        motifHintBn = "তারিখ অনুযায়ী উৎসবের সাজ",
        motifHintEn = "Date-based festival trim",
    ),
    CLASSIC(
        id = "classic",
        bnLabel = "মিন্ট লাইট",
        enLabel = "Mint Light",
        accent = Color(0xFF16A879),
        softTint = Color(0xFFE7F9F1),
        motifHintBn = "সফট হোয়াইট ও মিন্ট সাজ",
        motifHintEn = "Soft white & mint glow",
    ),
    POHELA_BOISHAKH(
        id = "pohela_boishakh",
        bnLabel = "পহেলা বৈশাখ",
        enLabel = "Pohela Boishakh",
        accent = Color(0xFFC62828),
        softTint = Color(0xFFFFF0EC),
        motifHintBn = "লাল-সাদা উৎসবের আমেজ",
        motifHintEn = "Red & white festive spirit",
    ),
    RAINY_SEASON(
        id = "rainy_season",
        bnLabel = "বর্ষাকাল",
        enLabel = "Rainy Season",
        accent = Color(0xFF1E74B3),
        softTint = Color(0xFFE7F4FF),
        motifHintBn = "নীল মেঘ ও কদম ফুল",
        motifHintEn = "Blue clouds & monsoon drops",
    ),
    WINTER_PITHA(
        id = "winter_pitha",
        bnLabel = "শীতের পিঠা উৎসব",
        enLabel = "Winter Pitha Fest",
        accent = Color(0xFF9A6608),
        softTint = Color(0xFFFFF6DE),
        motifHintBn = "খেজুর গুড় ও কুয়াশা",
        motifHintEn = "Warm jaggery & misty morn",
    ),
    EID(
        id = "eid",
        bnLabel = "ঈদ উৎসব",
        enLabel = "Eid Festival",
        accent = Color(0xFF16A879),
        softTint = Color(0xFFE5F6EC),
        motifHintBn = "চাঁদ-তারা ও সবুজ উৎসব",
        motifHintEn = "Crescent moon & emerald trim",
    ),
    VICTORY_DAY(
        id = "victory_day",
        bnLabel = "বিজয় দিবস",
        enLabel = "Victory Day",
        accent = Color(0xFF166534),
        softTint = Color(0xFFE6F4E9),
        motifHintBn = "লাল-সবুজের গর্ব",
        motifHintEn = "Red & green pride",
    ),
    ;

    companion object {
        fun fromId(raw: String?): SeasonalThemeId =
            entries.firstOrNull { it.id == raw } ?: AUTO
    }
}

data class ResolvedSeasonalTheme(
    val active: SeasonalThemeId,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val washColor: Color,
    val badgeBn: String,
    val badgeEn: String,
)

object SeasonalThemeResolver {

    /**
     * Resolves the active non-intrusive seasonal decoration from user preference and date.
     * Decorations stay subtle around edges so gameplay and contrast are never harmed.
     */
    fun resolve(
        autoEnabled: Boolean,
        selected: SeasonalThemeId,
        calendar: Calendar = Calendar.getInstance(),
    ): ResolvedSeasonalTheme {
        val chosen = when {
            selected != SeasonalThemeId.AUTO -> selected
            !autoEnabled -> SeasonalThemeId.CLASSIC
            else -> detectByDate(
                month1To12 = calendar.get(Calendar.MONTH) + 1,
                day = calendar.get(Calendar.DAY_OF_MONTH),
                year = calendar.get(Calendar.YEAR),
            )
        }
        return when (chosen) {
            SeasonalThemeId.POHELA_BOISHAKH -> ResolvedSeasonalTheme(
                active = chosen,
                primaryAccent = Color(0xFFC62828),
                secondaryAccent = Color(0xFFE9A923),
                washColor = Color(0xFFC62828).copy(alpha = 0.025f),
                badgeBn = "শুভ নববর্ষ",
                badgeEn = "Pohela Boishakh",
            )
            SeasonalThemeId.RAINY_SEASON -> ResolvedSeasonalTheme(
                active = chosen,
                primaryAccent = Color(0xFF1E74B3),
                secondaryAccent = Color(0xFF8CCFFF),
                washColor = Color(0xFF8CCFFF).copy(alpha = 0.055f),
                badgeBn = "বর্ষা বিলাস",
                badgeEn = "Rainy Season",
            )
            SeasonalThemeId.WINTER_PITHA -> ResolvedSeasonalTheme(
                active = chosen,
                primaryAccent = Color(0xFF9A6608),
                secondaryAccent = Color(0xFFF0B429),
                washColor = Color(0xFFF0B429).copy(alpha = 0.035f),
                badgeBn = "পিঠা উৎসব",
                badgeEn = "Winter Pitha",
            )
            SeasonalThemeId.EID -> ResolvedSeasonalTheme(
                active = chosen,
                primaryAccent = Color(0xFF16A879),
                secondaryAccent = Color(0xFF8DE5C0),
                washColor = Color(0xFF8DE5C0).copy(alpha = 0.055f),
                badgeBn = "ঈদ মোবারক",
                badgeEn = "Eid Mubarak",
            )
            SeasonalThemeId.VICTORY_DAY -> ResolvedSeasonalTheme(
                active = chosen,
                primaryAccent = Color(0xFF166534),
                secondaryAccent = Color(0xFF16A879),
                washColor = Color(0xFF16A879).copy(alpha = 0.03f),
                badgeBn = "বিজয় দিবস",
                badgeEn = "Victory Day",
            )
            else -> ResolvedSeasonalTheme(
                active = SeasonalThemeId.CLASSIC,
                primaryAccent = Color(0xFF16A879),
                secondaryAccent = Color(0xFF8DE5C0),
                washColor = Color.Transparent,
                badgeBn = "",
                badgeEn = "",
            )
        }
    }

    internal fun detectByDate(month1To12: Int, day: Int, year: Int): SeasonalThemeId {
        // Approximate offline Eid windows (2025–2028) — user can override anytime in Settings.
        val isEid = when (year) {
            2025 -> (month1To12 == 3 && day >= 29) || (month1To12 == 4 && day <= 4) || (month1To12 == 6 && day in 5..11)
            2026 -> (month1To12 == 3 && day in 18..25) || (month1To12 == 5 && day in 25..31)
            2027 -> (month1To12 == 3 && day in 7..14) || (month1To12 == 5 && day in 14..21)
            2028 -> (month1To12 == 2 && day >= 25) || (month1To12 == 3 && day <= 3) || (month1To12 == 5 && day in 2..9)
            else -> false
        }
        return when {
            isEid -> SeasonalThemeId.EID
            month1To12 == 4 && day in 12..21 -> SeasonalThemeId.POHELA_BOISHAKH
            month1To12 == 12 && day in 11..18 -> SeasonalThemeId.VICTORY_DAY
            (month1To12 == 12 && day >= 19) || month1To12 == 1 -> SeasonalThemeId.WINTER_PITHA
            month1To12 == 7 || month1To12 == 8 || (month1To12 == 6 && day >= 15) -> SeasonalThemeId.RAINY_SEASON
            else -> SeasonalThemeId.CLASSIC
        }
    }
}
