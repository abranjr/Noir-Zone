package com.example.features.quiz.domain

import com.example.core.util.BanglaUtils
import com.example.shared.model.GameDifficulty
import kotlin.random.Random

/**
 * Pure-Kotlin 100% offline procedural quiz generator producing endless unique
 * Bangla questions across Bangladesh, General Knowledge, Science, and Sports,
 * scaled across EASY, MEDIUM, and HARD difficulty levels.
 */
object UnlimitedQuizGenerator {

    private var counter = 0L

    fun nextQuestion(
        category: QuizCategory? = null,
        random: Random = Random.Default,
        difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    ): QuizQuestion {
        val target = category ?: QuizCategory.entries[random.nextInt(QuizCategory.entries.size)]
        counter++
        return when (target) {
            QuizCategory.BANGLADESH -> generateBangladeshQuestion(random, difficulty)
            QuizCategory.GENERAL -> generateGeneralQuestion(random, difficulty)
            QuizCategory.SCIENCE -> generateScienceQuestion(random, difficulty)
            QuizCategory.SPORTS -> generateSportsQuestion(random, difficulty)
        }
    }

    private fun nextId(prefix: String) = "gen_${prefix}_${counter}"

    private fun makeMultipleChoice(
        id: String,
        category: QuizCategory,
        question: String,
        correct: String,
        distractors: List<String>,
        random: Random,
        clueBn: String = "",
        clueEn: String = "",
    ): QuizQuestion {
        val uniqueWrong = distractors.filter { it != correct }.distinct().shuffled(random).take(3)
        val options = (uniqueWrong + correct).shuffled(random)
        val firstChar = correct.firstOrNull()?.toString() ?: ""
        return QuizQuestion(
            id = id,
            category = category,
            question = question,
            options = options,
            answerIndex = options.indexOf(correct),
            clueBn = clueBn.ifBlank { "সঠিক উত্তরটি '$firstChar' দিয়ে শুরু হয়েছে এবং এটি ${category.title} বিষয়ক।" },
            clueEn = clueEn.ifBlank { "Look closely at the ${category.englishTitle} clue; answer starts with '$firstChar'." },
        )
    }

    private fun numericOptions(
        correct: Int,
        stepOptions: List<Int>,
        unitSuffix: String,
        random: Random,
    ): Pair<String, List<String>> {
        val correctStr = "${BanglaUtils.toBanglaDigits(correct)}$unitSuffix"
        val wrongs = mutableSetOf<Int>()
        for (delta in stepOptions.shuffled(random)) {
            if (wrongs.size >= 3) break
            val candidate = correct + delta
            if (candidate > 0 && candidate != correct) wrongs.add(candidate)
        }
        var fallback = 1
        while (wrongs.size < 3) {
            val c = correct + fallback * 2
            if (c != correct) wrongs.add(c)
            fallback++
        }
        return correctStr to wrongs.map { "${BanglaUtils.toBanglaDigits(it)}$unitSuffix" }
    }

    private fun generateBangladeshQuestion(random: Random, difficulty: GameDifficulty): QuizQuestion {
        val pick = when (difficulty) {
            GameDifficulty.EASY -> random.nextInt(3)
            GameDifficulty.MEDIUM -> random.nextInt(5)
            GameDifficulty.HARD -> random.nextInt(1, 5)
        }
        return when (pick) {
            0 -> {
                val pairs = listOf(
                    "রাজশাহী" to "আম",
                    "সিলেট" to "চা",
                    "বগুড়া" to "দই",
                    "কুমিল্লা" to "রসমালাই",
                    "টাঙ্গাইল" to "চমচম",
                    "দিনাজপুর" to "লিচু",
                    "চাঁপাইনবাবগঞ্জ" to "আম",
                    "রংপুর" to "হাড়িভাঙা আম",
                    "জামালপুর" to "নকশিকাঁথা",
                    "ঢাকা" to "মসলিন",
                    "সাতক্ষীরা" to "সুন্দরবনের মধু",
                    "নাটোর" to "কাঁচাগোল্লা",
                    "মুক্তাগাছা" to "মণ্ডা",
                    "রাজবাড়ী" to "রসকদম",
                )
                val (place, famous) = pairs[random.nextInt(pairs.size)]
                val pool = pairs.map { it.second }.distinct()
                makeMultipleChoice(
                    nextId("bd_fam"),
                    QuizCategory.BANGLADESH,
                    "বাংলাদেশের কোন পণ্যটির জন্য '$place' বিখ্যাত?",
                    famous,
                    pool,
                    random,
                )
            }
            1 -> {
                val districtsByDivision = listOf(
                    "চট্টগ্রাম" to "কক্সবাজার",
                    "সিলেট" to "মৌলভীবাজার",
                    "খুলনা" to "বাগেরহাট",
                    "রাজশাহী" to "নাটোর",
                    "বরিশাল" to "পটুয়াখালী",
                    "রংপুর" to "দিনাজপুর",
                    "ময়মনসিংহ" to "নেত্রকোনা",
                    "ঢাকা" to "গাজীপুর",
                    "চট্টগ্রাম" to "রাঙামাটি",
                    "সিলেট" to "সুনামগঞ্জ",
                    "খুলনা" to "সাতক্ষীরা",
                    "রাজশাহী" to "বগুড়া",
                )
                val (division, district) = districtsByDivision[random.nextInt(districtsByDivision.size)]
                val allDivs = listOf("ঢাকা", "চট্টগ্রাম", "রাজশাহী", "খুলনা", "বরিশাল", "সিলেট", "রংপুর", "ময়মনসিংহ")
                makeMultipleChoice(
                    nextId("bd_div"),
                    QuizCategory.BANGLADESH,
                    "'$district' জেলাটি কোন বিভাগের অন্তর্গত?",
                    division,
                    allDivs,
                    random,
                )
            }
            2 -> {
                val authors = listOf(
                    "গীতাঞ্জলি" to "রবীন্দ্রনাথ ঠাকুর",
                    "বিদ্রোহী" to "কাজী নজরুল ইসলাম",
                    "নকশী কাঁথার মাঠ" to "জসীমউদ্দীন",
                    "রুপসী বাংলা" to "জীবনানন্দ দাশ",
                    "পথের পাঁচালী" to "বিভূতিভূষণ বন্দ্যোপাধ্যায়",
                    "আরণ্যক" to "বিভূতিভূষণ বন্দ্যোপাধ্যায়",
                    "শ্রীকান্ত" to "শরৎচন্দ্র চট্টোপাধ্যায়",
                    "মেঘনাদবধ কাব্য" to "মাইকেল মধুসূদন দত্ত",
                    "সোনার তরী" to "রবীন্দ্রনাথ ঠাকুর",
                    "অগ্নিবীণা" to "কাজী নজরুল ইসলাম",
                    "কবর" to "জসীমউদ্দীন",
                    "বনলতা সেন" to "জীবনানন্দ দাশ",
                )
                val (work, author) = authors[random.nextInt(authors.size)]
                val allAuthors = authors.map { it.second }.distinct()
                makeMultipleChoice(
                    nextId("bd_lit"),
                    QuizCategory.BANGLADESH,
                    "বিখ্যাত রচনা '$work'-এর লেখক কে?",
                    author,
                    allAuthors,
                    random,
                )
            }
            3 -> {
                val rivers = listOf(
                    "কক্সবাজার" to "বিশ্বের দীর্ঘতম সমুদ্রসৈকত",
                    "সুন্দরবন" to "বিশ্বের বৃহত্তম ম্যানগ্রোভ বন",
                    "সেন্টমার্টিন" to "বাংলাদেশের একমাত্র প্রবাল দ্বীপ",
                    "কুয়াকাটা" to "সূর্যোদয় ও সূর্যাস্তের সাগরকন্যা",
                    "শ্রীমঙ্গল" to "চায়ের রাজধানী",
                    "পাহাড়পুর" to "সোমপুর মহাবিহার",
                    "বাগেরহাট" to "ষাট গম্বুজ মসজিদ",
                    "টেকনাফ" to "বাংলাদেশের সর্বদক্ষিণের স্থলবন্দর",
                )
                val (place, fact) = rivers[random.nextInt(rivers.size)]
                makeMultipleChoice(
                    nextId("bd_geo"),
                    QuizCategory.BANGLADESH,
                    "বাংলাদেশে '$fact' বলতে কোন স্থানকে বোঝায়?",
                    place,
                    rivers.map { it.first },
                    random,
                )
            }
            else -> {
                val dates = listOf(
                    "২১ ফেব্রুয়ারি" to "আন্তর্জাতিক মাতৃভাষা দিবস",
                    "২৬ মার্চ" to "স্বাধীনতা দিবস",
                    "১৬ ডিসেম্বর" to "বিজয় দিবস",
                    "১৪ এপ্রিল" to "পহেলা বৈশাখ (বাংলা নববর্ষ)",
                    "১৫ আগস্ট" to "জাতীয় শোক দিবস",
                    "৭ মার্চ" to "ঐতিহাসিক ভাষণ দিবস",
                    "১ মে" to "মহান মে দিবস",
                )
                val (date, event) = dates[random.nextInt(dates.size)]
                makeMultipleChoice(
                    nextId("bd_date"),
                    QuizCategory.BANGLADESH,
                    "বাংলাদেশে '$event' কোন তারিখে পালিত হয়?",
                    date,
                    dates.map { it.first },
                    random,
                )
            }
        }
    }

    private fun generateGeneralQuestion(random: Random, difficulty: GameDifficulty): QuizQuestion {
        val pick = when (difficulty) {
            GameDifficulty.EASY -> random.nextInt(3)
            GameDifficulty.MEDIUM -> random.nextInt(5)
            GameDifficulty.HARD -> listOf(0, 3, 4).random(random)
        }
        return when (pick) {
            0 -> {
                val capitals = listOf(
                    "বাংলাদেশ" to "ঢাকা",
                    "ভারত" to "নয়াদিল্লি",
                    "নেপাল" to "কাঠমান্ডু",
                    "ভুটান" to "থিম্পু",
                    "পাকিস্তান" to "ইসলামাবাদ",
                    "শ্রীলঙ্কা" to "শ্রী জয়াবর্ধনেপুরা কোট্টে",
                    "মালদ্বীপ" to "মালে",
                    "চীন" to "বেইজিং",
                    "জাপান" to "টোকিও",
                    "দক্ষিণ কোরিয়া" to "সিউল",
                    "থাইল্যান্ড" to "ব্যাংকক",
                    "মালয়েশিয়া" to "কুয়ালালামপুর",
                    "সিঙ্গাপুর" to "সিঙ্গাপুর সিটি",
                    "যুক্তরাজ্য" to "লন্ডন",
                    "ফ্রান্স" to "প্যারিস",
                    "জার্মানি" to "বার্লিন",
                    "ইতালি" to "রোম",
                    "তুরস্ক" to "আঙ্কারা",
                    "সৌদি আরব" to "রিয়াদ",
                    "মিশর" to "কায়রো",
                    "কানাডা" to "অটোয়া",
                    "ব্রাজিল" to "ব্রাসিলিয়া",
                    "অস্ট্রেলিয়া" to "ক্যানবেরা",
                )
                val (country, capital) = capitals[random.nextInt(capitals.size)]
                val askCapital = random.nextBoolean()
                if (askCapital) {
                    makeMultipleChoice(
                        nextId("gk_cap"),
                        QuizCategory.GENERAL,
                        "$country-এর রাজধানীর নাম কী?",
                        capital,
                        capitals.map { it.second },
                        random,
                    )
                } else {
                    makeMultipleChoice(
                        nextId("gk_cty"),
                        QuizCategory.GENERAL,
                        "'$capital' কোন দেশের রাজধানী শহর?",
                        country,
                        capitals.map { it.first },
                        random,
                    )
                }
            }
            1 -> {
                // Days in N weeks
                val weeks = random.nextInt(2, 16)
                val (correct, wrongs) = numericOptions(weeks * 7, listOf(-7, -3, -2, 2, 3, 5, 7, 10), " দিন", random)
                makeMultipleChoice(
                    nextId("gk_wk"),
                    QuizCategory.GENERAL,
                    "${BanglaUtils.toBanglaDigits(weeks)} সপ্তাহে মোট কত দিন হয়?",
                    correct,
                    wrongs,
                    random,
                )
            }
            2 -> {
                // Minutes in N hours
                val hours = random.nextInt(2, 12)
                val (correct, wrongs) = numericOptions(hours * 60, listOf(-60, -30, -20, 20, 30, 40, 60), " মিনিট", random)
                makeMultipleChoice(
                    nextId("gk_hr"),
                    QuizCategory.GENERAL,
                    "${BanglaUtils.toBanglaDigits(hours)} ঘণ্টায় মোট কত মিনিট হয়?",
                    correct,
                    wrongs,
                    random,
                )
            }
            3 -> {
                // Arithmetic mental quiz scaled by difficulty
                val (a, b) = when (difficulty) {
                    GameDifficulty.EASY -> random.nextInt(5, 25) to random.nextInt(2, 15)
                    GameDifficulty.MEDIUM -> random.nextInt(12, 85) to random.nextInt(6, 45)
                    GameDifficulty.HARD -> random.nextInt(45, 190) to random.nextInt(18, 95)
                }
                val isAdd = random.nextBoolean()
                val result = if (isAdd) a + b else maxOf(a, b) - minOf(a, b)
                val op = if (isAdd) "+" else "−"
                val x = if (isAdd) a else maxOf(a, b)
                val y = if (isAdd) b else minOf(a, b)
                val (correct, wrongs) = numericOptions(result, listOf(-10, -5, -2, -1, 1, 2, 5, 10), "", random)
                makeMultipleChoice(
                    nextId("gk_math"),
                    QuizCategory.GENERAL,
                    "দ্রুত হিসাব করুন: ${BanglaUtils.toBanglaDigits(x)} $op ${BanglaUtils.toBanglaDigits(y)} = ?",
                    correct,
                    wrongs,
                    random,
                    clueBn = "শেষ অঙ্কটি হিসাব করলেই সঠিক অপশন সহজে আলাদা করতে পারবেন।",
                    clueEn = "Check the last digit first to narrow down the right option.",
                )
            }
            else -> {
                // Number sequence puzzle
                val start = random.nextInt(2, 15)
                val step = random.nextInt(3, 12)
                val seq = (0..3).map { BanglaUtils.toBanglaDigits(start + it * step) }.joinToString(", ")
                val answer = start + 4 * step
                val (correct, wrongs) = numericOptions(answer, listOf(-step, -2, -1, 1, 2, step, step * 2), "", random)
                makeMultipleChoice(
                    nextId("gk_seq"),
                    QuizCategory.GENERAL,
                    "ধারাটির পরের সংখ্যাটি কী? $seq, ...",
                    correct,
                    wrongs,
                    random,
                )
            }
        }
    }

    private fun generateScienceQuestion(random: Random, difficulty: GameDifficulty): QuizQuestion {
        val pick = when (difficulty) {
            GameDifficulty.EASY -> random.nextInt(2)
            GameDifficulty.MEDIUM -> random.nextInt(3)
            GameDifficulty.HARD -> random.nextInt(4)
        }
        return when (pick) {
            0 -> {
                val symbols = listOf(
                    "পানি" to "H₂O",
                    "অক্সিজেন" to "O₂",
                    "কার্বন ডাই-অক্সাইড" to "CO₂",
                    "খাবার লবণ" to "NaCl",
                    "হাইড্রোজেন" to "H",
                    "সোনা" to "Au",
                    "রূপা" to "Ag",
                    "লোহা" to "Fe",
                    "তামা" to "Cu",
                    "নাইট্রোজেন" to "N₂",
                    "কার্বন" to "C",
                    "ক্যালসিয়াম" to "Ca",
                    "সোডিয়াম" to "Na",
                    "পটাশিয়াম" to "K",
                    "ওজোন" to "O₃",
                )
                val (name, sym) = symbols[random.nextInt(symbols.size)]
                makeMultipleChoice(
                    nextId("sc_chem"),
                    QuizCategory.SCIENCE,
                    "'$name'-এর রাসায়নিক প্রতীক বা সংকেত কোনটি?",
                    sym,
                    symbols.map { it.second },
                    random,
                )
            }
            1 -> {
                val instruments = listOf(
                    "তাপমাত্রা" to "থার্মোমিটার",
                    "বাতাসের চাপ" to "ব্যারোমিটার",
                    "ভূমিকম্পের মাত্রা" to "সিসমোগ্রাফ",
                    "বিদ্যুৎ প্রবাহ" to "অ্যামিটার",
                    "হৃৎস্পন্দন ও শ্বাসপ্রশ্বাস" to "স্টেথোস্কোপ",
                    "দূরের বস্তু" to "টেলিস্কোপ",
                    "ক্ষুদ্র জীবাণু" to "মাইক্রোস্কোপ",
                    "বাতাসের গতিবেগ" to "অ্যানিমোমিটার",
                    "বৃষ্টিপাতের পরিমাণ" to "রেইনগেজ",
                )
                val (what, tool) = instruments[random.nextInt(instruments.size)]
                makeMultipleChoice(
                    nextId("sc_tool"),
                    QuizCategory.SCIENCE,
                    "'$what' পরিমাপ বা দেখার যন্ত্রের নাম কী?",
                    tool,
                    instruments.map { it.second },
                    random,
                )
            }
            2 -> {
                // Distance = speed * time
                val speed = listOf(20, 30, 40, 50, 60, 80)[random.nextInt(6)]
                val time = random.nextInt(2, 7)
                val dist = speed * time
                val (correct, wrongs) = numericOptions(dist, listOf(-speed, -20, -10, 10, 20, speed), " কিমি", random)
                makeMultipleChoice(
                    nextId("sc_dist"),
                    QuizCategory.SCIENCE,
                    "একটি গাড়ি ঘণ্টায় ${BanglaUtils.toBanglaDigits(speed)} কিমি বেগে চললে ${BanglaUtils.toBanglaDigits(time)} ঘণ্টায় কত দূর যাবে?",
                    correct,
                    wrongs,
                    random,
                )
            }
            else -> {
                // Celsius to Fahrenheit (multiples of 5 so exact integer!)
                val c = listOf(0, 10, 15, 20, 25, 30, 35, 40, 50, 100)[random.nextInt(10)]
                val f = (c * 9) / 5 + 32
                val (correct, wrongs) = numericOptions(f, listOf(-18, -10, -9, -5, 5, 9, 10, 18), "°F", random)
                makeMultipleChoice(
                    nextId("sc_temp"),
                    QuizCategory.SCIENCE,
                    "${BanglaUtils.toBanglaDigits(c)}° সেলসিয়াস সমান কত ডিগ্রি ফারেনহাইট?",
                    correct,
                    wrongs,
                    random,
                )
            }
        }
    }

    private fun generateSportsQuestion(random: Random, difficulty: GameDifficulty): QuizQuestion {
        val pick = when (difficulty) {
            GameDifficulty.EASY -> listOf(0, 2, 3).random(random)
            GameDifficulty.MEDIUM -> random.nextInt(4)
            GameDifficulty.HARD -> listOf(0, 1, 3).random(random)
        }
        return when (pick) {
            0 -> {
                // Legal balls in N cricket overs
                val overs = random.nextInt(2, 21)
                val (correct, wrongs) = numericOptions(overs * 6, listOf(-6, -4, -2, 2, 4, 6), "টি বল", random)
                makeMultipleChoice(
                    nextId("sp_ov"),
                    QuizCategory.SPORTS,
                    "ক্রিকেটে ${BanglaUtils.toBanglaDigits(overs)} ওভারে মোট কতটি বৈধ বল থাকে?",
                    correct,
                    wrongs,
                    random,
                )
            }
            1 -> {
                // Runs from fours & sixes
                val fours = random.nextInt(1, 9)
                val sixes = random.nextInt(1, 7)
                val total = fours * 4 + sixes * 6
                val (correct, wrongs) = numericOptions(total, listOf(-6, -4, -2, 2, 4, 6), " রান", random)
                makeMultipleChoice(
                    nextId("sp_run"),
                    QuizCategory.SPORTS,
                    "একজন ব্যাটসম্যান ${BanglaUtils.toBanglaDigits(fours)}টি চার ও ${BanglaUtils.toBanglaDigits(sixes)}টি ছক্কা মারলে শুধু বাউন্ডারিতে কত রান হবে?",
                    correct,
                    wrongs,
                    random,
                )
            }
            2 -> {
                val playersPerSport = listOf(
                    "ক্রিকেট" to 11,
                    "ফুটবল" to 11,
                    "হকি" to 11,
                    "কাবাডি" to 7,
                    "ভলিবল" to 6,
                    "বাস্কেটবল" to 5,
                    "খো-খো" to 9,
                    "হ্যান্ডবল" to 7,
                    "পোলো" to 4,
                    "বেসবল" to 9,
                )
                val (sport, count) = playersPerSport[random.nextInt(playersPerSport.size)]
                val (correct, wrongs) = numericOptions(count, listOf(-3, -2, -1, 1, 2, 3, 4), " জন", random)
                makeMultipleChoice(
                    nextId("sp_pl"),
                    QuizCategory.SPORTS,
                    "'$sport' খেলায় একটি দলের কতজন খেলোয়াড় মাঠে নামেন?",
                    correct,
                    wrongs,
                    random,
                )
            }
            else -> {
                val terms = listOf(
                    "এলবিডব্লিউ (LBW)" to "ক্রিকেট",
                    "পেনাল্টি কিক" to "ফুটবল",
                    "স্ম্যাশ ও শাটলকক" to "ব্যাডমিন্টন",
                    "চেকমেট" to "দাবা",
                    "হোম রান" to "বেসবল",
                    "স্ল্যাম ডাঙ্ক" to "বাস্কেটবল",
                    "বুলসআই" to "তীরন্দাজি",
                    "ফ্রি কিক" to "ফুটবল",
                    "ইয়র্কার বল" to "ক্রিকেট",
                    "লোনা পয়েন্ট" to "কাবাডি",
                )
                val (term, sport) = terms[random.nextInt(terms.size)]
                val allSports = terms.map { it.second }.distinct()
                makeMultipleChoice(
                    nextId("sp_tm"),
                    QuizCategory.SPORTS,
                    "'$term' শব্দটি কোন খেলার সাথে যুক্ত?",
                    sport,
                    allSports,
                    random,
                )
            }
        }
    }
}
