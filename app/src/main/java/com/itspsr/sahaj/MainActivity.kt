package com.itspsr.sahaj

import android.app.Activity
import android.app.WallpaperManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sahaj home screen.
 *
 * Battery contract:
 *  - No services, no polling, no wakelocks, no analytics.
 *  - Clock updates from ACTION_TIME_TICK, registered only while visible.
 *  - Battery % read from the sticky intent on resume/tick — never polled.
 *  - App list loaded once on a background thread, cached; refreshed only
 *    when Android reports a package change (LauncherApps.Callback).
 *  - Premium effects are one-shot 150–250ms animations; nothing loops,
 *    no sensor listeners, no per-frame blur. 120Hz is never capped.
 */
class MainActivity : Activity() {

    internal lateinit var prefs: Prefs
    internal var premium = false
    internal var accent = Data100.DEFAULT_ACCENT

    internal lateinit var root: FrameLayout
    internal lateinit var clockView: TextView
    internal lateinit var dateView: TextView
    internal lateinit var batteryView: TextView
    internal lateinit var banner: TextView
    internal lateinit var searchBox: EditText
    internal lateinit var listView: ListView
    internal lateinit var gridView: GridView
    internal lateinit var rail: LinearLayout
    internal lateinit var bubble: TextView
    internal lateinit var emptyResults: TextView
    internal lateinit var adapter: BaseAdapter
    internal var focusChips: LinearLayout? = null
    // v0.3 Clean Home
    internal var drawerView: View? = null
    internal var cleanView: FrameLayout? = null
    internal var cleanClock: ClockView? = null
    internal var cleanBattery: TextView? = null
    // v0.4 widgets
    internal lateinit var widgetHost: AppWidgetHost
    internal lateinit var widgetManager: AppWidgetManager
    internal var pendingWidgetId = -1
    internal var cleanDate: TextView? = null
    internal var weatherView: TextView? = null
    internal var cleanBanner: TextView? = null
    internal var drawerOpen = false
    private lateinit var applied: Map<String, *>
    internal var renderedWallpaper: Pair<String, android.graphics.Bitmap>? = null
    internal val labels = mutableMapOf<String, SearchAliases.Label>()
    internal var weatherFetching = false
    // v0.5: live weather scene + favourite dock
    internal var weatherScene: WeatherSceneView? = null
    internal var favDock: LinearLayout? = null
    internal var infoCard: TextView? = null
    internal var cardIndex = 0

    internal var allApps: List<AppEntry> = emptyList()
    internal var query: String = ""
    private var firstShow = true
    internal val handler = Handler(Looper.getMainLooper())

    internal var rows: List<Row> = emptyList()

    private val tickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateClock()
            updateBattery()
        }
    }

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = refreshApps()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refreshApps()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = refreshApps()
        override fun onPackagesAvailable(p: Array<out String>?, u: UserHandle?, r: Boolean) = refreshApps()
        override fun onPackagesUnavailable(p: Array<out String>?, u: UserHandle?, r: Boolean) = refreshApps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fitContent()
        prefs = Prefs(this)
        prefs.enforceProGate()
        widgetHost = AppWidgetHost(this, WIDGET_HOST_ID)
        widgetManager = AppWidgetManager.getInstance(this)
        premium = prefs.isPremium()
        accent = effectiveAccent()

        // Let the system wallpaper show through a soft scrim.
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        drawerOpen = !cleanEnabled() || savedInstanceState?.getBoolean("drawer") == true
        pendingWidgetId = savedInstanceState?.getInt("widget", -1) ?: -1
        query = savedInstanceState?.getString("query").orEmpty().trim()
        installRoot()
        if (savedInstanceState != null && drawerOpen) {
            searchBox.setText(savedInstanceState.getString("query").orEmpty())
            searchBox.setSelection(savedInstanceState.getInt("cursor").coerceIn(0, searchBox.length()))
            if (savedInstanceState.getBoolean("focus")) searchBox.requestFocus()
            restorePosition = savedInstanceState.getInt("row") to savedInstanceState.getInt("offset")
        }
        handleBack({ fraction ->
            if (fraction == 0f || backAction() == HomeBack.CLOSE) {
                drawerView?.translationY = root.height * 0.13f * fraction
            }
        }, ::navigateBack)

        try {
            (getSystemService(LAUNCHER_APPS_SERVICE) as LauncherApps)
                .registerCallback(packageCallback, handler)
        } catch (_: Exception) { }

        loadAppsAsync()
    }

    override fun onStart() {
        super.onStart()
        try { widgetHost.startListening() } catch (_: Exception) { }
    }

    override fun onStop() {
        try { widgetHost.stopListening() } catch (_: Exception) { }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        prefs.enforceProGate()
        applyPreferenceChanges()
        updateClock()
        updateBattery()
        updateBanner()
        maybeRefreshWeather()
        updateWeatherScene()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
        }
        registerReceiver(tickReceiver, filter)
    }

    override fun onPause() {
        weatherScene?.stop()
        super.onPause()
        try { unregisterReceiver(tickReceiver) } catch (_: Exception) { }
    }

    override fun onDestroy() {
        try {
            (getSystemService(LAUNCHER_APPS_SERVICE) as LauncherApps)
                .unregisterCallback(packageCallback)
        } catch (_: Exception) { }
        handler.removeCallbacksAndMessages(null)
        appLoader.shutdownNow()
        iconExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home button pressed: back to Clean Home, close the drawer.
        resetSearch()
        if (cleanEnabled() && drawerOpen) closeDrawer()
    }

    private var restorePosition: Pair<Int, Int>? = null

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("drawer", drawerOpen)
        outState.putInt("widget", pendingWidgetId)
        outState.putString("query", searchBox.text.toString())
        outState.putInt("cursor", searchBox.selectionStart)
        outState.putBoolean("focus", searchBox.hasFocus())
        val view = if (prefs.gridMode) gridView else listView
        outState.putInt("row", view.firstVisiblePosition)
        outState.putInt("offset", view.getChildAt(0)?.top ?: 0)
    }

    private fun backAction() = WindowPolicy.back(query.isNotEmpty() || searchBox.hasFocus(),
        cleanEnabled(), drawerOpen)

    @Deprecated("Fallback through Android 12")
    override fun onBackPressed() = navigateBack()

    private fun navigateBack() {
        when (backAction()) {
            HomeBack.CLEAR -> resetSearch()
            HomeBack.CLOSE -> closeDrawer()
            HomeBack.STAY -> Unit
        }
    }

    /** Clean Home on (default) and Senior Mode off (senior = classic). */
    internal fun cleanEnabled(): Boolean = prefs.cleanHome && !prefs.seniorMode

    internal fun applyPreferenceChanges() {
        val next = prefs.snapshot()
        val nextPremium = prefs.isPremium()
        val nextAccent = effectiveAccent()
        val changes = UiChanges(applied, next, nextPremium != premium || nextAccent != accent)
        applied = next
        premium = nextPremium
        accent = nextAccent
        if (changes.drawer) {
            val restoreFocus = searchBox.hasFocus()
            drawerView?.let { root.removeView(it) }
            buildDrawer()
            if (restoreFocus) searchBox.requestFocus()
        } else if (changes.focus) {
            focusChips?.let { row ->
                for (i in 0 until row.childCount) {
                    val selected = SmartLogic.FOCUS_MODES[i].id == prefs.focusMode
                    val chip = row.getChildAt(i) as TextView
                    chip.setTextColor(if (selected) accent else Ui.TEXT_DIM)
                    chip.background = Ui.glass(this, 14f, if (selected) 0x38 else 0x12)
                }
            }
        }
        if (changes.home) replaceHome() else if (changes.dock) refreshFavDock()
        if (changes.drawer || changes.home) {
            applyScrim()
            applyDrawerVisibility()
            attachGestures()
            updateClock()
            updateBanner()
            updateBattery()
            updateWeatherScene()
        }
        if (changes.rows) rebuildRows()
    }

    private fun replaceHome() {
        weatherScene?.stop()
        cleanView?.let { root.removeView(it) }
        weatherScene = null
        cleanClock = null
        cleanBattery = null
        cleanBanner = null
        cleanDate = null
        weatherView = null
        favDock = null
        cleanView = if (cleanEnabled()) buildCleanHome() else null
        cleanView?.let { root.addView(it, FrameLayout.LayoutParams(-1, -1)) }
            ?: run { drawerOpen = true }
    }

    private fun installRoot() {
        root = FrameLayout(this).apply {
            isFocusableInTouchMode = true
            requestFocus()
        }
        buildDrawer()
        replaceHome()
        applyDrawerVisibility()
        applied = prefs.snapshot()
        attachGestures()
        setContentView(root)

        if (premium && firstShow) {
            Ui.entrance(clockView, true)
            Ui.entrance(searchBox, true, 60)
            firstShow = false
        }
        updateListMode()
    }

    @Deprecated("Widget picker/bind/configure results")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_WIDGET_PICK -> {
                val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                    ?: pendingWidgetId
                if (resultCode != RESULT_OK || id < 0) { cancelPendingWidget(); return }
                pendingWidgetId = id
                val info = try { widgetManager.getAppWidgetInfo(id) } catch (_: Exception) { null }
                if (info == null) { cancelPendingWidget(); return }
                val allowed = try {
                    widgetManager.bindAppWidgetIdIfAllowed(id, info.provider)
                } catch (_: Exception) { false }
                if (allowed) {
                    finishWidgetBind(id)
                } else {
                    // System bind dialog — no BIND_APPWIDGET permission needed.
                    try {
                        val bind = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                        }
                        @Suppress("DEPRECATION")
                        startActivityForResult(bind, REQ_WIDGET_BIND)
                    } catch (_: Exception) {
                        cancelPendingWidget()
                        Toast.makeText(this, "Widget permission was not granted",
                            Toast.LENGTH_LONG).show()
                    }
                }
            }
            REQ_WIDGET_BIND -> {
                if (resultCode == RESULT_OK && pendingWidgetId >= 0) {
                    finishWidgetBind(pendingWidgetId)
                } else {
                    cancelPendingWidget()
                    Toast.makeText(this, "Widget permission was not granted",
                        Toast.LENGTH_LONG).show()
                }
            }
            REQ_WIDGET_CONFIGURE -> {
                if (resultCode == RESULT_OK && pendingWidgetId >= 0) {
                    commitWidget(pendingWidgetId)
                } else {
                    cancelPendingWidget()
                }
            }
        }
    }

    fun fontScale(): Float = prefs.fontScalePct / 100f

    internal fun styledLabel(text: String, small: Boolean = false): TextView {
        val tv = TextView(this)
        applyLabelStyle(tv, small)
        tv.text = text
        return tv
    }

    internal fun applyLabelStyle(tv: TextView, small: Boolean = false) {
        tv.setTextColor(when (prefs.labelColorMode) {
            1 -> Color.WHITE
            2 -> accent
            3 -> Color.BLACK
            else -> Ui.TEXT
        })
        tv.textSize = (if (small) 11f else prefs.labelSizeSp.toFloat()) * fontScale()
        tv.maxLines = prefs.labelMaxLines
        tv.ellipsize = android.text.TextUtils.TruncateAt.END
        tv.typeface = Typeface.create(
            if (prefs.labelStyle == 2) "sans-serif" else "sans-serif-light",
            if (prefs.labelStyle == 2) Typeface.BOLD else Typeface.NORMAL
        )
        if (prefs.labelStyle == 1) {
            tv.background = Ui.glass(this, 10f, 0x30)
            tv.setPadding(Ui.dp(this, 8f), Ui.dp(this, 2f),
                Ui.dp(this, 8f), Ui.dp(this, 2f))
        } else {
            tv.background = null
            tv.setPadding(0, 0, 0, 0)
        }
        tv.setShadowLayer(6f, 0f, 1f, Color.argb(120, 0, 0, 0))
    }

    internal fun applyScrim() {
        if (!::root.isInitialized) return
        val dim = prefs.wallpaperDim
        val alpha = if (dim >= 0) dim.coerceIn(0, 230)
            else if (prefs.amoled) 150 else 105
        root.setBackgroundColor(Color.argb(alpha, 5, 5, 8))
    }

    internal var railPositions: Map<String, Int> = emptyMap()

    private var loadRevision = 0
    private val appLoader = java.util.concurrent.Executors.newSingleThreadExecutor()

    private fun loadAppsAsync() {
        if (isDestroyed || isFinishing) return
        val revision = ++loadRevision
        appLoader.execute {
            val apps = AppRepository.load(applicationContext, force = revision > 1)
            runOnUiThread {
                if (isDestroyed || isFinishing || revision != loadRevision) return@runOnUiThread
                labels.clear()
                allApps = apps
                ensureDefaultFavourites()
                refreshFavDock()
                rebuildRows()
                restorePosition?.let { (index, offset) ->
                    val view = if (prefs.gridMode) gridView else listView
                    if (index in rows.indices) view.setSelectionFromTop(index, offset)
                    restorePosition = null
                }
                prefetchIcons()
                handler.postDelayed({ entrancePlayed = true }, 900)
            }
        }
    }

    /** Warm the icon cache for favourites/smart first, then the rest. */
    private fun prefetchIcons() {
        val iconPx = Ui.dp(this, (prefs.iconSizeDp + if (prefs.seniorMode) 14 else 0).toFloat())
        val byComponent = visibleApps().associateBy { it.component }
        val priority = (prefs.favourites.mapNotNull { byComponent[it] } +
            allApps.take(40)).distinctBy { it.component }
        for (entry in priority) {
            val treatment = iconTreatmentEff()
            val iconAccent = iconAccentEff()
            if (IconStyler.peek(entry.component, iconPx, prefs.iconShape,
                    treatment, iconAccent) != null) continue
            iconExecutor.execute {
                val drawable = AppRepository.icon(this, entry)
                if (drawable != null) {
                    IconStyler.styled(entry.component, drawable, iconPx,
                        prefs.iconShape, treatment, iconAccent, displayLabel(entry))
                } else {
                    IconStyler.placeholder(displayLabel(entry), iconPx, iconAccent)
                }
            }
        }
    }

    private fun refreshApps() {
        AppRepository.invalidate()
        loadAppsAsync()
    }

    private fun ensureDefaultFavourites() {
        if (prefs.favourites.isNotEmpty() || allApps.isEmpty()) return
        val wanted = listOf("phone", "whatsapp", "chrome", "camera", "messages", "settings")
        val picked = mutableListOf<String>()
        val personal = visibleApps().filter { it.profileSerial == null }
        for (w in wanted) {
            personal.firstOrNull {
                it.label.equals(w, true) && it.component !in picked
            }?.let { picked.add(it.component) }
        }
        if (picked.isNotEmpty()) prefs.favourites = picked.take(6)
    }

    internal fun displayLabel(entry: AppEntry): String =
        (prefs.renameFor(entry.component) ?: entry.label) +
            if (entry.profileSerial != null) " · Work" else ""

    internal fun launchApp(entry: AppEntry) {
        val cal = java.util.Calendar.getInstance()
        val dayStamp = cal.get(java.util.Calendar.YEAR) * 1000 +
            cal.get(java.util.Calendar.DAY_OF_YEAR)
        val todayCount = prefs.recordLaunch(
            entry.component, cal.get(java.util.Calendar.HOUR_OF_DAY), dayStamp
        )
        val doLaunch: () -> Unit = {
            if (!AppRepository.launch(this, entry)) {
                Toast.makeText(this, "Could not open the app", Toast.LENGTH_SHORT).show()
            } else if (searchBox.hasFocus() || query.isNotEmpty()) {
                resetSearch()
            }
        }
        if (entry.component in prefs.breakerApps &&
            SmartLogic.shouldBreak(todayCount, prefs.breakerThreshold)
        ) {
            android.app.AlertDialog.Builder(this)
                .setTitle("Pause for a second 🛑")
                .setMessage(
                    "You have opened ${displayLabel(entry)} $todayCount times today. " +
                    "Take a short break? (Based on launch count, not screen time.)"
                )
                .setPositiveButton("Open anyway") { _, _ -> doLaunch() }
                .setNegativeButton("Not now", null)
                .show()
        } else {
            doLaunch()
        }
    }

    /** Premium glass popup menu (own design, no stock AlertDialog list). */
    internal fun showGlassMenu(
        title: String,
        items: List<Pair<String, () -> Unit>>
    ) {
        val dialog = android.app.Dialog(this)
        val col = Ui.column(this).apply {
            background = Ui.glass(this@MainActivity, 24f, 0xE6)
            setPadding(Ui.dp(this@MainActivity, 22f), Ui.dp(this@MainActivity, 20f),
                Ui.dp(this@MainActivity, 22f), Ui.dp(this@MainActivity, 14f))
        }
        col.addView(Ui.title(this, title, 20f))
        col.addView(Ui.spacer(this, 10))
        for ((label, action) in items) {
            col.addView(TextView(this).apply {
                text = label
                textSize = if (prefs.seniorMode) 18f else 15.5f
                setTextColor(Ui.TEXT)
                setPadding(0, Ui.dp(this@MainActivity, 11f), 0, Ui.dp(this@MainActivity, 11f))
                setOnClickListener { dialog.dismiss(); action() }
            })
        }
        dialog.setContentView(col)
        dialog.window?.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        )
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.86).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
        if (premium) Ui.entrance(col, true)
    }

    internal fun showAppMenu(row: Row.App) {
        val entry = row.entry
        val favs = prefs.favourites.toMutableList()
        val isFav = entry.component in favs
        val items = mutableListOf<Pair<String, () -> Unit>>()
        // Android app shortcuts first (own implementation)
        for (shortcut in AppRepository.shortcuts(this, entry)) {
            val label = shortcut.shortLabel?.toString()
                ?: shortcut.longLabel?.toString() ?: "Shortcut"
            items.add("⚡ $label" to {
                if (!AppRepository.startShortcut(this, shortcut)) {
                    Toast.makeText(this, "Could not open the shortcut", Toast.LENGTH_SHORT).show()
                }
            })
        }
        items.add("Open" to { launchApp(entry) })
        items.add((if (isFav) "Remove from Favourites" else "Add to Favourites") to {
            if (isFav) favs.remove(entry.component) else favs.add(entry.component)
            prefs.favourites = favs; rebuildRows()
        })
        if (isFav) {
            items.add("Move up" to { moveFavourite(entry.component, -1) })
            items.add("Move down" to { moveFavourite(entry.component, 1) })
        }
        items.add("Add to pop-up folder" to { addToFolderDialog(entry) })
        items.add("New pop-up folder" to { createFolderDialog(entry) })
        val watched = entry.component in prefs.breakerApps
        items.add((if (watched) "Usage Breaker: turn OFF" else "Usage Breaker: turn ON") to {
            prefs.breakerApps = if (watched) prefs.breakerApps - entry.component
                else prefs.breakerApps + entry.component
            Toast.makeText(this,
                if (watched) "Usage Breaker off" else
                    "Usage Breaker on — reminder after ${prefs.breakerThreshold} opens a day",
                Toast.LENGTH_LONG).show()
        })
        items.add("Rename" to { showRenameDialog(entry, prefs.renameFor(entry.component) ?: entry.label) })
        items.add("Hide app" to {
            prefs.hidden = prefs.hidden + entry.component
            refreshFavDock()
            rebuildRows()
            Toast.makeText(this, "Hidden — bring it back from Settings", Toast.LENGTH_SHORT).show()
        })
        if (entry.profileSerial != null) {
            items.add("Work app info" to {
                try {
                    getSystemService(LauncherApps::class.java)
                        ?.startAppDetailsActivity(entry.componentName(), entry.user, null, null)
                } catch (_: Exception) {
                    Toast.makeText(this, "Work profile unavailable", Toast.LENGTH_SHORT).show()
                }
            })
            showGlassMenu(row.label, items)
            return
        }
        items.add("App info" to {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${entry.packageName}")))
        })
        items.add("Uninstall" to {
            startActivity(Intent(Intent.ACTION_DELETE,
                Uri.parse("package:${entry.packageName}")))
        })
        showGlassMenu(row.label, items)
    }

    private fun moveFavourite(component: String, delta: Int) {
        val favs = prefs.favourites.toMutableList()
        val i = favs.indexOf(component)
        val j = i + delta
        if (i >= 0 && j in favs.indices) {
            val tmp = favs[i]; favs[i] = favs[j]; favs[j] = tmp
            prefs.favourites = favs; rebuildRows()
        }
    }

    /**
     * Bind an app icon to an ImageView, NEVER blank:
     * cached styled icon -> letter avatar instantly -> real icon swaps in.
     */
    /**
     * Auto icon theme: when ON, every app icon follows the current
     * wallpaper/theme — accent extracted from the wallpaper palette and
     * a recognisable treatment (glass on dark, duotone on light) applied
     * to all icons. Changing wallpaper/theme changes all icons; the
     * cache key includes treatment+accent so stale icons never show.
     * OFF = the manual shape/treatment from Themes.
     */
    private fun iconTreatmentEff(): Int {
        // Auto matching is Pro; a locked manual treatment never renders
        // (enforceProGate already resets it — this is belt and braces).
        if (!prefs.isPro()) {
            return if (ProGate.iconStyleFree(prefs.iconShape, prefs.iconTreatment))
                prefs.iconTreatment else 0
        }
        if (!prefs.autoIconTheme) return prefs.iconTreatment
        val def = Data100.wallpaperById(prefs.wallpaperId)
        return Customise.autoIconTreatment(def.topColor, def.bottomColor)
    }

    internal fun iconAccentEff(): Int {
        if (!prefs.autoIconTheme || !prefs.isPro()) return accent
        val def = Data100.wallpaperById(prefs.wallpaperId)
        return Customise.extractAccent(def.topColor, def.bottomColor, def.glowColor)
    }

    internal fun bindIcon(image: ImageView, entry: AppEntry, iconPx: Int) {
        val label = displayLabel(entry)
        image.tag = entry.component
        val treatment = iconTreatmentEff()
        val iconAccent = iconAccentEff()
        val cachedBmp = IconStyler.peek(
            entry.component, iconPx, prefs.iconShape, treatment, iconAccent
        )
        if (cachedBmp != null) {
            image.setImageBitmap(cachedBmp)
            return
        }
        image.setImageBitmap(IconStyler.placeholder(label, iconPx, iconAccent))
        iconExecutor.execute {
            val drawable = AppRepository.icon(this, entry)
            val bmp = if (drawable != null) {
                IconStyler.styled(entry.component, drawable, iconPx,
                    prefs.iconShape, treatment, iconAccent, label)
            } else {
                IconStyler.placeholder(label, iconPx, iconAccent)
            }
            runOnUiThread {
                if (image.tag == entry.component) image.setImageBitmap(bmp)
            }
        }
    }

    private fun showRenameDialog(entry: AppEntry, current: String) {
        val input = EditText(this).apply {
            setText(current)
            setSelection(text.length)
            hint = "New name (empty = original)"
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Rename")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                prefs.setRename(entry.component, input.text.toString())
                refreshFavDock()
                rebuildRows()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ---------- header / default-home ----------

    internal fun updateClock() {
        if (!::clockView.isInitialized) return
        val now = Date()
        val is24 = android.text.format.DateFormat.is24HourFormat(this)
        val time = SimpleDateFormat(Weather.clockPattern(is24), Locale.getDefault()).format(now)
        clockView.text = time
        dateView.text = SimpleDateFormat("EEEE · d MMM", Locale.ENGLISH).format(now)
        cleanClock?.setTime(java.util.Calendar.getInstance(), is24)
        cleanDate?.text = SimpleDateFormat(
            Customise.datePattern(prefs.dateFormat), Locale.ENGLISH).format(now)
    }

    internal fun updateBattery() {
        if (!::batteryView.isInitialized) return
        try {
            val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            if (level >= 0) batteryView.text = "Battery ${level * 100 / scale}%"
            cleanBattery?.text = batteryView.text
        } catch (_: Exception) { }
    }

    private fun isDefaultHome(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = packageManager.resolveActivity(intent, 0)
            resolved?.activityInfo?.packageName == packageName
        } catch (_: Exception) { false }
    }

    internal fun updateBanner() {
        if (!::banner.isInitialized) return
        val vis = if (isDefaultHome()) View.GONE else View.VISIBLE
        banner.visibility = vis
        cleanBanner?.visibility = vis
    }

    internal fun requestDefaultHome() {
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

    private fun effectiveAccent(): Int {
        if (!prefs.dynamicAccent || Build.VERSION.SDK_INT < 27) return prefs.accent
        return try {
            val colors = WallpaperManager.getInstance(this)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            val primary = colors?.primaryColor?.toArgb() ?: return prefs.accent
            // Only adopt wallpaper colour if it reads well on charcoal.
            val lum = (0.299 * Color.red(primary) + 0.587 * Color.green(primary) +
                0.114 * Color.blue(primary)) / 255.0
            if (lum in 0.35..0.92) primary else prefs.accent
        } catch (_: Exception) {
            prefs.accent
        }
    }

    internal var entrancePlayed = false
    private val iconExecutor = java.util.concurrent.Executors.newFixedThreadPool(3)

    companion object {
        private const val WIDGET_HOST_ID = 1024
        internal const val REQ_WIDGET_PICK = 501
        private const val REQ_WIDGET_BIND = 502
        internal const val REQ_WIDGET_CONFIGURE = 503
    }

}
