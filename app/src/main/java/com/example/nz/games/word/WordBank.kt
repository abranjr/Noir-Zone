package com.example.nz.games.word

import com.example.core.util.BanglaUtils
import com.example.nz.core.AppLang
import com.example.nz.core.Difficulty

data class WordPuzzle(
    val id: String,
    val lang: AppLang,
    val difficulty: Difficulty,
    val word: String,
    val clue: String,
)

object WordBank {
    val englishWords: List<WordPuzzle> = listOf(
        WordPuzzle("en_1", AppLang.ENGLISH, Difficulty.EASY, "STAR", "Bright dot shining in the night sky"),
        WordPuzzle("en_2", AppLang.ENGLISH, Difficulty.EASY, "MOON", "Earth's glowing natural satellite"),
        WordPuzzle("en_3", AppLang.ENGLISH, Difficulty.EASY, "FIRE", "Produces warm flame and light"),
        WordPuzzle("en_4", AppLang.ENGLISH, Difficulty.EASY, "BOOK", "Pages bound together for reading"),
        WordPuzzle("en_5", AppLang.ENGLISH, Difficulty.EASY, "RAIN", "Water drops falling from clouds"),
        WordPuzzle("en_6", AppLang.ENGLISH, Difficulty.EASY, "GAME", "Played for fun, skill, or victory"),
        WordPuzzle("en_7", AppLang.ENGLISH, Difficulty.MEDIUM, "RIVER", "Flows continuously toward the sea"),
        WordPuzzle("en_8", AppLang.ENGLISH, Difficulty.MEDIUM, "MUSIC", "Organized melody and rhythm"),
        WordPuzzle("en_9", AppLang.ENGLISH, Difficulty.MEDIUM, "CLOUD", "Floating mist high in the sky"),
        WordPuzzle("en_10", AppLang.ENGLISH, Difficulty.MEDIUM, "CROWN", "Worn by kings or champions"),
        WordPuzzle("en_11", AppLang.ENGLISH, Difficulty.MEDIUM, "BRAIN", "Organ responsible for thinking"),
        WordPuzzle("en_12", AppLang.ENGLISH, Difficulty.MEDIUM, "TIGER", "Striped wild cat of the Sundarbans"),
        WordPuzzle("en_13", AppLang.ENGLISH, Difficulty.MEDIUM, "OCEAN", "Vast body of saltwater"),
        WordPuzzle("en_14", AppLang.ENGLISH, Difficulty.HARD, "PLANET", "Large world orbiting a star"),
        WordPuzzle("en_15", AppLang.ENGLISH, Difficulty.HARD, "PUZZLE", "Challenge that tests your logic"),
        WordPuzzle("en_16", AppLang.ENGLISH, Difficulty.HARD, "GALAXY", "Billions of stars bound together"),
        WordPuzzle("en_17", AppLang.ENGLISH, Difficulty.HARD, "TROPHY", "Award earned for winning a contest"),
        WordPuzzle("en_18", AppLang.ENGLISH, Difficulty.HARD, "VICTORY", "The sweet result of winning"),
        WordPuzzle("en_19", AppLang.ENGLISH, Difficulty.HARD, "LANTERN", "Portable lamp for dark nights"),
        WordPuzzle("en_20", AppLang.ENGLISH, Difficulty.HARD, "DIAMOND", "Hardest sparkling natural gemstone"),
    )

    val banglaWords: List<WordPuzzle> = listOf(
        WordPuzzle("bn_1", AppLang.BANGLA, Difficulty.EASY, "নদী", "পাহাড় থেকে সাগরে বয়ে চলে"),
        WordPuzzle("bn_2", AppLang.BANGLA, Difficulty.EASY, "চাঁদ", "রাতের আকাশে স্নিগ্ধ আলো দেয়"),
        WordPuzzle("bn_3", AppLang.BANGLA, Difficulty.EASY, "পাখি", "ডানা মেলে আকাশে উড়ে বেড়ায়"),
        WordPuzzle("bn_4", AppLang.BANGLA, Difficulty.EASY, "ফুল", "বাগানে ফোটে, সুন্দর গন্ধ ছড়ায়"),
        WordPuzzle("bn_5", AppLang.BANGLA, Difficulty.EASY, "বই", "পড়া ও জ্ঞান অর্জনের সবচেয়ে ভালো বন্ধু"),
        WordPuzzle("bn_6", AppLang.BANGLA, Difficulty.EASY, "মেঘ", "আকাশে ভেসে বেড়ায়, বৃষ্টি আনে"),
        WordPuzzle("bn_7", AppLang.BANGLA, Difficulty.MEDIUM, "সূর্য", "দিনের আলো ও তাপের প্রধান উৎস"),
        WordPuzzle("bn_8", AppLang.BANGLA, Difficulty.MEDIUM, "নৌকা", "নদীতে ভেসে যাত্রী ও মাল বহন করে"),
        WordPuzzle("bn_9", AppLang.BANGLA, Difficulty.MEDIUM, "বাগান", "যেখানে নানা রকম ফুল ও গাছ থাকে"),
        WordPuzzle("bn_10", AppLang.BANGLA, Difficulty.MEDIUM, "আকাশ", "মাথার ওপরের বিশাল নীল শূন্যতা"),
        WordPuzzle("bn_11", AppLang.BANGLA, Difficulty.MEDIUM, "সাগর", "লবণাক্ত পানির বিশাল জলরাশি"),
        WordPuzzle("bn_12", AppLang.BANGLA, Difficulty.MEDIUM, "বৃষ্টি", "বর্ষাকালে মেঘ থেকে ঝরে পড়ে"),
        WordPuzzle("bn_13", AppLang.BANGLA, Difficulty.MEDIUM, "কলম", "খাতায় লিখতে ব্যবহৃত হয়"),
        WordPuzzle("bn_14", AppLang.BANGLA, Difficulty.HARD, "বিজয়", "সফলতার সাথে জয়লাভ করা"),
        WordPuzzle("bn_15", AppLang.BANGLA, Difficulty.HARD, "তারকা", "রাতের আকাশে মিটমিট করে জ্বলে"),
        WordPuzzle("bn_16", AppLang.BANGLA, Difficulty.HARD, "সাহস", "ভয়কে জয় করার মানসিক শক্তি"),
        WordPuzzle("bn_17", AppLang.BANGLA, Difficulty.HARD, "বন্ধু", "সুখে-দুঃখে যে পাশে থাকে"),
        WordPuzzle("bn_18", AppLang.BANGLA, Difficulty.HARD, "শাপলা", "বাংলাদেশের জাতীয় ফুল"),
        WordPuzzle("bn_19", AppLang.BANGLA, Difficulty.HARD, "প্রকৃতি", "গাছপালা, নদী ও আকাশের সুন্দর জগৎ"),
        WordPuzzle("bn_20", AppLang.BANGLA, Difficulty.HARD, "কবিতা", "ছন্দ ও অনুভূতিতে লেখা সাহিত্য"),
    )

    fun puzzleForLevel(lang: AppLang, level: Int): WordPuzzle {
        val list = if (lang == AppLang.BANGLA) banglaWords else englishWords
        return list[(level - 1).coerceAtLeast(0) % list.size]
    }

    fun dailyPuzzle(lang: AppLang): WordPuzzle {
        val list = if (lang == AppLang.BANGLA) banglaWords else englishWords
        val idx = BanglaUtils.dailyLevelIndex(list.size)
        return list[idx % list.size]
    }

    /**
     * Splits a word safely into intact grapheme clusters so Bangla vowel signs/conjuncts never break.
     */
    fun clusterTiles(puzzle: WordPuzzle): List<String> {
        return if (puzzle.lang == AppLang.BANGLA) {
            BanglaUtils.splitGraphemeClusters(puzzle.word)
        } else {
            puzzle.word.map { it.toString() }
        }
    }
}
