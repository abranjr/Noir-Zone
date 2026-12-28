package com.example.nz.core

data class LeaderboardEntry(
    val rankIndex: Int,
    val name: String,
    val isPlayer: Boolean,
    val totalStars: Int,
    val rankPos: NzRankPosition,
    val avatarGlyph: String,
    val avatarColorHex: Long,
    val photoPath: String? = null,
    val frameId: String = "fr_none",
    val winRatePercent: Int,
)

/**
 * Deterministic offline leaderboard combining the player (with their real photo/avatar,
 * frame, and rank) with balanced bot rivals across Bronze through Legend.
 */
object NzLeaderboard {
    private val botProfiles = listOf(
        Triple("Aarav Sen", "🐯", 0xFFFF9500L),
        Triple("Nadia Islam", "🌸", 0xFFFF6482L),
        Triple("Rohan Das", "🦅", 0xFFFFD166L),
        Triple("Meera Roy", "🦚", 0xFF00B4D8L),
        Triple("Tariq Hasan", "🦁", 0xFFF5A623L),
        Triple("Ananya Bose", "🦋", 0xFFAF52DEL),
        Triple("Kabir Ahmed", "🐬", 0xFF32ADE6L),
        Triple("Sadia Khan", "🌈", 0xFF34C759L),
        Triple("Vikram Paul", "⚡", 0xFFFF4D6DL),
        Triple("Zara Rahman", "💎", 0xFF7AD7F0L),
        Triple("Dev Sharma", "🦊", 0xFFFF6B35L),
        Triple("Riya Dutta", "🦉", 0xFF8E6A4EL),
        Triple("Farhan Ali", "🌋", 0xFF9B5DE5L),
        Triple("Tisha Mitra", "🌿", 0xFF28A745L),
    )

    fun build(snap: NzSnapshot): List<LeaderboardEntry> {
        val playerAvatar = NzStoreCatalog.byId[snap.equippedId(StoreSlot.AVATAR)]
        val playerEntry = LeaderboardEntry(
            rankIndex = 0,
            name = snap.playerName,
            isPlayer = true,
            totalStars = snap.rankStarsTotal,
            rankPos = NzRankSystem.fromTotalStars(snap.rankStarsTotal),
            avatarGlyph = playerAvatar?.glyph ?: "🍃",
            avatarColorHex = playerAvatar?.primaryHex ?: 0xFF34C759L,
            photoPath = snap.profilePhotoPath,
            frameId = snap.equippedId(StoreSlot.FRAME),
            winRatePercent = if (snap.totalMatches == 0) 0 else (snap.totalWins * 100) / snap.totalMatches,
        )

        // Generate realistic rivals spanning below, around, and above the player
        val base = snap.rankStarsTotal
        val rivalOffsets = listOf(580, 440, 320, 210, 140, 85, 42, 18, -12, -35, -70, -110, 600, 15)
        val bots = botProfiles.mapIndexed { idx, (name, glyph, color) ->
            val raw = when {
                idx == 12 -> 600 // Season Legend bot
                idx < 6 -> rivalOffsets[idx]
                else -> (base + rivalOffsets[idx]).coerceIn(0, 600)
            }
            LeaderboardEntry(
                rankIndex = 0,
                name = name,
                isPlayer = false,
                totalStars = raw,
                rankPos = NzRankSystem.fromTotalStars(raw),
                avatarGlyph = glyph,
                avatarColorHex = color,
                winRatePercent = 48 + (idx * 3) % 42,
            )
        }

        return (bots + playerEntry)
            .sortedWith(compareByDescending<LeaderboardEntry> { it.totalStars }.thenByDescending { it.isPlayer })
            .mapIndexed { i, entry -> entry.copy(rankIndex = i + 1) }
    }
}
