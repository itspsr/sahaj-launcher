package com.itspsr.sahaj

/**
 * Sahaj Free vs Pro gating (v0.6.0) — pure logic, no Android imports,
 * JVM unit-tested. This is the single source of truth for the plan
 * split shown on the website/README:
 *
 * FREE: 10 themes (ids 0-9), 10 wallpapers (Signature Aurora Mesh
 * id 100 + classic ids 0-8), 10 icon styles (Original treatment x
 * all 10 shapes), 2 clock styles (Flip Clock + Thin Minimal).
 * Velvet Browser and advanced customisation are NOT included.
 *
 * PRO: all 100 themes, all 112 wallpapers, all 100 icon styles,
 * all 10 clock styles, Velvet Browser, full customisation.
 *
 * Entitlement itself lives in [Prefs.isPro] (persistent flag,
 * default Free). Enforcement (resetting locked selections when not
 * Pro) lives in [Prefs.enforceProGate] so this file stays pure.
 */
object ProGate {

    const val FREE_LIMIT = 10

    const val TOTAL_THEMES = 100
    const val TOTAL_WALLPAPERS = 112
    const val TOTAL_ICON_STYLES = 100
    const val TOTAL_CLOCK_STYLES = 10

    const val FREE_THEMES = 10
    const val FREE_WALLPAPERS = 10
    const val FREE_ICON_STYLES = 10
    const val FREE_CLOCK_STYLES = 2

    /** Default/free wallpaper: Signature Aurora Mesh. */
    const val DEFAULT_WALLPAPER_ID = 100

    // ---------- catalogue ----------

    /** Free themes are ids 0-9. */
    fun themeFree(id: Int): Boolean = Studio.find(id) != null || id in 0 until FREE_LIMIT

    /** Free wallpapers: Signature Aurora Mesh (100) + classic ids 0-8. */
    fun wallpaperFree(id: Int): Boolean =
        Studio.find(id) != null || id == DEFAULT_WALLPAPER_ID || id in 0 until (FREE_LIMIT - 1)

    /** Icon style index = treatment * 10 + shape (0..99). */
    fun iconStyleIndex(shape: Int, treatment: Int): Int = treatment * 10 + shape

    fun iconShapeOf(index: Int): Int = index % 10

    fun iconTreatmentOf(index: Int): Int = index / 10

    /** Free icon styles: Original treatment (0) with all 10 shapes. */
    fun iconStyleFree(shape: Int, treatment: Int): Boolean =
        treatment == 0 && shape in 0 until FREE_LIMIT

    fun iconStyleIndexFree(index: Int): Boolean = index in 0 until FREE_LIMIT

    /** Free clock styles: Flip Clock + Thin Minimal only. */
    fun clockFree(style: Int): Boolean =
        style == Customise.CLOCK_FLIP || style == Customise.CLOCK_THIN

    /** Velvet Browser is never part of Free. */
    fun velvetFree(): Boolean = false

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

    /** Double-tap Search/Off are free; double-tap Velvet is Pro. */
    fun doubleTapFree(action: String): Boolean = action != "velvet"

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
