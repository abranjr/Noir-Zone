package com.example.nz.core

import java.util.Calendar

enum class StoreCategory(val id: String, val labelEn: String, val labelBn: String, val icon: String) {
    LUDO("ludo", "Ludo", "লুডু", "🎲"),
    SNAKES("snakes", "Snake Ludo", "সাপ ও মই", "🐍"),
    CARROM("carrom", "Carrom", "ক্যারম", "🎯"),
    QUIZ("quiz", "Quiz", "কুইজ", "❓"),
    WORD("word", "Word", "শব্দ ধাঁধা", "🔤"),
    PROFILE("profile", "Profile", "প্রোফাইল", "👤"),
    APP("app", "App", "অ্যাপ", "✨"),
    MATCH("match", "Match", "ম্যাচ", "🎉"),
    SPECIAL("special", "Special", "স্পেশাল", "🎁"),
}

enum class ItemRarity(val labelEn: String, val labelBn: String, val colorHex: Long) {
    COMMON("Common", "সাধারণ", 0xFF8E8E93),
    RARE("Rare", "বিরল", 0xFF007AFF),
    EPIC("Epic", "এপিক", 0xFFAF52DE),
    LEGENDARY("Legendary", "লিজেন্ডারি", 0xFFFF9500),
}

enum class StoreSlot(val id: String) {
    // Ludo
    LUDO_PIECE("ludo_piece"),
    LUDO_DICE("ludo_dice"),
    LUDO_BOARD("ludo_board"),
    // Snakes
    SNAKE_STYLE("snake_style"),
    LADDER_STYLE("ladder_style"),
    SNAKE_BOARD("snake_board"),
    // Carrom
    CARROM_STRIKER("carrom_striker"),
    CARROM_COINS("carrom_coins"),
    CARROM_BOARD("carrom_board"),
    CARROM_POCKET("carrom_pocket"),
    // Profile
    AVATAR("avatar"),
    FRAME("frame"),
    TITLE("title"),
    NAME_COLOR("name_color"),
    PROFILE_BG("profile_bg"),
    // App
    THEME("theme"),
    NAV_TINT("nav_tint"),
    WALLPAPER("wallpaper"),
    SOUND_PACK("sound_pack"),
    MUSIC_PACK("music_pack"),
    // Match
    VICTORY_FX("victory_fx"),
    EMOTE("emote"),
    ENTRY_FX("entry_fx"),
    // Consumables / special
    CONSUMABLE("consumable"),
    MYSTERY_BOX("mystery_box"),
    DAILY_GIFT("daily_gift"),
}

data class StoreItem(
    val id: String,
    val category: StoreCategory,
    val slot: StoreSlot,
    val rarity: ItemRarity,
    val nameEn: String,
    val nameBn: String,
    val descEn: String,
    val descBn: String,
    val price: Int,
    val glyph: String,
    val primaryHex: Long,
    val secondaryHex: Long = primaryHex,
    val isConsumable: Boolean = false,
    val lifelineKey: String? = null,
    val packSize: Int = 1,
    val unlockHintEn: String? = null,
    val isLegendExclusive: Boolean = false,
    val isRankReward: Boolean = false,
    val requiredRank: NzRankBand? = null,
    val isStreakReward: Boolean = false,
    val weeklyRotationEligible: Boolean = false,
)

data class MysteryOddsRow(
    val rarity: ItemRarity,
    val percent: Int,
    val fallbackCoins: Int,
)

/**
 * 116+ real, working offline items spanning all 9 store categories.
 * Every equipped item directly alters rendered visuals, audio, themes, frames,
 * or match lifelines — zero placeholders, zero real money.
 */
object NzStoreCatalog {

    val mysteryBoxOdds = listOf(
        MysteryOddsRow(ItemRarity.COMMON, 55, 80),
        MysteryOddsRow(ItemRarity.RARE, 30, 150),
        MysteryOddsRow(ItemRarity.EPIC, 12, 280),
        MysteryOddsRow(ItemRarity.LEGENDARY, 3, 550),
    )

    // ── Built-in Nature Avatars (8 Free + 8 Store + 6 Rank + 2 Streak + 1 Legend) ──
    val allNatureAvatars: List<StoreItem> = listOf(
        // Free (8)
        StoreItem("av_leaf", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.COMMON, "Leaf", "পাতা", "Fresh green nature avatar", "সবুজ পাতা অ্যাভাটার", 0, "🍃", 0xFF34C759, 0xFF248A3D),
        StoreItem("av_flower", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.COMMON, "Blossom", "ফুল", "Bright garden bloom", "বাগানের ফুল", 0, "🌼", 0xFFFFCC00, 0xFFFF9500),
        StoreItem("av_sun", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.COMMON, "Sun", "সূর্য", "Warm golden sun", "সোনালি সূর্য", 0, "☀️", 0xFFFFB703, 0xFFFB8500),
        StoreItem("av_moon", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.COMMON, "Moon", "চাঁদ", "Calm night crescent", "শান্ত রাতের চাঁদ", 0, "🌙", 0xFF5E5CE6, 0xFF3634A3),
        StoreItem("av_tree", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.COMMON, "Tree", "গাছ", "Strong emerald tree", "সবুজ গাছ", 0, "🌳", 0xFF2D6A4F, 0xFF52B788),
        StoreItem("av_cloud", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.COMMON, "Cloud", "মেঘ", "Soft sky cloud", "আকাশের মেঘ", 0, "☁️", 0xFF64D2FF, 0xFF0A84FF),
        StoreItem("av_butterfly", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.COMMON, "Butterfly", "প্রজাপতি", "Vivid sky butterfly", "রঙিন প্রজাপতি", 0, "🦋", 0xFF5AC8FA, 0xFFAF52DE),
        StoreItem("av_bird", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.COMMON, "Bird", "পাখি", "Swift blue songbird", "নীল পাখি", 0, "🐦", 0xFF007AFF, 0xFF5AC8FA),
        // Store (8)
        StoreItem("av_tiger", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.RARE, "Tiger", "বাঘ", "Bold Bengal tiger", "বীর বাঘ", 180, "🐯", 0xFFFF9500, 0xFFD95B00),
        StoreItem("av_lion", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.RARE, "Lion", "সিংহ", "Crowned savanna king", "সিংহ রাজা", 200, "🦁", 0xFFF5A623, 0xFFB86B00),
        StoreItem("av_panda", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.RARE, "Panda", "পান্ডা", "Playful bamboo friend", "বাঁশপিয়াসী পান্ডা", 160, "🐼", 0xFF636366, 0xFF2C2C2E),
        StoreItem("av_fox", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.RARE, "Fox", "শিয়াল", "Clever russet fox", "চতুর শিয়াল", 170, "🦊", 0xFFFF6B35, 0xFFC44100),
        StoreItem("av_deer", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.COMMON, "Deer", "হরিণ", "Graceful woodland deer", "মায়াবী হরিণ", 130, "🦌", 0xFFBC8A5F, 0xFF7F5539),
        StoreItem("av_peacock", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.EPIC, "Peacock", "ময়ূর", "Shimmering feather crest", "ময়ূরপঙ্খী", 260, "🦚", 0xFF00B4D8, 0xFF0077B6, weeklyRotationEligible = true),
        StoreItem("av_dolphin", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.RARE, "Dolphin", "ডলফিন", "Agile ocean swimmer", "সাগরের ডলফিন", 190, "🐬", 0xFF32ADE6, 0xFF005B96),
        StoreItem("av_owl", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.EPIC, "Owl", "পেঁচা", "Wise twilight owl", "জ্ঞানী পেঁচা", 240, "🦉", 0xFF8E6A4E, 0xFF4F3827, weeklyRotationEligible = true),
        // Rank rewards (6)
        StoreItem("av_mountain", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.RARE, "Mountain", "পর্বত", "Gold rank reward", "গোল্ড র‍্যাঙ্ক পুরস্কার", 0, "⛰️", 0xFFF5B82E, 0xFF7C5A00, unlockHintEn = "Reach Gold rank", isRankReward = true, requiredRank = NzRankBand.GOLD),
        StoreItem("av_wave", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.RARE, "Ocean Wave", "ঢেউ", "Platinum rank reward", "প্ল্যাটিনাম র‍্যাঙ্ক পুরস্কার", 0, "🌊", 0xFF3CC2CF, 0xFF005C6B, unlockHintEn = "Reach Platinum rank", isRankReward = true, requiredRank = NzRankBand.PLATINUM),
        StoreItem("av_crystal", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.EPIC, "Crystal", "ক্রিস্টাল", "Crystal rank reward", "ক্রিস্টাল র‍্যাঙ্ক পুরস্কার", 0, "💎", 0xFF7AD7F0, 0xFF2B8EB8, unlockHintEn = "Reach Crystal rank", isRankReward = true, requiredRank = NzRankBand.CRYSTAL),
        StoreItem("av_lightning", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.EPIC, "Lightning", "বজ্র", "Heroic rank reward", "হিরোইক র‍্যাঙ্ক পুরস্কার", 0, "⚡", 0xFFFF4D6D, 0xFFA81D3A, unlockHintEn = "Reach Heroic rank", isRankReward = true, requiredRank = NzRankBand.HEROIC),
        StoreItem("av_volcano", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.EPIC, "Volcano", "আগ্নেয়গিরি", "Master rank reward", "মাস্টার র‍্যাঙ্ক পুরস্কার", 0, "🌋", 0xFF9B5DE5, 0xFFFF4D00, unlockHintEn = "Reach Master rank", isRankReward = true, requiredRank = NzRankBand.MASTER),
        StoreItem("av_aurora", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.LEGENDARY, "Aurora", "অরোরা", "Grandmaster rank reward", "গ্র্যান্ডমাস্টার র‍্যাঙ্ক পুরস্কার", 0, "🌌", 0xFFFF9F1C, 0xFF2EC4B6, unlockHintEn = "Reach Grandmaster rank", isRankReward = true, requiredRank = NzRankBand.GRANDMASTER),
        // Daily mission 7-day streak (2)
        StoreItem("av_rainbow", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.RARE, "Rainbow", "রংধনু", "7-day mission streak", "৭ দিনের মিশন স্ট্রিক", 0, "🌈", 0xFFFF5E6C, 0xFF34C759, unlockHintEn = "Complete 7-day mission streak", isStreakReward = true),
        StoreItem("av_sakura", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.EPIC, "Cherry Blossom", "চেরি ফুল", "7-day mission streak", "৭ দিনের মিশন স্ট্রিক", 0, "🌸", 0xFFFF85A1, 0xFFFF477E, unlockHintEn = "Complete 7-day mission streak", isStreakReward = true),
        // Legend exclusive (1)
        StoreItem("av_phoenix", StoreCategory.PROFILE, StoreSlot.AVATAR, ItemRarity.LEGENDARY, "Golden Phoenix", "সোনালি ফিনিক্স", "Exclusive to current-season Legends", "শুধুমাত্র বর্তমান সিজনের লিজেন্ডদের জন্য", 0, "🦅", 0xFFFFD166, 0xFFFF6B00, unlockHintEn = "Reach Legend rank (seasonal)", isLegendExclusive = true),
    )

    val allItems: List<StoreItem> = buildList {
        addAll(allNatureAvatars)

        // ── LUDO (15 items: pieces, dice, boards) ──
        add(StoreItem("ludo_p_classic", StoreCategory.LUDO, StoreSlot.LUDO_PIECE, ItemRarity.COMMON, "Obsidian Classic", "ক্লাসিক", "Signature metallic ring tokens", "ক্লাসিক মেটালিক গুটি", 0, "●", 0xFFE53945, 0xFF22B573))
        add(StoreItem("ludo_p_crystal", StoreCategory.LUDO, StoreSlot.LUDO_PIECE, ItemRarity.RARE, "Crystal Facets", "ক্রিস্টাল", "Translucent gem-cut pawns", "স্বচ্ছ ক্রিস্টাল গুটি", 210, "◆", 0xFF5AC8FA, 0xFFAF52DE))
        add(StoreItem("ludo_p_galaxy", StoreCategory.LUDO, StoreSlot.LUDO_PIECE, ItemRarity.EPIC, "Galaxy Nebula", "গ্যালাক্সি", "Starlight swirl pieces", "তারার আলোর গুটি", 320, "✦", 0xFF7B2CBF, 0xFF00B4D8, weeklyRotationEligible = true))
        add(StoreItem("ludo_p_animal", StoreCategory.LUDO, StoreSlot.LUDO_PIECE, ItemRarity.RARE, "Wild Spirits", "প্রাণী", "Animal paw-emblem tokens", "প্রাণী প্রতীকের গুটি", 230, "🐾", 0xFFFF9500, 0xFF34C759))
        add(StoreItem("ludo_p_legend", StoreCategory.LUDO, StoreSlot.LUDO_PIECE, ItemRarity.LEGENDARY, "Legend Sovereign", "লিজেন্ড গুটি", "Exclusive seasonal Legend crown pieces", "লিজেন্ডদের বিশেষ রাজকীয় গুটি", 0, "♛", 0xFFFFD166, 0xFFFF8800, unlockHintEn = "Legend Grand Prize (seasonal)", isLegendExclusive = true))

        add(StoreItem("ludo_d_ivory", StoreCategory.LUDO, StoreSlot.LUDO_DICE, ItemRarity.COMMON, "Pure Ivory", "আইভরি ছক্কা", "Crisp clean white pips", "পরিষ্কার সাদা ছক্কা", 0, "⚀", 0xFFFFFFFF, 0xFFD1D1D6))
        add(StoreItem("ludo_d_gold", StoreCategory.LUDO, StoreSlot.LUDO_DICE, ItemRarity.RARE, "Gilded Die", "সোনালি ছক্কা", "Metallic gold face & burst", "সোনালি চকচকে ছক্কা", 160, "⚅", 0xFFFFD166, 0xFFB87F0A))
        add(StoreItem("ludo_d_frost", StoreCategory.LUDO, StoreSlot.LUDO_DICE, ItemRarity.RARE, "Arctic Frost", "বরফ ছক্কা", "Glacial cyan glow roll", "শীতল নীল ছক্কা", 180, "❄", 0xFF64D2FF, 0xFF007AFF))
        add(StoreItem("ludo_d_plasma", StoreCategory.LUDO, StoreSlot.LUDO_DICE, ItemRarity.EPIC, "Plasma Pulse", "প্লাজমা ছক্কা", "Electric purple roll flash", "বিদ্যুৎ-বেগুনি ছক্কা", 290, "⚡", 0xFFBF5AF2, 0xFFFF375F, weeklyRotationEligible = true))

        add(StoreItem("ludo_b_obsidian", StoreCategory.LUDO, StoreSlot.LUDO_BOARD, ItemRarity.COMMON, "Noir Gold Deck", "নোয়ার গোল্ড", "Iconic obsidian & antique gold board", "ক্লাসিক কালো ও সোনালি বোর্ড", 0, "▦", 0xFF1A1C22, 0xFFC99D4A))
        add(StoreItem("ludo_b_forest", StoreCategory.LUDO, StoreSlot.LUDO_BOARD, ItemRarity.RARE, "Emerald Forest", "সবুজ অরণ্য", "Lush deep canopy board theme", "সবুজ অরণ্য বোর্ড", 220, "🌲", 0xFF1B4332, 0xFF52B788))
        add(StoreItem("ludo_b_ocean", StoreCategory.LUDO, StoreSlot.LUDO_BOARD, ItemRarity.RARE, "Coral Ocean", "নীল সাগর", "Calm sunlit reef board", "নীল সমুদ্র বোর্ড", 220, "🌊", 0xFF023E8A, 0xFF00B4D8))
        add(StoreItem("ludo_b_space", StoreCategory.LUDO, StoreSlot.LUDO_BOARD, ItemRarity.EPIC, "Deep Space", "মহাকাশ", "Starfield indigo board", "তারকাখচিত মহাকাশ বোর্ড", 340, "🪐", 0xFF16132B, 0xFF9D4EDD, weeklyRotationEligible = true))
        add(StoreItem("ludo_b_royal", StoreCategory.LUDO, StoreSlot.LUDO_BOARD, ItemRarity.LEGENDARY, "Royal Velvet", "রাজকীয় ভেলভেট", "Regal crimson & gold trim board", "রাজকীয় লাল-সোনালি বোর্ড", 480, "👑", 0xFF3A0F1D, 0xFFFFD166))
        add(StoreItem("ludo_b_marble", StoreCategory.LUDO, StoreSlot.LUDO_BOARD, ItemRarity.COMMON, "Pearl Marble", "মার্বেল", "Clean daylight marble deck", "উৎকৃষ্ট সাদা মার্বেল বোর্ড", 140, "⬜", 0xFFF2F2F7, 0xFF007AFF))

        // ── SNAKE LUDO (11 items: snakes, ladders, boards) ──
        add(StoreItem("sn_s_coral", StoreCategory.SNAKES, StoreSlot.SNAKE_STYLE, ItemRarity.COMMON, "Coral Viper", "কোরাল সাপ", "Smooth crimson gradient snakes", "লাল রঙের সাপ", 0, "🐍", 0xFFFF5E6C, 0xFFB81D3A))
        add(StoreItem("sn_s_emerald", StoreCategory.SNAKES, StoreSlot.SNAKE_STYLE, ItemRarity.COMMON, "Jade Python", "সবুজ সাপ", "Classic emerald jungle serpents", "সবুজ জঙ্গলের সাপ", 120, "🐍", 0xFF34C759, 0xFF1B5E20))
        add(StoreItem("sn_s_gold", StoreCategory.SNAKES, StoreSlot.SNAKE_STYLE, ItemRarity.RARE, "Gilded Cobra", "সোনালি সাপ", "Shimmering antique gold snakes", "সোনালি চকচকে সাপ", 210, "🐍", 0xFFF5B82E, 0xFF8B5A00))
        add(StoreItem("sn_s_neon", StoreCategory.SNAKES, StoreSlot.SNAKE_STYLE, ItemRarity.EPIC, "Neon Cyber", "নিয়ন সাপ", "Glowing magenta electric serpents", "নিয়ন গোলাপি সাপ", 300, "⚡", 0xFFFF2D55, 0xFFBF5AF2, weeklyRotationEligible = true))

        add(StoreItem("sn_l_jade", StoreCategory.SNAKES, StoreSlot.LADDER_STYLE, ItemRarity.COMMON, "Emerald Rails", "সবুজ মই", "Clean green climb rails", "সবুজ রঙের মই", 0, "🪜", 0xFF22C58B, 0xFF7AF2C4))
        add(StoreItem("sn_l_bamboo", StoreCategory.SNAKES, StoreSlot.LADDER_STYLE, ItemRarity.COMMON, "Bamboo Steps", "বাঁশের মই", "Warm natural bamboo rungs", "বাঁশের প্রাকৃতিক মই", 110, "🎋", 0xFFB08968, 0xFFE6CCB2))
        add(StoreItem("sn_l_gold", StoreCategory.SNAKES, StoreSlot.LADDER_STYLE, ItemRarity.RARE, "Royal Gold", "সোনালি মই", "Metallic gilded climb ladders", "সোনালি মই", 190, "✨", 0xFFFFD166, 0xFFD98200))
        add(StoreItem("sn_l_crystal", StoreCategory.SNAKES, StoreSlot.LADDER_STYLE, ItemRarity.EPIC, "Sky Glass", "কাচের মই", "Frosted crystal translucent ladders", "ক্রিস্টাল মই", 280, "💎", 0xFF64D2FF, 0xFFFFFFFF))

        add(StoreItem("sn_b_studio", StoreCategory.SNAKES, StoreSlot.SNAKE_BOARD, ItemRarity.COMMON, "iOS Clean Grid", "ক্লিন গ্রিড", "Adaptive light/dark minimal grid", "পরিষ্কার মিনিমাল গ্রিড", 0, "🔢", 0xFFE5E5EA, 0xFF1C1C1E))
        add(StoreItem("sn_b_meadow", StoreCategory.SNAKES, StoreSlot.SNAKE_BOARD, ItemRarity.RARE, "Sunlit Meadow", "সবুজ মাঠ", "Soft sage & cream tiles", "সবুজ ও ক্রিম ঘর", 180, "🌿", 0xFFE9F5EC, 0xFFB7E4C7))
        add(StoreItem("sn_b_sunset", StoreCategory.SNAKES, StoreSlot.SNAKE_BOARD, ItemRarity.EPIC, "Warm Sunset", "গোধূলি", "Peach & lavender twilight tiles", "গোধূলির রঙিন বোর্ড", 270, "🌅", 0xFFFFE5D9, 0xFF9D8189))

        // ── CARROM (14 items: strikers, coin sets, boards, pocket fx) ──
        add(StoreItem("cr_st_blue", StoreCategory.CARROM, StoreSlot.CARROM_STRIKER, ItemRarity.COMMON, "Cobalt Disc", "নীল স্ট্রাইকার", "Balanced precision blue striker", "ক্লাসিক নীল স্ট্রাইকার", 0, "◉", 0xFF007AFF, 0xFF5AC8FA))
        add(StoreItem("cr_st_jade", StoreCategory.CARROM, StoreSlot.CARROM_STRIKER, ItemRarity.COMMON, "Jade Ring", "জেড স্ট্রাইকার", "Vibrant emerald tournament disc", "সবুজ স্ট্রাইকার", 120, "◉", 0xFF34C759, 0xFF1B5E20))
        add(StoreItem("cr_st_ruby", StoreCategory.CARROM, StoreSlot.CARROM_STRIKER, ItemRarity.RARE, "Ruby Star", "রুবি স্ট্রাইকার", "Deep crimson beveled rim", "লাল রুবি স্ট্রাইকার", 210, "✦", 0xFFFF3B30, 0xFF9B111E))
        add(StoreItem("cr_st_prism", StoreCategory.CARROM, StoreSlot.CARROM_STRIKER, ItemRarity.EPIC, "Prism Halo", "প্রিজম স্ট্রাইকার", "Violet-cyan reflective striker", "রঙিন প্রিজম স্ট্রাইকার", 320, "◎", 0xFFAF52DE, 0xFF5AC8FA, weeklyRotationEligible = true))
        add(StoreItem("cr_st_legend", StoreCategory.CARROM, StoreSlot.CARROM_STRIKER, ItemRarity.LEGENDARY, "Legend Aegis", "লিজেন্ড স্ট্রাইকার", "Exclusive golden Legend striker", "লিজেন্ডদের সোনালি স্ট্রাইকার", 0, "♛", 0xFFFFD166, 0xFFFF6B00, unlockHintEn = "Legend Grand Prize (seasonal)", isLegendExclusive = true))

        add(StoreItem("cr_c_classic", StoreCategory.CARROM, StoreSlot.CARROM_COINS, ItemRarity.COMMON, "Maple Classic", "ক্লাসিক গুটি", "Ivory white & ebony black set", "সাদা ও কালো গুটি", 0, "◎", 0xFFFAF5EA, 0xFF23252C))
        add(StoreItem("cr_c_pearl", StoreCategory.CARROM, StoreSlot.CARROM_COINS, ItemRarity.RARE, "Pearl & Slate", "মুক্তা ও স্লেট", "Silver-rimmed luxury coins", "মুক্তা ও স্লেট গুটি", 170, "◎", 0xFFF2F2F7, 0xFF3A3A3C))
        add(StoreItem("cr_c_gold", StoreCategory.CARROM, StoreSlot.CARROM_COINS, ItemRarity.EPIC, "Gold & Onyx", "সোনা ও অনিক্স", "Gilded brass & matte onyx", "সোনালি ও কালো গুটি", 290, "◎", 0xFFFFD166, 0xFF141416))

        add(StoreItem("cr_b_maple", StoreCategory.CARROM, StoreSlot.CARROM_BOARD, ItemRarity.COMMON, "Warm Maple", "ম্যাপল বোর্ড", "Traditional satin wood playfield", "সোনালি কাঠের বোর্ড", 0, "🟫", 0xFFF3E2C2, 0xFF3B2418))
        add(StoreItem("cr_b_walnut", StoreCategory.CARROM, StoreSlot.CARROM_BOARD, ItemRarity.RARE, "Dark Walnut", "ওয়ালনাট বোর্ড", "High-contrast tournament slate", "গাঢ় ওয়ালনাট বোর্ড", 220, "⬛", 0xFF2B2D35, 0xFF111216))
        add(StoreItem("cr_b_frost", StoreCategory.CARROM, StoreSlot.CARROM_BOARD, ItemRarity.EPIC, "Ice Arena", "বরফ বোর্ড", "Crisp sky-blue glazed deck", "নীল বরফ বোর্ড", 310, "🧊", 0xFFE3F4FF, 0xFF1B4965))

        add(StoreItem("cr_pk_clean", StoreCategory.CARROM, StoreSlot.CARROM_POCKET, ItemRarity.COMMON, "Gold Ring", "সোনালি পকেট", "Classic brass-rimmed pockets", "ক্লাসিক সোনালি রিম", 0, "○", 0xFFD9AE5F, 0xFF100C0A))
        add(StoreItem("cr_pk_spark", StoreCategory.CARROM, StoreSlot.CARROM_POCKET, ItemRarity.RARE, "Cyan Pulse", "নীল আভা", "Glowing cyan pocket halo", "নীল আলোর পকেট", 160, "◎", 0xFF5AC8FA, 0xFF007AFF))
        add(StoreItem("cr_pk_flare", StoreCategory.CARROM, StoreSlot.CARROM_POCKET, ItemRarity.EPIC, "Solar Flare", "সৌর আভা", "Fiery amber pocket burst", "সোনালি আলোর পকেট", 260, "✴", 0xFFFF9500, 0xFFFF3B30))

        // ── QUIZ LIFELINES (6 items: 50-50, Extra Time, Skip Question + packs) ──
        add(StoreItem("qz_5050", StoreCategory.QUIZ, StoreSlot.CONSUMABLE, ItemRarity.COMMON, "50-50 Lifeline", "৫০-৫০", "Removes 2 wrong options (×1)", "২টি ভুল উত্তর বাদ দেয় (×১)", 35, "½", 0xFF007AFF, isConsumable = true, lifelineKey = "quiz_5050", packSize = 1))
        add(StoreItem("qz_5050_3", StoreCategory.QUIZ, StoreSlot.CONSUMABLE, ItemRarity.RARE, "50-50 Pack (×3)", "৫০-৫০ প্যাক", "Three 50-50 lifelines", "৩টি ৫০-৫০ লাইফলাইন", 90, "½", 0xFF007AFF, isConsumable = true, lifelineKey = "quiz_5050", packSize = 3))
        add(StoreItem("qz_time", StoreCategory.QUIZ, StoreSlot.CONSUMABLE, ItemRarity.COMMON, "Extra Time (+10s)", "অতিরিক্ত সময়", "Adds 10 seconds to current question", "১০ সেকেন্ড সময় বাড়ায়", 30, "⏱", 0xFF34C759, isConsumable = true, lifelineKey = "quiz_time", packSize = 1))
        add(StoreItem("qz_time_3", StoreCategory.QUIZ, StoreSlot.CONSUMABLE, ItemRarity.RARE, "Time Pack (×3)", "টাইম প্যাক", "Three +10s timers", "৩টি অতিরিক্ত সময়", 75, "⏱", 0xFF34C759, isConsumable = true, lifelineKey = "quiz_time", packSize = 3))
        add(StoreItem("qz_skip", StoreCategory.QUIZ, StoreSlot.CONSUMABLE, ItemRarity.RARE, "Skip Question", "প্রশ্ন স্কিপ", "Counts current question as passed", "একটি প্রশ্ন এড়িয়ে যান", 55, "⏭", 0xFFAF52DE, isConsumable = true, lifelineKey = "quiz_skip", packSize = 1))
        add(StoreItem("qz_skip_3", StoreCategory.QUIZ, StoreSlot.CONSUMABLE, ItemRarity.EPIC, "Skip Pack (×3)", "স্কিপ প্যাক", "Three question skips", "৩টি স্কিপ লাইফলাইন", 140, "⏭", 0xFFAF52DE, isConsumable = true, lifelineKey = "quiz_skip", packSize = 3))

        // ── WORD PUZZLE LIFELINES (8 items: Reveal Letter, Hint, Shuffle, Extra Time + packs) ──
        add(StoreItem("wd_reveal", StoreCategory.WORD, StoreSlot.CONSUMABLE, ItemRarity.COMMON, "Reveal Letter", "অক্ষর দেখুন", "Places the next correct letter tile", "পরবর্তী সঠিক অক্ষর বসায়", 30, "A", 0xFFAF52DE, isConsumable = true, lifelineKey = "word_reveal", packSize = 1))
        add(StoreItem("wd_reveal_3", StoreCategory.WORD, StoreSlot.CONSUMABLE, ItemRarity.RARE, "Reveal Pack (×3)", "অক্ষর প্যাক", "Three reveal-letter lifelines", "৩টি অক্ষর প্রকাশ", 75, "A", 0xFFAF52DE, isConsumable = true, lifelineKey = "word_reveal", packSize = 3))
        add(StoreItem("wd_hint", StoreCategory.WORD, StoreSlot.CONSUMABLE, ItemRarity.COMMON, "Word Hint", "অতিরিক্ত ইঙ্গিত", "Shows first & last letters briefly", "প্রথম ও শেষ অক্ষর জানায়", 25, "💡", 0xFFFF9500, isConsumable = true, lifelineKey = "word_hint", packSize = 1))
        add(StoreItem("wd_hint_3", StoreCategory.WORD, StoreSlot.CONSUMABLE, ItemRarity.RARE, "Hint Pack (×3)", "হিন্ট প্যাক", "Three extra word hints", "৩টি অতিরিক্ত ইঙ্গিত", 65, "💡", 0xFFFF9500, isConsumable = true, lifelineKey = "word_hint", packSize = 3))
        add(StoreItem("wd_shuffle", StoreCategory.WORD, StoreSlot.CONSUMABLE, ItemRarity.COMMON, "Smart Shuffle", "স্মার্ট শাফল", "Re-orders unused tiles cleanly", "বাকি অক্ষর সাজায়", 20, "🔀", 0xFF007AFF, isConsumable = true, lifelineKey = "word_shuffle", packSize = 1))
        add(StoreItem("wd_shuffle_3", StoreCategory.WORD, StoreSlot.CONSUMABLE, ItemRarity.RARE, "Shuffle Pack (×3)", "শাফল প্যাক", "Three smart shuffles", "৩টি স্মার্ট শাফল", 50, "🔀", 0xFF007AFF, isConsumable = true, lifelineKey = "word_shuffle", packSize = 3))
        add(StoreItem("wd_time", StoreCategory.WORD, StoreSlot.CONSUMABLE, ItemRarity.COMMON, "Extra Time (+20s)", "অতিরিক্ত সময়", "Adds 20s to word timer", "২০ সেকেন্ড সময় বাড়ায়", 35, "⏳", 0xFF34C759, isConsumable = true, lifelineKey = "word_time", packSize = 1))
        add(StoreItem("wd_time_3", StoreCategory.WORD, StoreSlot.CONSUMABLE, ItemRarity.RARE, "Time Pack (×3)", "টাইম প্যাক", "Three +20s boosts", "৩টি সময় বুস্ট", 85, "⏳", 0xFF34C759, isConsumable = true, lifelineKey = "word_time", packSize = 3))

        // ── PROFILE COSMETICS (18 items: frames, titles, name colors, backgrounds) ──
        add(StoreItem("fr_none", StoreCategory.PROFILE, StoreSlot.FRAME, ItemRarity.COMMON, "Minimal Ring", "সিম্পল রিং", "Clean hairline border", "সাধারণ বর্ডার", 0, "○", 0xFF8E8E93))
        add(StoreItem("fr_aqua", StoreCategory.PROFILE, StoreSlot.FRAME, ItemRarity.RARE, "Aqua Glow", "নীল আভা", "Animated liquid blue ring", "অ্যানিমেটেড নীল ফ্রেম", 150, "◎", 0xFF007AFF, 0xFF5AC8FA))
        add(StoreItem("fr_sakura", StoreCategory.PROFILE, StoreSlot.FRAME, ItemRarity.RARE, "Petal Halo", "গোলাপি ফ্রেম", "Blossom pink gradient ring", "গোলাপি ফুলের ফ্রেম", 170, "❀", 0xFFFF6482, 0xFFFFB3C1))
        add(StoreItem("fr_prism", StoreCategory.PROFILE, StoreSlot.FRAME, ItemRarity.EPIC, "Rainbow Pulse", "রংধনু ফ্রেম", "Rotating chromatic halo", "রঙিন অ্যানিমেটেড ফ্রেম", 280, "🌈", 0xFFAF52DE, 0xFF34C759, weeklyRotationEligible = true))
        add(StoreItem("fr_legend", StoreCategory.PROFILE, StoreSlot.FRAME, ItemRarity.LEGENDARY, "Legend Halo", "লিজেন্ড ফ্রেম", "Radiant golden Legend frame", "লিজেন্ডদের সোনালি ফ্রেম", 0, "♛", 0xFFFFD166, 0xFFFF6B00, unlockHintEn = "Legend Grand Prize (seasonal)", isLegendExclusive = true))

        add(StoreItem("tl_player", StoreCategory.PROFILE, StoreSlot.TITLE, ItemRarity.COMMON, "Newcomer", "নতুন খেলোয়াড়", "Classic starting title", "শুরুর টাইটেল", 0, "🏷", 0xFF8E8E93))
        add(StoreItem("tl_tactician", StoreCategory.PROFILE, StoreSlot.TITLE, ItemRarity.COMMON, "Tactician", "কৌশলবিদ", "Smart board strategist", "বোর্ড কৌশলবিদ", 100, "♟", 0xFF007AFF))
        add(StoreItem("tl_scholar", StoreCategory.PROFILE, StoreSlot.TITLE, ItemRarity.RARE, "Quiz Scholar", "কুইজ পণ্ডিত", "Master of trivia & facts", "জ্ঞান ও তথ্যের ওস্তাদ", 150, "📚", 0xFF34C759))
        add(StoreItem("tl_wordsmith", StoreCategory.PROFILE, StoreSlot.TITLE, ItemRarity.RARE, "Wordsmith", "শব্দশিল্পী", "Fastest puzzle solver", "দ্রুত শব্দ সমাধানকারী", 150, "✒", 0xFFAF52DE))
        add(StoreItem("tl_striker", StoreCategory.PROFILE, StoreSlot.TITLE, ItemRarity.EPIC, "Ace Striker", "এস স্ট্রাইকার", "Sharp Carrom champion", "ক্যারম চ্যাম্পিয়ন", 240, "🎯", 0xFFFF9500))
        add(StoreItem("tl_legend", StoreCategory.PROFILE, StoreSlot.TITLE, ItemRarity.LEGENDARY, "Seasonal Legend", "সিজন লিজেন্ড", "Exclusive Legend title", "লিজেন্ডদের বিশেষ উপাধি", 0, "♛", 0xFFFFD166, 0xFFFF6B00, unlockHintEn = "Legend Grand Prize (seasonal)", isLegendExclusive = true))

        add(StoreItem("nc_default", StoreCategory.PROFILE, StoreSlot.NAME_COLOR, ItemRarity.COMMON, "System Ink", "স্বাভাবিক রং", "Adaptive light/dark text", "স্বাভাবিক টেক্সট রং", 0, "Aa", 0xFF1C1C1E))
        add(StoreItem("nc_blue", StoreCategory.PROFILE, StoreSlot.NAME_COLOR, ItemRarity.COMMON, "iOS Blue", "নীল রং", "Vibrant blue display name", "নীল নামের রং", 90, "Aa", 0xFF007AFF))
        add(StoreItem("nc_emerald", StoreCategory.PROFILE, StoreSlot.NAME_COLOR, ItemRarity.RARE, "Emerald", "সবুজ রং", "Crisp emerald green name", "সবুজ নামের রং", 140, "Aa", 0xFF34C759))
        add(StoreItem("nc_gold", StoreCategory.PROFILE, StoreSlot.NAME_COLOR, ItemRarity.EPIC, "Royal Gold", "সোনালি রং", "Rich amber-gold name", "সোনালি নামের রং", 230, "Aa", 0xFFD98200))

        add(StoreItem("pb_clean", StoreCategory.PROFILE, StoreSlot.PROFILE_BG, ItemRarity.COMMON, "Frost Card", "ফ্রস্ট কার্ড", "Standard translucent card", "সাধারণ কার্ড", 0, "◻", 0xFFFFFFFF, 0xFFF2F2F7))
        add(StoreItem("pb_sky", StoreCategory.PROFILE, StoreSlot.PROFILE_BG, ItemRarity.RARE, "Morning Sky", "সকালের আকাশ", "Soft blue-cyan gradient", "হালকা নীল ব্যাকগ্রাউন্ড", 160, "🌤", 0xFFDDF0FF, 0xFFF4FAFF))
        add(StoreItem("pb_sunset", StoreCategory.PROFILE, StoreSlot.PROFILE_BG, ItemRarity.EPIC, "Coral Dawn", "সোনালি ভোর", "Warm coral-amber profile card", "সোনালি-গোলাপি ব্যাকগ্রাউন্ড", 260, "🌅", 0xFFFFE5DC, 0xFFFFF4E6))

        // ── APP COSMETICS (17 items: themes, nav glass tints, wallpapers, sound packs, music) ──
        add(StoreItem("th_ios_blue", StoreCategory.APP, StoreSlot.THEME, ItemRarity.COMMON, "iOS Blue", "আইওএস ব্লু", "Classic crisp blue accent", "ক্লাসিক নীল থিম", 0, "🎨", 0xFF007AFF, 0xFF5AC8FA))
        add(StoreItem("th_emerald", StoreCategory.APP, StoreSlot.THEME, ItemRarity.RARE, "Mint Emerald", "মিন্ট সবুজ", "Fresh nature green palette", "সবুজ প্রকৃতি থিম", 180, "🌿", 0xFF28A745, 0xFF34C759))
        add(StoreItem("th_violet", StoreCategory.APP, StoreSlot.THEME, ItemRarity.RARE, "Iris Violet", "বেগুনি থিম", "Modern lavender-violet accent", "বেগুনি স্টুডিও থিম", 190, "🔮", 0xFF7C4DFF, 0xFFBF5AF2))
        add(StoreItem("th_coral", StoreCategory.APP, StoreSlot.THEME, ItemRarity.EPIC, "Coral Pulse", "কোরাল থিম", "Playful coral-pink highlight", "উজ্জ্বল কোরাল থিম", 260, "🌺", 0xFFFF375F, 0xFFFF9F0A, weeklyRotationEligible = true))
        add(StoreItem("th_legend", StoreCategory.APP, StoreSlot.THEME, ItemRarity.LEGENDARY, "Legend Gold", "লিজেন্ড থিম", "Exclusive golden Legend theme", "লিজেন্ডদের সোনালি থিম", 0, "♛", 0xFFD98200, 0xFFFFD166, unlockHintEn = "Legend Grand Prize (seasonal)", isLegendExclusive = true))

        add(StoreItem("nt_clear", StoreCategory.APP, StoreSlot.NAV_TINT, ItemRarity.COMMON, "Crystal Clear", "স্বচ্ছ কাচ", "Neutral frosted Liquid Glass", "স্বচ্ছ লিকুইড গ্লাস", 0, "💧", 0xFFFFFFFF, 0xFF007AFF))
        add(StoreItem("nt_ocean", StoreCategory.APP, StoreSlot.NAV_TINT, ItemRarity.RARE, "Ocean Glass", "নীল গ্লাস", "Cool sapphire capsule tint", "নীল রঙের গ্লাস", 140, "🫧", 0xFF007AFF, 0xFF64D2FF))
        add(StoreItem("nt_rose", StoreCategory.APP, StoreSlot.NAV_TINT, ItemRarity.RARE, "Rose Glass", "গোলাপি গ্লাস", "Soft blush liquid tint", "গোলাপি রঙের গ্লাস", 140, "🌸", 0xFFFF375F, 0xFFFFB3C1))
        add(StoreItem("nt_amber", StoreCategory.APP, StoreSlot.NAV_TINT, ItemRarity.EPIC, "Amber Glass", "সোনালি গ্লাস", "Warm sunlit frosted tint", "সোনালি রঙের গ্লাস", 220, "✨", 0xFFFF9500, 0xFFFFD166))

        add(StoreItem("wp_none", StoreCategory.APP, StoreSlot.WALLPAPER, ItemRarity.COMMON, "Pure System", "সাধারণ পটভূমি", "Minimal solid background", "সাধারণ ব্যাকগ্রাউন্ড", 0, "⬜", 0xFFF2F2F7, 0xFFFFFFFF))
        add(StoreItem("wp_mesh", StoreCategory.APP, StoreSlot.WALLPAPER, ItemRarity.RARE, "Ambient Mesh", "আভা ওয়ালপেপার", "Soft drifting pastel orbs", "হালকা রঙিন আভা", 170, "🫧", 0xFF007AFF, 0xFF34C759))
        add(StoreItem("wp_aurora", StoreCategory.APP, StoreSlot.WALLPAPER, ItemRarity.EPIC, "Aurora Flow", "অরোরা ওয়ালপেপার", "Gentle teal-violet live gradient", "অরোরা লাইভ ওয়ালপেপার", 280, "🌌", 0xFF5AC8FA, 0xFFAF52DE))

        add(StoreItem("sp_default", StoreCategory.APP, StoreSlot.SOUND_PACK, ItemRarity.COMMON, "Studio Crisp", "স্টুডিও সাউন্ড", "Clean modern tap & win tones", "পরিষ্কার আধুনিক সাউন্ড", 0, "🔊", 0xFF007AFF))
        add(StoreItem("sp_wood", StoreCategory.APP, StoreSlot.SOUND_PACK, ItemRarity.RARE, "Warm Wood", "কাঠের সাউন্ড", "Soft acoustic wood clicks", "নরম কাঠের শব্দ", 140, "🪵", 0xFFB08968))
        add(StoreItem("sp_arcade", StoreCategory.APP, StoreSlot.SOUND_PACK, ItemRarity.RARE, "Retro Arcade", "আর্কেড সাউন্ড", "Bright playful chime pack", "মজার আর্কেড সাউন্ড", 160, "🕹", 0xFFAF52DE))

        add(StoreItem("mp_calm", StoreCategory.APP, StoreSlot.MUSIC_PACK, ItemRarity.COMMON, "Calm Breeze", "শান্ত সুর", "Gentle ambient loop", "হালকা শান্ত সুর", 0, "🎵", 0xFF34C759))
        add(StoreItem("mp_lofi", StoreCategory.APP, StoreSlot.MUSIC_PACK, ItemRarity.RARE, "Focus Keys", "ফোকাস মিউজিক", "Soft warm focus chords", "মনোযোগ বাড়ানোর সুর", 150, "🎹", 0xFF007AFF))

        // ── MATCH EFFECTS (9 items: victory animations, emotes, player entry effects) ──
        add(StoreItem("vf_confetti", StoreCategory.MATCH, StoreSlot.VICTORY_FX, ItemRarity.COMMON, "Confetti Pop", "কনফেটি", "Classic celebratory confetti burst", "রঙিন কনফেটি", 0, "🎉", 0xFF34C759, 0xFFFF9500))
        add(StoreItem("vf_stars", StoreCategory.MATCH, StoreSlot.VICTORY_FX, ItemRarity.RARE, "Star Shower", "তারার বৃষ্টি", "Sparkling golden stars rain", "সোনালি তারার বৃষ্টি", 180, "🌟", 0xFFFFD166, 0xFF007AFF))
        add(StoreItem("vf_crown", StoreCategory.MATCH, StoreSlot.VICTORY_FX, ItemRarity.EPIC, "Crown Burst", "মুকুট উদযাপন", "Royal golden emblem flourish", "রাজকীয় মুকুট উদযাপন", 290, "👑", 0xFFFF9500, 0xFFAF52DE))

        add(StoreItem("em_gg", StoreCategory.MATCH, StoreSlot.EMOTE, ItemRarity.COMMON, "Good Game", "দারুণ খেলা!", "Friendly GG match reaction", "বন্ধুত্বপূর্ণ প্রতিক্রিয়া", 0, "👏", 0xFF007AFF))
        add(StoreItem("em_fire", StoreCategory.MATCH, StoreSlot.EMOTE, ItemRarity.RARE, "On Fire", "আগুন!", "Show your winning streak", "জয়ের ধারা প্রকাশ", 110, "🔥", 0xFFFF5E3A))
        add(StoreItem("em_cool", StoreCategory.MATCH, StoreSlot.EMOTE, ItemRarity.RARE, "Cool Move", "দারুণ চাল!", "Smooth confident reaction", "স্মার্ট প্রতিক্রিয়া", 110, "😎", 0xFF5AC8FA))

        add(StoreItem("en_fade", StoreCategory.MATCH, StoreSlot.ENTRY_FX, ItemRarity.COMMON, "Soft Reveal", "সফট এন্ট্রি", "Clean fade-in match banner", "সহজ প্রবেশ", 0, "✨", 0xFF8E8E93))
        add(StoreItem("en_ripple", StoreCategory.MATCH, StoreSlot.ENTRY_FX, ItemRarity.RARE, "Glass Ripple", "রিপল এন্ট্রি", "Translucent ring pulse on entry", "লিকুইড রিপল প্রবেশ", 160, "🫧", 0xFF007AFF))
        add(StoreItem("en_flash", StoreCategory.MATCH, StoreSlot.ENTRY_FX, ItemRarity.EPIC, "Lightning Entry", "বজ্র প্রবেশ", "Energetic spark on start", "শক্তিশালী বজ্র প্রবেশ", 250, "⚡", 0xFFFFD166))

        // ── SPECIAL (4 core special items + daily gift / mystery box / protection card) ──
        add(StoreItem("spec_protect", StoreCategory.SPECIAL, StoreSlot.CONSUMABLE, ItemRarity.RARE, "Protection Card", "প্রোটেকশন কার্ড", "Prevents 1 star loss (usable once/day)", "১টি স্টার লস বাঁচায় (দিনে ১ বার)", 180, "🛡️", 0xFF007AFF, 0xFF34C759, isConsumable = true, lifelineKey = "protection_card", packSize = 1))
        add(StoreItem("spec_protect_3", StoreCategory.SPECIAL, StoreSlot.CONSUMABLE, ItemRarity.EPIC, "Protection Pack (×3)", "প্রোটেকশন প্যাক", "Three star-loss protection cards", "৩টি প্রোটেকশন কার্ড", 460, "🛡️", 0xFF5856D6, 0xFF007AFF, isConsumable = true, lifelineKey = "protection_card", packSize = 3))
        add(StoreItem("spec_mystery", StoreCategory.SPECIAL, StoreSlot.MYSTERY_BOX, ItemRarity.EPIC, "Mystery Box", "মিস্ট্রি বক্স", "Win a cosmetic or coin bonus (odds shown)", "র‍্যান্ডম আইটেম বা কয়েন পান", 150, "🎁", 0xFFAF52DE, 0xFFFF9500))
        add(StoreItem("spec_daily_gift", StoreCategory.SPECIAL, StoreSlot.DAILY_GIFT, ItemRarity.COMMON, "Daily Free Gift", "দৈনিক ফ্রি উপহার", "Claim free coins once every day", "প্রতিদিন ফ্রি কয়েন সংগ্রহ করুন", 0, "🎀", 0xFF34C759, 0xFFFFD166))
    }

    val byId: Map<String, StoreItem> = allItems.associateBy { it.id }

    val defaultOwnedIds: Set<String> = allItems
        .filter { !it.isConsumable && it.slot != StoreSlot.MYSTERY_BOX && it.slot != StoreSlot.DAILY_GIFT && it.price == 0 && !it.isRankReward && !it.isStreakReward && !it.isLegendExclusive }
        .map { it.id }
        .toSet()

    val defaultEquipped: Map<StoreSlot, String> = mapOf(
        StoreSlot.AVATAR to "av_leaf",
        StoreSlot.FRAME to "fr_none",
        StoreSlot.TITLE to "tl_player",
        StoreSlot.NAME_COLOR to "nc_default",
        StoreSlot.PROFILE_BG to "pb_clean",
        StoreSlot.THEME to "th_ios_blue",
        StoreSlot.NAV_TINT to "nt_clear",
        StoreSlot.WALLPAPER to "wp_mesh",
        StoreSlot.SOUND_PACK to "sp_default",
        StoreSlot.MUSIC_PACK to "mp_calm",
        StoreSlot.LUDO_PIECE to "ludo_p_classic",
        StoreSlot.LUDO_DICE to "ludo_d_ivory",
        StoreSlot.LUDO_BOARD to "ludo_b_obsidian",
        StoreSlot.SNAKE_STYLE to "sn_s_coral",
        StoreSlot.LADDER_STYLE to "sn_l_jade",
        StoreSlot.SNAKE_BOARD to "sn_b_studio",
        StoreSlot.CARROM_STRIKER to "cr_st_blue",
        StoreSlot.CARROM_COINS to "cr_c_classic",
        StoreSlot.CARROM_BOARD to "cr_b_maple",
        StoreSlot.CARROM_POCKET to "cr_pk_clean",
        StoreSlot.VICTORY_FX to "vf_confetti",
        StoreSlot.EMOTE to "em_gg",
        StoreSlot.ENTRY_FX to "en_fade",
    )

    val legendExclusiveIds: Set<String> = allItems.filter { it.isLegendExclusive }.map { it.id }.toSet()

    /**
     * Deterministic weekly rotating rare items (changes every calendar week, 100% offline).
     */
    fun weeklyRotatingItems(nowMillis: Long = System.currentTimeMillis()): List<StoreItem> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val weekSeed = cal.get(Calendar.YEAR) * 60 + cal.get(Calendar.WEEK_OF_YEAR)
        val pool = allItems.filter { it.weeklyRotationEligible }
        if (pool.size <= 3) return pool
        val start = (weekSeed.coerceAtLeast(0)) % pool.size
        return (0 until 3).map { pool[(start + it) % pool.size] }.distinctBy { it.id }
    }
}
