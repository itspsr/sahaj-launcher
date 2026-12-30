package com.itspsr.sahaj

/**
 * The "100 / 100 / 100" catalogue, stored as DATA, not assets:
 *  - 100 wallpapers: 20 curated palettes x 5 pattern treatments, rendered
 *    to a bitmap only when previewed/applied. Zero bundled photos.
 *  - 100 themes: deterministic combinations of wallpaper + icon style +
 *    accent + AMOLED flag. A theme is a few integers.
 *  - 100 icon styles: 10 shapes x 10 treatments, applied at draw time to
 *    every installed app icon.
 *
 * v0.7.0 look: darker, more minimal, real aesthetic wallpapers.
 * The first palettes are the premium minimal set — crimson noir,
 * AMOLED black, charcoal gold, burgundy velvet, dark aurora — deep
 * near-black bases with one restrained glow colour, dark-red family
 * prominent. Whole catalogue costs well under 50KB in the APK.
 */
object Data100 {

    const val DEFAULT_ACCENT = 0xFFE5484D.toInt() // crimson (dark-red aesthetic)

    enum class Pattern { PLAIN, AURORA, LINES, DOTS, GRAIN, MESH }

    data class WallpaperDef(
        val id: Int,
        val name: String,
        val topColor: Int,
        val bottomColor: Int,
        val glowColor: Int,
        val pattern: Pattern,
        val premium: Boolean,
        val signature: Boolean = false
    )

    data class ThemeDef(
        val id: Int,
        val name: String,
        val wallpaperId: Int,
        val iconShape: Int,
        val iconTreatment: Int,
        val accent: Int,
        val amoled: Boolean
    )

    // name, top, bottom, glow — first 10 are the premium minimal set.
    private val palettes: List<Array<Any>> = listOf(
        arrayOf("Crimson Noir", 0xFF20060A.toInt(), 0xFF030102.toInt(), 0xFFE5484D.toInt()),
        arrayOf("AMOLED Noir", 0xFF000000.toInt(), 0xFF050506.toInt(), 0xFFB03A42.toInt()),
        arrayOf("Charcoal Gold", 0xFF141416.toInt(), 0xFF040405.toInt(), 0xFFC9A86A.toInt()),
        arrayOf("Burgundy Velvet", 0xFF2A0A10.toInt(), 0xFF070203.toInt(), 0xFFC24A5E.toInt()),
        arrayOf("Midnight Aurora", 0xFF08141A.toInt(), 0xFF020608.toInt(), 0xFF3E7C6B.toInt()),
        arrayOf("Soft Violet", 0xFF150F22.toInt(), 0xFF050309.toInt(), 0xFF8B7BC7.toInt()),
        arrayOf("Slate Mist", 0xFF1B1F24.toInt(), 0xFF08090B.toInt(), 0xFF8FA3B8.toInt()),
        arrayOf("Espresso", 0xFF1B120C.toInt(), 0xFF070403.toInt(), 0xFFB08968.toInt()),
        arrayOf("Deep Ocean", 0xFF07182A.toInt(), 0xFF02060E.toInt(), 0xFF3E6FA3.toInt()),
        arrayOf("Rose Dusk", 0xFF241118.toInt(), 0xFF0A0407.toInt(), 0xFFC0768A.toInt()),
        arrayOf("Wine Smoke", 0xFF1E0A0E.toInt(), 0xFF060203.toInt(), 0xFFA63D4A.toInt()),
        arrayOf("Monsoon", 0xFF111C24.toInt(), 0xFF04080B.toInt(), 0xFF5B7E94.toInt()),
        arrayOf("Marigold Night", 0xFF1E1506.toInt(), 0xFF090601.toInt(), 0xFFD9A441.toInt()),
        arrayOf("Indigo Ink", 0xFF10162E.toInt(), 0xFF03050C.toInt(), 0xFF5A6FC0.toInt()),
        arrayOf("Ember Ash", 0xFF1C0E0A.toInt(), 0xFF060302.toInt(), 0xFFD96A4E.toInt()),
        arrayOf("Teal Depth", 0xFF062024.toInt(), 0xFF010C0B.toInt(), 0xFF2E8B8B.toInt()),
        arrayOf("Graphite", 0xFF1E1E20.toInt(), 0xFF0A0A0B.toInt(), 0xFF9A9AA2.toInt()),
        arrayOf("Sandstone", 0xFF241B10.toInt(), 0xFF0C0804.toInt(), 0xFFC2A878.toInt()),
        arrayOf("Plum Smoke", 0xFF1B0F20.toInt(), 0xFF070409.toInt(), 0xFF8A5FA0.toInt()),
        arrayOf("Pine", 0xFF0D1D16.toInt(), 0xFF030906.toInt(), 0xFF5F8A6E.toInt())
    )

    private val patternNames = listOf("Plain", "Aurora", "Fine Lines", "Dots", "Grain")
    // Classic 100 = 20 palettes x these 5 (MESH is Signature-only).
    private val patterns = listOf(
        Pattern.PLAIN, Pattern.AURORA, Pattern.LINES, Pattern.DOTS, Pattern.GRAIN
    )

    val wallpapers: List<WallpaperDef> = buildList {
        var id = 0
        palettes.forEachIndexed { pi, p ->
            patterns.forEachIndexed { ti, pattern ->
                add(
                    WallpaperDef(
                        id = id++,
                        name = "${p[0]} · ${patternNames[ti]}",
                        topColor = p[1] as Int,
                        bottomColor = p[2] as Int,
                        glowColor = p[3] as Int,
                        pattern = pattern,
                        premium = pi < 10
                    )
                )
            }
        }
    }

    // Signature set: 12 richer layered wallpapers (ids 100..111,
    // shown first in the picker; id 100 is the new default home wallpaper).
    // Total wallpapers = 112.
    private val signaturePalettes: List<Array<Any>> = listOf(
        arrayOf("Signature Crimson Noir", 0xFF24060B.toInt(), 0xFF020101.toInt(), 0xFFE5484D.toInt()),
        arrayOf("Signature Crimson Dusk", 0xFF2C0A10.toInt(), 0xFF070203.toInt(), 0xFFD65A6E.toInt()),
        arrayOf("Signature Burgundy Mesh", 0xFF220812.toInt(), 0xFF050203.toInt(), 0xFFB03A5E.toInt()),
        arrayOf("Signature Midnight Gold", 0xFF171106.toInt(), 0xFF030202.toInt(), 0xFFD9B36A.toInt()),
        arrayOf("Signature Violet Nebula", 0xFF180E2C.toInt(), 0xFF04020C.toInt(), 0xFF9A7BD6.toInt()),
        arrayOf("Signature Ocean Glow", 0xFF051C26.toInt(), 0xFF01070C.toInt(), 0xFF3FA8C9.toInt()),
        arrayOf("Signature Rose Quartz", 0xFF240F1A.toInt(), 0xFF080307.toInt(), 0xFFD68AA8.toInt()),
        arrayOf("Signature Emerald Mist", 0xFF071C13.toInt(), 0xFF020906.toInt(), 0xFF4FB286.toInt()),
        arrayOf("Signature Sunset Ember", 0xFF260F08.toInt(), 0xFF0A0302.toInt(), 0xFFE08A4E.toInt()),
        arrayOf("Signature Arctic Blue", 0xFF0A1A30.toInt(), 0xFF02060F.toInt(), 0xFF7FB2E0.toInt()),
        arrayOf("Signature Plum Velvet", 0xFF1D0C24.toInt(), 0xFF060309.toInt(), 0xFFB06AC9.toInt()),
        arrayOf("Signature Champagne Noir", 0xFF14100A.toInt(), 0xFF000000.toInt(), 0xFFC9A86A.toInt())
    )

    val signatureWallpapers: List<WallpaperDef> = signaturePalettes.mapIndexed { i, p ->
        WallpaperDef(
            id = 100 + i,
            name = p[0] as String,
            topColor = p[1] as Int,
            bottomColor = p[2] as Int,
            glowColor = p[3] as Int,
            pattern = Pattern.MESH,
            premium = true,
            signature = true
        )
    }

    /** All wallpapers: 100 classic + 12 Signature = 112. */
    val allWallpapers: List<WallpaperDef> = wallpapers + signatureWallpapers

    /** Picker order: Signature first, then the classic 100. */
    val wallpapersForPicker: List<WallpaperDef> = signatureWallpapers + wallpapers

    fun wallpaperById(id: Int): WallpaperDef =
        Studio.papers.firstOrNull { it.id == id } ?: allWallpapers.firstOrNull { it.id == id } ?: signatureWallpapers[0]

    val accents: List<Pair<String, Int>> = listOf(
        "Crimson" to 0xFFE5484D.toInt(),
        "Champagne Gold" to 0xFFC9A86A.toInt(),
        "Soft Violet" to 0xFF8B7BC7.toInt(),
        "Sage" to 0xFF7FA88F.toInt(),
        "Mist Blue" to 0xFF8FA3B8.toInt(),
        "Rose" to 0xFFC08A9A.toInt(),
        "Ivory" to 0xFFF2EDE4.toInt(),
        "Teal" to 0xFF4FA3A3.toInt(),
        "Marigold" to 0xFFD9A441.toInt()
    )

    val themes: List<ThemeDef> = (0 until 100).map { i ->
        val wp = wallpapers[i]
        ThemeDef(
            id = i,
            name = if (i == 0) "Sahaj Signature" else wp.name,
            wallpaperId = wp.id,
            iconShape = i % IconStyles.SHAPES.size,
            iconTreatment = (i / IconStyles.SHAPES.size + i % 10 * 3) % IconStyles.TREATMENTS.size,
            accent = if (i == 0) DEFAULT_ACCENT else readableAccent(wp.glowColor),
            amoled = luminance(wp.bottomColor) < 0.02
        )
    }

    /**
     * Lift a glow colour into a readable accent band for text/icons on
     * near-black (themes fix: dark glows like AMOLED red were unreadable
     * as label/header text). Pure bit math, unit-tested.
     */
    fun readableAccent(color: Int): Int {
        // Iterate toward white until WCAG contrast vs near-black >= 4.6,
        // capping channels at 242 so saturated reds don't clip to pink.
        var r = (color shr 16) and 0xFF
        var g = (color shr 8) and 0xFF
        var b = color and 0xFF
        fun lin(v: Int): Double {
            val x = v / 255.0
            return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4)
        }
        fun contrast(): Double {
            val lum = 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
            return (lum + 0.05) / 0.055 // vs #050506 approx
        }
        var steps = 0
        while (contrast() < 4.6 && steps < 40) {
            r = minOf(242, r + (242 - r) / 6 + 2)
            g = minOf(242, g + (242 - g) / 6 + 2)
            b = minOf(242, b + (242 - b) / 6 + 2)
            steps++
        }
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun luminance(c: Int): Double {
        // Pure bit math (no android.graphics.Color) so this file unit-tests on JVM.
        val r = ((c shr 16) and 0xFF) / 255.0
        val g = ((c shr 8) and 0xFF) / 255.0
        val b = (c and 0xFF) / 255.0
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
}

object IconStyles {
    val SHAPES = listOf(
        "Circle", "Rounded", "Squircle", "Square", "Teardrop",
        "Hexagon", "Diamond", "Pill", "Arch", "Original"
    )
    val TREATMENTS = listOf(
        "Original", "Mono Accent", "Grayscale", "Pastel", "Neon Edge",
        "Glass", "Dark", "Light", "Duotone", "Dot"
    )
    /** 10 shapes x 10 treatments = 100 icon styles. */
    val count: Int get() = SHAPES.size * TREATMENTS.size
    fun name(shape: Int, treatment: Int): String =
        "${SHAPES[shape]} · ${TREATMENTS[treatment]}"
}
