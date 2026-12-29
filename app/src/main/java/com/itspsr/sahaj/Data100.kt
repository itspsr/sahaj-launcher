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
 * The first palettes are the premium minimal set: deep charcoal, AMOLED
 * black, soft aurora, champagne gold, muted violet — no garish colours.
 * Whole catalogue costs well under 50KB in the APK.
 */
object Data100 {

    const val DEFAULT_ACCENT = 0xFFC9A86A.toInt() // champagne gold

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
        arrayOf("Charcoal Gold", 0xFF17171B.toInt(), 0xFF050506.toInt(), 0xFFC9A86A.toInt()),
        arrayOf("AMOLED Noir", 0xFF000000.toInt(), 0xFF0A0A0C.toInt(), 0xFF3A3A42.toInt()),
        arrayOf("Soft Violet", 0xFF1B1626.toInt(), 0xFF07050D.toInt(), 0xFF8B7BC7.toInt()),
        arrayOf("Midnight Aurora", 0xFF0B1A1E.toInt(), 0xFF04090B.toInt(), 0xFF3E7C6B.toInt()),
        arrayOf("Slate Mist", 0xFF23272E.toInt(), 0xFF0C0E11.toInt(), 0xFF8FA3B8.toInt()),
        arrayOf("Espresso", 0xFF211812.toInt(), 0xFF0B0705.toInt(), 0xFFB08968.toInt()),
        arrayOf("Deep Ocean", 0xFF0A1E33.toInt(), 0xFF030A14.toInt(), 0xFF3E6FA3.toInt()),
        arrayOf("Forest Night", 0xFF0E211A.toInt(), 0xFF040D09.toInt(), 0xFF4E7A5A.toInt()),
        arrayOf("Rose Dusk", 0xFF2A1720.toInt(), 0xFF10060B.toInt(), 0xFFB0768A.toInt()),
        arrayOf("Ivory Light", 0xFFF4EFE6.toInt(), 0xFFE4DCCB.toInt(), 0xFFC9A86A.toInt()),
        arrayOf("Monsoon", 0xFF16232B.toInt(), 0xFF060B0F.toInt(), 0xFF5B7E94.toInt()),
        arrayOf("Marigold Night", 0xFF241A08.toInt(), 0xFF0D0802.toInt(), 0xFFD9A441.toInt()),
        arrayOf("Indigo Ink", 0xFF141B38.toInt(), 0xFF05070F.toInt(), 0xFF5A6FC0.toInt()),
        arrayOf("Burgundy", 0xFF2A1016.toInt(), 0xFF0E0407.toInt(), 0xFF9A4A5E.toInt()),
        arrayOf("Teal Depth", 0xFF08262B.toInt(), 0xFF02100F.toInt(), 0xFF2E8B8B.toInt()),
        arrayOf("Graphite", 0xFF2B2B2E.toInt(), 0xFF111113.toInt(), 0xFF9A9AA2.toInt()),
        arrayOf("Sandstone", 0xFF2E2418.toInt(), 0xFF120D07.toInt(), 0xFFC2A878.toInt()),
        arrayOf("Plum Smoke", 0xFF221426.toInt(), 0xFF0C060F.toInt(), 0xFF8A5FA0.toInt()),
        arrayOf("Pine", 0xFF12241C.toInt(), 0xFF050F0A.toInt(), 0xFF5F8A6E.toInt()),
        arrayOf("Pearl Grey", 0xFF3A3D42.toInt(), 0xFF17181B.toInt(), 0xFFC8CCD4.toInt())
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

    // v0.5 Signature set: 12 richer gradient-mesh wallpapers (ids 100..111,
    // shown first in the picker; id 100 is the new default home wallpaper).
    // Total wallpapers = 112.
    private val signaturePalettes: List<Array<Any>> = listOf(
        arrayOf("Signature Aurora Mesh", 0xFF10182E.toInt(), 0xFF03040A.toInt(), 0xFF5A7BD6.toInt()),
        arrayOf("Signature Midnight Gold", 0xFF1C1608.toInt(), 0xFF050302.toInt(), 0xFFD9B36A.toInt()),
        arrayOf("Signature Violet Nebula", 0xFF1E1233.toInt(), 0xFF060310.toInt(), 0xFF9A7BD6.toInt()),
        arrayOf("Signature Ocean Glow", 0xFF06222E.toInt(), 0xFF020A10.toInt(), 0xFF3FA8C9.toInt()),
        arrayOf("Signature Rose Quartz", 0xFF2A1420.toInt(), 0xFF0D0409.toInt(), 0xFFD68AA8.toInt()),
        arrayOf("Signature Emerald Mist", 0xFF0A241A.toInt(), 0xFF030D08.toInt(), 0xFF4FB286.toInt()),
        arrayOf("Signature Sunset Ember", 0xFF2B150C.toInt(), 0xFF0E0503.toInt(), 0xFFE08A4E.toInt()),
        arrayOf("Signature Arctic Blue", 0xFF0E2038.toInt(), 0xFF040A16.toInt(), 0xFF7FB2E0.toInt()),
        arrayOf("Signature Plum Velvet", 0xFF24102C.toInt(), 0xFF0A0410.toInt(), 0xFFB06AC9.toInt()),
        arrayOf("Signature Champagne Noir", 0xFF17130C.toInt(), 0xFF000000.toInt(), 0xFFC9A86A.toInt()),
        arrayOf("Signature Teal Aurora", 0xFF062A28.toInt(), 0xFF02100E.toInt(), 0xFF3EC9B2.toInt()),
        arrayOf("Signature Crimson Dusk", 0xFF2C0E14.toInt(), 0xFF0E0306.toInt(), 0xFFD65A6E.toInt())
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
        allWallpapers.firstOrNull { it.id == id } ?: signatureWallpapers[0]

    val accents: List<Pair<String, Int>> = listOf(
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
            name = when {
                i == 0 -> "Sahaj Signature"
                wp.premium -> "Premium · ${wp.name.substringBefore(" ·")}"
                else -> wp.name.substringBefore(" ·")
            } + if (i >= 20) " ${i / 20 + 1}" else "",
            wallpaperId = wp.id,
            iconShape = i % IconStyles.SHAPES.size,
            iconTreatment = (i / IconStyles.SHAPES.size) % IconStyles.TREATMENTS.size,
            accent = if (i == 0) DEFAULT_ACCENT else wp.glowColor,
            amoled = luminance(wp.bottomColor) < 0.08
        )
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
