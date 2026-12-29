package com.itspsr.sahaj

/** Invalidate only views that captured the changed settings at construction. */
internal class UiChanges(before: Map<String, *>, after: Map<String, *>, styling: Boolean) {
    private val keys = (before.keys + after.keys).filter { before[it] != after[it] }.toSet()
    private fun has(vararg names: String) = names.any { it in keys }
    private val shared = styling || has("senior", "font_scale", "pro_test_unlock", "theme_id")
    val home = shared || has("clean_home", "wallpaper_id", "wallpaper_amoled", "wallpaper_dim",
        "home_layout", "home_widgets", "builtin_cards", "home_fav_on", "search_bar_style",
        "hide_hints", "greeting_on", "greeting_text", "weather_effects", "weather_enabled", "weather_city", "weather_fahrenheit",
        "clock_style", "clock_position", "clock_color", "clock_size")
    val drawer = shared || has("grid", "drawer_columns", "drawer_dim", "rail_left", "icon_dp",
        "drawer_labels", "label_lines", "label_sp", "label_style", "builtin_cards")
    val dock = has("home_fav_slots", "fav_labels", "label_color", "label_sp", "label_style",
        "label_lines", "hidden", "auto_icon_theme", "icon_shape", "icon_treatment") ||
        keys.any { it.startsWith("rename:") }
    val focus = has("focus")
    val rows = drawer || dock || focus || has("favourites", "folders") ||
        keys.any { it.startsWith("launch:") }
}
