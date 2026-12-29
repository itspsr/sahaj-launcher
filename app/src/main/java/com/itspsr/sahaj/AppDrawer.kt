package com.itspsr.sahaj

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.AdapterView
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

internal fun MainActivity.buildDrawer() {
    val config = resources.configuration
    val compact = WindowPolicy.compact(config.screenHeightDp)
    val gutter = maxOf(24f, (config.screenWidthDp - 720) / 2f)
    val column = Ui.column(this).apply {
        setPadding(Ui.dp(this@buildDrawer, gutter), Ui.dp(this@buildDrawer, if (compact) 6f else 20f),
            Ui.dp(this@buildDrawer, gutter), Ui.dp(this@buildDrawer, 18f))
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
        background = Ui.glass(this@buildDrawer, 16f)
        setPadding(Ui.dp(this@buildDrawer, 16f), Ui.dp(this@buildDrawer, 12f),
            Ui.dp(this@buildDrawer, 16f), Ui.dp(this@buildDrawer, 12f))
        setOnClickListener { requestDefaultHome() }
    }
    val header = Ui.column(this)
    column.addView(header)
    header.addView(banner)
    header.addView(Ui.spacer(this, 18))

    clockView = TextView(this).apply {
        textSize = 68f
        setTextColor(Ui.TEXT)
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        includeFontPadding = false
    }
    header.addView(clockView)

    val metaRow = Ui.row(this)
    val dot = View(this).apply {
        background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(accent)
        }
        layoutParams = LinearLayout.LayoutParams(Ui.dp(this@buildDrawer, 7f), Ui.dp(this@buildDrawer, 7f))
            .apply { marginEnd = Ui.dp(this@buildDrawer, 10f) }
    }
    dateView = Ui.label(this, "", Ui.TEXT_DIM)
    batteryView = Ui.label(this, "", Ui.TEXT_DIM).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { marginStart = Ui.dp(this@buildDrawer, 14f) }
    }
    metaRow.addView(dot); metaRow.addView(dateView); metaRow.addView(batteryView)
    header.addView(Ui.spacer(this, 6))
    header.addView(metaRow)
    header.addView(Ui.spacer(this, 22))

    buildSearchField()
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

    adapter = buildAdapter()
    val itemClick = AdapterView.OnItemClickListener { _, _, pos, _ ->
        when (val row = rows.getOrNull(pos)) {
            is Row.App -> launchApp(row.entry)
            is Row.FolderRow -> showFolderPopup(row.folder)
            is Row.Action -> runAction(row)
            else -> {}
        }
    }
    val itemLong = AdapterView.OnItemLongClickListener { _, v, pos, _ ->
        if (premium && prefs.haptics) v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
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
        setAdapter(this@buildDrawer.adapter)
        onItemClickListener = itemClick
        onItemLongClickListener = itemLong
    }
    gridView = GridView(this).apply {
        numColumns = prefs.drawerColumns.coerceIn(3, 5)
        horizontalSpacing = Ui.dp(this@buildDrawer, 8f)
        verticalSpacing = Ui.dp(this@buildDrawer, 18f)
        isVerticalScrollBarEnabled = false
        setAdapter(this@buildDrawer.adapter)
        onItemClickListener = itemClick
        onItemLongClickListener = itemLong
    }
    content.addView(listView, FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    content.addView(gridView, FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

    // A shared AdapterView.emptyView can make both layouts visible on refresh.
    emptyResults = Ui.label(this, "No matching apps. Try initials or a shorter name.", Ui.TEXT_DIM)
    emptyResults.gravity = Gravity.CENTER
    content.addView(emptyResults)

    rail = buildRail()
    val railParams = FrameLayout.LayoutParams(
        Ui.dp(this, 30f), ViewGroup.LayoutParams.MATCH_PARENT,
        if (prefs.railOnLeft) Gravity.START else Gravity.END
    )
    content.addView(rail, railParams)

    bubble = TextView(this).apply {
        textSize = 30f
        setTextColor(Ui.TEXT)
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        gravity = Gravity.CENTER
        background = Ui.glass(this@buildDrawer, 28f, 0x40)
        visibility = View.GONE
    }
    content.addView(bubble, FrameLayout.LayoutParams(
        Ui.dp(this, 72f), Ui.dp(this, 72f), Gravity.CENTER))

    column.addView(Ui.spacer(this, 12))
    val dock = buildDock()
    column.addView(dock)
    fun showChrome(focused: Boolean) {
        val show = if (focused) View.GONE else View.VISIBLE
        header.visibility = if (compact) View.GONE else show
        extras.visibility = if (compact) View.GONE else show
        dock.visibility = show
    }

    showChrome(false)
    searchBox.setOnFocusChangeListener { _, focused -> showChrome(focused) }
    drawerView = column
}

internal fun MainActivity.applyDrawerVisibility() {
    val clean = cleanEnabled()
    drawerView?.visibility = if (!clean || drawerOpen) View.VISIBLE else View.GONE
    cleanView?.visibility = if (clean && !drawerOpen) View.VISIBLE else View.GONE
}

internal fun MainActivity.openDrawer() {
    if (drawerOpen) return
    drawerOpen = true
    weatherScene?.stop() // animation pauses while drawer is open
    prefs.cleanHintCount = prefs.cleanHintCount + 1
    applyDrawerVisibility()
    if (premium) drawerView?.let { Ui.entrance(it, true) }
}

internal fun MainActivity.closeDrawer() {
    resetSearch()
    drawerOpen = false
    applyDrawerVisibility()
    updateClock()
    maybeRefreshWeather()
    updateWeatherScene()
    if (premium) cleanView?.let { Ui.entrance(it, true) }
}

/** Focus mode chips: Sab / Study / Work / Sleep / Family. */
internal fun MainActivity.buildFocusChips(): View {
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
            background = Ui.glass(this@buildFocusChips, 14f, if (selected) 0x38 else 0x12)
            setPadding(Ui.dp(this@buildFocusChips, 16f), Ui.dp(this@buildFocusChips, 9f),
                Ui.dp(this@buildFocusChips, 16f), Ui.dp(this@buildFocusChips, 9f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = Ui.dp(this@buildFocusChips, 8f) }
            setOnClickListener {
                prefs.focusMode = mode.id
                if (premium && prefs.haptics) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                buildUi()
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
internal fun MainActivity.buildInfoCard(): View {
    val card = TextView(this).apply {
        textSize = if (prefs.seniorMode) 16f else 13.5f
        setTextColor(Ui.TEXT)
        background = Ui.glass(this@buildInfoCard, 18f, 0x16)
        setPadding(Ui.dp(this@buildInfoCard, 18f), Ui.dp(this@buildInfoCard, 13f),
            Ui.dp(this@buildInfoCard, 18f), Ui.dp(this@buildInfoCard, 13f))
        setOnClickListener {
            when (cardIndex % 3) {
                1 -> startActivity(Intent(this@buildInfoCard, RukoActivity::class.java))
                2 -> openTrain()
                else -> { cardIndex++; updateInfoCard() }
            }
            if (cardIndex % 3 != 0) { /* opened something */ }
        }
        setOnLongClickListener { cardIndex++; updateInfoCard(); true }
    }
    infoCard = card
    updateInfoCard()
    return card
}

internal fun MainActivity.updateInfoCard() {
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

internal fun MainActivity.buildDock(): View {
    val dock = Ui.row(this).apply {
        background = Ui.glass(this@buildDock, 24f)
        setPadding(Ui.dp(this@buildDock, 8f), Ui.dp(this@buildDock, 6f),
            Ui.dp(this@buildDock, 8f), Ui.dp(this@buildDock, 6f))
    }
    fun dockButton(text: String, accentText: Boolean, action: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text.uppercase()
            textSize = 12f
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            setTextColor(if (accentText) accent else Ui.TEXT)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(0, Ui.dp(this@buildDock, 12f), 0, Ui.dp(this@buildDock, 12f))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { action() }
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

internal fun MainActivity.buildRail(): LinearLayout {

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
                    if (premium && prefs.haptics) v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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

internal fun MainActivity.showBubble(letter: String) {
    bubble.text = letter
    bubble.visibility = View.VISIBLE
    if (premium) {
        bubble.alpha = 0f
        bubble.scaleX = 0.85f; bubble.scaleY = 0.85f
        bubble.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(130).start()
    } else bubble.alpha = 1f
}

internal fun MainActivity.hideBubbleSoon() {
    handler.postDelayed({
        if (premium) bubble.animate().alpha(0f).setDuration(180)
            .withEndAction { bubble.visibility = View.GONE }.start()
        else bubble.visibility = View.GONE
    }, 450)
}

internal fun MainActivity.updateRail(positions: Map<String, Int>) {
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

internal fun MainActivity.scrollToLetter(letter: String) {
    val pos = railPositions[letter] ?: return
    val target: AbsListView = if (prefs.gridMode) gridView else listView
    target.setSelection(pos)
}

internal fun MainActivity.rebuildRows() {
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
        searchRows(visible, pinned)
    }
    updateRail(sections)
    adapter.notifyDataSetChanged()
    updateListMode()
    if (query.isEmpty()) updateInfoCard()
}

internal fun MainActivity.updateListMode() {
    emptyResults.visibility = if (rows.isEmpty() && query.isNotEmpty()) View.VISIBLE else View.GONE
    listView.visibility = if (rows.isEmpty() || prefs.gridMode) View.GONE else View.VISIBLE
    gridView.visibility = if (rows.isNotEmpty() && prefs.gridMode) View.VISIBLE else View.GONE
}
