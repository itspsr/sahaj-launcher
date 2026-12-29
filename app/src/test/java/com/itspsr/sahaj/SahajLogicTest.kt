package com.itspsr.sahaj

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SahajLogicTest {

    @Test
    fun catalogueCountsAre100Each() {
        assertEquals(100, Data100.wallpapers.size)
        assertEquals(100, Data100.themes.size)
        assertEquals(100, IconStyles.count)
        // IDs unique and complete
        assertEquals((0 until 100).toSet(), Data100.wallpapers.map { it.id }.toSet())
        assertEquals((0 until 100).toSet(), Data100.themes.map { it.id }.toSet())
        // Premium minimal set present
        assertTrue(Data100.wallpapers.count { it.premium } >= 50)
        // Every theme points at a real wallpaper + valid icon style
        for (theme in Data100.themes) {
            assertTrue(theme.wallpaperId in 0 until 100)
            assertTrue(theme.iconShape in IconStyles.SHAPES.indices)
            assertTrue(theme.iconTreatment in IconStyles.TREATMENTS.indices)
        }
    }

    @Test
    fun hinglishSearchFindsApps() {
        assertTrue(SearchAliases.matches("Gallery", "photo wala"))
        assertTrue(SearchAliases.matches("WhatsApp", "message wala"))
        assertTrue(SearchAliases.matches("PhonePe", "paisa"))
        assertTrue(SearchAliases.matches("IRCTC Rail Connect", "train"))
        assertTrue(SearchAliases.matches("Google Pay", "gp"))
        assertTrue(SearchAliases.score("Camera", "cam") > SearchAliases.score("Calculator", "cam"))
        assertTrue(!SearchAliases.matches("Calculator", "photo wala"))
    }

    @Test
    fun rukoFlagsObviousScam() {
        val scam = RukoEngine.check(
            "URGENT: Aapka SBI account band ho jayega. KYC update karo aur OTP share karo: http://sbi-kyc.xyz"
        )
        assertEquals(RukoEngine.Verdict.RED, scam.verdict)
        assertTrue(scam.score >= 40)
        assertTrue(scam.reasons.isNotEmpty())
    }

    @Test
    fun rukoFlagsApkAndLottery() {
        assertEquals(
            RukoEngine.Verdict.RED,
            RukoEngine.check("Lottery jeet gaye! Prize claim karne ke liye ye APK install karo").verdict
        )
    }

    @Test
    fun rukoPassesNormalMessage() {
        val ok = RukoEngine.check("Kal subah 10 baje office me meeting hai, time par aa jana")
        assertEquals(RukoEngine.Verdict.GREEN, ok.verdict)
    }

    @Test
    fun placeholderNeverBlank() {
        assertEquals("W", SmartLogic.placeholderInitial("WhatsApp"))
        assertEquals("G", SmartLogic.placeholderInitial("Google Pay"))
        assertEquals("?", SmartLogic.placeholderInitial(""))
        assertEquals("?", SmartLogic.placeholderInitial("   "))
        assertEquals("1", SmartLogic.placeholderInitial("1Password"))
        // stable colour, in range
        assertEquals(
            SmartLogic.placeholderColorIndex("WhatsApp"),
            SmartLogic.placeholderColorIndex("WhatsApp")
        )
        assertTrue(SmartLogic.placeholderColorIndex("Camera") in
            SmartLogic.PLACEHOLDER_COLORS.indices)
    }

    @Test
    fun calculatorInSearch() {
        assertEquals(1000.0, SmartLogic.calculate("250*4")!!, 0.001)
        assertEquals(300.0, SmartLogic.calculate("(1200+300)/5")!!, 0.001)
        assertEquals(300.0, SmartLogic.calculate("15%2000")!!, 0.001)
        assertEquals("1,000", SmartLogic.formatCalc(1000.0))
        assertEquals(null, SmartLogic.calculate("whatsapp"))
        assertEquals(null, SmartLogic.calculate("250"))
        assertEquals(null, SmartLogic.calculate("10/0"))
    }

    @Test
    fun smartFavouritesAndFocus() {
        val counts = mapOf(
            "a/A" to intArrayOf(9, 0, 0, 0),
            "b/B" to intArrayOf(0, 0, 0, 12),
            "c/C" to intArrayOf(1, 1, 1, 1)
        )
        assertEquals("a/A", SmartLogic.smartRank(counts, bucket = 0).first())
        assertEquals("b/B", SmartLogic.smartRank(counts, bucket = 3).first())
        assertEquals(0, SmartLogic.timeBucket(8))
        assertEquals(3, SmartLogic.timeBucket(23))
        assertTrue(SmartLogic.inFocus("Google Docs", "study"))
        assertTrue(SmartLogic.inFocus("Anything", "all"))
        assertTrue(!SmartLogic.inFocus("Candy Game", "sleep"))
    }

    @Test
    fun weatherConditionsAndClock() {
        assertEquals("Clear sky", Weather.condition(0).second)
        assertEquals("Rain", Weather.condition(63).second)
        assertEquals("Thunderstorm", Weather.condition(95).second)
        assertEquals("Weather", Weather.condition(999).second)
        assertTrue(Weather.format(Weather.Now(24.4, 0, "Noida")).contains("24°C"))
        assertTrue(Weather.format(Weather.Now(0.0, 0, "Noida"), fahrenheit = true).contains("32°F"))
        assertTrue(Weather.format(Weather.Now(24.4, 0, "Noida")).contains("Noida"))
        assertEquals("HH:mm", Weather.clockPattern(true))
        assertEquals("h:mm", Weather.clockPattern(false))
    }

    @Test
    fun usageBreakerThreshold() {
        assertTrue(SmartLogic.shouldBreak(10, 10))
        assertTrue(SmartLogic.shouldBreak(20, 10))
        assertTrue(!SmartLogic.shouldBreak(9, 10))
        assertTrue(!SmartLogic.shouldBreak(11, 10))
    }

    @Test
    fun clockStylesCycleAndFormat() {
        assertEquals(6, Customise.CLOCK_STYLE_NAMES.size)
        assertEquals("Flip Clock", Customise.clockStyleName(Customise.CLOCK_FLIP))
        assertEquals(Customise.CLOCK_THIN, Customise.nextClockStyle(Customise.CLOCK_FLIP))
        assertEquals(Customise.CLOCK_FLIP, Customise.nextClockStyle(Customise.CLOCK_STACKED))
        assertEquals("09" to "05", Customise.hourMinute(9, 5, true))
        assertEquals("9" to "05", Customise.hourMinute(9, 5, false))
        assertEquals("12" to "00", Customise.hourMinute(0, 0, false))
        assertEquals("12" to "30", Customise.hourMinute(12, 30, false))
        assertEquals("11" to "59", Customise.hourMinute(23, 59, false))
        val (hourAngle, minuteAngle, secondAngle) = Customise.analogAngles(3, 30, 30)
        assertEquals(105f, hourAngle, 0.01f)
        assertEquals(183f, minuteAngle, 0.01f)
        assertEquals(180f, secondAngle, 0.01f)
    }

    @Test
    fun wallpaperResolutionMaths() {
        assertEquals(1080 to 2400, Customise.wallpaperSize(1080, 2400, Customise.RES_SCREEN))
        // Long edge hits the target, aspect preserved (portrait phone).
        assertEquals(1152 to 2560, Customise.wallpaperSize(1080, 2400, Customise.RES_2K))
        assertEquals(1728 to 3840, Customise.wallpaperSize(1080, 2400, Customise.RES_4K))
        assertEquals(3456 to 7680, Customise.wallpaperSize(1080, 2400, Customise.RES_8K))
        // Landscape: long edge is the width.
        assertEquals(2560 to 1152, Customise.wallpaperSize(2400, 1080, Customise.RES_2K))
        assertEquals(7680, Customise.resolutionLongEdge(Customise.RES_8K))
    }

    @Test
    fun autoIconThemeColourExtraction() {
        val dark = Data100.wallpapers[0] // Charcoal Gold
        val accent = Customise.extractAccent(dark.topColor, dark.bottomColor, dark.glowColor)
        // Extracted accent is opaque and in a readable brightness band.
        assertEquals(0xFF, (accent shr 24) and 0xFF)
        assertTrue(Customise.luminance(accent) in 0.25..0.9)
        // Dark wallpaper -> Glass (5); light wallpaper -> Duotone (8).
        assertEquals(5, Customise.autoIconTreatment(dark.topColor, dark.bottomColor))
        val light = Data100.wallpapers.first { it.name.startsWith("Ivory Light") }
        assertEquals(8, Customise.autoIconTreatment(light.topColor, light.bottomColor))
        // Every wallpaper yields a valid treatment + accent.
        for (wp in Data100.wallpapers) {
            assertTrue(Customise.autoIconTreatment(wp.topColor, wp.bottomColor) in
                IconStyles.TREATMENTS.indices)
            Customise.extractAccent(wp.topColor, wp.bottomColor, wp.glowColor)
        }
    }
}
