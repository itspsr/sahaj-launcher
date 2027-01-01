package com.itspsr.sahaj

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.view.WindowManager

/**
 * All Sahaj settings in one SharedPreferences file. No database, no account.
 * The only thing that ever leaves the phone is the Pro license key,
 * sent to Dodo Payments for activation/validation (see License.kt).
 */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("sahaj", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    // Additive settings. Missing v6 keys keep the existing Home appearance.
    var orbitOn: Boolean
        get() = sp.getBoolean("home_orbit", false)
        set(v) = sp.edit().putBoolean("home_orbit", v).apply()
    var frostOn: Boolean
        get() = sp.getBoolean("home_frost", false)
        set(v) = sp.edit().putBoolean("home_frost", v).apply()
    var stackOn: Boolean
        get() = sp.getBoolean("home_stack", false)
        set(v) = sp.edit().putBoolean("home_stack", v).apply()
    var stackPage: Int
        get() = sp.getInt("stack_page", 0)
        set(v) = sp.edit().putInt("stack_page", v).apply()
    var powerPill: Boolean
        get() = sp.getBoolean("power_pill", false)
        set(v) = sp.edit().putBoolean("power_pill", v).apply()

    var gridMode: Boolean
        get() = sp.getBoolean("grid", false)
        set(v) = sp.edit().putBoolean("grid", v).apply()

    /** 0 = Auto, 1 = Premium, 2 = Lite */
    var experienceMode: Int
        get() = sp.getInt("experience", 0)
        set(v) = sp.edit().putInt("experience", v).apply()

    var amoled: Boolean
        get() = sp.getBoolean("amoled", true)
        set(v) = sp.edit().putBoolean("amoled", v).apply()

    var railOnLeft: Boolean
        get() = sp.getBoolean("rail_left", false)
        set(v) = sp.edit().putBoolean("rail_left", v).apply()

    var iconSizeDp: Int
        get() = sp.getInt("icon_dp", 48)
        set(v) = sp.edit().putInt("icon_dp", v).apply()

    var labelSizeSp: Int
        get() = sp.getInt("label_sp", 16)
        set(v) = sp.edit().putInt("label_sp", v).apply()

    var accent: Int
        get() = sp.getInt("accent", Data100.DEFAULT_ACCENT)
        set(v) = sp.edit().putInt("accent", v).apply()

    /** Accent follows wallpaper colours (WallpaperColors API 27+). */
    var dynamicAccent: Boolean
        get() = sp.getBoolean("dynamic_accent", true)
        set(v) = sp.edit().putBoolean("dynamic_accent", v).apply()

    var panelStyle: Int
        get() = sp.getInt("panel_style", 0).coerceIn(0,3)
        set(v) = sp.edit().putInt("panel_style", v).apply()

    var drawerMotion: Int
        get() = sp.getInt("drawer_motion", 0).coerceIn(0,3)
        set(v) = sp.edit().putInt("drawer_motion", v).apply()

    var themeId: Int
        get() = sp.getInt("theme_id", 0)
        set(v) = sp.edit().putInt("theme_id", v).apply()

    var wallpaperId: Int
        get() = sp.getInt("wallpaper_id", 100) // v0.5 Signature default
        set(v) = sp.edit().putInt("wallpaper_id", v).apply()

    var iconShape: Int
        get() = sp.getInt("icon_shape", 1)
        set(v) = sp.edit().putInt("icon_shape", v).apply()

    var iconTreatment: Int
        get() = sp.getInt("icon_treatment", 0)
        set(v) = sp.edit().putInt("icon_treatment", v).apply()

    /** "velvet", "search" or "none" */
    var doubleTapAction: String
        get() = sp.getString("double_tap", "velvet") ?: "velvet"
        set(v) = sp.edit().putString("double_tap", v).apply()

    var favourites: List<String>
        get() = (sp.getString("favourites", "") ?: "")
            .split("\n").filter { it.isNotBlank() }
        set(v) = sp.edit().putString("favourites", v.joinToString("\n")).apply()

    var hidden: Set<String>
        get() = sp.getStringSet("hidden", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("hidden", v).apply()

    fun renameFor(component: String): String? =
        sp.getString("rename:$component", null)

    fun setRename(component: String, name: String?) {
        val e = sp.edit()
        if (name.isNullOrBlank()) e.remove("rename:$component")
        else e.putString("rename:$component", name.trim())
        e.apply()
    }

    // ---------- Sahaj Pro license (v0.8.0, Dodo Payments) ----------
    // The old demo-unlock flag no longer grants Pro: it was always
    // labelled a testing preview. Remove it on upgrade.
    init {
        if (sp.contains("pro_test_unlock")) {
            sp.edit().remove("pro_test_unlock").apply()
        }
    }

    val licenseKey: String?
        get() = sp.getString("license_key", null)

    val licenseInstanceId: String?
        get() = sp.getString("license_instance_id", null)

    var licenseLastValidated: Long
        get() = sp.getLong("license_last_validated", 0L)
        set(v) = sp.edit().putLong("license_last_validated", v).apply()

    fun saveLicense(key: String, instanceId: String, nowMs: Long) {
        sp.edit()
            .putString("license_key", key)
            .putString("license_instance_id", instanceId)
            .putLong("license_activated_at", nowMs)
            .putLong("license_last_validated", nowMs)
            .apply()
    }

    fun clearLicense() {
        sp.edit()
            .remove("license_key")
            .remove("license_instance_id")
            .remove("license_activated_at")
            .remove("license_last_validated")
            .apply()
    }

    /**
     * Sahaj Pro entitlement: a real activated Dodo license key
     * (₹499 one-time, lifetime). Default Free. See License.kt.
     */
    fun isPro(): Boolean =
        LicenseLogic.isProState(licenseKey, licenseInstanceId)

    /**
     * When not Pro, reset every locked selection to its free default
     * so a locked theme/wallpaper/style can never stay applied:
     * theme -> 0, wallpaper -> 100 (Signature Aurora Mesh),
     * icon treatment -> Original, clock -> Flip Classic,
     * auto icon theme -> off, wallpaper resolution -> Screen,
     * swipe left/right -> Off, double-tap Velvet -> Search,
     * Floating Glass/Minimal Line search bar -> White,
     * home layout -> Classic Clean.
     * Safe to call on every onCreate/onResume; no-op for Pro.
     */
    fun enforceProGate() {
        if (isPro()) return
        if (!ProGate.themeFree(themeId)) themeId = 0
        if (!ProGate.wallpaperFree(wallpaperId)) {
            wallpaperId = ProGate.DEFAULT_WALLPAPER_ID
        }
        if (!ProGate.iconStyleFree(iconShape, iconTreatment)) iconTreatment = 0
        if (!ProGate.clockFree(clockStyle)) clockStyle = Customise.CLOCK_FLIP
        if (autoIconTheme) autoIconTheme = false
        if (!ProGate.resolutionFree(wallpaperRes)) wallpaperRes = Customise.RES_SCREEN
        if (!ProGate.swipeActionFree(swipeLeftAction)) swipeLeftAction = "none"
        if (!ProGate.swipeActionFree(swipeRightAction)) swipeRightAction = "none"
        if (!ProGate.doubleTapFree(doubleTapAction)) doubleTapAction = "search"
        if (!ProGate.searchBarStyleFree(searchBarStyle)) {
            searchBarStyle = 2 // Dark (v0.7.0 minimal default)
            searchBarOn = true
        }
        if (!ProGate.homeLayoutFree(homeLayout)) homeLayout = 0
    }

    var velvetServerUrl: String
        get() = sp.getString("velvet_server", "") ?: ""
        set(v) = sp.edit().putString("velvet_server", v.trim()).apply()

    var velvetPrivate: Boolean
        get() = sp.getBoolean("velvet_private", true)
        set(v) = sp.edit().putBoolean("velvet_private", v).apply()

    var velvetDesktop: Boolean
        get() = sp.getBoolean("velvet_desktop", false)
        set(v) = sp.edit().putBoolean("velvet_desktop", v).apply()

    var velvetBlockTrackers: Boolean
        get() = sp.getBoolean("velvet_block", true)
        set(v) = sp.edit().putBoolean("velvet_block", v).apply()


    // ---------- v0.2: senior mode, focus, folders, smart counts, backup ----------

    var seniorMode: Boolean
        get() = sp.getBoolean("senior", false)
        set(v) = sp.edit().putBoolean("senior", v).apply()

    /** Focus mode id: all/study/work/sleep/family */
    var focusMode: String
        get() = sp.getString("focus", "all") ?: "all"
        set(v) = sp.edit().putString("focus", v).apply()

    /** Wallpaper dim overlay alpha 0..220 for readability. */
    var wallpaperDim: Int
        get() = sp.getInt("wallpaper_dim", -1)
        set(v) = sp.edit().putInt("wallpaper_dim", v).apply()

    data class Folder(val name: String, val components: List<String>)

    /** Pop-up folders, encoded name\u0001comp,comp per line. */
    var folders: List<Folder>
        get() = (sp.getString("folders", "") ?: "").split("\n")
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("\u0001")
                if (parts.size < 2) null
                else Folder(parts[0], parts[1].split(",").filter { it.isNotBlank() })
            }
        set(v) = sp.edit().putString("folders",
            v.joinToString("\n") { it.name + "\u0001" + it.components.joinToString(",") }
        ).apply()

    /**
     * On-device launch counts: component -> "b0,b1,b2,b3,total,dayCount,dayStamp".
     * Bucket counts power Smart Favourites; dayCount powers Usage Breaker.
     * Nothing leaves the phone; no usage-stats permission needed.
     */
    fun recordLaunch(component: String, hour: Int, dayStamp: Int): Int {
        val key = "launch:$component"
        val arr = parseLaunch(sp.getString(key, null))
        arr[SmartLogic.timeBucket(hour)]++
        arr[4]++
        if (arr[6] != dayStamp) { arr[5] = 0; arr[6] = dayStamp }
        arr[5]++
        sp.edit().putString(key, arr.joinToString(",")).apply()
        return arr[5]
    }

    fun launchCounts(): Map<String, IntArray> {
        val out = mutableMapOf<String, IntArray>()
        for ((k, v) in sp.all) {
            if (k.startsWith("launch:") && v is String) {
                out[k.removePrefix("launch:")] = parseLaunch(v)
            }
        }
        return out
    }

    private fun parseLaunch(raw: String?): IntArray {
        val arr = IntArray(7)
        raw?.split(",")?.forEachIndexed { i, part ->
            if (i < 7) arr[i] = part.toIntOrNull() ?: 0
        }
        return arr
    }

    /** Apps watched by Usage Breaker + daily launch threshold. */
    var breakerApps: Set<String>
        get() = sp.getStringSet("breaker_apps", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("breaker_apps", v).apply()

    var breakerThreshold: Int
        get() = sp.getInt("breaker_threshold", 10)
        set(v) = sp.edit().putInt("breaker_threshold", v).apply()

    // ---------- backup / restore (JSON, via Storage Access Framework) ----------

    fun exportJson(): String {
        val root = org.json.JSONObject()
        root.put("app", "sahaj-launcher")
        root.put("version", 8)
        val values = org.json.JSONObject()
        for ((k, v) in sp.all) {
            if (k.startsWith("launch:")) continue // counts stay on this phone
            if (k == "pro_test_unlock" || k.startsWith("license_")) continue // Pro license never leaves this phone
            when (v) {
                is String, is Int, is Boolean, is Long, is Float -> values.put(k, v)
                is Set<*> -> values.put(k, org.json.JSONArray(v.map { it.toString() }))
            }
        }
        root.put("prefs", values)
        return root.toString(2)
    }

    /** Returns true when a Sahaj backup was recognised and applied. */
    fun importJson(text: String): Boolean {
        return try {
            val root = org.json.JSONObject(text)
            if (root.optString("app") != "sahaj-launcher") return false
            val values = root.optJSONObject("prefs") ?: return false
            val e = sp.edit()
            val keys = values.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k == "pro_test_unlock" || k.startsWith("license_")) continue // never restore entitlement
                when (val v = values.get(k)) {
                    is String -> e.putString(k, v)
                    is Int -> e.putInt(k, v)
                    is Long -> e.putLong(k, v)
                    is Boolean -> e.putBoolean(k, v)
                    is Double -> e.putFloat(k, v.toFloat())
                    is org.json.JSONArray -> {
                        val set = mutableSetOf<String>()
                        for (i in 0 until v.length()) set.add(v.optString(i))
                        e.putStringSet(k, set)
                    }
                }
            }
            e.apply()
            enforceProGate() // a restored backup cannot apply locked selections
            IconStyler.clearCache()
            true
        } catch (_: Exception) {
            false
        }
    }

    // ---------- v0.3: Clean Home (no apps on home) ----------

    /** Clean Home: premium wallpaper + clock/date/weather + Google search
     *  bar only. Apps live in the swipe-up drawer. Default ON.
     *  Senior Mode forces the classic big-icon home instead. */
    var cleanHome: Boolean
        get() = sp.getBoolean("clean_home", true)
        set(v) = sp.edit().putBoolean("clean_home", v).apply()

    var searchBarOn: Boolean
        get() = sp.getBoolean("search_bar", true)
        set(v) = sp.edit().putBoolean("search_bar", v).apply()

    var clockBold: Boolean
        get() = sp.getBoolean("clock_bold", false)
        set(v) = sp.edit().putBoolean("clock_bold", v).apply()

    /** City name typed by the user — weather needs no location permission. */
    var weatherCity: String
        get() = sp.getString("weather_city", "Noida") ?: "Noida"
        set(v) = sp.edit().putString("weather_city", v.trim()).apply()

    var weatherCacheText: String
        get() = sp.getString("weather_cache", "") ?: ""
        set(v) = sp.edit().putString("weather_cache", v).apply()

    var weatherCacheCity: String
        get() = sp.getString("weather_cache_city", "") ?: ""
        set(v) = sp.edit().putString("weather_cache_city", v).apply()

    var weatherCacheAt: Long
        get() = sp.getLong("weather_cache_at", 0L)
        set(v) = sp.edit().putLong("weather_cache_at", v).apply()

    /** How many times the drawer was opened from Clean Home (hint fades). */
    var cleanHintCount: Int
        get() = sp.getInt("clean_hint_count", 0)
        set(v) = sp.edit().putInt("clean_hint_count", v).apply()


    // ---------- v0.4: customisation ----------

    /** Clock style 0..5, see Customise.CLOCK_STYLE_NAMES. Default flip. */
    var clockStyle: Int
        get() = sp.getInt("clock_style", Customise.CLOCK_FLIP)
        set(v) = sp.edit().putInt("clock_style", v).apply()

    var clockSizePct: Int
        get() = sp.getInt("clock_size", 100)
        set(v) = sp.edit().putInt("clock_size", v).apply()

    /** 0 = top, 1 = center */
    var clockPosition: Int
        get() = sp.getInt("clock_position", 0)
        set(v) = sp.edit().putInt("clock_position", v).apply()

    /** 0 = auto (off-white), 1 = white, 2 = accent */
    var clockColorMode: Int
        get() = sp.getInt("clock_color", 0)
        set(v) = sp.edit().putInt("clock_color", v).apply()

    /** Icons automatically follow the wallpaper/theme colours. */
    var autoIconTheme: Boolean
        get() = sp.getBoolean("auto_icon_theme", true)
        set(v) = sp.edit().putBoolean("auto_icon_theme", v).apply()

    /** AMOLED pure-black variant for every wallpaper. */
    var wallpaperAmoled: Boolean
        get() = sp.getBoolean("wallpaper_amoled", false)
        set(v) = sp.edit().putBoolean("wallpaper_amoled", v).apply()

    /** Wallpaper apply resolution: 0 Screen, 1 2K, 2 4K, 3 8K. */
    var wallpaperRes: Int
        get() = sp.getInt("wallpaper_res", Customise.RES_SCREEN)
        set(v) = sp.edit().putInt("wallpaper_res", v).apply()

    var fontScalePct: Int
        get() = sp.getInt("font_scale", 100)
        set(v) = sp.edit().putInt("font_scale", v).apply()

    var drawerColumns: Int
        get() = sp.getInt("drawer_columns", 4)
        set(v) = sp.edit().putInt("drawer_columns", v).apply()

    /** Extra drawer dim alpha 0..180 over the scrim. */
    var drawerDim: Int
        get() = sp.getInt("drawer_dim", 0)
        set(v) = sp.edit().putInt("drawer_dim", v).apply()

    /** 0 white, 1 glass, 2 dark, 3 hidden */
    var searchBarStyle: Int
        get() = sp.getInt("search_bar_style", if (searchBarOn) 2 else 3)
        set(v) = sp.edit().putInt("search_bar_style", v).apply()

    var dateFormat: Int
        get() = sp.getInt("date_format", 0)
        set(v) = sp.edit().putInt("date_format", v).apply()

    var weatherFahrenheit: Boolean
        get() = sp.getBoolean("weather_fahrenheit", false)
        set(v) = sp.edit().putBoolean("weather_fahrenheit", v).apply()

    var swipeLeftAction: String
        get() = sp.getString("swipe_left", "none") ?: "none"
        set(v) = sp.edit().putString("swipe_left", v).apply()

    var swipeRightAction: String
        get() = sp.getString("swipe_right", "none") ?: "none"
        set(v) = sp.edit().putString("swipe_right", v).apply()

    var haptics: Boolean
        get() = sp.getBoolean("haptics", true)
        set(v) = sp.edit().putBoolean("haptics", v).apply()

    /** Haptic level: 0 Off, 1 Subtle, 2 On. Migrates the old boolean. */
    var hapticLevel: Int
        get() = sp.getInt("haptic_level", if (haptics) 2 else 0)
        set(v) = sp.edit().putInt("haptic_level", v.coerceIn(0, 2))
            .putBoolean("haptics", v > 0).apply()

    /** Hide the swipe hint + battery line on Clean Home. */
    var hideHints: Boolean
        get() = sp.getBoolean("hide_hints", false)
        set(v) = sp.edit().putBoolean("hide_hints", v).apply()

    /** Built-in info card (battery/storage) in the Clean Home widget area. */
    var builtInCards: Boolean
        get() = sp.getBoolean("builtin_cards", true)
        set(v) = sp.edit().putBoolean("builtin_cards", v).apply()

    /** Home widgets: list of (appWidgetId, size 0=S 1=M 2=L). */
    var homeWidgets: List<Pair<Int, Int>>
        get() = (sp.getString("home_widgets", "") ?: "").split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { part ->
                val bits = part.split(":")
                val id = bits.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                id to (bits.getOrNull(1)?.toIntOrNull() ?: 1)
            }
        set(v) = sp.edit().putString("home_widgets",
            v.joinToString(",") { "${it.first}:${it.second}" }).apply()

    // ---------- v0.5: favourites dock, labels, weather scene, layouts ----------

    var homeIconDp: Int
        get() = sp.getInt("home_icon_dp",0).coerceIn(0,88)
        set(v) = sp.edit().putInt("home_icon_dp",v).apply()
    var bottomGap: Int
        get() = sp.getInt("dock_bottom",18).coerceIn(0,72)
        set(v) = sp.edit().putInt("dock_bottom",v).apply()
    var dockLabels: Boolean
        get() = sp.getBoolean("dock_labels",false)
        set(v) = sp.edit().putBoolean("dock_labels",v).apply()
    var secondRow: Boolean
        get() = sp.getBoolean("apps_row",true)
        set(v) = sp.edit().putBoolean("apps_row",v).apply()
    var homeTextSp: Int
        get() = sp.getInt("home_text_size",13).coerceIn(11,20)
        set(v) = sp.edit().putInt("home_text_size",v).apply()


    var homeFavOn: Boolean
        get() = sp.getBoolean("home_fav_on", true)
        set(v) = sp.edit().putBoolean("home_fav_on", v).apply()

    /** 8 home slots; "" = smart auto default, see AppPicker. */
    var homeFavSlots: List<String>
        get() = Customise.decodeFavSlots(sp.getString("home_fav_slots", null))
        set(v) = sp.edit().putString("home_fav_slots", Customise.encodeFavSlots(v)).apply()

    var drawerLabels: Boolean
        get() = sp.getBoolean("drawer_labels", true)
        set(v) = sp.edit().putBoolean("drawer_labels", v).apply()

    var favLabels: Boolean
        get() = sp.getBoolean("fav_labels", true)
        set(v) = sp.edit().putBoolean("fav_labels", v).apply()

    /** 0 auto, 1 white, 2 accent, 3 black */
    var labelColorMode: Int
        get() = sp.getInt("label_color", 0)
        set(v) = sp.edit().putInt("label_color", v).apply()

    /** 0 plain, 1 pill background, 2 bold */
    var labelStyle: Int
        get() = sp.getInt("label_style", 0)
        set(v) = sp.edit().putInt("label_style", v).apply()

    var labelMaxLines: Int
        get() = sp.getInt("label_lines", 1)
        set(v) = sp.edit().putInt("label_lines", v.coerceIn(1, 2)).apply()

    /** Custom greeting label under the date on Clean Home. */
    var greetingOn: Boolean
        get() = sp.getBoolean("greeting_on", false)
        set(v) = sp.edit().putBoolean("greeting_on", v).apply()

    var greetingText: String
        get() = sp.getString("greeting_text", "") ?: ""
        set(v) = sp.edit().putString("greeting_text", v.trim()).apply()

    /** Live weather scene: 0 Off, 1 Subtle, 2 On. */
    var weatherEffects: Int
        get() = sp.getInt("weather_effects", 2)
        set(v) = sp.edit().putInt("weather_effects", v.coerceIn(0, 2)).apply()

    /** Weather scene preview picker: 0 Auto, 1..7 forced scene. */
    var weatherPreview: Int
        get() = sp.getInt("weather_preview", 0)
        set(v) = sp.edit().putInt("weather_preview", v.coerceIn(0, 7)).apply()

    // Last live weather, cached so the scene is right before any fetch.
    var weatherCacheCode: Int
        get() = sp.getInt("weather_cache_code", -1)
        set(v) = sp.edit().putInt("weather_cache_code", v).apply()

    var weatherCacheIsDay: Boolean
        get() = sp.getBoolean("weather_cache_isday", true)
        set(v) = sp.edit().putBoolean("weather_cache_isday", v).apply()

    var weatherCacheWind: Float
        get() = sp.getFloat("weather_cache_wind", 0f)
        set(v) = sp.edit().putFloat("weather_cache_wind", v).apply()

    /** Home layout preset, see Customise.HOME_LAYOUT_NAMES. */
    var homeLayout: Int
        get() = sp.getInt("home_layout", 0)
        set(v) = sp.edit().putInt("home_layout", v.coerceIn(0, 3)).apply()

    /**
     * Premium = fluid animations, glass dock, haptics, staggered entrance.
     * Auto: on when the phone has a >=90Hz display and/or >=6GB RAM.
     * Effects are GPU-cheap and one-shot; nothing animates continuously.
     */
    fun isPremium(): Boolean = when (experienceMode) {
        1 -> true
        2 -> false
        else -> detectCapableDevice()
    }

    private fun detectCapableDevice(): Boolean {
        var capable = false
        try {
            val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val refresh = if (Build.VERSION.SDK_INT >= 30) {
                @Suppress("DEPRECATION")
                wm.defaultDisplay?.refreshRate ?: 60f
            } else {
                @Suppress("DEPRECATION")
                wm.defaultDisplay.refreshRate
            }
            if (refresh >= 89f) capable = true
        } catch (_: Exception) { /* fall through to RAM check */ }
        try {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            if (info.totalMem >= 5_500_000_000L) capable = true // ~6GB class devices
            if (am.isLowRamDevice) capable = false
        } catch (_: Exception) { }
        return capable
    }
}
