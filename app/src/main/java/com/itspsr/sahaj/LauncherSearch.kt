package com.itspsr.sahaj

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

internal fun MainActivity.buildSearchField() {
    searchBox = EditText(this).apply {
        hint = if (prefs.seniorMode) "Search apps" else "Search apps — try \"photo\" or 250*4"
        textSize = 15f
        setTextColor(Ui.TEXT)
        setHintTextColor(Ui.TEXT_DIM)
        background = Ui.glass(this@buildSearchField, 18f)
        setPadding(Ui.dp(this@buildSearchField, 18f), Ui.dp(this@buildSearchField, 13f),
            Ui.dp(this@buildSearchField, 18f), Ui.dp(this@buildSearchField, 13f))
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
                listView.setSelection(0)
                gridView.setSelection(0)
                rebuildRows()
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
}

/**
 * Clean search pill — NO Google label/branding (v0.5): just a search
 * glyph, "Search" and a mic. Styles: White, Glass, Dark,
 * Floating Glass (raised, stronger shadow), Minimal Line
 * (transparent, hairline underline). Tap behaviour unchanged.
 */
internal fun MainActivity.buildSearchBar(): View {
    val style = prefs.searchBarStyle
    val bar = Ui.row(this).apply {
        background = when (style) {
            1, 4 -> Ui.glass(this@buildSearchBar, 30f, if (style == 4) 0x3D else 0x2A)
            2 -> android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = Ui.dp(this@buildSearchBar, 30f).toFloat()
                setColor(Color.argb(0xE6, 24, 24, 28))
                setStroke(1, Ui.HAIRLINE)
            }
            5 -> android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = Ui.dp(this@buildSearchBar, 6f).toFloat()
                setColor(Color.TRANSPARENT)
                setStroke(Ui.dp(this@buildSearchBar, 1f), Color.argb(0x66, 255, 255, 255))
            }
            else -> android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = Ui.dp(this@buildSearchBar, 30f).toFloat()
                setColor(Color.argb(0xF2, 255, 255, 255))
            }
        }
        setPadding(Ui.dp(this@buildSearchBar, 22f), Ui.dp(this@buildSearchBar, 15f),
            Ui.dp(this@buildSearchBar, 22f), Ui.dp(this@buildSearchBar, 15f))
        elevation = Ui.dp(this@buildSearchBar, if (style == 4) 14f else 6f).toFloat()
        if (style == 4) {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = Ui.dp(this@buildSearchBar, 14f)
                marginEnd = Ui.dp(this@buildSearchBar, 14f)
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
        minimumWidth = Ui.dp(this@buildSearchBar, 44f)
        gravity = Gravity.CENTER
        setOnClickListener { openDrawer() }
        textSize = 24f
        setTextColor(if (onWhite) 0xFF5F6368.toInt() else Ui.TEXT_DIM)
    })
    bar.addView(TextView(this).apply {
        text = "Search apps"
        isSingleLine = true
        ellipsize = android.text.TextUtils.TruncateAt.END
        textSize = 16.5f
        setTextColor(if (onWhite) 0xFF5F6368.toInt() else Ui.TEXT_DIM)
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    })
    bar.addView(TextView(this).apply {
        text = "Web"
        textSize = 14f
        setTextColor(if (onWhite) 0xFF5F6368.toInt() else Ui.TEXT)
        gravity = Gravity.CENTER
        minimumWidth = Ui.dp(this@buildSearchBar, 48f)
        setOnClickListener { openGoogleSearch() }
    })
    bar.addView(TextView(this).apply {
        text = "🎤"
        textSize = 17f
        gravity = Gravity.CENTER
        setPadding(Ui.dp(this@buildSearchBar, 10f), 0, 0, 0)
        contentDescription = "Voice search"
        setOnClickListener { openVoiceSearch() }
    })
    return bar
}

internal fun MainActivity.openGoogleSearch() {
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

internal fun MainActivity.openVoiceSearch() {
    try {
        startActivity(Intent("android.speech.action.WEB_SEARCH")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        openGoogleSearch()
    }
}

internal fun MainActivity.resetSearch() {
    if (searchBox.hasFocus()) {
        getSystemService(android.view.inputmethod.InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(searchBox.windowToken, 0)
        root.requestFocus()
    }
    if (searchBox.text.isNotEmpty()) searchBox.setText("")
}

internal fun MainActivity.openTrain() {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://trainkahahai.live")))
    } catch (_: Exception) {
        openVelvet()
    }
}

internal fun MainActivity.runAction(row: Row.Action) {
    when (row.kind) {
        "calc" -> {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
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

internal fun MainActivity.focusSearch() {
    searchBox.requestFocus()
    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
    searchBox.post {
        if (searchBox.hasFocus()) imm.showSoftInput(searchBox,
            android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
    }
}

internal fun MainActivity.searchRows(visible: List<AppEntry>, pinned: Set<String>): List<Row> =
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
                    if (prefs.isPro()) "Open in Velvet" else "Open in Velvet · PRO",
                    query, "velvet",
                    if (q.startsWith("http")) query else "https://$query"))
        }
        val score = SearchAliases.preparedMatcher(query)
        visible
            .mapNotNull { entry ->
                val name = displayLabel(entry)
                val rank = score(labels.getOrPut(name) { SearchAliases.Label(name) })
                if (rank < 0) null else Row.App(entry, name, entry.component in pinned) to rank
            }
            .sortedByDescending { it.second }
            .forEach { add(it.first) }
    }
