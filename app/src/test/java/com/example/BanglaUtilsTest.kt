package com.example

import com.example.core.util.BanglaUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BanglaUtilsTest {

    @Test
    fun convertsDigitsToBangla() {
        assertEquals("১২৩৪৫৬৭৮৯০", BanglaUtils.toBanglaDigits("1234567890"))
        assertEquals("৫০", BanglaUtils.toBanglaDigits(50))
    }

    @Test
    fun keepsKarSignsAttachedToConsonants() {
        assertEquals(listOf("পি", "ঠা"), BanglaUtils.splitGraphemeClusters("পিঠা"))
        assertEquals(listOf("শা", "প", "লা"), BanglaUtils.splitGraphemeClusters("শাপলা"))
        assertEquals(listOf("পা", "ঠ", "শা", "লা"), BanglaUtils.splitGraphemeClusters("পাঠশালা"))
        assertEquals(listOf("ন", "ক", "শি", "কাঁ", "থা"), BanglaUtils.splitGraphemeClusters("নকশিকাঁথা"))
    }

    @Test
    fun keepsJuktakkhorIntact() {
        assertEquals(listOf("স্বা", "ধী", "ন", "তা"), BanglaUtils.splitGraphemeClusters("স্বাধীনতা"))
        assertEquals(listOf("স", "ন্ধ্যা"), BanglaUtils.splitGraphemeClusters("সন্ধ্যা"))
        assertEquals(listOf("প", "দ্মা"), BanglaUtils.splitGraphemeClusters("পদ্মা"))
        assertEquals(listOf("বৃ", "ষ্টি"), BanglaUtils.splitGraphemeClusters("বৃষ্টি"))
        assertEquals(listOf("স্ব", "প্ন"), BanglaUtils.splitGraphemeClusters("স্বপ্ন"))
        assertEquals(listOf("বাং", "লা", "দে", "শ"), BanglaUtils.splitGraphemeClusters("বাংলাদেশ"))
        assertEquals(listOf("কৃ", "ষ", "ক"), BanglaUtils.splitGraphemeClusters("কৃষক"))
    }

    @Test
    fun dailyPuzzleIndexIsDeterministicPerDate() {
        val idx1 = BanglaUtils.dailyLevelIndex(50, "2026-12-24")
        val idx2 = BanglaUtils.dailyLevelIndex(50, "2026-12-24")
        assertEquals(idx1, idx2)
        assertTrue(idx1 in 0 until 50)
    }

    @Test
    fun formatsDateKeyInBanglaAndEnglish() {
        assertEquals("২৫ ডিসেম্বর ২০২৬", BanglaUtils.formatDateKey("2026-12-25", isBangla = true))
        assertEquals("25 Dec 2026", BanglaUtils.formatDateKey("2026-12-25", isBangla = false))
    }
}
