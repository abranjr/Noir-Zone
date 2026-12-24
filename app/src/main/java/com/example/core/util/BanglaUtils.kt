package com.example.core.util

import java.util.Calendar

/**
 * Bangla typography, digit conversion, and grapheme cluster utilities.
 * Keeps Bengali vowel signs (kar/matra), hasant conjunct chains (juktakkhor),
 * nukta, anusvara, visarga, and chandrabindu safely attached as intact tile clusters.
 */
object BanglaUtils {

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBanglaDigits(number: Int): String = toBanglaDigits(number.toString())

    fun toBanglaDigits(number: Long): String = toBanglaDigits(number.toString())

    fun toBanglaDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Splits a Bangla (or mixed) word into intact visual grapheme clusters (akshar),
     * ensuring kar signs (া ি ী ু ূ ৃ ে ৈ ো ৌ), hasant-joined juktakkhor (ক্ষ, ক্ত, স্ত, প্র),
     * nukta (়), and modifier signs (ঁ ং ঃ) are NEVER split apart.
     */
    fun splitGraphemeClusters(input: String): List<String> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return emptyList()

        val clusters = mutableListOf<String>()
        val codePoints = trimmed.codePoints().toArray()
        var i = 0

        while (i < codePoints.size) {
            val cp = codePoints[i]
            val current = StringBuilder()
            current.appendCodePoint(cp)
            i++

            // If this is a consonant or base, greedily attach nukta, hasant + consonant chains,
            // ZWJ/ZWNJ, vowel signs (matra/kar), and chandrabindu/anusvara/visarga.
            while (i < codePoints.size) {
                val next = codePoints[i]
                when {
                    // Bengali Nukta (়)
                    next == 0x09BC -> {
                        current.appendCodePoint(next)
                        i++
                    }
                    // Bengali Virama / Hasant (্) followed optionally by ZWJ/ZWNJ and another consonant
                    next == 0x09CD -> {
                        current.appendCodePoint(next)
                        i++
                        if (i < codePoints.size && (codePoints[i] == 0x200D || codePoints[i] == 0x200C)) {
                            current.appendCodePoint(codePoints[i])
                            i++
                        }
                        if (i < codePoints.size && isBengaliConsonant(codePoints[i])) {
                            current.appendCodePoint(codePoints[i])
                            i++
                        }
                    }
                    // Dependent vowel signs (kar), length mark, chandrabindu, anusvara, visarga
                    isBengaliCombiningSign(next) -> {
                        current.appendCodePoint(next)
                        i++
                    }
                    // Zero-width joiner / non-joiner followed by combining or consonant
                    next == 0x200D || next == 0x200C -> {
                        current.appendCodePoint(next)
                        i++
                    }
                    // General Unicode combining mark (Mn/Mc)
                    Character.getType(next) == Character.NON_SPACING_MARK.toInt() ||
                        Character.getType(next) == Character.COMBINING_SPACING_MARK.toInt() -> {
                        current.appendCodePoint(next)
                        i++
                    }
                    else -> break
                }
            }
            clusters.add(current.toString())
        }
        return clusters
    }

    private fun isBengaliConsonant(cp: Int): Boolean {
        return cp in 0x0995..0x09B9 || cp in 0x09DC..0x09DF || cp == 0x09CE || cp == 0x09F0 || cp == 0x09F1
    }

    private fun isBengaliCombiningSign(cp: Int): Boolean {
        return cp in 0x09BE..0x09CC || // া ি ী ু ূ ৃ ৄ ে ৈ ো ৌ
            cp == 0x09D7 ||            // AU length mark
            cp == 0x0981 ||            // Chandrabindu ঁ
            cp == 0x0982 ||            // Anusvara ং
            cp == 0x0983 ||            // Visarga ঃ
            cp == 0x09BC ||            // Nukta ়
            cp == 0x09E2 || cp == 0x09E3
    }

    /**
     * Returns today's date string key (YYYY-MM-DD) compatible with API 24+.
     */
    fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(year, month, day)
    }

    /**
     * Deterministically chooses today's daily puzzle index from the device date.
     */
    fun dailyLevelIndex(totalLevels: Int, dateKey: String = todayDateKey()): Int {
        if (totalLevels <= 0) return 0
        var hash = 0
        for (ch in dateKey) {
            hash = hash * 31 + ch.code
        }
        return Math.abs(hash) % totalLevels
    }

    fun formatBanglaDateToday(): String {
        val months = arrayOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
        )
        val cal = Calendar.getInstance()
        val day = toBanglaDigits(cal.get(Calendar.DAY_OF_MONTH))
        val month = months[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        return "$day $month"
    }
}
