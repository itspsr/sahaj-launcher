package com.itspsr.sahaj

/** Artwork is free. Optional clock styles, advanced controls remain separate. */
object ProGate {
    const val TOTAL_THEMES = 112
    const val TOTAL_WALLPAPERS = 124
    const val TOTAL_ICON_STYLES = 100
    const val TOTAL_CLOCK_STYLES = 10
    const val FREE_THEMES = TOTAL_THEMES
    const val FREE_WALLPAPERS = TOTAL_WALLPAPERS
    const val FREE_ICON_STYLES = TOTAL_ICON_STYLES
    const val FREE_CLOCK_STYLES = 2
    const val DEFAULT_WALLPAPER_ID = 100

    fun themeFree(id: Int) = id in 0..99 || Studio.find(id) != null
    fun wallpaperFree(id: Int) = id in 0..111 || Studio.find(id) != null

    /** Icon style index = treatment * 10 + shape (0..99). */
    fun iconStyleIndex(shape: Int, treatment: Int): Int = treatment * 10 + shape

    fun iconShapeOf(index: Int): Int = index % 10

    fun iconTreatmentOf(index: Int): Int = index / 10

    /** Free icon styles: all shape and treatment pairs. */
    fun iconStyleFree(shape: Int, treatment: Int): Boolean =
        treatment in 0..9 && shape in 0..9

    fun iconStyleIndexFree(index: Int): Boolean = index in 0 until TOTAL_ICON_STYLES

    /** Free clock styles: Flip Classic + Thin Minimal only. */
    fun clockFree(style: Int): Boolean =
        style == Customise.CLOCK_FLIP || style == Customise.CLOCK_THIN

    /** Velvet Browser is a standard Home shortcut. */
    fun velvetFree(): Boolean = true

    // ---------- allowed = Pro, or free ----------

    fun themeAllowed(isPro: Boolean, id: Int): Boolean = isPro || themeFree(id)

    fun wallpaperAllowed(isPro: Boolean, id: Int): Boolean =
        isPro || wallpaperFree(id)

    fun iconStyleAllowed(isPro: Boolean, shape: Int, treatment: Int): Boolean =
        isPro || iconStyleFree(shape, treatment)

    fun clockAllowed(isPro: Boolean, style: Int): Boolean = isPro || clockFree(style)

    fun velvetAllowed(isPro: Boolean): Boolean = isPro || velvetFree()

    // ---------- advanced customisation (Pro only) ----------

    /** Auto icon-theme matching is Pro only. */
    fun autoIconThemeAllowed(isPro: Boolean): Boolean = isPro

    /** Screen resolution is free; 2K/4K/8K are Pro. */
    fun resolutionFree(mode: Int): Boolean = mode == Customise.RES_SCREEN

    fun resolutionAllowed(isPro: Boolean, mode: Int): Boolean =
        isPro || resolutionFree(mode)

    /** Swipe left/right actions: Off is free, any action is Pro. */
    fun swipeActionFree(action: String): Boolean =
        action.isEmpty() || action == "none"

    fun swipeActionAllowed(isPro: Boolean, action: String): Boolean =
        isPro || swipeActionFree(action)

    /**
     * Search bar styles: White (0), Glass (1), Dark (2) and Hidden (3)
     * are free; Floating Glass (4) and Minimal Line (5) are Pro.
     */
    fun searchBarStyleFree(style: Int): Boolean = style in 0..3

    fun searchBarStyleAllowed(isPro: Boolean, style: Int): Boolean =
        isPro || searchBarStyleFree(style)

    /** Home layout presets beyond Classic Clean (0) are Pro. */
    fun homeLayoutFree(layout: Int): Boolean = layout == 0

    fun homeLayoutAllowed(isPro: Boolean, layout: Int): Boolean =
        isPro || homeLayoutFree(layout)

    /** All predefined double-tap actions are free. */
    fun doubleTapFree(action: String): Boolean = action in listOf("velvet","search","none")

    fun doubleTapAllowed(isPro: Boolean, action: String): Boolean =
        isPro || doubleTapFree(action)

    // ---------- counts + cycling ----------

    fun themeCount(isPro: Boolean): Int = if (isPro) TOTAL_THEMES else FREE_THEMES

    fun wallpaperCount(isPro: Boolean): Int =
        if (isPro) TOTAL_WALLPAPERS else FREE_WALLPAPERS

    fun iconStyleCount(isPro: Boolean): Int =
        if (isPro) TOTAL_ICON_STYLES else FREE_ICON_STYLES

    fun clockStyleCount(isPro: Boolean): Int =
        if (isPro) TOTAL_CLOCK_STYLES else FREE_CLOCK_STYLES

    /** Clock long-press/menu cycle: free users cycle Flip <-> Thin only. */
    fun nextClockStyle(current: Int, isPro: Boolean): Int = when {
        isPro -> Customise.nextClockStyle(current)
        current == Customise.CLOCK_FLIP -> Customise.CLOCK_THIN
        else -> Customise.CLOCK_FLIP
    }
}
