package com.itspsr.sahaj

/** Versions 1–6 share the same underlying favourite, folder and rename codecs.
 * v7 makes the legacy search visibility flag explicit and normalises JSON numbers.
 */
internal object PreferenceSchema {
    const val CURRENT = 7
    const val KEY = "_sahaj_schema"

    fun portable(key: String) = key != KEY && key != "weather_enabled" && key != "pro_test_unlock" && !key.startsWith("launch:")

    fun upgrade(version: Int, source: Map<String, *>): Map<String, Any> {
        require(version in 1..CURRENT)
        val values = mutableMapOf<String, Any>()
        for ((key, value) in source) {
            if (!portable(key) || value == null) continue
            values[key] = when (key) {
                "weather_cache_at" -> (value as Number).toLong()
                "weather_cache_wind" -> (value as Number).toFloat()
                "favourites", "folders", "home_fav_slots" -> value as String
                "hidden", "breaker_apps" -> (value as Set<*>).map { it as String }.toSet()
                else -> value
            }
        }
        if (version < 7 && "search_bar_style" !in values && "search_bar" in values) {
            values["search_bar_style"] = if (values["search_bar"] == true) 0 else 3
        }
        return values
    }
}
