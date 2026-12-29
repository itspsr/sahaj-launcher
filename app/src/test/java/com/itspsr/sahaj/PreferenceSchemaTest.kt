package com.itspsr.sahaj

import org.junit.Assert.*
import org.junit.Test

class PreferenceSchemaTest {
    @Test fun legacyBackupsKeepOrderingAndProfiles() {
        val data = mapOf("favourites" to "b/B\na/A@12", "folders" to "Work\u0001a/A@12,b/B",
            "home_fav_slots" to "b/B\n\na/A@12\n\n", "hidden" to setOf("c/C"),
            "rename:a/A@12" to "Office", "search_bar" to false)
        for (version in 1..6) {
            val upgraded = PreferenceSchema.upgrade(version, data)
            assertEquals(data + ("search_bar_style" to 3), upgraded)
            assertEquals(upgraded, PreferenceSchema.upgrade(7, upgraded))
        }
    }

    @Test fun localValuesAndNumericConversions() {
        val decoded = PreferenceSchema.upgrade(6, mapOf("pro_test_unlock" to true,
            "launch:abc" to "1", "weather_cache_at" to 0, "weather_cache_wind" to 2))
        assertEquals(mapOf("weather_cache_at" to 0L, "weather_cache_wind" to 2f), decoded)
    }

    @Test fun restoringABackupCannotEnableWeatherRequests() {
        assertEquals(mapOf("weather_city" to "Patna"), PreferenceSchema.upgrade(7,
            mapOf("weather_city" to "Patna", "weather_enabled" to true)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectFutureBackup() {
        PreferenceSchema.upgrade(8, emptyMap<String, Any>())
    }
}
