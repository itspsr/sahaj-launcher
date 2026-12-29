package com.itspsr.sahaj

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

// ---------- v0.3 Clean Home: wallpaper + clock/date/weather + search ----------

internal fun MainActivity.buildCleanHome(): FrameLayout {
    val frame = FrameLayout(this)
    // Full-screen premium wallpaper (generated, half-res render = light).
    val def = Data100.wallpaperById(prefs.wallpaperId)
    val dm = resources.displayMetrics
    val key = "${def.id}/${prefs.wallpaperAmoled}/${dm.widthPixels}/${dm.heightPixels}"
    val bmp = renderedWallpaper?.takeIf { it.first == key }?.second ?: WallpaperRenderer.render(
        def, (dm.widthPixels / 2).coerceAtLeast(360),
        (dm.heightPixels / 2).coerceAtLeast(640),
        amoledVariant = prefs.wallpaperAmoled).also { renderedWallpaper = key to it }
    frame.addView(ImageView(this).apply {
        setImageBitmap(bmp)
        scaleType = ImageView.ScaleType.CENTER_CROP
    }, FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    // Readability dim (same slider as classic home).
    val dim = prefs.wallpaperDim
    val dimAlpha = if (dim >= 0) dim.coerceIn(0, 230) / 2 else 40
    frame.addView(View(this).apply {
        setBackgroundColor(Color.argb(dimAlpha, 5, 5, 8))
    }, FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    // Live weather scene around the clock (clouds/rain/sun/moon...).
    weatherScene = WeatherSceneView(this).apply {
        intensity = prefs.weatherEffects
        animated = premium // Lite mode: static scene, zero animation cost
        accentColor = accent
        scene = currentWeatherScene()
    }
    frame.addView(weatherScene, FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

    val config = resources.configuration
    val split = WindowPolicy.twoColumns(config.screenWidthDp, config.screenHeightDp)
    val compact = WindowPolicy.compact(config.screenHeightDp)
    val col = Ui.column(this).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(Ui.dp(this@buildCleanHome, 28f), Ui.dp(this@buildCleanHome, if (compact) 6f else 30f),
            Ui.dp(this@buildCleanHome, 28f), Ui.dp(this@buildCleanHome, if (compact) 6f else 24f))
    }
    val panes = Ui.row(this)
    frame.addView(panes, FrameLayout.LayoutParams(-1, -1))
    fun addPane(content: LinearLayout) {
        val pane = if (compact) object : android.widget.ScrollView(this) {
            override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
                if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN &&
                    !canScrollVertically(-1) && !canScrollVertically(1)) return false
                return super.onTouchEvent(event)
            }
        }.apply {
            isFillViewport = true
            addView(content)
        } else content
        panes.addView(pane, LinearLayout.LayoutParams(0, -1, 1f))
    }
    addPane(col)

    cleanBanner = TextView(this).apply {
        text = "Set Sahaj as your default home app  ›"
        textSize = 13f
        setTextColor(Ui.TEXT)
        gravity = Gravity.CENTER
        background = Ui.glass(this@buildCleanHome, 16f)
        setPadding(Ui.dp(this@buildCleanHome, 16f), Ui.dp(this@buildCleanHome, 12f),
            Ui.dp(this@buildCleanHome, 16f), Ui.dp(this@buildCleanHome, 12f))
        setOnClickListener { requestDefaultHome() }
    }
    col.addView(cleanBanner)
    // Layout preset + clock position decide the gap above the clock.
    val layout = prefs.homeLayout
    when {
        layout == 2 -> // Minimal Center
            col.addView(View(this), LinearLayout.LayoutParams(1, 0, 0.8f))
        layout == 1 -> col.addView(Ui.spacer(this, 6)) // Clock Top
        layout == 3 -> col.addView(Ui.spacer(this, 14)) // Dock Focus
        prefs.clockPosition == 1 ->
            col.addView(View(this), LinearLayout.LayoutParams(1, 0, 0.55f))
        else -> col.addView(Ui.spacer(this, 22))
    }

    cleanDate = TextView(this).apply {
        textSize = 16f * fontScale()
        setTextColor(Ui.TEXT)
        gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        letterSpacing = 0.04f
        setShadowLayer(8f, 0f, 2f, Color.argb(140, 0, 0, 0))
    }
    col.addView(cleanDate)
    if (prefs.greetingOn && prefs.greetingText.isNotBlank()) {
        col.addView(Ui.spacer(this, 3))
        col.addView(TextView(this).apply {
            text = prefs.greetingText
            textSize = 14.5f * fontScale()
            setTextColor(accent)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.ITALIC)
            setShadowLayer(8f, 0f, 2f, Color.argb(140, 0, 0, 0))
        })
    }
    col.addView(Ui.spacer(this, 4))

    // The clock — 6 styles, long-press cycles to the next style.
    val clock = ClockView(this).apply {
        style = prefs.clockStyle
        sizePct = if (prefs.homeLayout == 3)
            (prefs.clockSizePct * 0.8f).toInt() else prefs.clockSizePct
        premium = this@buildCleanHome.premium
        accentColor = accent
        textColor = when (prefs.clockColorMode) {
            1 -> Color.WHITE
            2 -> accent
            else -> Ui.TEXT
        }
        contentDescription = "Clock. Long-press to change clock style."
        setOnLongClickListener {
            prefs.clockStyle = ProGate.nextClockStyle(prefs.clockStyle, prefs.isPro())
            Toast.makeText(this@buildCleanHome,
                "Clock style: ${Customise.clockStyleName(prefs.clockStyle)}",
                Toast.LENGTH_SHORT).show()
            applyPreferenceChanges()
            true
        }
    }
    cleanClock = clock
    col.addView(clock, LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, clock.desiredHeightDp().toFloat())))
    col.addView(Ui.spacer(this, 8))

    weatherView = TextView(this).apply {
        textSize = 15.5f * fontScale()
        setTextColor(Ui.TEXT)
        gravity = Gravity.CENTER
        setShadowLayer(8f, 0f, 2f, Color.argb(140, 0, 0, 0))
        text = when {
            !prefs.weatherEnabled -> "Set up weather"
            prefs.weatherCacheCity == prefs.weatherCity -> prefs.weatherCacheText.ifEmpty { "Loading weather…" }
            else -> "Loading weather…"
        }
        setOnClickListener { startActivity(Intent(this@buildCleanHome, SettingsActivity::class.java)) }
    }
    col.addView(weatherView)

    if (!prefs.hideHints) {
        col.addView(Ui.spacer(this, 5))
        cleanBattery = TextView(this).apply {
            textSize = 12.5f
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
            text = batteryView.text
        }
        col.addView(cleanBattery)
    } else {
        cleanBattery = null
    }

    val tools = if (!split) col else Ui.column(this).apply {
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(col.paddingLeft, col.paddingTop, col.paddingRight, col.paddingBottom)
        addPane(this)
    }
    // Widget area: up to 3 real app widgets + optional built-in card.
    tools.addView(Ui.spacer(this, 14))
    tools.addView(buildWidgetArea(), LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

    if (prefs.homeFavOn) {
        tools.addView(Ui.spacer(this, 10))
        favDock = buildFavDock()
        tools.addView(favDock)
    } else {
        favDock = null
    }
    if (prefs.searchBarStyle != Customise.SEARCH_HIDDEN) {
        tools.addView(Ui.spacer(this, 12))
        tools.addView(buildSearchBar())
        tools.addView(Ui.spacer(this, 14))
    }
    if (!prefs.hideHints && prefs.cleanHintCount < 5) {
        tools.addView(TextView(this).apply {
            text = "⌃  Swipe up for apps"
            setOnClickListener { openDrawer() }
            textSize = 13f
            setTextColor(Ui.TEXT_DIM)
            gravity = Gravity.CENTER
            alpha = (1f - prefs.cleanHintCount * 0.18f).coerceAtLeast(0.25f)
        })
    }
    frame.isClickable = true
    return frame
}

// ---------- v0.5: 5 favourite apps dock ----------

/**
 * Resolve the 5 home favourite slots. Stored component wins; empty
 * slot = smart default: Phone, Messages, Camera,
 * Contacts or WhatsApp, and a browser or system utility.
 * Returns (label, component) — component may be AppPicker.VELVET.
 */
internal fun MainActivity.visibleApps(): List<AppEntry> {
    val hidden = prefs.hidden
    return allApps.filter { DrawerLogic.visible(it.component, hidden) }
}

internal fun MainActivity.resolveFavSlots(): List<Pair<String, String>> {
    val byComponent = visibleApps().associateBy { it.component }
    fun find(vararg words: String): AppEntry? =
        byComponent.values.firstOrNull { e ->
            e.profileSerial == null && words.any { e.label.equals(it, true) }
        }
    val defaults: List<Pair<String, String>> = listOf(
        find("phone", "dialer")?.let { displayLabel(it) to it.component }
            ?: ("Phone" to ""),
        find("messages", "messaging", "sms")?.let { displayLabel(it) to it.component }
            ?: ("Messages" to ""),
        find("camera")?.let { displayLabel(it) to it.component }
            ?: ("Camera" to ""),
        find("whatsapp", "contacts", "people")
            ?.let { displayLabel(it) to it.component } ?: ("Add" to ""),
        find("chrome", "browser", "files", "settings")?.let { displayLabel(it) to it.component }
            ?: ("Add" to "")
    )
    return prefs.homeFavSlots.mapIndexed { i, stored ->
        when {
            stored == AppPicker.VELVET -> "Velvet" to AppPicker.VELVET
            stored.isNotEmpty() && byComponent.containsKey(stored) ->
                displayLabel(byComponent.getValue(stored)) to stored
            else -> defaults[i]
        }
    }
}

internal fun MainActivity.buildFavDock(): LinearLayout {
    val dock = Ui.row(this).apply {
        background = Ui.glass(this@buildFavDock, 28f, 0x22)
        setPadding(Ui.dp(this@buildFavDock, 10f), Ui.dp(this@buildFavDock, 10f),
            Ui.dp(this@buildFavDock, 10f), Ui.dp(this@buildFavDock, 8f))
    }
    fillFavDock(dock)
    return dock
}

internal fun MainActivity.fillFavDock(dock: LinearLayout) {
    dock.removeAllViews()
    val byComponent = visibleApps().associateBy { it.component }
    val iconDp = if (prefs.homeLayout == 3) 56f else 50f
    resolveFavSlots().forEachIndexed { slot, (label, component) ->
        val cell = Ui.column(this).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            contentDescription = "$label. Long-press to change this favourite."
            setOnClickListener { launchFav(component, label) }
            setOnLongClickListener {
                if (premium && prefs.haptics)
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                pickFavSlot(slot)
                true
            }
        }
        Ui.pressable(cell, premium)
        val icon = ImageView(this)
        val px = Ui.dp(this, iconDp)
        icon.layoutParams = LinearLayout.LayoutParams(px, px)
            .apply { gravity = Gravity.CENTER_HORIZONTAL }
        val entry = byComponent[component]
        if (entry != null) bindIcon(icon, entry, px)
        else icon.setImageBitmap(IconStyler.placeholder(label, px, iconAccentEff()))
        cell.addView(icon)
        if (prefs.favLabels) {
            cell.addView(styledLabel(label, small = true).apply {
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = Ui.dp(this@fillFavDock, 4f) }
            })
        }
        dock.addView(cell)
    }
}

internal fun MainActivity.refreshFavDock() {
    favDock?.let { fillFavDock(it) }
}

/**
 * The single Velvet Browser entry point. Velvet is Pro only:
 * Free users get the Pro upsell instead, from every entry point
 * (favourite dock, clean menu, dock button, gestures, search
 * action, Google-search and Train fallbacks).
 */
internal fun MainActivity.openVelvet(url: String? = null) {
    if (ProGate.velvetAllowed(prefs.isPro())) {
        val intent = Intent(this, VelvetActivity::class.java)
        if (url != null) intent.putExtra("url", url)
        startActivity(intent)
    } else {
        Ui.openPro(this,
            "Velvet Browser is part of Sahaj Pro — 100 themes, " +
            "112 wallpapers and 100 icon styles included.")
    }
}

internal fun MainActivity.launchFav(component: String, label: String) {
    when {
        component == AppPicker.VELVET -> openVelvet()
        component.isEmpty() ->
            Toast.makeText(this,
                "Long-press to choose an app for this spot",
                Toast.LENGTH_SHORT).show()
        else -> {
            val entry = visibleApps().firstOrNull { it.component == component }
            if (entry != null) launchApp(entry)
            else Toast.makeText(this, "$label is not installed",
                Toast.LENGTH_SHORT).show()
        }
    }
}

internal fun MainActivity.pickFavSlot(slot: Int) {
    if (allApps.isEmpty()) {
        Toast.makeText(this, "Apps are still loading…", Toast.LENGTH_SHORT).show()
        return
    }
    AppPicker.show(this, visibleApps(), "Favourite ${slot + 1} of 5",
        velvetLabel = if (prefs.isPro()) "Velvet Browser" else "Velvet Browser · PRO",
        labelOf = { displayLabel(it) }) { picked ->
        if (picked == AppPicker.VELVET && !prefs.isPro()) {
            openVelvet() // shows the Pro upsell; slot is not changed
            return@show
        }
        prefs.homeFavSlots = Customise.withFavSlot(prefs.homeFavSlots, slot, picked)
        refreshFavDock()
        Toast.makeText(this, "Favourite ${slot + 1} updated", Toast.LENGTH_SHORT).show()
    }
}

/** Label with the user's label customisation applied. */
// ---------- v0.5: live weather scene ----------

internal fun MainActivity.currentWeatherScene(): WeatherSceneLogic.Scene {
    WeatherSceneLogic.previewScene(prefs.weatherPreview)?.let { return it }
    val code = if (prefs.weatherEnabled && prefs.weatherCacheCity == prefs.weatherCity) prefs.weatherCacheCode else -1
    if (code < 0) {
        // No live weather yet: scene from time of day.
        val hour = java.util.Calendar.getInstance()
            .get(java.util.Calendar.HOUR_OF_DAY)
        return if (hour in 6..18) WeatherSceneLogic.Scene.CLEAR_DAY
            else WeatherSceneLogic.Scene.CLEAR_NIGHT
    }
    return WeatherSceneLogic.sceneFor(
        code, prefs.weatherCacheIsDay, prefs.weatherCacheWind.toDouble())
}

internal fun MainActivity.updateWeatherScene() {
    val sceneView = weatherScene ?: return
    sceneView.intensity = prefs.weatherEffects
    sceneView.animated = premium
    sceneView.accentColor = accent
    sceneView.scene = currentWeatherScene()
    if (cleanEnabled() && !drawerOpen) sceneView.start() else sceneView.stop()
}

internal fun MainActivity.showCleanMenu() {
    showGlassMenu("Sahaj Home", listOf(
        "Add widget" to { addWidget() },
        "Clock style: ${Customise.clockStyleName(prefs.clockStyle)} (tap for next)" to {
            prefs.clockStyle = ProGate.nextClockStyle(prefs.clockStyle, prefs.isPro())
            applyPreferenceChanges()
        },
        (if (prefs.isPro())
            "Home layout: ${Customise.HOME_LAYOUT_NAMES[prefs.homeLayout]} (tap for next)"
         else "Home layout: Classic Clean · PRO layouts") to {
            if (prefs.isPro()) {
                prefs.homeLayout = (prefs.homeLayout + 1) % Customise.HOME_LAYOUT_NAMES.size
                applyPreferenceChanges()
            } else {
                Ui.openPro(this,
                    "Home layout presets beyond Classic Clean are part of " +
                    "Sahaj Pro — 100 themes, 112 wallpapers, 100 icon styles " +
                    "and Velvet Browser.")
            }
        },
        "Wallpaper & Themes" to {
            startActivity(Intent(this, ThemesActivity::class.java)) },
        (if (prefs.isPro()) "Velvet Browser" else "Velvet Browser · PRO") to {
            openVelvet() },
        "Pro" to { startActivity(Intent(this, ProActivity::class.java)) },
        "Settings" to {
            startActivity(Intent(this, SettingsActivity::class.java)) },
        "Classic home (apps on home)" to {
            prefs.cleanHome = false
            drawerOpen = true
            applyPreferenceChanges()
        }
    ))
}

/**
 * Weather: cached dikhao, 30 min se purana ho tabhi fetch (home visible
 * par hi). Koi polling/background service nahi — battery rule.
 */
internal fun MainActivity.maybeRefreshWeather() {
    if (!prefs.weatherEnabled || !cleanEnabled() || drawerOpen) return
    val wv = weatherView ?: return
    val city = prefs.weatherCity.ifBlank { "Noida" }
    val fresh = prefs.weatherCacheText.isNotEmpty() &&
        prefs.weatherCacheCity.equals(city, ignoreCase = true) &&
        System.currentTimeMillis() - prefs.weatherCacheAt < 30 * 60 * 1000L
    if (prefs.weatherCacheText.isNotEmpty() &&
        prefs.weatherCacheCity.equals(city, ignoreCase = true)) {
        wv.text = prefs.weatherCacheText
    }
    if (fresh || weatherFetching) return
    weatherFetching = true
    Thread {
        val now = Weather.fetch(city)
        runOnUiThread {
            weatherFetching = false
            if (isDestroyed || isFinishing || !prefs.weatherEnabled || prefs.weatherCity != city)
                return@runOnUiThread
            if (now != null) {
                var text = Weather.format(now, prefs.weatherFahrenheit)
                if (!now.isDay && now.code <= 1) {
                    val phase = WeatherSceneLogic.moonPhase(
                        System.currentTimeMillis())
                    text += " · " + WeatherSceneLogic.moonPhaseName(phase)
                }
                prefs.weatherCacheText = text
                prefs.weatherCacheCity = city
                prefs.weatherCacheAt = System.currentTimeMillis()
                prefs.weatherCacheCode = now.code
                prefs.weatherCacheIsDay = now.isDay
                prefs.weatherCacheWind = now.windKmh.toFloat()
                weatherView?.text = text
                if (hasWindowFocus()) updateWeatherScene()
            } else if (prefs.weatherCacheText.isEmpty() || prefs.weatherCacheCity != city) {
                weatherView?.text = "☁ Weather offline · $city (tap to change city)"
            }
            // Fail + purana cache hai: purana hi dikhta rahega.
        }
    }.start()
}
