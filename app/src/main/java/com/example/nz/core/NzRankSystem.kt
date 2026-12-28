package com.example.nz.core

import java.util.Calendar

/**
 * Shared 17-rank competitive ladder across all 5 Noir Zone games.
 * Each rank from Bronze through Immortal has levels 1..5.
 * Total stars required to reach Legend: exactly 600.
 */
enum class NzRankBand(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val starsPerLevel: Int,
    val colorHex: Long,
    val secondaryHex: Long,
    val rankUpCoins: Int,
    val glyph: String,
) {
    BRONZE("bronze", "Bronze", "ব্রোঞ্জ", 3, 0xFFCD7F32, 0xFF8B4F1C, 60, "🥉"),
    SILVER("silver", "Silver", "সিলভার", 3, 0xFF9AA5B4, 0xFF637082, 80, "🥈"),
    GOLD("gold", "Gold", "গোল্ড", 4, 0xFFF5B82E, 0xFFB87F0A, 110, "🥇"),
    PLATINUM("platinum", "Platinum", "প্ল্যাটিনাম", 5, 0xFF3CC2CF, 0xFF1A7D8A, 140, "💠"),
    CRYSTAL("crystal", "Crystal", "ক্রিস্টাল", 5, 0xFF7AD7F0, 0xFF2B8EB8, 175, "💎"),
    DIAMOND("diamond", "Diamond", "ডায়মন্ড", 6, 0xFF6B8AFF, 0xFF3B4FD9, 210, "🔷"),
    ACE("ace", "Ace", "এস", 7, 0xFFFF7A45, 0xFFC24112, 250, "♠"),
    HEROIC("heroic", "Heroic", "হিরোইক", 7, 0xFFFF4D6D, 0xFFA81D3A, 300, "⚡"),
    ELITE_HEROIC("elite_heroic", "Elite Heroic", "এলিট হিরোইক", 8, 0xFFE6396B, 0xFF8C1438, 350, "🔥"),
    MASTER("master", "Master", "মাস্টার", 8, 0xFF9B5DE5, 0xFF5D27A3, 400, "🌋"),
    ELITE_MASTER("elite_master", "Elite Master", "এলিট মাস্টার", 9, 0xFF7B2CBF, 0xFF42106F, 460, "👑"),
    GRANDMASTER("grandmaster", "Grandmaster", "গ্র্যান্ডমাস্টার", 10, 0xFFFF9F1C, 0xFFC45B00, 520, "🌌"),
    ELITE_GRANDMASTER("elite_grandmaster", "Elite Grandmaster", "এলিট গ্র্যান্ডমাস্টার", 10, 0xFFFF6B35, 0xFFA32F08, 600, "☄"),
    CHAMPION("champion", "Champion", "চ্যাম্পিয়ন", 11, 0xFF2EC4B6, 0xFF0E7C71, 700, "🏆"),
    MYTHIC("mythic", "Mythic", "মিথিক", 12, 0xFFF15BB5, 0xFF9E1B6F, 820, "✦"),
    IMMORTAL("immortal", "Immortal", "ইমমর্টাল", 12, 0xFFFF595E, 0xFF8F161D, 950, "⚜"),
    LEGEND("legend", "Legend", "লিজেন্ড", 0, 0xFFFFD166, 0xFFD98200, 1500, "♛"),
    ;

    val isFinal: Boolean get() = this == LEGEND
    val isLowBonusEligible: Boolean get() = ordinal <= GOLD.ordinal
}

data class NzRankPosition(
    val band: NzRankBand,
    val level: Int, // 1..5 (always 1 for Legend)
    val starsInLevel: Int,
    val starsNeeded: Int, // 0 for Legend
    val totalStars: Int,
) {
    val labelEn: String get() = if (band.isFinal) band.titleEn else "${band.titleEn} $level"
    val labelBn: String get() = if (band.isFinal) band.titleBn else "${band.titleBn} $level"
    val fraction: Float
        get() = if (band.isFinal || starsNeeded <= 0) 1f else (starsInLevel.toFloat() / starsNeeded).coerceIn(0f, 1f)
}

enum class NzBotSkill { EASY, MEDIUM, SMART, STRONGEST }

data class NzRankDifficultyConfig(
    val botSkill: NzBotSkill,
    val difficulty: Difficulty,
    val quizSecondsPerQuestion: Int,
    val quizTargetCorrect: Int,
    val wordSecondsLimit: Int,
    val snakesExtraCount: Int,
    val laddersRemovedCount: Int,
)

data class NzStarChangeOutcome(
    val previous: NzRankPosition,
    val updated: NzRankPosition,
    val starDelta: Int,
    val streakBonusAwarded: Boolean,
    val protectionSaved: Boolean,
    val rankedUpBand: Boolean,
    val rankedUpLevel: Boolean,
    val rankedDown: Boolean,
    val enteredLegend: Boolean,
    val rewardCoins: Int,
)

object NzRankSystem {
    const val LEVELS_PER_RANK = 5
    const val TOTAL_STARS_TO_LEGEND = 600
    const val LEGEND_GRAND_PRIZE_COINS = 1500

    private val bandStartStars: Map<NzRankBand, Int> = buildMap {
        var acc = 0
        NzRankBand.entries.forEach { band ->
            put(band, acc)
            acc += band.starsPerLevel * LEVELS_PER_RANK
        }
    }

    fun startStarsOf(band: NzRankBand, level: Int = 1): Int {
        val base = bandStartStars.getValue(band)
        if (band.isFinal) return TOTAL_STARS_TO_LEGEND
        return base + (level.coerceIn(1, LEVELS_PER_RANK) - 1) * band.starsPerLevel
    }

    fun fromTotalStars(rawStars: Int): NzRankPosition {
        val clamped = rawStars.coerceIn(0, TOTAL_STARS_TO_LEGEND)
        if (clamped >= TOTAL_STARS_TO_LEGEND) {
            return NzRankPosition(NzRankBand.LEGEND, 1, 0, 0, TOTAL_STARS_TO_LEGEND)
        }
        var remaining = clamped
        for (band in NzRankBand.entries) {
            if (band.isFinal) break
            val bandCapacity = band.starsPerLevel * LEVELS_PER_RANK
            if (remaining < bandCapacity) {
                val lvl = (remaining / band.starsPerLevel) + 1
                val inLvl = remaining % band.starsPerLevel
                return NzRankPosition(band, lvl, inLvl, band.starsPerLevel, clamped)
            }
            remaining -= bandCapacity
        }
        return NzRankPosition(NzRankBand.LEGEND, 1, 0, 0, TOTAL_STARS_TO_LEGEND)
    }

    /**
     * Exact difficulty scaling by rank band:
     * - Bronze..Gold: easy bots, easy questions, more time
     * - Platinum..Heroic: medium bots & questions, less time
     * - Elite Heroic..Elite Master: smart bots, hard questions, bigger puzzles
     * - Grandmaster..Legend: strongest bots, hardest questions, very short time
     */
    fun difficultyFor(band: NzRankBand): NzRankDifficultyConfig = when {
        band.ordinal <= NzRankBand.GOLD.ordinal -> NzRankDifficultyConfig(
            botSkill = NzBotSkill.EASY,
            difficulty = Difficulty.EASY,
            quizSecondsPerQuestion = 22,
            quizTargetCorrect = 4,
            wordSecondsLimit = 90,
            snakesExtraCount = 0,
            laddersRemovedCount = 0,
        )
        band.ordinal <= NzRankBand.HEROIC.ordinal -> NzRankDifficultyConfig(
            botSkill = NzBotSkill.MEDIUM,
            difficulty = Difficulty.MEDIUM,
            quizSecondsPerQuestion = 16,
            quizTargetCorrect = 4,
            wordSecondsLimit = 65,
            snakesExtraCount = 1,
            laddersRemovedCount = 1,
        )
        band.ordinal <= NzRankBand.ELITE_MASTER.ordinal -> NzRankDifficultyConfig(
            botSkill = NzBotSkill.SMART,
            difficulty = Difficulty.HARD,
            quizSecondsPerQuestion = 12,
            quizTargetCorrect = 4,
            wordSecondsLimit = 50,
            snakesExtraCount = 2,
            laddersRemovedCount = 2,
        )
        else -> NzRankDifficultyConfig(
            botSkill = NzBotSkill.STRONGEST,
            difficulty = Difficulty.HARD,
            quizSecondsPerQuestion = 9,
            quizTargetCorrect = 5,
            wordSecondsLimit = 38,
            snakesExtraCount = 3,
            laddersRemovedCount = 3,
        )
    }

    /**
     * Applies win (+1, plus +1 on 3-win streak while Bronze..Gold) or loss (-1, blocked by Protection Card).
     */
    fun applyMatchOutcome(
        currentTotalStars: Int,
        won: Boolean,
        newWinStreak: Int,
        canUseProtectionCard: Boolean,
    ): NzStarChangeOutcome {
        val prev = fromTotalStars(currentTotalStars)
        if (won) {
            val bonusEligible = prev.band.isLowBonusEligible && newWinStreak > 0 && newWinStreak % 3 == 0
            val delta = if (bonusEligible) 2 else 1
            val next = fromTotalStars((currentTotalStars + delta).coerceAtMost(TOTAL_STARS_TO_LEGEND))
            val bandUp = next.band.ordinal > prev.band.ordinal
            val levelUp = bandUp || next.level > prev.level
            val enteredLegend = next.band == NzRankBand.LEGEND && prev.band != NzRankBand.LEGEND
            val reward = when {
                enteredLegend -> LEGEND_GRAND_PRIZE_COINS
                bandUp -> next.band.rankUpCoins
                levelUp -> 30
                else -> 0
            }
            return NzStarChangeOutcome(
                previous = prev,
                updated = next,
                starDelta = next.totalStars - prev.totalStars,
                streakBonusAwarded = bonusEligible,
                protectionSaved = false,
                rankedUpBand = bandUp,
                rankedUpLevel = levelUp,
                rankedDown = false,
                enteredLegend = enteredLegend,
                rewardCoins = reward,
            )
        } else {
            if (canUseProtectionCard && currentTotalStars > 0) {
                return NzStarChangeOutcome(
                    previous = prev,
                    updated = prev,
                    starDelta = 0,
                    streakBonusAwarded = false,
                    protectionSaved = true,
                    rankedUpBand = false,
                    rankedUpLevel = false,
                    rankedDown = false,
                    enteredLegend = false,
                    rewardCoins = 0,
                )
            }
            val next = fromTotalStars((currentTotalStars - 1).coerceAtLeast(0))
            val dropped = next.totalStars < prev.totalStars &&
                (next.band.ordinal < prev.band.ordinal || next.level < prev.level)
            return NzStarChangeOutcome(
                previous = prev,
                updated = next,
                starDelta = next.totalStars - prev.totalStars,
                streakBonusAwarded = false,
                protectionSaved = false,
                rankedUpBand = false,
                rankedUpLevel = false,
                rankedDown = dropped,
                enteredLegend = false,
                rewardCoins = 0,
            )
        }
    }

    /**
     * Season ID advances every 3 months (Q1: Jan-Mar, Q2: Apr-Jun, Q3: Jul-Sep, Q4: Oct-Dec).
     */
    fun currentSeasonId(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val quarter = cal.get(Calendar.MONTH) / 3
        return year * 4 + quarter
    }

    fun seasonLabel(seasonId: Int): String {
        val year = seasonId / 4
        val q = (seasonId % 4) + 1
        return "S$q • $year"
    }

    /**
     * Applies 3-month season reset:
     * - Legend players restart at Grandmaster 1.
     * - All other players drop 2 ranks (never below Bronze 1 with 0 stars).
     */
    fun applySeasonReset(currentTotalStars: Int): NzRankPosition {
        val pos = fromTotalStars(currentTotalStars)
        if (pos.band == NzRankBand.LEGEND) {
            return fromTotalStars(startStarsOf(NzRankBand.GRANDMASTER, 1))
        }
        val targetOrd = (pos.band.ordinal - 2).coerceAtLeast(0)
        val targetBand = NzRankBand.entries[targetOrd]
        return if (targetOrd == 0 && pos.band.ordinal < 2) {
            fromTotalStars(0)
        } else {
            fromTotalStars(startStarsOf(targetBand, 1))
        }
    }
}
