package com.itspsr.sahaj

import java.io.InputStream
import java.io.ByteArrayOutputStream
import org.json.JSONObject
import org.json.JSONArray

/** Validate the complete document before opening a preferences editor. */
internal object BackupSchema {
    const val VERSION = 9
    const val LIMIT = 2 * 1024 * 1024
    private val toggles = setOf(
        "home_orbit","home_frost","home_stack","power_pill","grid","amoled","rail_left",
        "dynamic_accent","velvet_private","velvet_desktop","velvet_block","senior","clean_home",
        "search_bar","clock_bold","auto_icon_theme","wallpaper_amoled","weather_fahrenheit",
        "haptics","hide_hints","builtin_cards","full_screen_home","home_actions","art_icons",
        "dock_labels","apps_row","home_fav_on","drawer_labels","fav_labels","greeting_on"
    )
    private val texts = setOf("double_tap","favourites","focus","folders","weather_city",
        "swipe_left","swipe_right","home_fav_slots","greeting_text")
    private val ranges = mapOf(
        "stack_page" to 0..10000, "experience" to 0..2, "icon_dp" to 24..100,
        "label_sp" to 8..32, "accent" to Int.MIN_VALUE..Int.MAX_VALUE,
        "panel_style" to 0..3, "drawer_motion" to 0..3, "icon_shape" to 0..9,
        "icon_treatment" to 0..9, "wallpaper_dim" to -1..255, "breaker_threshold" to 1..100,
        "clock_style" to 0..9, "clock_size" to 50..160, "clock_position" to 0..1,
        "clock_color" to 0..2, "wallpaper_res" to 0..3, "font_scale" to 70..160,
        "drawer_columns" to 3..5, "drawer_dim" to 0..255, "search_bar_style" to 0..5,
        "date_format" to 0..3, "haptic_level" to 0..3, "home_icon_dp" to 0..88,
        "dock_bottom" to 0..72, "home_text_size" to 11..20, "label_color" to 0..3,
        "label_style" to 0..2, "label_lines" to 1..2, "weather_effects" to 0..2,
        "weather_preview" to 0..7, "home_layout" to 0..3
    )
    fun read(input: InputStream): String {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(bytes.size() + n <= LIMIT)
            bytes.write(buffer,0,n)
        }
        return bytes.toString("UTF-8")
    }

    fun portable(key: String) = key in toggles || key in texts || key in ranges ||
        key.startsWith("rename:") || key in setOf("hidden","breaker_apps","theme_id","wallpaper_id")

    fun decode(text: String): Map<String,Any> {
        require(text.toByteArray().size <= LIMIT)
        val root = JSONObject(text)
        require(root.opt("app") == "sahaj-launcher")
        val version = root.opt("version") ?: 1
        require(version is Int && version in 1..VERSION)
        val values = root.getJSONObject("prefs")
        val out = mutableMapOf<String,Any>()
        for (key in values.keys()) {
            if (!portable(key)) continue
            val v = values.get(key)
            out[key] = when {
                key in toggles -> v as Boolean
                key in ranges -> (v as Int).also { require(it in ranges.getValue(key)) }
                key == "theme_id" -> (v as Int).also { require(ProGate.themeFree(it)) }
                key == "wallpaper_id" -> (v as Int).also { require(ProGate.wallpaperFree(it)) }
                key == "hidden" || key == "breaker_apps" -> {
                    val array = v as JSONArray
                    (0 until array.length()).map { array.get(it) as String }.toSet()
                }
                key == "home_fav_slots" -> Customise.encodeFavSlots(Customise.decodeFavSlots(v as String))
                else -> v as String
            }
        }
        require(out.isNotEmpty() || values.length() == 0)
        return out
    }
}
