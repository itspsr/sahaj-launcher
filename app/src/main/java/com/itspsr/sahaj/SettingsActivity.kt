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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        premium = prefs.isPremium()
        buildUi()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Ui.background(prefs))
            isVerticalScrollBarEnabled = false
        }
        val col = Ui.column(this).apply {
            setPadding(Ui.dp(this@SettingsActivity, 24f), Ui.dp(this@SettingsActivity, 48f),
                Ui.dp(this@SettingsActivity, 24f), Ui.dp(this@SettingsActivity, 32f))
        }
        col.addView(Ui.label(this, "Sahaj", prefs.accent))
        col.addView(Ui.spacer(this, 8))
        col.addView(Ui.title(this, "Settings"))
        col.addView(Ui.spacer(this, 24))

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
        col.addView(Ui.spacer(this, 28))

        // Clean Home + clock
        col.addView(Ui.label(this, "Clean Home & Clock", prefs.accent))
        col.addView(Ui.spacer(this, 8))
        col.addView(Ui.body(this,
            "No apps on the home screen — just a premium wallpaper, clock, " +
            "date, weather, widgets and a Google search bar. Swipe up for apps. " +
            "Long-press home for the menu (add widgets there). " +
            "Long-press the clock to cycle clock styles. " +
            "Parents/Senior Mode uses the classic big-icon home instead.",
            dim = true))
        col.addView(Ui.spacer(this, 12))
        col.addView(switchRow("Clean Home (no apps on home)", prefs.cleanHome) {
            prefs.cleanHome = it; buildUi()
        })
        col.addView(Ui.spacer(this, 10))
        col.addView(Ui.body(this, "Clock style", dim = true))
        col.addView(Ui.spacer(this, 8))
        col.addView(chipRows(Customise.CLOCK_STYLE_NAMES, prefs.clockStyle, 3) {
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
        col.addView(Ui.body(this, "Date format", dim = true))
        col.addView(Ui.spacer(this, 8))
        col.addView(chipRows(Customise.DATE_FORMAT_NAMES, prefs.dateFormat, 2) {
            prefs.dateFormat = it; buildUi()
        })
        col.addView(Ui.spacer(this, 12))
        col.addView(Ui.body(this, "Google search bar style", dim = true))
        col.addView(Ui.spacer(this, 8))
        col.addView(segmented(Customise.SEARCH_BAR_STYLES, prefs.searchBarStyle) {
            prefs.searchBarStyle = it
            prefs.searchBarOn = it != 3
            buildUi()
        })
        col.addView(switchRow("Built-in info card (battery / storage / safety tip)",
            prefs.builtInCards) { prefs.builtInCards = it })
        col.addView(switchRow("Hide hints (swipe hint + battery line)",
            prefs.hideHints) { prefs.hideHints = it })
        col.addView(Ui.spacer(this, 16))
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
        col.addView(Ui.spacer(this, 28))

        // Icons & wallpaper
        col.addView(Ui.label(this, "Icons & Wallpaper", prefs.accent))
        col.addView(Ui.spacer(this, 12))
        col.addView(switchRow("Match icons to wallpaper (auto icon theme)",
            prefs.autoIconTheme) {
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
        col.addView(segmented(Customise.RESOLUTION_NAMES, prefs.wallpaperRes) {
            prefs.wallpaperRes = it; buildUi()
        })
        col.addView(Ui.spacer(this, 12))
        col.addView(Ui.body(this, "Accent colour", dim = true))
        col.addView(Ui.spacer(this, 10))
        col.addView(accentSwatches())
        col.addView(switchRow("Accent from wallpaper (dynamic)", prefs.dynamicAccent) {
            prefs.dynamicAccent = it
        })
        col.addView(Ui.spacer(this, 28))

        // Home screen / drawer
        col.addView(Ui.label(this, "Home Screen & Drawer", prefs.accent))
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
        col.addView(switchRow("Haptics (vibration feedback)", prefs.haptics) { prefs.haptics = it })
        col.addView(Ui.spacer(this, 16))
        col.addView(sliderRow("Font scale %", prefs.fontScalePct, 80, 130) {
            prefs.fontScalePct = it
        })
        col.addView(sliderRow("Icon size", prefs.iconSizeDp, 34, 58) { prefs.iconSizeDp = it }
        )
        col.addView(sliderRow("Label size", prefs.labelSizeSp, 13, 20) { prefs.labelSizeSp = it })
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

        // Gestures
        col.addView(Ui.label(this, "Gestures", prefs.accent))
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
            listOf("velvet", "search", "none").indexOf(prefs.doubleTapAction).coerceAtLeast(0)
        ) {
            prefs.doubleTapAction = listOf("velvet", "search", "none")[it]
            buildUi()
        })
        col.addView(Ui.spacer(this, 12))
        col.addView(Ui.body(this, "Swipe left on home", dim = true))
        col.addView(Ui.spacer(this, 8))
        col.addView(segmented(Customise.GESTURE_ACTION_NAMES,
            Customise.GESTURE_ACTIONS.indexOf(prefs.swipeLeftAction).coerceAtLeast(0)) {
            prefs.swipeLeftAction = Customise.GESTURE_ACTIONS[it]; buildUi()
        })
        col.addView(Ui.spacer(this, 12))
        col.addView(Ui.body(this, "Swipe right on home", dim = true))
        col.addView(Ui.spacer(this, 8))
        col.addView(segmented(Customise.GESTURE_ACTION_NAMES,
            Customise.GESTURE_ACTIONS.indexOf(prefs.swipeRightAction).coerceAtLeast(0)) {
            prefs.swipeRightAction = Customise.GESTURE_ACTIONS[it]; buildUi()
        })
        col.addView(Ui.spacer(this, 28))

        col.addView(Ui.label(this, "Apps", prefs.accent))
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
        col.addView(Ui.spacer(this, 28))

        col.addView(Ui.label(this, "Privacy", prefs.accent))
        col.addView(Ui.spacer(this, 8))
        col.addView(Ui.body(this,
            "Sahaj is local-only. No account, no analytics, no ads, no " +
            "background services. Internet is used only for the Velvet " +
            "Browser and Clean Home weather — where only the city name you " +
            "typed is sent to Open-Meteo (no location permission, " +
            "30-minute cache). Widgets are provided by your other apps and " +
            "follow their own privacy policies. Everything else stays on " +
            "your phone.",
            dim = true))
        col.addView(Ui.spacer(this, 28))

        col.addView(Ui.label(this, "About", prefs.accent))
        col.addView(Ui.spacer(this, 8))
        col.addView(Ui.body(this,
            "Sahaj Launcher v0.4.0\nSimple phone. A calm home screen.\n" +
            "Clean Home: flip clock + 5 more clock styles, weather, widgets, " +
            "Google search — apps on swipe up.\n" +
            "100 themes · 100 AMOLED wallpapers (2K/4K/8K) · 100 icon styles · " +
            "auto icon theme · Velvet Browser built in.",
            dim = true))

        scroll.addView(col)
        setContentView(scroll)
        if (premium) Ui.entrance(col, true)
    }

    /** Chips in rows of [perRow], for longer option lists. */
    private fun chipRows(
        items: List<String>, selected: Int, perRow: Int, onPick: (Int) -> Unit
    ): View {
        val col = Ui.column(this)
        var i = 0
        while (i < items.size) {
            val chunk = items.subList(i, minOf(i + perRow, items.size))
            val base = i
            col.addView(segmented(chunk, selected - base) { onPick(base + it) })
            i += perRow
            if (i < items.size) col.addView(Ui.spacer(this, 8))
        }
        return col
    }

    private fun accentSwatches(): View {
        val row = Ui.row(this)
        for ((name, color) in Data100.accents) {
            val swatch = View(this).apply {
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(color)
                    if (prefs.accent == color && !prefs.dynamicAccent) {
                        setStroke(Ui.dp(this@SettingsActivity, 2f), android.graphics.Color.WHITE)
                    }
                }
                layoutParams = LinearLayout.LayoutParams(
                    Ui.dp(this@SettingsActivity, 34f), Ui.dp(this@SettingsActivity, 34f)
                ).apply { marginEnd = Ui.dp(this@SettingsActivity, 12f) }
                contentDescription = name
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

    private fun segmented(items: List<String>, selected: Int, onPick: (Int) -> Unit): View {
        val row = Ui.row(this)
        items.forEachIndexed { i, name ->
            val chip = TextView(this).apply {
                text = name.uppercase()
                textSize = 12f
                letterSpacing = 0.12f
                gravity = Gravity.CENTER
                setTextColor(if (i == selected) prefs.accent else Ui.TEXT_DIM)
                background = Ui.glass(this@SettingsActivity, 14f, if (i == selected) 0x33 else 0x14)
                setPadding(Ui.dp(this@SettingsActivity, 12f), Ui.dp(this@SettingsActivity, 12f),
                    Ui.dp(this@SettingsActivity, 12f), Ui.dp(this@SettingsActivity, 12f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { if (i > 0) marginStart = Ui.dp(this@SettingsActivity, 8f) }
                setOnClickListener { onPick(i) }
            }
            row.addView(chip)
        }
        return row
    }

    private fun switchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit): View {
        val row = Ui.row(this).apply {
            setPadding(0, Ui.dp(this@SettingsActivity, 10f), 0, Ui.dp(this@SettingsActivity, 10f))
        }
        row.addView(Ui.body(this, title).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(Switch(this).apply {
            isChecked = checked
            setOnCheckedChangeListener { _, v -> onChange(v) }
        })
        return row
    }

    private fun sliderRow(
        title: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit
    ): View {
        val col = Ui.column(this)
        val label = Ui.body(this, "$title — $value", dim = true)
        col.addView(label)
        col.addView(SeekBar(this).apply {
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
            background = Ui.glass(this@SettingsActivity, 16f, 0x14)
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
                            it.readBytes().toString(Charsets.UTF_8)
                        } ?: throw IllegalStateException("no stream")
                        message = if (prefs.importJson(text))
                            "Restore complete ✅ Home screen will refresh"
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
