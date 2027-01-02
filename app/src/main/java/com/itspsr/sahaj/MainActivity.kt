package com.itspsr.sahaj

import android.app.Activity
import android.app.WallpaperManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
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
import android.text.Editable
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.AbsListView
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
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

    private lateinit var prefs: Prefs
    private var premium = false
    private var accent = Data100.DEFAULT_ACCENT

    private lateinit var root: FrameLayout
    private lateinit var clockView: TextView
    private lateinit var dateView: TextView
    private lateinit var batteryView: TextView
    private lateinit var banner: TextView
    private lateinit var searchBox: EditText
    private lateinit var listView: ListView
    private lateinit var gridView: GridView
    private lateinit var rail: LinearLayout
    private lateinit var bubble: TextView
    private lateinit var emptyResults: TextView
    private lateinit var adapter: AppAdapter
    private var focusChips: LinearLayout? = null
    // v0.3 Clean Home
    private var drawerView: View? = null
    private var cleanView: FrameLayout? = null
    private var cleanClock: ClockView? = null
    private var orbit: OrbitView? = null
    private var deck: WidgetDeck? = null
    private var foregroundHome = false
    private var cleanBattery: TextView? = null
    // v0.4 widgets
    private lateinit var widgetHost: AppWidgetHost
    private lateinit var widgetManager: AppWidgetManager
    private var pendingWidgetId = -1
    private var cleanDate: TextView? = null
    private var weatherView: TextView? = null
    private var cleanBanner: TextView? = null
    private var drawerOpen = false
    private var builtSignature = ""
    private var builtClean = false
    private var weatherFetching = false
    // v0.5: live weather scene + favourite dock
    private var weatherScene: WeatherSceneView? = null
    private var upperApps: LinearLayout? = null
    private var favDock: LinearLayout? = null
    private var infoCard: TextView? = null
    private var cardIndex = 0

    private var allApps: List<AppEntry> = emptyList()
    private var query: String = ""
    private var firstShow = true
    private val handler = Handler(Looper.getMainLooper())

    private sealed class Row {
        data class Header(val text: String) : Row()
        data class App(val entry: AppEntry, val label: String, val favourite: Boolean) : Row()
        data class FolderRow(val folder: Prefs.Folder) : Row()
        data class Action(val title: String, val subtitle: String, val kind: String, val payload: String) : Row()
    }

    private var rows: List<Row> = emptyList()
    private val searchRebuild = Runnable { rebuildRows() }
    // First row index per letter, rebuilt with rows (rail scrub was O(n)
    // indexOfFirst + uppercase allocation on every scrub step).
    // Icon loads already in flight, keyed component|size|style — stops
    // duplicate executor work when rows recycle during fast scroll.
    private val iconInFlight = mutableMapOf<String, MutableList<java.lang.ref.WeakReference<ImageView>>>()
    private var entranceShown = mutableSetOf<Int>()

    private val tickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateClock()
            updateBattery()
            orbit?.resumeHome(foregroundHome && !drawerOpen)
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
        prefs = Prefs(this)
        prefs.enforceProGate()
        // Daily Pro license re-validation (offline keeps Pro).
        LicenseManager.maybeRevalidate(prefs) {
            runOnUiThread {
                Toast.makeText(this,
                    "Sahaj Pro license is no longer valid — back to Free",
                    Toast.LENGTH_LONG).show()
                recreate()
            }
        }
        pendingWidgetId = savedInstanceState?.getInt("pendingWidget", -1) ?: -1
        widgetHost = AppWidgetHost(this, WIDGET_HOST_ID)
        widgetManager = AppWidgetManager.getInstance(this)
        premium = prefs.isPremium()
        accent = effectiveAccent()

        // Let the system wallpaper show through a soft scrim.
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        drawerOpen = !cleanEnabled()
        buildUi()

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
        foregroundHome = true
        prefs.enforceProGate()
        // Re-read prefs: user may have changed theme/mode in Settings.
        val newPremium = prefs.isPremium()
        val newAccent = effectiveAccent()
        if (newPremium != premium || newAccent != accent || cleanEnabled() != builtClean ||
            uiSignature() != builtSignature) {
            builtSignature = uiSignature()
            premium = newPremium
            accent = newAccent
            buildUi()
            rebuildRows()
        } else {
            applyScrim()
            rebuildRows()
        }
        updateClock()
        updateBattery()
        updateBanner()
        maybeRefreshWeather()
        updateWeatherScene()
        orbit?.resumeHome(!drawerOpen)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
        }
        registerReceiver(tickReceiver, filter)
    }

    override fun onPause() {
        foregroundHome = false
        orbit?.resumeHome(false)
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

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Home button pressed: back to Clean Home, close the drawer.
        resetSearch()
        if (cleanEnabled() && drawerOpen) closeDrawer()
    }

    @Deprecated("Home button should stay home")
    override fun onBackPressed() {
        if (query.isNotEmpty() || searchBox.hasFocus()) {
            resetSearch()
        } else if (cleanEnabled() && drawerOpen) {
            closeDrawer()
        }
        // Otherwise do nothing: this is the home screen.
    }

    /** Clean Home on (default) and Senior Mode off (senior = classic). */
    private fun cleanEnabled(): Boolean = prefs.cleanHome && !prefs.seniorMode

    /** Everything that changes the built UI; checked on resume. */
    private fun uiSignature(): String = listOf(
        prefs.fullScreen, prefs.homeActions, prefs.artIcons, prefs.orbitOn, prefs.frostOn, prefs.powerPill, prefs.stackOn,
        prefs.clockStyle, prefs.clockSizePct, prefs.clockPosition, prefs.clockColorMode,
        prefs.wallpaperId, prefs.wallpaperAmoled, prefs.wallpaperDim, prefs.searchBarStyle,
        prefs.fontScalePct, prefs.drawerColumns, prefs.drawerDim, prefs.hideHints,
        prefs.builtInCards, prefs.homeWidgets.toString(), prefs.gridMode,
        prefs.iconShape, prefs.iconTreatment, prefs.autoIconTheme, prefs.isPro(),
        prefs.seniorMode, prefs.dateFormat,
        prefs.homeIconDp, prefs.bottomGap, prefs.dockLabels, prefs.secondRow, prefs.homeTextSp,
        prefs.homeLayout, prefs.homeFavOn, prefs.homeFavSlots.toString(),
        prefs.drawerLabels, prefs.favLabels, prefs.labelColorMode,
        prefs.labelStyle, prefs.labelMaxLines, prefs.labelSizeSp,
        prefs.greetingOn, prefs.greetingText, prefs.weatherEffects,
        prefs.weatherPreview, prefs.railOnLeft, prefs.iconSizeDp, prefs.hidden
    ).joinToString("|")

    // ---------- UI construction (programmatic, no layout inflation cost) ----------

    private fun buildUi() {
        deck = null
        orbit?.resumeHome(false)
        orbit = null
        weatherScene?.stop()
        root = FrameLayout(this).apply {
            isFocusableInTouchMode = true
            requestFocus()
        }
        val column = Ui.column(this).apply {
            setPadding(Ui.dp(this@MainActivity, Ui.PAGE_PAD), Ui.dp(this@MainActivity, Ui.PAGE_TOP),
                Ui.dp(this@MainActivity, Ui.PAGE_PAD), Ui.dp(this@MainActivity, 16f))
            if (prefs.drawerDim > 0) {
                setBackgroundColor(Color.argb(prefs.drawerDim.coerceIn(0, 180), 5, 5, 8))
            }
        }
        root.addView(column, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        applyScrim()

        banner = TextView(this).apply {
            text = "Set Sahaj as your default home app  ›"
            textSize = 13f
            setTextColor(Ui.TEXT)
            gravity = Gravity.CENTER
            minimumHeight = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
            background = Ui.glass(this@MainActivity, Ui.RADIUS_ROW)
            setPadding(Ui.dp(this@MainActivity, 16f), Ui.dp(this@MainActivity, 12f),
                Ui.dp(this@MainActivity, 16f), Ui.dp(this@MainActivity, 12f))
            setOnClickListener { requestDefaultHome() }
        }
        val header = Ui.column(this)
        column.addView(header)
        header.addView(banner)
        header.addView(Ui.spacer(this, 18))

        clockView = TextView(this).apply {
            textSize = 54f
            letterSpacing = -0.015f
            setTextColor(Ui.TEXT)
            typeface = Ui.TF_LIGHT
            includeFontPadding = false
        }
        header.addView(clockView)

        val metaRow = Ui.row(this)
        val dot = View(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(accent)
            }
            layoutParams = LinearLayout.LayoutParams(Ui.dp(this@MainActivity, 7f), Ui.dp(this@MainActivity, 7f))
                .apply { marginEnd = Ui.dp(this@MainActivity, 10f) }
        }
        dateView = Ui.label(this, "", Ui.TEXT_DIM)
        batteryView = Ui.label(this, "", Ui.TEXT_DIM).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { marginStart = Ui.dp(this@MainActivity, 14f) }
        }
        metaRow.addView(dot); metaRow.addView(dateView); metaRow.addView(batteryView)
        header.addView(Ui.spacer(this, 6))
        header.addView(metaRow)
        header.addView(Ui.spacer(this, 24))

        searchBox = EditText(this).apply {
            hint = if (prefs.seniorMode) "Search apps" else "Search apps — try \"photo\" or 250*4"
            textSize = 15f
            setTextColor(Ui.TEXT)
            setHintTextColor(Ui.TEXT_DIM)
            background = Ui.glass(this@MainActivity, Ui.RADIUS_ROW)
            minimumHeight = Ui.dp(this@MainActivity, 52f)
            setPadding(Ui.dp(this@MainActivity, 18f), Ui.dp(this@MainActivity, 14f),
                Ui.dp(this@MainActivity, 18f), Ui.dp(this@MainActivity, 14f))
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            isSingleLine = true
            filters = arrayOf(android.text.InputFilter.LengthFilter(128))
            setText(query)
            setSelection(text.length)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    query = s?.toString()?.trim().orEmpty()
                    // Debounce: rebuildRows scores every app; running it
                    // per keystroke made typing feel heavy on big lists.
                    handler.removeCallbacks(searchRebuild)
                    listView.setSelection(0)
                    gridView.setSelection(0)
                    if (query.isEmpty()) rebuildRows()
                    else handler.postDelayed(searchRebuild, 55)
                }
            })
            setOnEditorActionListener { _, _, event ->
                if (event != null && event.action != android.view.KeyEvent.ACTION_DOWN)
                    return@setOnEditorActionListener true
                if (query.isNotEmpty()) when (val first = rows.firstOrNull()) {
                    is Row.App -> launchApp(first.entry)
                    is Row.Action -> runAction(first)
                    else -> Unit
                }
                true
            }
        }
        column.addView(searchBox)
        column.addView(Ui.spacer(this, 12))
        val extras = Ui.column(this)
        updateBattery()
        column.addView(extras)
        extras.addView(buildFocusChips())
        extras.addView(Ui.spacer(this, 10))
        extras.addView(buildInfoCard())
        column.addView(Ui.spacer(this, 12))

        // Content: list/grid + alphabet rail + letter bubble
        val content = FrameLayout(this)
        column.addView(content, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        adapter = AppAdapter()
        val itemClick = AdapterView.OnItemClickListener { _, _, pos, _ ->
            when (val row = rows.getOrNull(pos)) {
                is Row.App -> launchApp(row.entry)
                is Row.FolderRow -> showFolderPopup(row.folder)
                is Row.Action -> runAction(row)
                else -> {}
            }
        }
        val itemLong = AdapterView.OnItemLongClickListener { _, v, pos, _ ->
            Haptics.perform(v, prefs, Haptics.Kind.LONG_PRESS)
            when (val row = rows.getOrNull(pos)) {
                is Row.App -> { showAppMenu(row); true }
                is Row.FolderRow -> { showFolderMenu(row.folder); true }
                else -> false
            }
        }

        listView = ListView(this).apply {
            divider = null
            dividerHeight = 0
            isVerticalScrollBarEnabled = false
            cacheColorHint = Color.TRANSPARENT
            setAdapter(this@MainActivity.adapter)
            onItemClickListener = itemClick
            onItemLongClickListener = itemLong
        }
        gridView = GridView(this).apply {
            numColumns = prefs.drawerColumns.coerceIn(3, 5)
            horizontalSpacing = Ui.dp(this@MainActivity, 8f)
            verticalSpacing = Ui.dp(this@MainActivity, 18f)
            isVerticalScrollBarEnabled = false
            setAdapter(this@MainActivity.adapter)
            onItemClickListener = itemClick
            onItemLongClickListener = itemLong
        }
        content.addView(listView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        content.addView(gridView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // A shared AdapterView.emptyView can make both layouts visible on refresh.
        emptyResults = Ui.body(this,
            "No matching apps.\nTry initials or a shorter name.", dim = true).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(Ui.dp(this@MainActivity, 32f), Ui.dp(this@MainActivity, 48f),
                Ui.dp(this@MainActivity, 32f), Ui.dp(this@MainActivity, 48f))
        }
        content.addView(emptyResults)

        rail = buildRail()
        val railParams = FrameLayout.LayoutParams(
            Ui.dp(this, 36f), ViewGroup.LayoutParams.MATCH_PARENT,
            if (prefs.railOnLeft) Gravity.START else Gravity.END
        )
        content.addView(rail, railParams)

        bubble = TextView(this).apply {
            textSize = 30f
            setTextColor(Ui.TEXT)
            typeface = Ui.TF_LIGHT
            gravity = Gravity.CENTER
            background = Ui.glass(this@MainActivity, 28f, 0x40)
            visibility = View.GONE
        }
        content.addView(bubble, FrameLayout.LayoutParams(
            Ui.dp(this, 72f), Ui.dp(this, 72f), Gravity.CENTER))

        column.addView(Ui.spacer(this, 12))
        val dock = buildDock()
        column.addView(dock)
        searchBox.setOnFocusChangeListener { _, focused ->
            val show = if (focused) View.GONE else View.VISIBLE
            header.visibility = show
            extras.visibility = show
            dock.visibility = show
        }

        drawerView = column
        builtClean = cleanEnabled()
        if (builtClean) {
            cleanView = buildCleanHome()
            root.addView(cleanView, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        } else {
            cleanView = null
            drawerOpen = true
        }
        builtSignature = uiSignature()
        attachGestures()
        setContentView(root)
        applyDrawerVisibility()

        if (premium && firstShow) {
            Ui.entrance(clockView, true)
            Ui.entrance(searchBox, true, 60)
            firstShow = false
        }
        updateListMode()
    }


    // ---------- v0.3 Clean Home: wallpaper + clock/date/weather + search ----------

    private fun buildCleanHome(): FrameLayout {
        val light = !prefs.orbitOn && prefs.wallpaperId == 202 && !prefs.wallpaperAmoled
        val homeInk = if (light) 0xFF172036.toInt() else Ui.TEXT_DIM
        val frame = FrameLayout(this)
        if (prefs.orbitOn) {
            orbit = OrbitView(this,premium).also { frame.addView(it,FrameLayout.LayoutParams(-1,-1)) }
        } else {
            val def = Data100.wallpaperById(prefs.wallpaperId)
            val dm = resources.displayMetrics
            val bmp = WallpaperRenderer.render(
                def, (dm.widthPixels / 2).coerceAtLeast(360),
                (dm.heightPixels / 2).coerceAtLeast(640),
                amoledVariant = prefs.wallpaperAmoled, resources = resources)
            frame.addView(ImageView(this).apply {
                setImageBitmap(bmp)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            // Readability dim (same slider as classic home).
            val dim = prefs.wallpaperDim
            val dimAlpha = if (prefs.wallpaperId == 201) 0 else if (dim >= 0) dim.coerceIn(0, 230) / 2 else 40
            frame.addView(View(this).apply {
                setBackgroundColor(Color.argb(dimAlpha, 5, 5, 8))
            }, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        // Live weather scene around the clock (clouds/rain/sun/moon...).
        weatherScene = WeatherSceneView(this).apply {
            intensity = if (prefs.orbitOn || Studio.find(prefs.wallpaperId) != null) 0 else prefs.weatherEffects
            animated = premium // Lite mode: static scene, zero animation cost
            accentColor = accent
            scene = currentWeatherScene()
        }
        frame.addView(weatherScene, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val col = Ui.column(this).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            val edge = Ui.dp(context,20f)
            setPadding(edge,Ui.dp(context,if (resources.configuration.screenHeightDp < 720) 18f else 48f),
                edge,Ui.dp(context,prefs.bottomGap.toFloat()))
        }
        val compact = resources.configuration.screenHeightDp < 660 || resources.configuration.fontScale > 1.3f
        if (compact) {
            frame.addView(ScrollView(this).apply {
                isFillViewport = true
                addView(col)
            }, FrameLayout.LayoutParams(-1,-1))
        } else frame.addView(col, FrameLayout.LayoutParams(-1,-1))

        cleanBanner = TextView(this).apply {
            text = "Set Sahaj as your default home app  ›"
            textSize = 13f
            setTextColor(Ui.TEXT)
            gravity = Gravity.CENTER
            minimumHeight = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
            background = Ui.glass(this@MainActivity, Ui.RADIUS_ROW)
            setPadding(Ui.dp(this@MainActivity, 16f), Ui.dp(this@MainActivity, 12f),
                Ui.dp(this@MainActivity, 16f), Ui.dp(this@MainActivity, 12f))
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
            textSize = 12.5f * fontScale()
            setTextColor(homeInk)
            gravity = Gravity.CENTER
            typeface = Ui.TF_MEDIUM
            letterSpacing = 0.22f
            includeFontPadding = false
            setShadowLayer(8f, 0f, 2f, Color.argb(140, 0, 0, 0))
            // Flip Classic carries date + day under its cards — no duplicate.
            visibility = if (prefs.clockStyle == Customise.CLOCK_FLIP)
                View.GONE else View.VISIBLE
        }
        col.addView(cleanDate)
        if (prefs.greetingOn && prefs.greetingText.isNotBlank()) {
            col.addView(Ui.spacer(this, 3))
            col.addView(TextView(this).apply {
                text = prefs.greetingText
                textSize = 14f * fontScale()
                setTextColor(accent)
                gravity = Gravity.CENTER
                typeface = Typeface.create(Ui.TF_LIGHT, Typeface.ITALIC)
                setShadowLayer(8f, 0f, 2f, Color.argb(140, 0, 0, 0))
            })
        }
        col.addView(Ui.spacer(this, 4))

        // The clock — 6 styles, long-press cycles to the next style.
        val clock = ClockView(this).apply {
            style = prefs.clockStyle
            sizePct = if (prefs.homeLayout == 3)
                (prefs.clockSizePct * 0.8f).toInt() else prefs.clockSizePct
            premium = this@MainActivity.premium
            accentColor = accent
            textColor = if (light && style != Customise.CLOCK_FLIP) homeInk else when (prefs.clockColorMode) {
                1 -> Color.WHITE
                2 -> accent
                else -> Ui.TEXT
            }
            contentDescription = "Clock. Long-press to change clock style."
            setOnLongClickListener {
                prefs.clockStyle = ProGate.nextClockStyle(prefs.clockStyle, prefs.isPro())
                Toast.makeText(this@MainActivity,
                    "Clock style: ${Customise.clockStyleName(prefs.clockStyle)}",
                    Toast.LENGTH_SHORT).show()
                // In-place clock swap; buildUi() re-rendered the wallpaper.
                style = prefs.clockStyle
                cleanDate?.visibility = if (style == Customise.CLOCK_FLIP)
                    View.GONE else View.VISIBLE
                if (light) textColor = if (style == Customise.CLOCK_FLIP) Color.WHITE else homeInk
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Ui.dp(this@MainActivity, desiredHeightDp().toFloat()))
                requestLayout()
                updateClock()
                true
            }
        }
        cleanClock = clock
        col.addView(clock, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, clock.desiredHeightDp().toFloat())))
        col.addView(Ui.spacer(this, 8))

        weatherView = TextView(this).apply {
            textSize = 13.5f * fontScale()
            setTextColor(homeInk)
            gravity = Gravity.CENTER
            minimumHeight = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
            setShadowLayer(8f, 0f, 2f, Color.argb(140, 0, 0, 0))
            text = prefs.weatherCacheText.ifEmpty { "Loading weather…" }
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
        }
        col.addView(weatherView)

        if (!prefs.hideHints || prefs.powerPill) {
            col.addView(Ui.spacer(this, 5))
            cleanBattery = TextView(this).apply {
                textSize = 12f
                setTextColor(homeInk)
                gravity = Gravity.CENTER
                text = batteryView.text
                if (prefs.powerPill) {
                    setTextColor(Ui.TEXT)
                    background = Ui.frost(context,20f)
                    setPadding(Ui.dp(context,16f),Ui.dp(context,7f),Ui.dp(context,16f),Ui.dp(context,7f))
                }
            }
            col.addView(cleanBattery, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER_HORIZONTAL })
        } else {
            cleanBattery = null
        }

        // Widget area: real app widgets + optional built-in card.
        col.addView(Ui.spacer(this, 14))
        col.addView(buildWidgetArea(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, if (compact) Ui.dp(this,110f) else 0, 1f))

        if (prefs.searchBarStyle != Customise.SEARCH_HIDDEN) {
            col.addView(Ui.spacer(this, 12))
            col.addView(buildSearchBar())
            col.addView(Ui.spacer(this, 14))
        }
        upperApps = if (prefs.homeFavOn && prefs.secondRow) buildFavDock(true) else null
        upperApps?.let { col.addView(it) }
        val actions = Ui.row(this)
        fun button(label: String, action: () -> Unit) {
            actions.addView(TextView(this).apply {
                text = label.uppercase()
                gravity = Gravity.CENTER
                textSize = 11.5f
                letterSpacing = 0.14f
                typeface = Ui.TF_MEDIUM
                setTextColor(homeInk)
                setOnClickListener { action() }
                setOnLongClickListener { showCleanMenu(); true }
            }, LinearLayout.LayoutParams(0, Ui.dp(this,48f),1f))
        }
        button("All apps") { openDrawer() }
        button("Panel") { openPanel() }
        button("Settings") { startActivity(Intent(this, SettingsActivity::class.java)) }
        if (prefs.homeActions) col.addView(actions) else col.addView(Ui.spacer(this, 10))
        favDock = if (prefs.homeFavOn) buildFavDock(false) else null
        favDock?.let { col.addView(it) }
        frame.isClickable = true
        return frame
    }

    /** Scrollable widget stack under the clock (hosted app widgets). */
    private fun buildWidgetArea(): View {
        // Leave blank space below short widgets available for home gestures.
        val scroll = object : ScrollView(this) {
            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_DOWN &&
                    !canScrollVertically(1) && !canScrollVertically(-1)) return false
                return super.onTouchEvent(event)
            }
        }.apply { isVerticalScrollBarEnabled = false }
        val col = Ui.column(this)
        scroll.addView(col)
        if (prefs.stackOn) {
            deck = WidgetDeck(this,prefs).also { col.addView(it) }
        } else if (prefs.builtInCards) {
            col.addView(TextView(this).apply {
                textSize = 13.5f * fontScale()
                setTextColor(Ui.TEXT)
                background = Ui.glass(this@MainActivity, 18f, 0x16).apply { setColor(0xB3191C26.toInt()) }
                setPadding(Ui.dp(this@MainActivity, 18f), Ui.dp(this@MainActivity, 13f),
                    Ui.dp(this@MainActivity, 18f), Ui.dp(this@MainActivity, 13f))
                text = builtInCardText()
                setOnClickListener {
                    cardIndex++
                    text = builtInCardText()
                    if (cardIndex % 3 == 1) startActivity(
                        Intent(this@MainActivity, RukoActivity::class.java))
                    if (cardIndex % 3 == 2) openTrain()
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = Ui.dp(this@MainActivity, 10f) }
            })
        }
        for ((widgetId, size) in prefs.homeWidgets) {
            val info = try { widgetManager.getAppWidgetInfo(widgetId) } catch (_: Exception) { null }
            if (info == null) continue // provider gone; skipped, cleaned on next add/remove
            val hostView: AppWidgetHostView = try {
                widgetHost.createView(this, widgetId, info)
            } catch (_: Exception) {
                continue
            }
            val heightDp = when (size) { 0 -> 90; 2 -> 220; else -> 150 }
            val holder = FrameLayout(this).apply {
                background = Ui.glass(this@MainActivity, 20f, 0x10)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this@MainActivity, heightDp.toFloat())
                ).apply { bottomMargin = Ui.dp(this@MainActivity, 10f) }
                setOnLongClickListener { showWidgetMenu(widgetId); true }
            }
            holder.addView(hostView, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            deck?.append(holder, Ui.dp(this,heightDp.toFloat())) ?: col.addView(holder)
            updateWidgetSize(widgetId, heightDp)
        }
        deck?.show()
        deck?.update()
        return scroll
    }

    private fun builtInCardText(): String = when (cardIndex % 3) {
        0 -> {
            val freeGb = try {
                val stat = android.os.StatFs(android.os.Environment.getDataDirectory().path)
                stat.availableBytes / (1024.0 * 1024 * 1024)
            } catch (_: Exception) { -1.0 }
            val batt = batteryView.text.toString().ifEmpty { "Battery —" }
            val storage = if (freeGb >= 0) " · %.1f GB free".format(freeGb) else ""
            "$batt$storage   ·   tap for safety tip"
        }
        1 -> "🛡 Safety tip: anyone asking for your OTP or UPI PIN is a fraud. Tap to open Ruko Shield"
        else -> "🚆 TrainKahaHai — check train status. Tap to open"
    }

    private fun updateWidgetSize(widgetId: Int, heightDp: Int) {
        try {
            val widthDp = (resources.displayMetrics.widthPixels /
                resources.displayMetrics.density).toInt() - 56
            val options = android.os.Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
            }
            widgetManager.updateAppWidgetOptions(widgetId, options)
        } catch (_: Exception) { }
    }

    private fun showWidgetMenu(widgetId: Int) {
        showGlassMenu("Widget", listOf(
            "Size: Small" to { setWidgetSize(widgetId, 0) },
            "Size: Medium" to { setWidgetSize(widgetId, 1) },
            "Size: Large" to { setWidgetSize(widgetId, 2) },
            "Remove widget" to {
                try { widgetHost.deleteAppWidgetId(widgetId) } catch (_: Exception) { }
                prefs.homeWidgets = prefs.homeWidgets.filter { it.first != widgetId }
                buildUi(); rebuildRows(); updateClock(); updateBanner()
                Toast.makeText(this, "Widget removed", Toast.LENGTH_SHORT).show()
            }
        ))
    }

    private fun setWidgetSize(widgetId: Int, size: Int) {
        prefs.homeWidgets = prefs.homeWidgets.map {
            if (it.first == widgetId) it.first to size else it
        }
        buildUi(); rebuildRows(); updateClock(); updateBanner()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("pendingWidget", pendingWidgetId)
        super.onSaveInstanceState(outState)
    }

    private fun addWidget() {
        val choices = widgetManager.installedProviders
            .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }
            .map { info ->
                val name = runCatching { info.loadLabel(packageManager) }.getOrNull()
                    ?: info.provider.shortClassName
                val app = runCatching {
                    val source = packageManager.getApplicationInfo(info.provider.packageName, 0)
                    packageManager.getApplicationLabel(source).toString()
                }.getOrDefault("")
                val label = if (app.isBlank() || app.equals(name, ignoreCase = true)) name else "$name  ·  $app"
                label to { requestWidget(info) }
            }.sortedBy { it.first.lowercase() }
        if (choices.isEmpty()) {
            Toast.makeText(this, "No home widgets installed", Toast.LENGTH_LONG).show()
        } else showGlassMenu("Choose a widget", choices)
    }

    private fun requestWidget(info: AppWidgetProviderInfo) {
        try {
            pendingWidgetId = widgetHost.allocateAppWidgetId()
            if (widgetManager.bindAppWidgetIdIfAllowed(pendingWidgetId, info.provider)) {
                finishWidgetBind(pendingWidgetId)
            } else {
                val bind = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                }
                @Suppress("DEPRECATION")
                startActivityForResult(bind, REQ_WIDGET_BIND)
            }
        } catch (_: Exception) {
            cancelPendingWidget()
            Toast.makeText(this, "Widget unavailable. Try another widget.", Toast.LENGTH_LONG).show()
        }
    }

    private fun finishWidgetBind(widgetId: Int) {
        val info: AppWidgetProviderInfo? = try {
            widgetManager.getAppWidgetInfo(widgetId)
        } catch (_: Exception) { null }
        if (info == null) {
            try { widgetHost.deleteAppWidgetId(widgetId) } catch (_: Exception) { }
            Toast.makeText(this, "That widget could not be added", Toast.LENGTH_LONG).show()
            return
        }
        if (info.configure != null) {
            try {
                val configure = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                @Suppress("DEPRECATION")
                startActivityForResult(configure, REQ_WIDGET_CONFIGURE)
                return
            } catch (_: Exception) {
                cancelPendingWidget()
                Toast.makeText(this,"Widget setup unavailable",Toast.LENGTH_LONG).show()
                return
            }
        }
        commitWidget(widgetId)
    }

    private fun commitWidget(widgetId: Int) {
        if (prefs.homeWidgets.none { it.first == widgetId }) {
            prefs.homeWidgets = prefs.homeWidgets + (widgetId to 1)
        }
        pendingWidgetId = -1
        buildUi(); rebuildRows(); updateClock(); updateBanner()
        Toast.makeText(this, "Widget added to home", Toast.LENGTH_SHORT).show()
    }

    private fun cancelPendingWidget() {
        if (pendingWidgetId >= 0) {
            try { widgetHost.deleteAppWidgetId(pendingWidgetId) } catch (_: Exception) { }
            pendingWidgetId = -1
        }
    }

    @Deprecated("Widget picker/bind/configure results")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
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

    /**
     * Clean search pill — NO Google label/branding (v0.5): just a search
     * glyph, "Search" and a mic. Styles: White, Glass, Dark,
     * Floating Glass (raised, stronger shadow), Minimal Line
     * (transparent, hairline underline). Tap behaviour unchanged.
     */
    private fun buildSearchBar(): View {
        val style = if (prefs.frostOn) 1 else prefs.searchBarStyle
        val bar = Ui.row(this).apply {
            background = if (prefs.frostOn) Ui.frost(context,30f) else when (style) {
                1, 4 -> Ui.glass(this@MainActivity, 30f, if (style == 4) 0x3D else 0x2A)
                2 -> android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = Ui.dp(this@MainActivity, 30f).toFloat()
                    setColor(Color.argb(0xD9, 12, 12, 15))
                    setStroke(1, Ui.HAIRLINE)
                }
                5 -> android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = Ui.dp(this@MainActivity, 6f).toFloat()
                    setColor(Color.TRANSPARENT)
                    setStroke(Ui.dp(this@MainActivity, 1f), Color.argb(0x66, 255, 255, 255))
                }
                else -> android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = Ui.dp(this@MainActivity, 30f).toFloat()
                    setColor(Color.argb(0xF2, 255, 255, 255))
                }
            }
            setPadding(Ui.dp(this@MainActivity, 20f), Ui.dp(this@MainActivity, 6f),
                Ui.dp(this@MainActivity, 12f), Ui.dp(this@MainActivity, 6f))
            minimumHeight = Ui.dp(this@MainActivity, 54f)
            elevation = Ui.dp(this@MainActivity, if (style == 4) 12f else 4f).toFloat()
            if (style == 4) {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = Ui.dp(this@MainActivity, 14f)
                    marginEnd = Ui.dp(this@MainActivity, 14f)
                }
            }
            contentDescription = "Search apps. Long press for web search."
            setOnClickListener { openDrawer(); focusSearch() }
            setOnLongClickListener { openGoogleSearch(); true }
        }
        Ui.pressable(bar, premium)
        val onWhite = style == 0
        bar.addView(TextView(this).apply {
            text = "⠿"
            contentDescription = "All apps"
            minimumWidth = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
            minimumHeight = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
            gravity = Gravity.CENTER
            setOnClickListener { openDrawer() }
            textSize = 24f
            setTextColor(if (onWhite) 0xFF5F6368.toInt() else Ui.TEXT_DIM)
        })
        bar.addView(TextView(this).apply {
            text = "Search apps"
            isSingleLine = true
            ellipsize = android.text.TextUtils.TruncateAt.END
            textSize = 15.5f
            setTextColor(if (onWhite) 0xFF5F6368.toInt() else Ui.TEXT_DIM)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        bar.addView(TextView(this).apply {
            text = "Web"
            textSize = 14f
            setTextColor(if (onWhite) 0xFF5F6368.toInt() else Ui.TEXT)
            gravity = Gravity.CENTER
            minimumWidth = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
            minimumHeight = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
            setOnClickListener { openGoogleSearch() }
        })
        bar.addView(TextView(this).apply {
            text = "🎤"
            textSize = 16f
            gravity = Gravity.CENTER
            minimumWidth = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
            minimumHeight = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
            contentDescription = "Voice search"
            setOnClickListener { openVoiceSearch() }
        })
        return bar
    }

    // ---------- v0.5: 5 favourite apps dock ----------

    /**
     * Resolve the 5 home favourite slots. Stored component wins; empty
     * slot = smart default: Phone, Messages, Camera,
     * Contacts or WhatsApp, and a browser or system utility.
     * Returns (label, component) — component may be AppPicker.VELVET.
     */
    private fun visibleApps(): List<AppEntry> {
        val hidden = prefs.hidden
        return allApps.filter { DrawerLogic.visible(it.component, hidden) }
    }

    private data class HomeItem(val label: String, val key: String, val group: List<AppEntry> = emptyList())

    private fun homeItems(): List<HomeItem> {
        val byKey = visibleApps().associateBy { it.component }
        val saved = prefs.homeFavSlots
        val remaining = byKey.values.filter { it.profileSerial == null && it.component !in saved }.toMutableList()
        val defaults = listOf(
            runCatching { getSystemService(android.telecom.TelecomManager::class.java)?.defaultDialerPackage }.getOrNull(),
            runCatching { android.provider.Telephony.Sms.getDefaultSmsPackage(this) }.getOrNull(),
            null,
            Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                .resolveActivity(packageManager)?.packageName
        )
        val suggestions = listOf(
            listOf("Phone","Dialer"), listOf("Messages","Messaging","SMS"),
            emptyList<String>(), listOf("Camera"),
            listOf("Gallery","Photos","Gallery Go"), listOf("Play Store","Store","Market"),
            listOf("Contacts","People"), listOf("Files","Documents","Settings")
        )
        val items = saved.mapIndexed { slot, key ->
            val app = byKey[key]
            when {
                key == AppPicker.VELVET || (slot == 2 && key.isEmpty()) -> HomeItem("Velvet Browser",AppPicker.VELVET)
                app != null -> HomeItem(displayLabel(app),key)
                key.isNotBlank() -> HomeItem("Add","")
                else -> {
                    val prefix = when(slot) { 6 -> "com.google."; 7 -> "com.microsoft."; else -> null }
                    val group = if (prefix == null) emptyList() else remaining.filter { it.packageName.startsWith(prefix) }
                    if (group.size >= 2) {
                        remaining.removeAll(group.toSet())
                        HomeItem(if (slot == 6) "Google" else "Microsoft","",group)
                    } else {
                        val match = remaining.firstOrNull { it.packageName == defaults.getOrNull(slot) }
                            ?: suggestions[slot].firstNotNullOfOrNull { word ->
                            remaining.firstOrNull { it.label.equals(word,true) }
                        }
                        if (match != null) {
                            remaining.remove(match)
                            HomeItem(displayLabel(match),match.component)
                        } else if (slot < 4) HomeItem("Choose " + suggestions[slot].first(), "")
                        else null
                    }
                }
            }
        }
        return items.map { item ->
            item ?: remaining.removeFirstOrNull()?.let { HomeItem(displayLabel(it),it.component) }
                ?: HomeItem("Add","")
        }
    }

    private fun buildFavDock(upper: Boolean) = Ui.row(this).also { row ->
        if (!upper && prefs.frostOn) row.background = Ui.frost(this,28f)
        fillFavDock(row,upper,homeItems())
    }

    private fun fillFavDock(dock: LinearLayout, upper: Boolean, items: List<HomeItem>) {
        dock.removeAllViews()
        val byComponent = visibleApps().associateBy { it.component }
        val config = resources.configuration
        val iconDp = Customise.homeIconSize(config.screenWidthDp,config.screenHeightDp,prefs.homeIconDp)
        val px = Ui.dp(this,iconDp.toFloat())
        val saved = prefs.homeFavSlots
        for (slot in if (upper) 4..7 else 0..3) {
            val (label, component, group) = items[slot]
            val cell = Ui.column(this).apply {
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT,1f)
                minimumHeight = Ui.dp(context,Ui.TOUCH_MIN)
                setPadding(0, Ui.dp(context,6f), 0, Ui.dp(context,4f))
                contentDescription = "$label. ${if (upper) "Home" else "Dock"} ${slot%4+1}. Long-press to change."
                setOnClickListener {
                    when {
                        group.isNotEmpty() -> showFolderPopup(Prefs.Folder(label,group.map { it.component }))
                        component.isEmpty() -> pickFavSlot(slot)
                        else -> launchFav(component,label)
                    }
                }
                setOnLongClickListener {
                    Haptics.perform(this,prefs,Haptics.Kind.LONG_PRESS)
                    pickFavSlot(slot)
                    true
                }
            }
            Ui.pressable(cell,premium)
            val tile = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(px,px).apply { gravity = Gravity.CENTER_HORIZONTAL }
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            }
            val automatic = !upper && saved[slot].isEmpty() && component.isNotEmpty()
            if (component == AppPicker.VELVET || (automatic && prefs.artIcons)) {
                val pos = if (component == AppPicker.VELVET) 2 else slot
                tile.addView(HorizonIcon(this,pos,accent,prefs.wallpaperId == 201 || prefs.iconTreatment in listOf(1,2,8)),
                    FrameLayout.LayoutParams(px,px))
            } else if (group.isNotEmpty()) {
                tile.background = Ui.frost(this,iconDp*.28f)
                val unit = px/4
                group.take(9).forEachIndexed { i, app ->
                    val icon = ImageView(this)
                    bindIcon(icon,app,unit)
                    tile.addView(icon,FrameLayout.LayoutParams(unit,unit).apply {
                        leftMargin = px/12 + (i%3)*px*7/24
                        topMargin = px/12 + (i/3)*px*7/24
                    })
                }
            } else {
                val icon = ImageView(this)
                byComponent[component]?.let { bindIcon(icon,it,px) }
                    ?: icon.setImageBitmap(IconStyler.placeholder(if (component.isBlank()) "+" else label,px,iconAccentEff()))
                tile.addView(icon,FrameLayout.LayoutParams(px,px))
            }
            cell.addView(tile)
            if (if (upper) prefs.favLabels else prefs.dockLabels) {
                cell.addView(styledLabel(label).apply {
                    textSize = prefs.homeTextSp * fontScale()
                    if (prefs.labelColorMode == 0 && prefs.wallpaperId == 202 && !prefs.orbitOn) {
                        setTextColor(0xFF172036.toInt())
                        setShadowLayer(0f,0f,0f,Color.TRANSPARENT)
                    }
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(-1,-2).apply { topMargin = Ui.dp(context,5f) }
                })
            }
            Ui.pressable(cell,premium)
            dock.addView(cell)
        }
    }

    private fun refreshFavDock() {
        val items = homeItems()
        upperApps?.let { fillFavDock(it,true,items) }
        favDock?.let { fillFavDock(it,false,items) }
    }

    private fun openVelvet(url: String? = null) {
        startActivity(Intent(this, VelvetActivity::class.java).apply {
            if (url != null) putExtra("url",url)
        })
    }

    private fun launchFav(component: String, label: String) {
        favDock?.let { Haptics.perform(it, prefs, Haptics.Kind.LAUNCH) }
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

    private fun pickFavSlot(slot: Int) {
        if (allApps.isEmpty()) {
            Toast.makeText(this, "Apps are still loading…", Toast.LENGTH_SHORT).show()
            return
        }
        AppPicker.show(this, visibleApps(), Customise.slotName(slot),
            velvetLabel = "Velvet Browser",
            labelOf = { displayLabel(it) }) { picked ->
            prefs.homeFavSlots = Customise.withFavSlot(prefs.homeFavSlots, slot, picked)
            refreshFavDock()
            Toast.makeText(this, "${Customise.slotName(slot)} updated", Toast.LENGTH_SHORT).show()
        }
    }

    /** Label with the user's label customisation applied. */
    private fun styledLabel(text: String, small: Boolean = false): TextView {
        val tv = TextView(this)
        applyLabelStyle(tv, small)
        tv.text = text
        return tv
    }

    private fun applyLabelStyle(tv: TextView, small: Boolean = false) {
        tv.setTextColor(when (prefs.labelColorMode) {
            1 -> Color.WHITE
            2 -> accent
            3 -> Color.BLACK
            else -> Ui.TEXT
        })
        tv.textSize = (if (small) 11f else prefs.labelSizeSp.toFloat()) * fontScale()
        tv.maxLines = prefs.labelMaxLines
        tv.ellipsize = android.text.TextUtils.TruncateAt.END
        tv.typeface = if (prefs.labelStyle == 2) Ui.TF_BOLD else Ui.TF_LIGHT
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

    // ---------- v0.5: live weather scene ----------

    private fun currentWeatherScene(): WeatherSceneLogic.Scene {
        WeatherSceneLogic.previewScene(prefs.weatherPreview)?.let { return it }
        val code = prefs.weatherCacheCode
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

    private fun updateWeatherScene() {
        val sceneView = weatherScene ?: return
        sceneView.intensity = if (prefs.orbitOn || Studio.find(prefs.wallpaperId) != null) 0 else prefs.weatherEffects
        sceneView.animated = premium
        sceneView.accentColor = accent
        sceneView.scene = currentWeatherScene()
        if (cleanEnabled() && !drawerOpen) sceneView.start() else sceneView.stop()
    }

    private fun openGoogleSearch() {
        // 1) Google app search, 2) generic web search, 3) Velvet google.com
        try {
            startActivity(Intent(Intent.ACTION_WEB_SEARCH)
                .setPackage("com.google.android.googlequicksearchbox")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) { }
        try {
            startActivity(Intent(Intent.ACTION_WEB_SEARCH)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) { }
        openVelvet("https://www.google.com")
    }

    private fun openVoiceSearch() {
        try {
            startActivity(Intent("android.speech.action.WEB_SEARCH")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            openGoogleSearch()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && ::prefs.isInitialized) syncSystemBars()
    }

    @Suppress("DEPRECATION")
    private fun syncSystemBars() {
        val immersive = prefs.fullScreen && cleanEnabled() && !drawerOpen
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            window.decorView.windowInsetsController?.let { bars ->
                val mask = android.view.WindowInsets.Type.systemBars()
                if (immersive) {
                    bars.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    bars.hide(mask)
                } else bars.show(mask)
            }
        } else {
            window.decorView.systemUiVisibility = if (immersive)
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN else View.SYSTEM_UI_FLAG_VISIBLE
        }
    }

    private fun applyDrawerVisibility() {
        syncSystemBars()
        val clean = cleanEnabled()
        orbit?.resumeHome(foregroundHome && clean && !drawerOpen)
        drawerView?.visibility = if (!clean || drawerOpen) View.VISIBLE else View.GONE
        cleanView?.visibility = if (clean && !drawerOpen) View.VISIBLE else View.GONE
    }

    private fun openDrawer() {
        if (drawerOpen) return
        drawerOpen = true
        weatherScene?.stop() // animation pauses while drawer is open
        prefs.cleanHintCount = prefs.cleanHintCount + 1
        applyDrawerVisibility()
        animateSurface(drawerView, true)
    }

    private fun resetSearch() {
        if (searchBox.hasFocus()) {
            getSystemService(android.view.inputmethod.InputMethodManager::class.java)
                ?.hideSoftInputFromWindow(searchBox.windowToken, 0)
            root.requestFocus()
        }
        if (searchBox.text.isNotEmpty()) searchBox.setText("")
    }

    private fun closeDrawer() {
        if (!drawerOpen && cleanEnabled()) return
        resetSearch()
        drawerOpen = false
        applyDrawerVisibility()
        updateClock()
        maybeRefreshWeather()
        updateWeatherScene()
        animateSurface(cleanView, false)
    }

    private fun animateSurface(target: View?, entering: Boolean) {
        val v = target ?: return
        v.animate().cancel()
        v.alpha = 1f
        v.translationY = 0f
        v.scaleX = 1f
        v.scaleY = 1f
        val mode = prefs.drawerMotion
        if (!premium || mode == 3 || !android.animation.ValueAnimator.areAnimatorsEnabled()) return
        val outgoing = (if (entering) cleanView else drawerView) ?: return
        outgoing.animate().cancel()
        outgoing.visibility = View.VISIBLE
        v.bringToFront()
        if (mode == 0) v.translationY = Ui.dp(this, 26f) * (if (entering) 1f else -.45f)
        if (mode == 2) { v.scaleX = .955f; v.scaleY = .955f }
        v.alpha = 0f
        outgoing.animate().alpha(0f).setDuration(210)
            .setInterpolator(android.view.animation.AccelerateInterpolator())
            .withEndAction {
                if (drawerOpen == entering) {
                    outgoing.visibility = View.GONE
                    outgoing.alpha = 1f
                }
            }.start()
        v.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setDuration(235)
            .setInterpolator(android.view.animation.PathInterpolator(.2f,0f,0f,1f)).start()
    }

    private fun openPanel() = startActivity(Intent(this, PanelActivity::class.java))

    private fun signatureOptions() {
        fun option(title: String, enabled: Boolean, change: (Boolean) -> Unit) =
            "$title   ·   ${if (enabled) "On" else "Off"}" to {
                change(!enabled)
                buildUi()
                rebuildRows()
                updateClock()
                updateBattery()
                updateBanner()
                updateWeatherScene()
                Unit
            }
        showGlassMenu("Signature Home",listOf(
            option("Glass surfaces",prefs.frostOn) { prefs.frostOn = it },
            option("Orbit scene",prefs.orbitOn) { prefs.orbitOn = it },
            option("Power pill",prefs.powerPill) { prefs.powerPill = it },
            option("Widget stack",prefs.stackOn) { prefs.stackOn = it },
            "Add widget" to { addWidget() }
        ))
    }

    private fun showCleanMenu() {
        showGlassMenu("Sahaj Home", listOf(
            "Add widget" to { addWidget() },
            "Signature Home" to { signatureOptions() },
            "Themes and wallpapers" to { startActivity(Intent(this, ThemesActivity::class.java)) },
            "Panel" to { openPanel() },
            "Settings" to { startActivity(Intent(this, SettingsActivity::class.java)) }
        ))
    }

    /**
     * Weather: cached dikhao, 30 min se purana ho tabhi fetch (home visible
     * par hi). Koi polling/background service nahi — battery rule.
     */
    private fun maybeRefreshWeather() {
        if (!cleanEnabled() || drawerOpen) return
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
                    updateWeatherScene()
                } else if (prefs.weatherCacheText.isEmpty()) {
                    weatherView?.text = "☁ Weather offline · $city (tap to change city)"
                }
                // Fail + purana cache hai: purana hi dikhta rahega.
            }
        }.start()
    }

    private fun applyScrim() {
        if (!::root.isInitialized) return
        val dim = prefs.wallpaperDim
        val alpha = if (dim >= 0) dim.coerceIn(0, 230)
            else if (prefs.amoled) 150 else 105
        root.setBackgroundColor(Color.argb(alpha, 5, 5, 8))
    }


    /** Focus mode chips: Sab / Study / Work / Sleep / Family. */
    private fun buildFocusChips(): View {
        val scroll = android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val row = Ui.row(this)
        focusChips = row
        for (mode in SmartLogic.FOCUS_MODES) {
            val selected = prefs.focusMode == mode.id
            val chip = TextView(this).apply {
                text = (if (prefs.seniorMode) mode.labelAlt else mode.label).uppercase()
                textSize = if (prefs.seniorMode) 14f else 11.5f
                letterSpacing = 0.12f
                gravity = Gravity.CENTER
                setTextColor(if (selected) accent else Ui.TEXT_DIM)
                background = Ui.glass(this@MainActivity, Ui.RADIUS_CHIP, if (selected) 0x38 else 0x12)
                minimumHeight = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
                setPadding(Ui.dp(this@MainActivity, 16f), Ui.dp(this@MainActivity, 12f),
                    Ui.dp(this@MainActivity, 16f), Ui.dp(this@MainActivity, 12f))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = Ui.dp(this@MainActivity, 8f) }
                setOnClickListener {
                    prefs.focusMode = mode.id
                    if (premium && prefs.haptics) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    // Update chips in place — full buildUi() here used to
                    // re-render the wallpaper bitmap on every chip tap.
                    focusChips?.let { row ->
                        for (j in 0 until row.childCount) {
                            val chip = row.getChildAt(j) as? TextView ?: continue
                            val sel = SmartLogic.FOCUS_MODES.getOrNull(j)?.id == mode.id
                            chip.setTextColor(if (sel) accent else Ui.TEXT_DIM)
                            chip.background = Ui.glass(
                                this@MainActivity, Ui.RADIUS_CHIP, if (sel) 0x38 else 0x12)
                        }
                    }
                    rebuildRows()
                }
            }
            row.addView(chip)
        }
        scroll.addView(row)
        return scroll
    }

    /**
     * Widget-lite card stack (tap to cycle): Battery+Storage / Ruko tip /
     * Train shortcut / Emergency (senior). No permissions, no polling —
     * values read on resume/tap only. Calendar card is roadmap (permission).
     */
    private fun buildInfoCard(): View {
        val card = TextView(this).apply {
            textSize = if (prefs.seniorMode) 16f else 13.5f
            setTextColor(Ui.TEXT)
            background = Ui.glass(this@MainActivity, Ui.RADIUS_CARD, 0x16).apply { setColor(0xB3191C26.toInt()) }
            minimumHeight = Ui.dp(this@MainActivity, 52f)
            gravity = Gravity.CENTER_VERTICAL
            setLineSpacing(0f, 1.35f)
            setPadding(Ui.dp(this@MainActivity, 18f), Ui.dp(this@MainActivity, 14f),
                Ui.dp(this@MainActivity, 18f), Ui.dp(this@MainActivity, 14f))
            setOnClickListener {
                when (cardIndex % 3) {
                    1 -> startActivity(Intent(this@MainActivity, RukoActivity::class.java))
                    2 -> openTrain()
                    else -> { /* battery card: tap just cycles */ }
                }
                cardIndex++
                updateInfoCard()
            }
            setOnLongClickListener { cardIndex++; updateInfoCard(); true }
        }
        infoCard = card
        updateInfoCard()
        return card
    }

    private fun updateInfoCard() {
        val card = infoCard ?: return
        card.text = when (cardIndex % 3) {
            0 -> {
                val freeGb = try {
                    val stat = android.os.StatFs(android.os.Environment.getDataDirectory().path)
                    stat.availableBytes / (1024.0 * 1024 * 1024)
                } catch (_: Exception) { -1.0 }
                val batt = batteryView.text.toString().ifEmpty { "Battery —" }
                val storage = if (freeGb >= 0) " · %.1f GB free".format(freeGb) else ""
                "$batt$storage   ·   long-press for next card"
            }
            1 -> "🛡 Safety tip: anyone asking for your OTP or UPI PIN is a fraud. Tap to open Ruko Shield"
            else -> "🚆 TrainKahaHai — check train status. Tap to open"
        }
        if (prefs.seniorMode && cardIndex % 3 == 0) {
            card.text = card.text.toString() + "\n🚨 Emergency: call 1930 for cyber fraud"
        }
    }

    private fun openTrain() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://trainkahahai.live")))
        } catch (_: Exception) {
            openVelvet()
        }
    }

    private fun runAction(row: Row.Action) {
        when (row.kind) {
            "calc" -> {
                val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Sahaj calc", row.payload))
                Toast.makeText(this, "Answer copied: ${row.payload}", Toast.LENGTH_SHORT).show()
            }
            "settings" -> try {
                startActivity(Intent(row.payload))
            } catch (_: Exception) {
                try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) { }
            }
            "dial" -> try {
                startActivity(Intent(Intent.ACTION_DIAL))
            } catch (_: Exception) { }
            "train" -> openTrain()
            "velvet" -> openVelvet(row.payload)
        }
    }

    private fun buildDock(): View {
        val dock = Ui.row(this).apply {
            background = Ui.glass(this@MainActivity, Ui.RADIUS_CARD)
            setPadding(Ui.dp(this@MainActivity, 8f), Ui.dp(this@MainActivity, 4f),
                Ui.dp(this@MainActivity, 8f), Ui.dp(this@MainActivity, 4f))
        }
        fun dockButton(text: String, accentText: Boolean, action: () -> Unit): TextView =
            TextView(this).apply {
                this.text = text.uppercase()
                textSize = 12f
                letterSpacing = 0.14f
                gravity = Gravity.CENTER
                setTextColor(if (accentText) accent else Ui.TEXT)
                typeface = Ui.TF_MEDIUM
                minimumHeight = Ui.dp(this@MainActivity, Ui.TOUCH_MIN)
                setPadding(0, Ui.dp(this@MainActivity, 12f), 0, Ui.dp(this@MainActivity, 12f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    Haptics.perform(this, prefs, Haptics.Kind.TAP)
                    action()
                }
                Ui.pressable(this, premium)
            }
        dock.addView(dockButton("Velvet", true) { openVelvet() })
        dock.addView(dockButton("Search", false) { focusSearch() })
        dock.addView(dockButton("Themes", false) {
            startActivity(Intent(this, ThemesActivity::class.java))
        })
        dock.addView(dockButton("Pro", false) {
            startActivity(Intent(this, ProActivity::class.java))
        })
        dock.addView(dockButton("Settings", false) {
            startActivity(Intent(this, SettingsActivity::class.java))
        })
        return dock
    }

    private fun buildRail(): LinearLayout {

        val railLayout = Ui.column(this).apply {
            gravity = Gravity.CENTER
        }
        var lastLetter = ""
        railLayout.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    val letters = railPositions.keys.toList()
                    if (letters.isEmpty()) return@setOnTouchListener false
                    val idx = ((event.y / v.height) * letters.size).toInt()
                        .coerceIn(0, letters.size - 1)
                    val letter = letters[idx]
                    if (letter != lastLetter) {
                        lastLetter = letter
                        Haptics.perform(v, prefs, Haptics.Kind.TICK)
                        showBubble(letter)
                        scrollToLetter(letter)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    lastLetter = ""
                    hideBubbleSoon()
                    true
                }
                else -> false
            }
        }
        return railLayout
    }

    private fun showBubble(letter: String) {
        bubble.text = letter
        bubble.visibility = View.VISIBLE
        if (premium) {
            bubble.alpha = 0f
            bubble.scaleX = 0.85f; bubble.scaleY = 0.85f
            bubble.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(130).start()
        } else bubble.alpha = 1f
    }

    private fun hideBubbleSoon() {
        handler.postDelayed({
            if (premium) bubble.animate().alpha(0f).setDuration(180)
                .withEndAction { bubble.visibility = View.GONE }.start()
            else bubble.visibility = View.GONE
        }, 450)
    }

    private var railPositions: Map<String, Int> = emptyMap()

    private fun updateRail(positions: Map<String, Int>) {
        rail.visibility = if (positions.isEmpty()) View.GONE else View.VISIBLE
        val inset = if (positions.isEmpty()) 0 else Ui.dp(this, 32f)
        for (view in listOf<AbsListView>(listView, gridView)) {
            if (prefs.railOnLeft) view.setPaddingRelative(inset, 0, 0, 0)
            else view.setPaddingRelative(0, 0, inset, 0)
        }
        if (positions.keys == railPositions.keys && rail.childCount == positions.size) {
            railPositions = positions
            return
        }
        railPositions = positions
        rail.removeAllViews()
        for (letter in positions.keys) {
            rail.addView(TextView(this).apply {
                text = letter
                textSize = 11f
                includeFontPadding = false
                setTextColor(Ui.TEXT)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
                accessibilityDelegate = object : View.AccessibilityDelegate() {
                    override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
                        if (action == android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK) {
                            scrollToLetter(letter)
                            return true
                        }
                        return super.performAccessibilityAction(host, action, args)
                    }
                    override fun onInitializeAccessibilityNodeInfo(host: View, info: android.view.accessibility.AccessibilityNodeInfo) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.isClickable = true
                        info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)
                    }
                }
            })
        }
    }

    private fun scrollToLetter(letter: String) {
        val pos = railPositions[letter] ?: return
        val target: AbsListView = if (prefs.gridMode) gridView else listView
        target.setSelection(pos)
    }

    // ---------- gestures ----------

    private fun attachGestures() {
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                runGestureAction(prefs.doubleTapAction)
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                if (cleanEnabled() && !drawerOpen) showCleanMenu()
            }

            override fun onFling(
                e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float
            ): Boolean {
                if (cleanEnabled() && !drawerOpen) {
                    // Horizontal swipe wins when it is clearly sideways.
                    if (kotlin.math.abs(velocityX) > 900 &&
                        kotlin.math.abs(velocityX) > kotlin.math.abs(velocityY) * 1.4f) {
                        runGestureAction(
                            if (velocityX < 0) prefs.swipeLeftAction else prefs.swipeRightAction)
                        return true
                    }
                    if (velocityY < -900) { openDrawer(); return true }
                    if (velocityY > 900) { openPanel(); return true }
                    return false
                }
                val list: AbsListView = if (prefs.gridMode) gridView else listView
                if (velocityY > 1400 && !list.canScrollVertically(-1)) {
                    if (cleanEnabled()) closeDrawer() else expandNotifications()
                    return true
                }

                return false
            }
        })
        val feed = View.OnTouchListener { _, event ->
            detector.onTouchEvent(event)
            false // never consume: scrolling/clicks keep working
        }
        root.setOnTouchListener(feed)
        listView.setOnTouchListener(feed)
        gridView.setOnTouchListener(feed)
        cleanView?.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            true
        }
    }

    private fun runGestureAction(action: String) {
        when (action) {
            "velvet" -> openVelvet()
            "themes" -> startActivity(Intent(this, ThemesActivity::class.java))
            "pro" -> startActivity(Intent(this, ProActivity::class.java))
            "settings" -> startActivity(Intent(this, SettingsActivity::class.java))
            "search" -> { if (cleanEnabled() && !drawerOpen) openDrawer(); focusSearch() }
        }
    }

    private fun focusSearch() {
        searchBox.requestFocus()
        val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        searchBox.post {
            if (searchBox.hasFocus()) imm.showSoftInput(searchBox,
                android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
        }
    }

    /** Best-effort shade expand; silently no-ops where OEMs block it. */
    private fun expandNotifications() {
        try {
            val sb = getSystemService("statusbar")
            val clazz = Class.forName("android.app.StatusBarManager")
            val method = clazz.getMethod("expandNotificationsPanel")
            method.invoke(sb)
        } catch (_: Exception) { /* fail silently by design */ }
    }

    // ---------- data ----------

    private var loadRevision = 0
    private val appLoader = java.util.concurrent.Executors.newSingleThreadExecutor()

    private fun loadAppsAsync() {
        if (isDestroyed || isFinishing) return
        val revision = ++loadRevision
        appLoader.execute {
            val apps = AppRepository.load(applicationContext, force = revision > 1)
            runOnUiThread {
                if (isDestroyed || isFinishing || revision != loadRevision) return@runOnUiThread
                allApps = apps
                ensureDefaultFavourites()
                refreshFavDock()
                rebuildRows()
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

    private fun displayLabel(entry: AppEntry): String =
        (prefs.renameFor(entry.component) ?: entry.label) +
            if (entry.profileSerial != null) " · Work" else ""

    private fun rebuildRows() {
        if (!::adapter.isInitialized) return
        val visible = visibleApps()
        val pinned = prefs.favourites.toSet()
        var sections: Map<String, Int> = emptyMap()
        val senior = prefs.seniorMode
        rows = if (query.isEmpty()) {
            val byComponent = visible.associateBy { it.component }
            var favs = prefs.favourites.mapNotNull { byComponent[it] }
            // Focus mode filters favourites (All Apps stays complete).
            if (prefs.focusMode != "all") {
                val filtered = favs.filter { SmartLogic.inFocus(displayLabel(it), prefs.focusMode) }
                if (filtered.isNotEmpty()) favs = filtered
            }
            // Smart favourites: learned on-device from launch counts.
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val smart = SmartLogic.smartRank(
                prefs.launchCounts(), SmartLogic.timeBucket(hour), limit = 4
            ).mapNotNull { byComponent[it] }
            val folders = prefs.folders.map { folder ->
                folder.copy(components = folder.components.filter { it in byComponent })
            }.filter { it.components.isNotEmpty() }
            val alphabetical = visible.map { Row.App(it, displayLabel(it), it.component in pinned) }
                .sortedWith(compareBy<Row.App> { DrawerLogic.section(it.label) }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            buildList<Row> {
                if (!prefs.gridMode) {
                    if (smart.isNotEmpty()) {
                        add(Row.Header(if (senior) "For Now" else "For Now · Smart"))
                        smart.forEach { add(Row.App(it, displayLabel(it), true)) }
                    }
                    if (favs.isNotEmpty()) {
                        add(Row.Header(
                            if (senior) "Favourite Apps"
                            else if (prefs.focusMode != "all")
                                "Favourites · ${SmartLogic.focusMode(prefs.focusMode).label}"
                            else "Favourites"
                        ))
                        favs.forEach { add(Row.App(it, displayLabel(it), true)) }
                    }
                    if (folders.isNotEmpty()) {
                        add(Row.Header(if (senior) "My Folders" else "Pop-up Folders"))
                        folders.forEach { add(Row.FolderRow(it)) }
                    }
                    add(Row.Header("All Apps"))
                } else {
                    (smart + favs).distinctBy { it.component }.forEach {
                        add(Row.App(it, displayLabel(it), true))
                    }
                    folders.forEach { add(Row.FolderRow(it)) }
                }
                sections = DrawerLogic.index(alphabetical.map { it.label }, size)
                addAll(alphabetical)
            }
        } else {
            buildList {
                // Calculator: "250*4" -> answer row (tap = copy)
                SmartLogic.calculate(query)?.let { value ->
                    val answer = SmartLogic.formatCalc(value)
                    add(Row.Action("= $answer", "$query  ·  tap = copy", "calc", answer))
                }
                val q = query.lowercase()
                when {
                    q == "call" ->
                        add(Row.Action("Call", "Open dialer", "dial", ""))
                    q == "wifi" || q == "wi-fi" ->
                        add(Row.Action("Wi-Fi Settings", "Open settings", "settings",
                            Settings.ACTION_WIFI_SETTINGS))
                    q == "bluetooth" ->
                        add(Row.Action("Bluetooth Settings", "Open settings", "settings",
                            Settings.ACTION_BLUETOOTH_SETTINGS))
                    q == "battery" ->
                        add(Row.Action("Battery Settings", "Open settings", "settings",
                            Settings.ACTION_BATTERY_SAVER_SETTINGS))
                    q.all { it.isDigit() } && q.length == 5 ->
                        add(Row.Action("Train $q", "Check status on TrainKahaHai", "train", q))
                    android.util.Patterns.WEB_URL.matcher(q).matches() && q.contains(".") ->
                        add(Row.Action(
                            "Open in Velvet",
                            query, "velvet",
                            if (q.startsWith("http")) query else "https://$query"))
                }
                val score = SearchAliases.matcher(query)
                visible
                    .map { it to score(displayLabel(it)) }
                    .filter { it.second >= 0 }
                    .sortedByDescending { it.second }
                    .forEach {
                        add(Row.App(it.first, displayLabel(it.first),
                            it.first.component in pinned))
                    }
            }
        }
        updateRail(sections)
        adapter.notifyDataSetChanged()
        updateListMode()
        if (query.isEmpty()) updateInfoCard()
    }

    private fun updateListMode() {
        if (!::listView.isInitialized) return
        emptyResults.visibility = if (rows.isEmpty() && query.isNotEmpty()) View.VISIBLE else View.GONE
        listView.visibility = if (rows.isEmpty() || prefs.gridMode) View.GONE else View.VISIBLE
        gridView.visibility = if (rows.isNotEmpty() && prefs.gridMode) View.VISIBLE else View.GONE
    }

    private fun launchApp(entry: AppEntry) {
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
    private fun showGlassMenu(
        title: String,
        items: List<Pair<String, () -> Unit>>
    ) {
        val dialog = android.app.Dialog(this)
        val col = Ui.column(this).apply {
            background = Ui.glass(this@MainActivity, 24f).apply { setColor(0xFF181A22.toInt()) }
            setPadding(Ui.dp(this@MainActivity, 22f), Ui.dp(this@MainActivity, 20f),
                Ui.dp(this@MainActivity, 22f), Ui.dp(this@MainActivity, 14f))
        }
        col.addView(Ui.title(this, title, 20f))
        col.addView(Ui.spacer(this, 14))
        col.addView(Ui.divider(this))
        col.addView(Ui.spacer(this, 6))
        for ((label, action) in items) {
            col.addView(TextView(this).apply {
                text = label
                minimumHeight = Ui.dp(this@MainActivity, 52f)
                gravity = Gravity.CENTER_VERTICAL
                textSize = if (prefs.seniorMode) 18f else 15.5f
                setTextColor(Ui.TEXT)
                setPadding(0, Ui.dp(this@MainActivity, 11f), 0, Ui.dp(this@MainActivity, 11f))
                setOnClickListener { dialog.dismiss(); action() }
            })
        }
        dialog.setContentView(android.widget.ScrollView(this).apply { addView(col) })
        dialog.window?.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        )
        dialog.window?.setGravity(Gravity.BOTTOM)
        dialog.window?.let { it.attributes = it.attributes.apply { y = Ui.dp(this@MainActivity,24f) } }
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.86).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()

    }

    private fun showAppMenu(row: Row.App) {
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

    // ---------- pop-up folders ----------

    private fun createFolderDialog(seed: AppEntry) {
        val input = EditText(this).apply {
            hint = "Folder name (e.g. Work, Social, Money)"
            setTextColor(Ui.TEXT)
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("New pop-up folder")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim().ifEmpty { "Folder" }
                prefs.folders = prefs.folders + Prefs.Folder(name, listOf(seed.component))
                rebuildRows()
                Toast.makeText(this, "Folder created — long-press apps to add them",
                    Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addToFolderDialog(entry: AppEntry) {
        val folders = prefs.folders
        if (folders.isEmpty()) {
            createFolderDialog(entry)
            return
        }
        showGlassMenu("Add to which folder?", folders.map { folder ->
            folder.name to {
                if (entry.component !in folder.components) {
                    prefs.folders = folders.map {
                        if (it.name == folder.name)
                            it.copy(components = it.components + entry.component)
                        else it
                    }
                    rebuildRows()
                }
                Toast.makeText(this, "Added to ${folder.name}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun showFolderMenu(folder: Prefs.Folder) {
        showGlassMenu(folder.name, listOf(
            "Open" to { showFolderPopup(folder) },
            "Rename" to {
                val input = EditText(this).apply { setText(folder.name); setTextColor(Ui.TEXT) }
                android.app.AlertDialog.Builder(this)
                    .setTitle("Folder rename")
                    .setView(input)
                    .setPositiveButton("Save") { _, _ ->
                        val name = input.text.toString().trim().ifEmpty { folder.name }
                        prefs.folders = prefs.folders.map {
                            if (it.name == folder.name) it.copy(name = name) else it
                        }
                        rebuildRows()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            },
            "Delete folder" to {
                prefs.folders = prefs.folders.filter { it.name != folder.name }
                rebuildRows()
            }
        ))
    }

    /** Glass pop-up grid of the folder's apps, icons + labels. */
    private fun showFolderPopup(folder: Prefs.Folder) {
        val byComponent = visibleApps().associateBy { it.component }
        val apps = folder.components.mapNotNull { byComponent[it] }
        if (apps.isEmpty()) {
            Toast.makeText(this, "This folder is empty", Toast.LENGTH_SHORT).show()
            return
        }
        val dialog = android.app.Dialog(this)
        val col = Ui.column(this).apply {
            background = if (prefs.frostOn) Ui.frost(context,26f) else Ui.glass(this@MainActivity, 26f).apply { setColor(0xFF181A22.toInt()) }
            setPadding(Ui.dp(this@MainActivity, 22f), Ui.dp(this@MainActivity, 20f),
                Ui.dp(this@MainActivity, 22f), Ui.dp(this@MainActivity, 18f))
        }
        col.addView(Ui.title(this, folder.name, 20f))
        col.addView(Ui.spacer(this, 14))
        val grid = GridView(this).apply {
            numColumns = 4
            horizontalSpacing = Ui.dp(this@MainActivity, 12f)
            verticalSpacing = Ui.dp(this@MainActivity, 18f)
        }
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = apps.size
            override fun getItem(position: Int) = apps[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val entry = apps[position]
                val cell = (convertView as? LinearLayout) ?: Ui.column(this@MainActivity).apply {
                    gravity = Gravity.CENTER
                    addView(ImageView(this@MainActivity))
                    addView(TextView(this@MainActivity).apply {
                        gravity = Gravity.CENTER
                    })
                }
                val icon = cell.getChildAt(0) as ImageView
                val label = cell.getChildAt(1) as TextView
                val px = Ui.dp(this@MainActivity, 52f)
                icon.layoutParams = LinearLayout.LayoutParams(px, px)
                    .apply { gravity = Gravity.CENTER_HORIZONTAL }
                label.text = displayLabel(entry)
                label.visibility = if (prefs.drawerLabels) View.VISIBLE else View.GONE
                applyLabelStyle(label, small = true)
                label.gravity = Gravity.CENTER
                bindIcon(icon, entry, px)
                return cell
            }
        }
        grid.setOnItemClickListener { _, _, pos, _ ->
            dialog.dismiss()
            launchApp(apps[pos])
        }
        col.addView(grid)
        dialog.setContentView(col)
        dialog.window?.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        )
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        if (prefs.frostOn && premium && android.os.Build.VERSION.SDK_INT >= 31) {
            dialog.window?.setBackgroundBlurRadius(Ui.dp(this,18f))
        }
        dialog.show()
        if (premium) Ui.entrance(col, true)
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

    private fun iconAccentEff(): Int {
        if (!prefs.autoIconTheme || !prefs.isPro()) return accent
        val def = Data100.wallpaperById(prefs.wallpaperId)
        return Customise.extractAccent(def.topColor, def.bottomColor, def.glowColor)
    }

    private fun bindIcon(image: ImageView, entry: AppEntry, iconPx: Int) {
        val label = displayLabel(entry)
        val treatment = iconTreatmentEff()
        val iconAccent = iconAccentEff()
        val tag = "${entry.component}|$iconPx|${prefs.iconShape}|$treatment|$iconAccent"
        image.tag = tag
        val cachedBmp = IconStyler.peek(
            entry.component, iconPx, prefs.iconShape, treatment, iconAccent
        )
        if (cachedBmp != null) {
            image.setImageBitmap(cachedBmp)
            return
        }
        image.setImageBitmap(IconStyler.placeholder(label, iconPx, iconAccent))
        synchronized(iconInFlight) {
            val waiting = iconInFlight[tag]
            if (waiting != null) {
                waiting.add(java.lang.ref.WeakReference(image))
                return // notified when the load finishes
            }
            iconInFlight[tag] = mutableListOf(java.lang.ref.WeakReference(image))
        }
        iconExecutor.execute {
            try {
                // Another bind may have filled the cache meanwhile.
                val bmp = IconStyler.peek(
                    entry.component, iconPx, prefs.iconShape, treatment, iconAccent
                ) ?: run {
                    val drawable = AppRepository.icon(this, entry)
                    if (drawable != null) {
                        IconStyler.styled(entry.component, drawable, iconPx,
                            prefs.iconShape, treatment, iconAccent, label)
                    } else {
                        IconStyler.placeholder(label, iconPx, iconAccent)
                    }
                }
                val targets = synchronized(iconInFlight) {
                    iconInFlight.remove(tag)?.mapNotNull { it.get() } ?: emptyList()
                }
                runOnUiThread {
                    for (target in targets) {
                        if (target.tag == tag) target.setImageBitmap(bmp)
                    }
                }
            } catch (_: Exception) {
                synchronized(iconInFlight) { iconInFlight.remove(tag) }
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

    private fun updateClock() {
        if (!::clockView.isInitialized) return
        val now = Date()
        val is24 = android.text.format.DateFormat.is24HourFormat(this)
        val time = SimpleDateFormat(Weather.clockPattern(is24), Locale.getDefault()).format(now)
        clockView.text = time
        dateView.text = SimpleDateFormat("EEEE · d MMM", Locale.ENGLISH).format(now)
        val dateLine = SimpleDateFormat(
            Customise.datePattern(prefs.dateFormat), Locale.ENGLISH).format(now)
            .uppercase(Locale.ENGLISH)
        cleanClock?.dateText = dateLine
        cleanClock?.setTime(java.util.Calendar.getInstance(), is24)
        cleanDate?.text = dateLine
    }

    private fun updateBattery() {
        if (!::batteryView.isInitialized) return
        try {
            val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val charging = intent?.getIntExtra(BatteryManager.EXTRA_STATUS,-1) == BatteryManager.BATTERY_STATUS_CHARGING
            if (level >= 0 && scale > 0) batteryView.text = "Battery ${level * 100 / scale}%"
            cleanBattery?.text = if (prefs.powerPill) SignatureLogic.power(level,scale,charging) else batteryView.text
            deck?.update()
        } catch (_: Exception) { }
    }

    private fun isDefaultHome(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = packageManager.resolveActivity(intent, 0)
            resolved?.activityInfo?.packageName == packageName
        } catch (_: Exception) { false }
    }

    private fun updateBanner() {
        if (!::banner.isInitialized) return
        val vis = if (isDefaultHome()) View.GONE else View.VISIBLE
        banner.visibility = vis
        cleanBanner?.visibility = vis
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

    // ---------- adapter ----------

    private inner class AppAdapter : BaseAdapter() {
        override fun getCount(): Int = rows.size
        override fun getItem(position: Int): Any = rows[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getViewTypeCount(): Int = 4
        override fun getItemViewType(position: Int): Int =
            when (rows[position]) {
                is Row.Header -> 0
                is Row.App -> 1
                is Row.FolderRow -> 2
                is Row.Action -> 3
            }
        override fun isEnabled(position: Int): Boolean = rows[position] !is Row.Header

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = rows[position]
            if (row is Row.Header) {
                val tv = (convertView as? TextView) ?: Ui.label(this@MainActivity, "", accent).apply {
                    setPadding(Ui.dp(this@MainActivity, 2f), Ui.dp(this@MainActivity, 24f),
                        0, Ui.dp(this@MainActivity, 8f))
                }
                tv.text = row.text.uppercase()
                tv.setTextColor(accent)
                return tv
            }
            if (row is Row.FolderRow || row is Row.Action) {
                val grid0 = prefs.gridMode
                val holder0: Holder
                val view0: LinearLayout
                if (convertView is LinearLayout && convertView.tag is Holder &&
                    (convertView.tag as Holder).gridMode == grid0
                ) {
                    view0 = convertView; holder0 = convertView.tag as Holder
                } else {
                    holder0 = Holder().apply { gridMode = grid0 }
                    view0 = LinearLayout(this@MainActivity).apply {
                        orientation = if (grid0) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
                        gravity = if (grid0) Gravity.CENTER else Gravity.CENTER_VERTICAL
                        setPadding(Ui.dp(this@MainActivity, 4f), Ui.dp(this@MainActivity, 10f),
                            Ui.dp(this@MainActivity, 4f), Ui.dp(this@MainActivity, 10f))
                        if (!grid0) minimumHeight = Ui.dp(this@MainActivity, 56f)
                    }
                    holder0.icon = ImageView(this@MainActivity)
                    holder0.label = TextView(this@MainActivity).apply {
                        setTextColor(Ui.TEXT)
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    }
                    view0.addView(holder0.icon); view0.addView(holder0.label)
                    view0.tag = holder0
                }
                val px0 = Ui.dp(this@MainActivity,
                    (prefs.iconSizeDp + if (prefs.seniorMode) 14 else 0).toFloat())
                holder0.icon.layoutParams = LinearLayout.LayoutParams(px0, px0).apply {
                    if (!grid0) marginEnd = Ui.dp(this@MainActivity, 18f)
                    if (grid0) gravity = Gravity.CENTER_HORIZONTAL
                }
                holder0.label.layoutParams = LinearLayout.LayoutParams(
                    if (grid0) ViewGroup.LayoutParams.MATCH_PARENT else 0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, if (grid0) 0f else 1f
                ).apply { if (grid0) topMargin = Ui.dp(this@MainActivity, 7f) }
                holder0.label.gravity = if (grid0) Gravity.CENTER else Gravity.START
                when (row) {
                    is Row.FolderRow -> {
                        holder0.icon.setImageBitmap(
                            IconStyler.placeholder(row.folder.name, px0, accent))
                        holder0.label.text =
                            "${row.folder.name}  ·  ${row.folder.components.size} apps"
                        applyLabelStyle(holder0.label, small = grid0)
                        if (prefs.seniorMode) holder0.label.textSize += 4f
                    }
                    is Row.Action -> {
                        holder0.icon.setImageBitmap(
                            IconStyler.placeholder(row.title, px0, accent))
                        holder0.label.text = "${row.title}\n${row.subtitle}"
                        holder0.label.textSize = if (grid0) 12f else 15f
                        holder0.label.setTextColor(accent)
                    }
                    else -> {}
                }
                if (row is Row.FolderRow) holder0.label.setTextColor(Ui.TEXT)
                return view0
            }
            row as Row.App
            val grid = prefs.gridMode
            val holder: Holder
            val view: LinearLayout
            if (convertView is LinearLayout && convertView.tag is Holder &&
                (convertView.tag as Holder).gridMode == grid
            ) {
                view = convertView
                holder = convertView.tag as Holder
            } else {
                holder = Holder().apply { gridMode = grid }
                view = LinearLayout(this@MainActivity).apply {
                    background = android.graphics.drawable.RippleDrawable(
                        android.content.res.ColorStateList.valueOf(
                            Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent))
                        ), null, null
                    )
                    orientation = if (grid) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
                    gravity = if (grid) Gravity.CENTER else Gravity.CENTER_VERTICAL
                    setPadding(Ui.dp(this@MainActivity, 4f), Ui.dp(this@MainActivity, 10f),
                        Ui.dp(this@MainActivity, 4f), Ui.dp(this@MainActivity, 10f))
                    if (!grid) minimumHeight = Ui.dp(this@MainActivity, 56f)
                    if (grid) setPadding(Ui.dp(this@MainActivity, 4f), Ui.dp(this@MainActivity, 8f),
                        Ui.dp(this@MainActivity, 4f), Ui.dp(this@MainActivity, 8f))
                }
                holder.icon = ImageView(this@MainActivity)
                holder.label = TextView(this@MainActivity).apply {
                    setTextColor(Ui.TEXT)
                    maxLines = if (grid) 1 else 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    gravity = if (grid) Gravity.CENTER else Gravity.START
                }
                view.addView(holder.icon)
                view.addView(holder.label)
                view.tag = holder
            }
            val iconDp = prefs.iconSizeDp + if (prefs.seniorMode) 14 else 0
            val iconPx = Ui.dp(this@MainActivity, iconDp.toFloat())
            holder.icon.layoutParams = LinearLayout.LayoutParams(iconPx, iconPx).apply {
                if (!grid) marginEnd = Ui.dp(this@MainActivity, 18f)
                if (grid) gravity = Gravity.CENTER_HORIZONTAL
            }
            holder.label.text = row.label
            holder.label.visibility =
                if (prefs.drawerLabels || prefs.seniorMode) View.VISIBLE else View.GONE
            applyLabelStyle(holder.label, small = grid)
            if (prefs.seniorMode) holder.label.textSize += 4f
            if (row.favourite && !grid && prefs.labelStyle != 2) {
                holder.label.typeface = Ui.TF_REGULAR
            }
            holder.label.layoutParams = LinearLayout.LayoutParams(
                if (grid) ViewGroup.LayoutParams.MATCH_PARENT else 0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                if (grid) 0f else 1f
            ).apply { if (grid) topMargin = Ui.dp(this@MainActivity, 7f) }

            // Icon: cached styled bitmap, else letter avatar instantly,
            // real logo swaps in async. Never a blank cell (v0.1 bug).
            val entry = row.entry
            holder.boundComponent = entry.component
            bindIcon(holder.icon, entry, iconPx)

            // Staggered entrance for favourites on first show (premium only, one-shot).
            if (premium && !entrancePlayed && position < 10 && query.isEmpty() &&
                entranceShown.add(position)) {
                Ui.entrance(view, true, position * 35L)
            }
            return view
        }
    }

    private var entrancePlayed = false
    private val iconExecutor = java.util.concurrent.Executors.newFixedThreadPool(3)

    companion object {
        private const val WIDGET_HOST_ID = 1024
        private const val REQ_WIDGET_BIND = 502
        private const val REQ_WIDGET_CONFIGURE = 503
    }

    private class Holder {
        lateinit var icon: ImageView
        lateinit var label: TextView
        var boundComponent: String? = null
        var gridMode: Boolean = false
    }
}
