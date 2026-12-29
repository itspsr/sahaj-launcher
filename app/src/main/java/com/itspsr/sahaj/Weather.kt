package com.itspsr.sahaj

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Weather for Clean Home via Open-Meteo (free, no API key).
 *
 * Privacy/battery contract:
 *  - NO location permission. The user types a city name in Settings;
 *    only that city name is sent to Open-Meteo's geocoding API.
 *  - Fetched only while the home screen is visible and the cached
 *    result is older than 30 minutes. No polling, no background service.
 *  - Offline/failure: caller keeps showing the last cached value.
 */
object Weather {

    data class Now(
        val tempC: Double, val code: Int, val city: String,
        val isDay: Boolean = true, val windKmh: Double = 0.0
    )

    /** WMO weather code -> (glyph, English condition). Pure, unit-tested. */
    fun condition(code: Int): Pair<String, String> = when (code) {
        0 -> "☀" to "Clear sky"
        1 -> "☀" to "Mostly clear"
        2 -> "⛅" to "Partly cloudy"
        3 -> "☁" to "Overcast"
        45, 48 -> "≋" to "Fog"
        51, 53, 55 -> "☂" to "Light drizzle"
        56, 57 -> "☂" to "Freezing drizzle"
        61, 63 -> "☂" to "Rain"
        65 -> "☂" to "Heavy rain"
        66, 67 -> "☂" to "Freezing rain"
        71, 73 -> "❄" to "Snow"
        75, 77 -> "❄" to "Heavy snow"
        80, 81 -> "☂" to "Rain showers"
        82 -> "☂" to "Heavy rain showers"
        85, 86 -> "❄" to "Snow showers"
        95 -> "⚡" to "Thunderstorm"
        96, 99 -> "⚡" to "Thunderstorm with hail"
        else -> "☁" to "Weather"
    }

    fun format(now: Now, fahrenheit: Boolean = false): String {
        val (glyph, text) = condition(now.code)
        val temp = if (fahrenheit) Math.round(now.tempC * 9.0 / 5.0 + 32.0)
            else Math.round(now.tempC)
        val unit = if (fahrenheit) "°F" else "°C"
        return "$glyph $temp$unit · $text · ${now.city}"
    }

    /** Clock pattern honouring the system 12/24h setting. Pure, tested. */
    fun clockPattern(is24Hour: Boolean): String = if (is24Hour) "HH:mm" else "h:mm"

    /** Blocking network call — background thread only. Null on any failure. */
    fun fetch(cityQuery: String): Now? {
        return try {
            val q = URLEncoder.encode(cityQuery.trim(), "UTF-8")
            val geo = JSONObject(get(
                "https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=en&format=json"
            ) ?: return null)
            val first = geo.optJSONArray("results")?.optJSONObject(0) ?: return null
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            val name = first.optString("name", cityQuery.trim())
            val fc = JSONObject(get(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,weather_code,is_day,wind_speed_10m"
            ) ?: return null)
            val current = fc.optJSONObject("current") ?: return null
            Now(
                tempC = current.getDouble("temperature_2m"),
                code = current.getInt("weather_code"),
                city = name,
                isDay = current.optInt("is_day", 1) == 1,
                windKmh = current.optDouble("wind_speed_10m", 0.0)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun get(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "SahajLauncher/0.5 (Android)")
            }
            if (conn.responseCode != 200) return null
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
