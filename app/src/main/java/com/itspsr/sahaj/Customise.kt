package com.itspsr.sahaj

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure customisation logic for v0.4 — no Android imports, JVM unit-tested:
 * clock styles, wallpaper resolution maths, wallpaper colour extraction
 * for the auto icon theme, and date-format choices.
 */
object Customise {

    // ---------- clock styles (10: Free 2 / Pro 10) ----------

    const val CLOCK_FLIP = 0      // Flip Classic: two flip cards (own drawing, classic flip-clock layout)
    const val CLOCK_THIN = 1
    const val CLOCK_BOLD = 2
    const val CLOCK_ANALOG = 3
    const val CLOCK_LED = 4
    const val CLOCK_STACKED = 5
    const val CLOCK_NEON = 6
    const val CLOCK_SERIF = 7
    const val CLOCK_OUTLINE = 8
    const val CLOCK_GRADIENT = 9

    val CLOCK_STYLE_NAMES = listOf(
        "Flip Classic", "Thin Minimal", "Bold Modern",
        "Analog Premium", "LED Digital", "Stacked",
        "Neon Glow", "Serif Elegant", "Outline", "Gradient Pop"
    )

    fun nextClockStyle(current: Int): Int =
        (current + 1) % CLOCK_STYLE_NAMES.size

    fun clockStyleName(style: Int): String =
        CLOCK_STYLE_NAMES.getOrElse(style) { CLOCK_STYLE_NAMES[0] }

    /** Hour/minute text for digital styles, honouring 12/24h. */
    fun hourMinute(hour24: Int, minute: Int, is24Hour: Boolean): Pair<String, String> {
        val h = if (is24Hour) hour24 else {
            val h12 = hour24 % 12
            if (h12 == 0) 12 else h12
        }
        val hourText = if (is24Hour) h.toString().padStart(2, '0') else h.toString()
        return hourText to minute.toString().padStart(2, '0')
    }

    // ---------- Flip Classic (pure logic, unit-tested) ----------

    /** The two flip cards: (hour card, minute card), 12/24h aware. */
    fun flipTiles(hour24: Int, minute: Int, is24Hour: Boolean): Pair<String, String> =
        hourMinute(hour24, minute, is24Hour)

    /**
     * Should the flip animation run? Only when a card's text actually
     * changed and there was a previous settled value (never on first
     * draw, style switch or returning to the home screen).
     */
    fun flipShouldAnimate(
        prevHour: String, prevMinute: String, newHour: String, newMinute: String
    ): Boolean =
        prevHour.isNotEmpty() && prevMinute.isNotEmpty() &&
            (prevHour != newHour || prevMinute != newMinute)

    /** Which cards flip: (hour flips, minute flips). */
    fun flipCardsChanged(
        prevHour: String, prevMinute: String, newHour: String, newMinute: String
    ): Pair<Boolean, Boolean> = (prevHour != newHour) to (prevMinute != newMinute)

    /**
     * Vertical scale of the moving flap at animation progress 0..1:
     * first half the old top half folds down (1 -> 0), second half the
     * new bottom half unfolds (0 -> 1). Always within 0..1.
     */
    fun flipFlapScaleY(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return if (p < 0.5f) 1f - p * 2f else (p - 0.5f) * 2f
    }

    /** True while the old top half is folding (first half of the flip). */
    fun flipIsFolding(progress: Float): Boolean = progress.coerceIn(0f, 1f) < 0.5f

    /** Analog hand angles in degrees, 0 = pointing up, clockwise. */
    fun analogAngles(hour24: Int, minute: Int, second: Int): Triple<Float, Float, Float> {
        val hourAngle = ((hour24 % 12) + minute / 60f) * 30f
        val minuteAngle = (minute + second / 60f) * 6f
        val secondAngle = second * 6f
        return Triple(hourAngle, minuteAngle, secondAngle)
    }

    // ---------- wallpaper resolution (Screen / 2K / 4K / 8K) ----------

    const val RES_SCREEN = 0
    const val RES_2K = 1
    const val RES_4K = 2
    const val RES_8K = 3

    val RESOLUTION_NAMES = listOf("Screen", "2K", "4K", "8K")

    /** Long-edge target in px for each mode; 0 = use the screen size. */
    fun resolutionLongEdge(mode: Int): Int = when (mode) {
        RES_2K -> 2560
        RES_4K -> 3840
        RES_8K -> 7680
        else -> 0
    }

    /**
     * Bitmap size to render for a wallpaper apply. Keeps the screen aspect
     * ratio; for 2K/4K/8K the long edge hits the target exactly. Generated
     * wallpapers are procedural, so they stay sharp at any size — though
     * the phone may downscale when applying (disclosed in the UI).
     */
    fun wallpaperSize(screenW: Int, screenH: Int, mode: Int): Pair<Int, Int> {
        val w = max(1, screenW)
        val h = max(1, screenH)
        val target = resolutionLongEdge(mode)
        if (target == 0) return w to h
        val scale = target.toFloat() / max(w, h)
        return max(1, (w * scale).roundToInt()) to max(1, (h * scale).roundToInt())
    }

    // ---------- colour maths (auto icon theme / accent) ----------

    /** Relative luminance 0..1 of an ARGB colour. Pure bit math. */
    fun luminance(color: Int): Double {
        val r = ((color shr 16) and 0xFF) / 255.0
        val g = ((color shr 8) and 0xFF) / 255.0
        val b = (color and 0xFF) / 255.0
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /**
     * Extract the accent that icons should follow from a wallpaper's
     * palette: start from its glow colour, then lift/darken it into a
     * readable mid-bright band so duotone/glass icons stay recognisable
     * on both dark and light wallpapers.
     */
    fun extractAccent(topColor: Int, bottomColor: Int, glowColor: Int): Int {
        var r = (glowColor shr 16) and 0xFF
        var g = (glowColor shr 8) and 0xFF
        var b = glowColor and 0xFF
        // Blend a little of the top colour in so the accent feels "of" the wallpaper.
        r = (r * 0.82f + ((topColor shr 16) and 0xFF) * 0.18f).roundToInt()
        g = (g * 0.82f + ((topColor shr 8) and 0xFF) * 0.18f).roundToInt()
        b = (b * 0.82f + (topColor and 0xFF) * 0.18f).roundToInt()
        // Normalise brightness into 0.45..0.80 luminance-ish band.
        val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b // 0..255
        val target = when {
            lum < 115 -> 150.0
            lum > 205 -> 185.0
            else -> lum
        }
        if (lum > 1.0 && target != lum) {
            val f = target / lum
            r = min(255, (r * f).roundToInt())
            g = min(255, (g * f).roundToInt())
            b = min(255, (b * f).roundToInt())
        }
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /**
     * Which icon treatment the auto theme picks for a wallpaper:
     * dark wallpaper -> Glass (5, logos stay clear with a rim + sheen),
     * light wallpaper -> Duotone (8, accent-tinted, still recognisable).
     * Indices match IconStyles.TREATMENTS.
     */
    fun autoIconTreatment(topColor: Int, bottomColor: Int): Int {
        val avg = (luminance(topColor) + luminance(bottomColor)) / 2.0
        return if (avg < 0.45) 5 else 8
    }

    // ---------- date formats ----------

    val DATE_FORMAT_NAMES = listOf("Tuesday, 29 December", "Tue, 29 Dec", "29/12/2026", "December 29")
    val DATE_PATTERNS = listOf("EEEE, d MMMM", "EEE, d MMM", "dd/MM/yyyy", "MMMM d")

    fun datePattern(index: Int): String =
        DATE_PATTERNS.getOrElse(index) { DATE_PATTERNS[0] }

    // ---------- gesture actions ----------

    val GESTURE_ACTIONS = listOf("none", "velvet", "themes", "pro", "settings")
    val GESTURE_ACTION_NAMES = listOf("Off", "Velvet", "Themes", "Pro", "Settings")

    // ---------- search bar styles ----------

    // Index 3 stays Hidden for compatibility with saved settings.
    val SEARCH_BAR_STYLES = listOf(
        "White", "Glass", "Dark", "Hidden", "Floating Glass", "Minimal Line"
    )
    const val SEARCH_HIDDEN = 3

    // ---------- v0.5: home layout presets ----------

    val HOME_LAYOUT_NAMES = listOf(
        "Classic Clean", "Clock Top", "Minimal Center", "Dock Focus"
    )

    // ---------- v0.5: labels ----------

    val LABEL_COLOR_NAMES = listOf("Auto", "White", "Accent", "Black")
    val LABEL_STYLE_NAMES = listOf("Plain", "Pill", "Bold")

    // ---------- v0.5: weather effects ----------

    /** 0 = Off, 1 = Subtle, 2 = On */
    val WEATHER_EFFECT_NAMES = listOf("Off", "Subtle", "On")

    // ---------- v0.5: 4 dock and 4 upper slots ----------

    const val HOME_FAV_SLOTS = 8

    fun slotName(slot: Int) = (if (slot < 4) "Dock" else "Home row") + " · " + (slot%4+1)

    fun homeIconSize(width: Int, height: Int, requested: Int): Int {
        val normal = (width * 116 / 658).coerceIn(48,78)
        val limit = minOf((width-24)/4-4, if (height < 660) 54 else 88).coerceAtLeast(32)
        return (if (requested == 0) normal else requested).coerceIn(32,limit)
    }

    /** Encode 8 slots ("" = auto default) for prefs. Pure, unit-tested. */
    fun encodeFavSlots(slots: List<String>): String =
        (slots + List(HOME_FAV_SLOTS) { "" }).take(HOME_FAV_SLOTS)
            .joinToString("\n")

    fun decodeFavSlots(raw: String?): List<String> {
        val parts = (raw ?: "").split("\n")
        return (parts + List(HOME_FAV_SLOTS) { "" }).take(HOME_FAV_SLOTS)
    }

    fun withFavSlot(slots: List<String>, index: Int, component: String): List<String> {
        val out = decodeFavSlots(encodeFavSlots(slots)).toMutableList()
        if (index in 0 until HOME_FAV_SLOTS) out[index] = component
        return out
    }
}
