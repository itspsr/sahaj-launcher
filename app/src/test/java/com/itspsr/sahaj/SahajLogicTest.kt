package com.itspsr.sahaj

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SahajLogicTest {

    @Test
    fun catalogueCountsAre100Each() {
        assertEquals(100, Data100.wallpapers.size)
        assertEquals(12, Data100.signatureWallpapers.size)
        assertEquals(112, Data100.allWallpapers.size)
        assertEquals(112, Data100.wallpapersForPicker.size)
        assertTrue(Data100.wallpapersForPicker.first().signature)
        assertEquals((0 until 112).toSet(), Data100.allWallpapers.map { it.id }.toSet())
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
        assertEquals(10, Customise.CLOCK_STYLE_NAMES.size)
        assertEquals("Flip Clock", Customise.clockStyleName(Customise.CLOCK_FLIP))
        assertEquals(Customise.CLOCK_THIN, Customise.nextClockStyle(Customise.CLOCK_FLIP))
        assertEquals(Customise.CLOCK_NEON, Customise.nextClockStyle(Customise.CLOCK_STACKED))
        assertEquals(Customise.CLOCK_FLIP, Customise.nextClockStyle(Customise.CLOCK_GRADIENT))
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
    fun weatherSceneMapping() {
        val S = WeatherSceneLogic.Scene::class
        assertEquals(WeatherSceneLogic.Scene.CLOUDY,
            WeatherSceneLogic.sceneFor(3, isDay = true, windKmh = 5.0))
        assertEquals(WeatherSceneLogic.Scene.RAIN,
            WeatherSceneLogic.sceneFor(63, isDay = true, windKmh = 40.0))
        assertEquals(WeatherSceneLogic.Scene.CLEAR_DAY,
            WeatherSceneLogic.sceneFor(0, isDay = true, windKmh = 5.0))
        assertEquals(WeatherSceneLogic.Scene.CLEAR_NIGHT,
            WeatherSceneLogic.sceneFor(0, isDay = false, windKmh = 5.0))
        assertEquals(WeatherSceneLogic.Scene.WINDY,
            WeatherSceneLogic.sceneFor(1, isDay = true, windKmh = 35.0))
        assertEquals(WeatherSceneLogic.Scene.SNOW,
            WeatherSceneLogic.sceneFor(73, isDay = false, windKmh = 5.0))
        assertEquals(WeatherSceneLogic.Scene.STORM,
            WeatherSceneLogic.sceneFor(95, isDay = true, windKmh = 5.0))
        assertEquals(WeatherSceneLogic.Scene.FOG,
            WeatherSceneLogic.sceneFor(45, isDay = true, windKmh = 2.0))
        assertEquals(null, WeatherSceneLogic.previewScene(0))
        assertEquals(WeatherSceneLogic.Scene.CLEAR_NIGHT,
            WeatherSceneLogic.previewScene(5))
        assertTrue(S.isInstance(WeatherSceneLogic.sceneFor(2, true, 0.0)))
    }

    @Test
    fun moonPhaseCalc() {
        // Known new moon epoch -> phase ~0, illumination ~0.
        val newMoon = 1704973020000L
        assertEquals(0.0, WeatherSceneLogic.moonPhase(newMoon), 0.01)
        assertEquals(0.0,
            WeatherSceneLogic.moonIllumination(WeatherSceneLogic.moonPhase(newMoon)), 0.01)
        assertEquals("New Moon",
            WeatherSceneLogic.moonPhaseName(WeatherSceneLogic.moonPhase(newMoon)))
        // ~14.77 days later -> full moon.
        val full = newMoon + (14.765 * 86400000).toLong()
        assertEquals(0.5, WeatherSceneLogic.moonPhase(full), 0.02)
        assertEquals(1.0,
            WeatherSceneLogic.moonIllumination(WeatherSceneLogic.moonPhase(full)), 0.02)
        assertEquals("Full Moon",
            WeatherSceneLogic.moonPhaseName(WeatherSceneLogic.moonPhase(full)))
        // ~7.38 days -> first quarter / half moon.
        val quarter = newMoon + (7.383 * 86400000).toLong()
        assertEquals(0.25, WeatherSceneLogic.moonPhase(quarter), 0.02)
        assertEquals("First Quarter",
            WeatherSceneLogic.moonPhaseName(WeatherSceneLogic.moonPhase(quarter)))
        assertEquals(0.5,
            WeatherSceneLogic.moonIllumination(0.25), 0.01)
    }

    @Test
    fun favSlotPersistenceLogic() {
        val empty = Customise.decodeFavSlots(null)
        assertEquals(5, empty.size)
        assertTrue(empty.all { it.isEmpty() })
        val set = Customise.withFavSlot(empty, 2, "com.example/.Main")
        assertEquals("com.example/.Main", set[2])
        val roundTrip = Customise.decodeFavSlots(Customise.encodeFavSlots(set))
        assertEquals(set, roundTrip)
        // Out-of-range index is a no-op; extra slots are trimmed to 5.
        assertEquals(set, Customise.withFavSlot(set, 9, "x/y"))
        assertEquals(5, Customise.decodeFavSlots("a\nb\nc\nd\ne\nf\ng").size)
        assertEquals(5, Customise.encodeFavSlots(listOf("a")).split("\n").size)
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
        for (wp in Data100.allWallpapers) {
            assertTrue(Customise.autoIconTreatment(wp.topColor, wp.bottomColor) in
                IconStyles.TREATMENTS.indices)
            Customise.extractAccent(wp.topColor, wp.bottomColor, wp.glowColor)
        }
    }

    // ---------- v0.6.0: Free vs Pro gating ----------

    @Test
    fun proGateFreeCountsAreExactly10_10_10_2() {
        assertEquals(10, ProGate.FREE_LIMIT)
        assertEquals(10, (0 until 100).count { ProGate.themeFree(it) })
        assertEquals(10, Data100.allWallpapers.count { ProGate.wallpaperFree(it.id) })
        assertEquals(10, (0 until 100).count { ProGate.iconStyleIndexFree(it) })
        assertEquals(2, Customise.CLOCK_STYLE_NAMES.indices.count { ProGate.clockFree(it) })
        assertEquals(10, ProGate.themeCount(isPro = false))
        assertEquals(10, ProGate.wallpaperCount(isPro = false))
        assertEquals(10, ProGate.iconStyleCount(isPro = false))
        assertEquals(2, ProGate.clockStyleCount(isPro = false))
    }

    @Test
    fun proGateFreeSetsMatchSpec() {
        // Themes 0-9 free, 10+ locked.
        assertTrue((0..9).all { ProGate.themeFree(it) })
        assertTrue((10..99).none { ProGate.themeFree(it) })
        // Wallpapers: Signature Aurora Mesh (100) + classic 0-8 free.
        assertTrue(ProGate.wallpaperFree(100))
        assertTrue((0..8).all { ProGate.wallpaperFree(it) })
        assertTrue(!ProGate.wallpaperFree(9))
        assertTrue((101..111).none { ProGate.wallpaperFree(it) })
        assertEquals("Signature Aurora Mesh", Data100.wallpaperById(100).name)
        // Icon styles: Original treatment, all 10 shapes.
        assertTrue((0..9).all { shape -> ProGate.iconStyleFree(shape, 0) })
        assertTrue((1..9).none { treatment -> ProGate.iconStyleFree(0, treatment) })
        // Clocks: Flip + Thin only.
        assertTrue(ProGate.clockFree(Customise.CLOCK_FLIP))
        assertTrue(ProGate.clockFree(Customise.CLOCK_THIN))
        assertTrue(!ProGate.clockFree(Customise.CLOCK_BOLD))
        assertEquals("Flip Clock", Customise.clockStyleName(Customise.CLOCK_FLIP))
        assertEquals("Thin Minimal", Customise.clockStyleName(Customise.CLOCK_THIN))
    }

    @Test
    fun proGateProUnlocksEverything() {
        assertEquals(100, ProGate.themeCount(isPro = true))
        assertEquals(112, ProGate.wallpaperCount(isPro = true))
        assertEquals(100, ProGate.iconStyleCount(isPro = true))
        assertEquals(10, ProGate.clockStyleCount(isPro = true))
        assertTrue((0 until 100).all { ProGate.themeAllowed(true, it) })
        assertTrue(Data100.allWallpapers.all { ProGate.wallpaperAllowed(true, it.id) })
        assertTrue((0 until 100).all {
            ProGate.iconStyleAllowed(true, ProGate.iconShapeOf(it), ProGate.iconTreatmentOf(it))
        })
        assertTrue(Customise.CLOCK_STYLE_NAMES.indices.all { ProGate.clockAllowed(true, it) })
    }

    @Test
    fun proGateVelvetLockedFreeOpenPro() {
        assertTrue(!ProGate.velvetFree())
        assertTrue(!ProGate.velvetAllowed(isPro = false))
        assertTrue(ProGate.velvetAllowed(isPro = true))
        assertTrue(!ProGate.doubleTapAllowed(isPro = false, "velvet"))
        assertTrue(ProGate.doubleTapAllowed(isPro = false, "search"))
        assertTrue(ProGate.doubleTapAllowed(isPro = false, "none"))
        assertTrue(ProGate.doubleTapAllowed(isPro = true, "velvet"))
    }

    @Test
    fun proGateAdvancedCustomisation() {
        // Auto icon theme: Pro only.
        assertTrue(!ProGate.autoIconThemeAllowed(isPro = false))
        assertTrue(ProGate.autoIconThemeAllowed(isPro = true))
        // Resolution: Screen free, 2K/4K/8K Pro.
        assertTrue(ProGate.resolutionAllowed(false, Customise.RES_SCREEN))
        for (mode in listOf(Customise.RES_2K, Customise.RES_4K, Customise.RES_8K)) {
            assertTrue(!ProGate.resolutionAllowed(false, mode))
            assertTrue(ProGate.resolutionAllowed(true, mode))
        }
        // Swipe actions: Off free, anything else Pro.
        assertTrue(ProGate.swipeActionAllowed(false, "none"))
        for (action in Customise.GESTURE_ACTIONS - "none") {
            assertTrue(!ProGate.swipeActionAllowed(false, action))
            assertTrue(ProGate.swipeActionAllowed(true, action))
        }
        // Search bar: White/Glass/Dark/Hidden free, Floating/Minimal Pro.
        assertTrue((0..3).all { ProGate.searchBarStyleAllowed(false, it) })
        assertTrue(!ProGate.searchBarStyleAllowed(false, 4)) // Floating Glass
        assertTrue(!ProGate.searchBarStyleAllowed(false, 5)) // Minimal Line
        assertEquals("Floating Glass", Customise.SEARCH_BAR_STYLES[4])
        assertEquals("Minimal Line", Customise.SEARCH_BAR_STYLES[5])
        assertTrue(ProGate.searchBarStyleAllowed(true, 4))
        assertTrue(ProGate.searchBarStyleAllowed(true, 5))
        // Home layout: Classic Clean free, presets Pro.
        assertTrue(ProGate.homeLayoutAllowed(false, 0))
        assertEquals("Classic Clean", Customise.HOME_LAYOUT_NAMES[0])
        assertTrue((1..3).none { ProGate.homeLayoutAllowed(false, it) })
        assertTrue((1..3).all { ProGate.homeLayoutAllowed(true, it) })
    }

    @Test
    fun proGateIconIndexMapping() {
        assertEquals(0, ProGate.iconStyleIndex(shape = 0, treatment = 0))
        assertEquals(9, ProGate.iconStyleIndex(shape = 9, treatment = 0))
        assertEquals(10, ProGate.iconStyleIndex(shape = 0, treatment = 1))
        assertEquals(99, ProGate.iconStyleIndex(shape = 9, treatment = 9))
        for (index in 0 until 100) {
            assertEquals(index, ProGate.iconStyleIndex(
                ProGate.iconShapeOf(index), ProGate.iconTreatmentOf(index)))
            assertEquals(ProGate.iconStyleIndexFree(index), ProGate.iconStyleFree(
                ProGate.iconShapeOf(index), ProGate.iconTreatmentOf(index)))
        }
        assertEquals("Original", IconStyles.TREATMENTS[0])
    }

    @Test
    fun proGateClockCycleRespectsPlan() {
        // Free cycles Flip <-> Thin only, never into a locked style.
        assertEquals(Customise.CLOCK_THIN,
            ProGate.nextClockStyle(Customise.CLOCK_FLIP, isPro = false))
        assertEquals(Customise.CLOCK_FLIP,
            ProGate.nextClockStyle(Customise.CLOCK_THIN, isPro = false))
        assertEquals(Customise.CLOCK_FLIP,
            ProGate.nextClockStyle(Customise.CLOCK_BOLD, isPro = false))
        // Pro cycles through all 10.
        var style = Customise.CLOCK_FLIP
        val seen = mutableSetOf<Int>()
        repeat(10) { seen.add(style); style = ProGate.nextClockStyle(style, isPro = true) }
        assertEquals((0 until 10).toSet(), seen)
        assertEquals(Customise.CLOCK_FLIP, style)
    }
}
