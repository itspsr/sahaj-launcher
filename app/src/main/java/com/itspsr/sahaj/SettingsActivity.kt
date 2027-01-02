package com.itspsr.sahaj

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {

    private lateinit var prefs: Prefs
    private var premium = false
    private var apps: List<AppEntry> = emptyList()
    private var resumedOnce = false
    private var scrollView: ScrollView? = null
    private var category = ""
    private var indexY = 0

    private fun openCategory(name: String) {
        if (category.isEmpty()) indexY = scrollView?.scrollY ?: 0
        category = name
        pendingY = if (name.isEmpty()) indexY else 0
        buildUi()
    }

    override fun onBackPressed() {
        if (category.isEmpty()) super.onBackPressed() else openCategory("")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("category", category)
        outState.putInt("indexY", indexY)
        outState.putInt("scrollY", scrollView?.scrollY ?: 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        prefs.enforceProGate()
        premium = prefs.isPremium()
        category = savedInstanceState?.getString("category") ?: ""
        indexY = savedInstanceState?.getInt("indexY") ?: 0
        pendingY = savedInstanceState?.getInt("scrollY")
        buildUi()
        // For the favourite-slot pickers.
        Thread {
            val loaded = AppRepository.load(this)
            runOnUiThread { apps = loaded; buildUi() }
        }.start()
    }

    override fun onResume() {
        super.onResume()
        if (!resumedOnce) { resumedOnce = true; return }
        // Plan may have changed on the Pro screen.
        prefs.enforceProGate()
        buildUi()
    }

    private fun upsell(message: String) = Ui.openPro(this, message)

    private fun favSlotLabel(slot: Int): String {
        val stored = prefs.homeFavSlots.getOrElse(slot) { "" }
        val name = when {
            stored == AppPicker.VELVET ->
                "Velvet Browser"
            !DrawerLogic.visible(stored, prefs.hidden) -> "Hidden"
            stored.isEmpty() -> listOf("Phone", "Messages", "Velvet Browser", "Camera").getOrNull(slot) ?: "Automatic"
            else -> apps.firstOrNull { it.component == stored }?.label
                ?: stored.substringBefore("/")
        }
        return "${Customise.slotName(slot)}   ·   $name"
    }

    private var pendingY: Int? = null
    private fun buildUi() {
        val first = scrollView == null
        val keepY = pendingY ?: scrollView?.scrollY ?: 0
        pendingY = keepY
        val scroll = ScrollView(this).apply {
            isFocusableInTouchMode = true
            descendantFocusability = ViewGroup.FOCUS_BEFORE_DESCENDANTS
            requestFocus()
            setBackgroundColor(Ui.background(prefs))
            isVerticalScrollBarEnabled = false
        }
        scrollView = scroll
        val col = Ui.column(this).apply {
            setPadding(Ui.dp(this@SettingsActivity, Ui.PAGE_PAD), Ui.dp(this@SettingsActivity, Ui.PAGE_TOP),
                Ui.dp(this@SettingsActivity, Ui.PAGE_PAD), Ui.dp(this@SettingsActivity, 32f))
        }
        col.addView(Ui.logoHeader(this, prefs, "Sahaj"))
        col.addView(Ui.spacer(this, 8))
        col.addView(Ui.title(this, category.ifEmpty { "Settings" }))
        if (category.isNotEmpty()) col.addView(actionRow("‹   All settings") { openCategory("") })
        col.addView(Ui.spacer(this, 14))
        when (category) {
            "Home layout" -> {
                col.addView(switchRow("Full screen on Home",prefs.fullScreen) { prefs.fullScreen = it })
                col.addView(switchRow("Show Home action buttons",prefs.homeActions) { prefs.homeActions = it })
                col.addView(Ui.body(this,"Hold empty space for Settings and Panel. Swipe up for apps. Swipe from an edge for system bars.",dim = true))
                col.addView(switchRow("Horizon icons for automatic apps",prefs.artIcons) { prefs.artIcons = it })
                col.addView(actionRow("Use Phone · Messages · Velvet · Camera") {
                    prefs.homeFavSlots = List(4) { "" } + prefs.homeFavSlots.drop(4)
                    prefs.homeFavOn = true
                    prefs.secondRow = false
                    buildUi()
                })
                col.addView(switchRow("Show bottom dock", prefs.homeFavOn) {
                    prefs.homeFavOn = it; buildUi()
                })
                if (prefs.homeFavOn) {
                    col.addView(switchRow("Show upper row", prefs.secondRow) {
                        prefs.secondRow = it; buildUi()
                    })
                    val config = resources.configuration
                    val size = Customise.homeIconSize(config.screenWidthDp, config.screenHeightDp, prefs.homeIconDp)
                    col.addView(sliderRow("Home icon size (dp)", size.coerceAtLeast(40), 40, 88) { prefs.homeIconDp = it })
                    col.addView(sliderRow("Space below dock (dp)", prefs.bottomGap, 0, 72) { prefs.bottomGap = it })
                    col.addView(actionRow("Reset size and spacing to automatic") {
                        prefs.homeIconDp = 0; prefs.bottomGap = 18; buildUi()
                    })
                    col.addView(Ui.body(this, "Tap a position to choose its app. Positions run from left to right. Icons shrink to fit narrow screens.", dim = true))
                }
                if (prefs.homeFavOn) {
                    for (slot in 0 until Customise.HOME_FAV_SLOTS) {
                        if (!prefs.secondRow && slot >= 4) break
                        col.addView(actionRow(favSlotLabel(slot)) {
                            if (apps.isEmpty()) {
                                Toast.makeText(this, "Apps are still loading…",
                                    Toast.LENGTH_SHORT).show()
                            } else {
                                AppPicker.show(this, apps.filter { DrawerLogic.visible(it.component, prefs.hidden) }, Customise.slotName(slot),
                                    velvetLabel = "Velvet Browser",
                                    labelOf = { it.label + if (it.profileSerial != null) " · Work" else "" }) { picked ->
                                    prefs.homeFavSlots =
                                        Customise.withFavSlot(prefs.homeFavSlots, slot, picked)
                                    buildUi()
                                }
                            }
                        })
                    }
                }
                col.addView(Ui.spacer(this, 20))

            }
            "Labels" -> {
                col.addView(switchRow("Dock labels", prefs.dockLabels) { prefs.dockLabels = it })
                col.addView(sliderRow("Home label size (sp)", prefs.homeTextSp, 11, 20) { prefs.homeTextSp = it })
                col.addView(switchRow("Upper row labels", prefs.favLabels) {
                    prefs.favLabels = it; buildUi()
                })
                col.addView(switchRow("App labels in drawer", prefs.drawerLabels) {
                    prefs.drawerLabels = it; buildUi()
                })
                col.addView(sliderRow("Drawer label size (sp)", prefs.labelSizeSp, 11, 20) {
                    prefs.labelSizeSp = it
                })
                col.addView(Ui.body(this, "Label colour", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(Customise.LABEL_COLOR_NAMES, prefs.labelColorMode) {
                    prefs.labelColorMode = it; buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Label style", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(Customise.LABEL_STYLE_NAMES, prefs.labelStyle) {
                    prefs.labelStyle = it; buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Label lines", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(listOf("1 line", "2 lines"),
                    (prefs.labelMaxLines - 1).coerceIn(0, 1)) {
                    prefs.labelMaxLines = it + 1; buildUi()
                })
                col.addView(Ui.spacer(this, Ui.SECTION_GAP))

            }
            "Themes & icons" -> {
                col.addView(actionRow("Browse themes, wallpapers and icons") {
                    startActivity(Intent(this, ThemesActivity::class.java))
                })
                col.addView(Ui.body(this, "112 themes · 124 wallpapers · 100 icon styles", dim = true))
                col.addView(switchRow("Glass surfaces", prefs.frostOn) { prefs.frostOn = it })
                col.addView(switchRow("Orbit scene overrides wallpaper", prefs.orbitOn) { prefs.orbitOn = it })
                col.addView(Ui.spacer(this, 12))
                col.addView(switchRow("Match icons to wallpaper (auto icon theme)",
                    prefs.autoIconTheme && prefs.isPro(),
                    locked = !prefs.isPro(),
                    onLocked = {
                        upsell("Auto icon-theme matching is part of Sahaj Pro — " +
                            "additional clock and customisation options.")
                    }) {
                    prefs.autoIconTheme = it
                    IconStyler.clearCache()
                    buildUi()
                })
                col.addView(Ui.body(this,
                    "On: every app icon follows the wallpaper/theme colours and " +
                    "changes when you change wallpaper. Off: use the manual shape " +
                    "and treatment from Themes → Icons.",
                    dim = true))
                col.addView(Ui.spacer(this, 12))
                col.addView(switchRow("AMOLED wallpaper variant (pure black)",
                    prefs.wallpaperAmoled) { prefs.wallpaperAmoled = it })
                col.addView(Ui.spacer(this, 10))
                col.addView(Ui.body(this,
                    "Wallpaper resolution when applying (your phone may downscale " +
                    "2K/4K/8K to its screen):", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(Customise.RESOLUTION_NAMES, prefs.wallpaperRes,
                    locked = { !ProGate.resolutionAllowed(prefs.isPro(), it) },
                    onLocked = {
                        upsell("2K / 4K / 8K wallpaper rendering is part of Sahaj Pro — " +
                            "additional clock and customisation options.")
                    }) {
                    prefs.wallpaperRes = it; buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Accent colour", dim = true))
                col.addView(Ui.spacer(this, 10))
                col.addView(accentSwatches())
                col.addView(switchRow("Accent from wallpaper (dynamic)", prefs.dynamicAccent) {
                    prefs.dynamicAccent = it
                })
                col.addView(Ui.spacer(this, Ui.SECTION_GAP))

            }
            "Motion & effects" -> {
                col.addView(Ui.body(this, "Drawer animation", dim = true))
                col.addView(segmented(Studio.motions, prefs.drawerMotion) {
                    prefs.drawerMotion = it
                    buildUi()
                })
                // Experience mode
                col.addView(Ui.label(this, "Experience", prefs.accent))
                col.addView(Ui.spacer(this, 8))
                col.addView(Ui.body(this,
                    "Premium: glass surfaces, fluid animations, haptics. " +
                    "Lite: animations off, lowest battery use. " +
                    "Auto: Premium on 90Hz+ or 6GB+ RAM phones, Lite otherwise. " +
                    "Currently running: ${if (premium) "Premium" else "Lite"}.",
                    dim = true))
                col.addView(Ui.spacer(this, 12))
                col.addView(segmented(listOf("Auto", "Premium", "Lite"), prefs.experienceMode) {
                    prefs.experienceMode = it
                    premium = prefs.isPremium()
                    buildUi()
                })
                col.addView(Ui.spacer(this, Ui.SECTION_GAP))

            }
            "Clock & search" -> {
                col.addView(Ui.spacer(this, 8))
                col.addView(Ui.body(this,
                    "A calm home screen — premium wallpaper, clock, date, live " +
                    "weather, widgets, up to eight favourites and a clean search bar. " +
                    "Swipe up for all apps. " +
                    "Long-press home for the menu (add widgets there). " +
                    "Long-press the clock to cycle clock styles. " +
                    "Parents/Senior Mode uses the classic big-icon home instead.",
                    dim = true))
                col.addView(Ui.spacer(this, 12))
                col.addView(switchRow("Clean Home with bottom dock", prefs.cleanHome) {
                    prefs.cleanHome = it; buildUi()
                })
                col.addView(Ui.spacer(this, 10))
                col.addView(Ui.body(this, "Clock style", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(chipRows(Customise.CLOCK_STYLE_NAMES, prefs.clockStyle, 3,
                    locked = { !ProGate.clockAllowed(prefs.isPro(), it) },
                    onLocked = {
                        upsell("This clock style is part of Sahaj Pro — Free includes " +
                            "Flip Classic and Thin Minimal; Pro has all 10 clock styles, " +
                            "additional clock and customisation options.")
                    }) {
                    prefs.clockStyle = it; buildUi()
                })
                col.addView(Ui.spacer(this, 8))
                col.addView(sliderRow("Clock size %", prefs.clockSizePct, 70, 130) {
                    prefs.clockSizePct = it
                })
                col.addView(Ui.body(this, "Clock position", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(listOf("Top", "Center"), prefs.clockPosition) {
                    prefs.clockPosition = it; buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Clock colour", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(listOf("Auto", "White", "Accent"), prefs.clockColorMode) {
                    prefs.clockColorMode = it; buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Home layout preset", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(chipRows(Customise.HOME_LAYOUT_NAMES, prefs.homeLayout, 2,
                    locked = { !ProGate.homeLayoutAllowed(prefs.isPro(), it) },
                    onLocked = {
                        upsell("Home layout presets beyond Classic Clean are part of " +
                            "Sahaj Pro — additional clock and customisation options." +
                            "and advanced controls.")
                    }) {
                    prefs.homeLayout = it; buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(switchRow("Greeting label under the date", prefs.greetingOn) {
                    prefs.greetingOn = it; buildUi()
                })
                if (prefs.greetingOn) {
                    val greetingInput = android.widget.EditText(this).apply {
                        setText(prefs.greetingText)
                        hint = "Your name or a quote — e.g. Good morning, Pratik"
                        textSize = 15f
                        setTextColor(Ui.TEXT)
                        setHintTextColor(Ui.TEXT_DIM)
                        background = Ui.glass(this@SettingsActivity, 16f)
                        setPadding(Ui.dp(this@SettingsActivity, 18f), Ui.dp(this@SettingsActivity, 13f),
                            Ui.dp(this@SettingsActivity, 18f), Ui.dp(this@SettingsActivity, 13f))
                        isSingleLine = true
                    }
                    col.addView(greetingInput)
                    col.addView(Ui.spacer(this, 10))
                    col.addView(actionRow("Save greeting") {
                        prefs.greetingText = greetingInput.text.toString()
                        Toast.makeText(this, "Greeting saved ✅", Toast.LENGTH_SHORT).show()
                        buildUi()
                    })
                }
                col.addView(Ui.body(this, "Date format", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(chipRows(Customise.DATE_FORMAT_NAMES, prefs.dateFormat, 2) {
                    prefs.dateFormat = it; buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Search bar style", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(chipRows(Customise.SEARCH_BAR_STYLES, prefs.searchBarStyle, 3,
                    locked = { !ProGate.searchBarStyleAllowed(prefs.isPro(), it) },
                    onLocked = {
                        upsell("Floating Glass and Minimal Line search bars are part of " +
                            "Sahaj Pro — additional clock and customisation options." +
                            "and advanced controls.")
                    }) {
                    prefs.searchBarStyle = it
                    prefs.searchBarOn = it != Customise.SEARCH_HIDDEN
                    buildUi()
                })
                col.addView(switchRow("Built-in info card (battery / storage / safety tip)",
                    prefs.builtInCards) { prefs.builtInCards = it })
                col.addView(switchRow("Hide hints (swipe hint + battery line)",
                    prefs.hideHints) { prefs.hideHints = it })
                col.addView(Ui.spacer(this, 16))
            }
            "Weather" -> {
                col.addView(Ui.body(this,
                    "Weather city (no location permission needed — only this name " +
                    "is sent to Open-Meteo, cached for 30 minutes):", dim = true))
                col.addView(Ui.spacer(this, 8))
                val cityInput = android.widget.EditText(this).apply {
                    setText(prefs.weatherCity)
                    hint = "City — e.g. Noida, Patna, Delhi"
                    textSize = 15f
                    setTextColor(Ui.TEXT)
                    setHintTextColor(Ui.TEXT_DIM)
                    background = Ui.glass(this@SettingsActivity, 16f)
                    setPadding(Ui.dp(this@SettingsActivity, 18f), Ui.dp(this@SettingsActivity, 13f),
                        Ui.dp(this@SettingsActivity, 18f), Ui.dp(this@SettingsActivity, 13f))
                    isSingleLine = true
                }
                col.addView(cityInput)
                col.addView(Ui.spacer(this, 10))
                col.addView(actionRow("Save city") {
                    val city = cityInput.text.toString().trim()
                    if (city.isEmpty()) {
                        Toast.makeText(this, "Type a city name", Toast.LENGTH_SHORT).show()
                    } else {
                        prefs.weatherCity = city
                        prefs.weatherCacheAt = 0L // fetch the new city right away
                        Toast.makeText(this, "Weather city: $city ✅", Toast.LENGTH_SHORT).show()
                    }
                })
                col.addView(Ui.body(this, "Weather unit", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(listOf("°C", "°F"), if (prefs.weatherFahrenheit) 1 else 0) {
                    prefs.weatherFahrenheit = it == 1
                    prefs.weatherCacheAt = 0L
                    prefs.weatherCacheText = ""
                    buildUi()
                })
                col.addView(Ui.spacer(this, 16))
                col.addView(Ui.label(this, "Live Weather Scene", prefs.accent))
                col.addView(Ui.spacer(this, 8))
                col.addView(Ui.body(this,
                    "The sky around your clock follows the weather: clouds drift " +
                    "when cloudy, rain falls when rainy, a sun glows when sunny, " +
                    "wind streaks when windy, and on a clear night you get stars " +
                    "and the real moon phase. Animates only while home is visible; " +
                    "Lite mode keeps it still.",
                    dim = true))
                col.addView(Ui.spacer(this, 10))
                col.addView(Ui.body(this, "Weather effects", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(Customise.WEATHER_EFFECT_NAMES, prefs.weatherEffects) {
                    prefs.weatherEffects = it; buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Preview weather scene", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(chipRows(WeatherSceneLogic.PREVIEW_NAMES, prefs.weatherPreview, 4) {
                    prefs.weatherPreview = it; buildUi()
                })
                col.addView(Ui.spacer(this, Ui.SECTION_GAP))

            }
            "Drawer & display" -> {
                col.addView(Ui.spacer(this, 12))
                col.addView(segmented(listOf("List", "Grid"), if (prefs.gridMode) 1 else 0) {
                    prefs.gridMode = it == 1
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Drawer columns (grid)", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(listOf("3", "4", "5"),
                    (prefs.drawerColumns - 3).coerceIn(0, 2)) {
                    prefs.drawerColumns = it + 3; buildUi()
                })
                col.addView(Ui.spacer(this, 16))
                col.addView(switchRow("AMOLED true black", prefs.amoled) { prefs.amoled = it; buildUi() })
                col.addView(switchRow("Parents / Senior Mode — big icons, simple labels",
                    prefs.seniorMode) { prefs.seniorMode = it; buildUi() })
                col.addView(switchRow("Alphabet rail on the left", prefs.railOnLeft) { prefs.railOnLeft = it })
                col.addView(Ui.body(this, "Haptic feedback", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(listOf("Off", "Subtle", "On"), prefs.hapticLevel) {
                    prefs.hapticLevel = it
                    Haptics.perform(scrollView ?: col, prefs, Haptics.Kind.TOGGLE)
                    buildUi()
                })
                col.addView(Ui.spacer(this, 16))
                col.addView(sliderRow("Font scale %", prefs.fontScalePct, 80, 130) {
                    prefs.fontScalePct = it
                })
                col.addView(sliderRow("Drawer icon size (dp)", prefs.iconSizeDp, 34, 58) { prefs.iconSizeDp = it }
                )
                col.addView(sliderRow("Wallpaper dim (easier to read)",
                    if (prefs.wallpaperDim >= 0) prefs.wallpaperDim else 150, 0, 220) {
                    prefs.wallpaperDim = it
                })
                col.addView(sliderRow("Drawer dim", prefs.drawerDim, 0, 180) {
                    prefs.drawerDim = it
                })
                col.addView(sliderRow("Usage Breaker — reminder after this many opens a day",
                    prefs.breakerThreshold, 3, 30) { prefs.breakerThreshold = it })
                col.addView(Ui.spacer(this, 20))

            }
            "Gestures" -> {
                col.addView(Ui.spacer(this, 8))
                col.addView(Ui.body(this,
                    "Clean Home: swipe up = apps · swipe down = notifications · " +
                    "long-press = menu · long-press clock = next clock style.",
                    dim = true))
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Double-tap", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(
                    listOf("Velvet", "Search", "Off"),
                    listOf("velvet", "search", "none").indexOf(prefs.doubleTapAction).coerceAtLeast(0),
                ) {
                    prefs.doubleTapAction = listOf("velvet", "search", "none")[it]
                    buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Swipe left on home", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(Customise.GESTURE_ACTION_NAMES,
                    Customise.GESTURE_ACTIONS.indexOf(prefs.swipeLeftAction).coerceAtLeast(0),
                    locked = { !ProGate.swipeActionAllowed(
                        prefs.isPro(), Customise.GESTURE_ACTIONS[it]) },
                    onLocked = {
                        upsell("Swipe left actions are part of Sahaj Pro — " +
                            "additional clock and customisation options.")
                    }) {
                    prefs.swipeLeftAction = Customise.GESTURE_ACTIONS[it]; buildUi()
                })
                col.addView(Ui.spacer(this, 12))
                col.addView(Ui.body(this, "Swipe right on home", dim = true))
                col.addView(Ui.spacer(this, 8))
                col.addView(segmented(Customise.GESTURE_ACTION_NAMES,
                    Customise.GESTURE_ACTIONS.indexOf(prefs.swipeRightAction).coerceAtLeast(0),
                    locked = { !ProGate.swipeActionAllowed(
                        prefs.isPro(), Customise.GESTURE_ACTIONS[it]) },
                    onLocked = {
                        upsell("Swipe right actions are part of Sahaj Pro — " +
                            "additional clock and customisation options.")
                    }) {
                    prefs.swipeRightAction = Customise.GESTURE_ACTIONS[it]; buildUi()
                })
                col.addView(Ui.spacer(this, Ui.SECTION_GAP))

            }
            "Apps & backup" -> {
                col.addView(Ui.spacer(this, 12))
                col.addView(actionRow("Bring back hidden apps (${prefs.hidden.size} hidden)") {
                    if (prefs.hidden.isEmpty()) {
                        Toast.makeText(this, "No apps are hidden", Toast.LENGTH_SHORT).show()
                    } else {
                        prefs.hidden = emptySet()
                        Toast.makeText(this, "All apps are back", Toast.LENGTH_SHORT).show()
                        buildUi()
                    }
                })
                col.addView(actionRow("Set Sahaj as default home app") { requestDefaultHome() })
                col.addView(actionRow("Export backup (settings + favourites + folders)") {
                    exportBackup()
                })
                col.addView(actionRow("Restore backup") { importBackup() })
                col.addView(Ui.spacer(this, Ui.SECTION_GAP))

            }
            "Privacy & about" -> {
                col.addView(Ui.label(this, "Privacy", prefs.accent))
                col.addView(Ui.spacer(this, 8))
                col.addView(Ui.body(this,
                    "Only the Inbox edition’s optional panel reads current notifications locally while open. No history is kept. " +
                    "Android controls notification access. Weather uses Open-Meteo with a city name and city coordinates. " +
                    "Velvet visits websites you open. Widgets follow their providers’ policies.",
                    dim = true))
                col.addView(Ui.spacer(this, Ui.SECTION_GAP))

                col.addView(Ui.label(this, "About", prefs.accent))
                col.addView(Ui.spacer(this, 8))
                col.addView(Ui.body(this,
                    "Sahaj Launcher v${packageManager.getPackageInfo(packageName,0).versionName}\nSimple phone. A calm home screen.\n" +
                    "Free artwork includes 112 themes, 124 wallpapers and 100 icon styles.",
                    dim = true))
                col.addView(Ui.label(this, "Sahaj Pro", prefs.accent))
                col.addView(Ui.spacer(this, 12))
                col.addView(actionRow(
                    if (prefs.isPro()) "Free vs Pro features — Pro is ON ★"
                    else "Free vs Pro features — you are on Free") {
                    startActivity(Intent(this, ProActivity::class.java))
                })
                col.addView(Ui.spacer(this, 20))
            }
            else -> {
                col.addView(actionRow("Home layout") { openCategory("Home layout") })
                col.addView(actionRow("Labels") { openCategory("Labels") })
                col.addView(actionRow("Themes & icons") { openCategory("Themes & icons") })
                col.addView(actionRow("Motion & effects") { openCategory("Motion & effects") })
                col.addView(actionRow("Clock & search") { openCategory("Clock & search") })
                col.addView(actionRow("Weather") { openCategory("Weather") })
                col.addView(actionRow("Drawer & display") { openCategory("Drawer & display") })
                col.addView(actionRow("Gestures") { openCategory("Gestures") })
                col.addView(actionRow("Apps & backup") { openCategory("Apps & backup") })
                col.addView(actionRow("Privacy & about") { openCategory("Privacy & about") })
                col.addView(actionRow("Panel") {
                    startActivity(Intent(this, PanelActivity::class.java))
                })
            }
        }
        scroll.addView(col)
        setContentView(scroll)
        scroll.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
            override fun onLayoutChange(v: View, l: Int,t: Int,r: Int,b: Int,
                                        ol: Int,ot: Int,oright: Int,ob: Int) {
                scroll.removeOnLayoutChangeListener(this)
                if (scrollView === scroll) {
                    scroll.scrollTo(0,keepY)
                    pendingY = null
                }
            }
        })
        if (first && premium) Ui.entrance(col, true)
    }

    /** Chips in rows of [perRow], for longer option lists.
     *  [locked] items show a PRO label and call [onLocked] instead. */
    private fun chipRows(
        items: List<String>, selected: Int, perRow: Int,
        locked: (Int) -> Boolean = { false },
        onLocked: (Int) -> Unit = {},
        onPick: (Int) -> Unit
    ): View {
        val col = Ui.column(this)
        var i = 0
        while (i < items.size) {
            val chunk = items.subList(i, minOf(i + perRow, items.size))
            val base = i
            col.addView(segmented(chunk, selected - base,
                locked = { locked(base + it) },
                onLocked = { onLocked(base + it) }) { onPick(base + it) })
            i += perRow
            if (i < items.size) col.addView(Ui.spacer(this, 8))
        }
        return col
    }

    private fun accentSwatches(): View {
        val row = Ui.row(this)
        for ((name, color) in Data100.accents) {
            val dot = View(this).apply {
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(color)
                    if (prefs.accent == color && !prefs.dynamicAccent) {
                        setStroke(Ui.dp(this@SettingsActivity, 2f), android.graphics.Color.WHITE)
                    }
                }
                layoutParams = android.widget.FrameLayout.LayoutParams(
                    Ui.dp(this@SettingsActivity, 34f), Ui.dp(this@SettingsActivity, 34f),
                    Gravity.CENTER)
            }
            val swatch = android.widget.FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    Ui.dp(this@SettingsActivity, Ui.TOUCH_MIN),
                    Ui.dp(this@SettingsActivity, Ui.TOUCH_MIN))
                contentDescription = name
                addView(dot)
                setOnClickListener {
                    prefs.accent = color
                    prefs.dynamicAccent = false
                    IconStyler.clearCache()
                    buildUi()
                }
                Ui.pressable(this, premium)
            }
            row.addView(swatch)
        }
        return row
    }

    private fun segmented(
        items: List<String>, selected: Int,
        locked: (Int) -> Boolean = { false },
        onLocked: (Int) -> Unit = {},
        onPick: (Int) -> Unit
    ): View {
        val row = Ui.row(this)
        items.forEachIndexed { i, name ->
            val isLocked = locked(i)
            val chip = TextView(this).apply {
                text = if (isLocked) "${name.uppercase()} · PRO" else name.uppercase()
                textSize = when {
                    isLocked -> 10.5f
                    items.size >= 5 -> 11f
                    else -> 12f
                }
                letterSpacing = 0.08f
                gravity = Gravity.CENTER
                maxLines = 2
                minimumHeight = Ui.dp(this@SettingsActivity, Ui.TOUCH_MIN)
                setTextColor(if (i == selected && !isLocked) prefs.accent else Ui.TEXT_DIM)
                background = Ui.glass(this@SettingsActivity, Ui.RADIUS_CHIP,
                    if (i == selected && !isLocked) 0x33 else 0x14)
                setPadding(Ui.dp(this@SettingsActivity, 8f), Ui.dp(this@SettingsActivity, 12f),
                    Ui.dp(this@SettingsActivity, 8f), Ui.dp(this@SettingsActivity, 12f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { if (i > 0) marginStart = Ui.dp(this@SettingsActivity, 8f) }
                setOnClickListener { if (isLocked) onLocked(i) else onPick(i) }
            }
            row.addView(chip)
        }
        return row
    }

    private fun switchRow(
        title: String, checked: Boolean,
        locked: Boolean = false,
        onLocked: () -> Unit = {},
        onChange: (Boolean) -> Unit
    ): View {
        val row = Ui.row(this).apply {
            setPadding(0, Ui.dp(this@SettingsActivity, 10f), 0, Ui.dp(this@SettingsActivity, 10f))
            minimumHeight = Ui.dp(this@SettingsActivity, 56f)
        }
        row.addView(Ui.body(this, title).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (locked) {
            row.addView(Ui.proBadge(this, prefs.accent).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = Ui.dp(this@SettingsActivity, 10f) }
            })
        }
        var resetting = false
        row.addView(Switch(this).apply {
            contentDescription = title
            minimumHeight = Ui.dp(this@SettingsActivity, Ui.TOUCH_MIN)
            minimumWidth = Ui.dp(this@SettingsActivity, Ui.TOUCH_MIN)
            isChecked = checked && !locked
            setOnCheckedChangeListener { sw, v ->
                if (resetting) return@setOnCheckedChangeListener
                if (locked && v) {
                    resetting = true
                    (sw as Switch).isChecked = false
                    resetting = false
                    onLocked()
                } else {
                    Haptics.perform(sw, prefs, Haptics.Kind.TOGGLE)
                    onChange(v)
                }
            }
        })
        return row
    }

    private fun sliderRow(
        title: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit
    ): View {
        val col = Ui.column(this).apply {
            setPadding(0, Ui.dp(this@SettingsActivity, 6f), 0, Ui.dp(this@SettingsActivity, 6f))
        }
        val label = Ui.body(this, "$title — $value", dim = true)
        col.addView(label)
        col.addView(SeekBar(this).apply {
            minimumHeight = Ui.dp(this@SettingsActivity, Ui.TOUCH_MIN)
            this.max = max - min
            progress = value - min
            progressTintList = android.content.res.ColorStateList.valueOf(prefs.accent)
            thumbTintList = android.content.res.ColorStateList.valueOf(prefs.accent)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = min + p
                    label.text = "$title — $v"
                    if (fromUser) onChange(v)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })
        return col
    }

    private fun actionRow(title: String, action: () -> Unit): View =
        TextView(this).apply {
            text = title
            textSize = 15f
            setTextColor(Ui.TEXT)
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = Ui.dp(this@SettingsActivity, 56f)
            background = Ui.glass(this@SettingsActivity, Ui.RADIUS_ROW, 0x14)
            setPadding(Ui.dp(this@SettingsActivity, 18f), Ui.dp(this@SettingsActivity, 15f),
                Ui.dp(this@SettingsActivity, 18f), Ui.dp(this@SettingsActivity, 15f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = Ui.dp(this@SettingsActivity, 10f) }
            setOnClickListener { action() }
            Ui.pressable(this, premium)
        }


    // ---------- backup / restore via Storage Access Framework ----------

    private fun exportBackup() {
        try {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(Intent.EXTRA_TITLE, "sahaj-backup.json")
            }
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 71)
        } catch (_: Exception) {
            Toast.makeText(this, "Could not create the backup file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun importBackup() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 72)
        } catch (_: Exception) {
            Toast.makeText(this, "Could not open the file", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("SAF result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        Thread {
            var message = "Done"
            try {
                when (requestCode) {
                    71 -> {
                        contentResolver.openOutputStream(uri)?.use {
                            it.write(prefs.exportJson().toByteArray(Charsets.UTF_8))
                        } ?: throw IllegalStateException("no stream")
                        message = "Backup saved ✅"
                    }
                    72 -> {
                        val text = contentResolver.openInputStream(uri)?.use {
                            BackupSchema.read(it)
                        } ?: throw IllegalStateException("no stream")
                        message = if (prefs.importJson(text))
                            "Settings restored. Re-add system widgets on a new phone."
                        else "That does not look like a Sahaj backup file"
                    }
                }
            } catch (_: Exception) {
                message = "Something went wrong, please try again"
            }
            runOnUiThread {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                buildUi()
            }
        }.start()
    }

    private fun requestDefaultHome() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val rm = getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !rm.isRoleHeld(RoleManager.ROLE_HOME)
                ) {
                    @Suppress("DEPRECATION")
                    startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), 41)
                    return
                }
            }
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: Exception) {
            try { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } catch (_: Exception) { }
        }
    }
}
