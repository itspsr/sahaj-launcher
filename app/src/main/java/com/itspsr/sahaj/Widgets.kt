package com.itspsr.sahaj

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Scrollable widget stack under the clock (max 3 app widgets). */
internal fun MainActivity.buildWidgetArea(): View {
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
    if (prefs.builtInCards) {
        col.addView(TextView(this).apply {
            textSize = 13.5f * fontScale()
            setTextColor(Ui.TEXT)
            background = Ui.glass(this@buildWidgetArea, 18f, 0x16)
            setPadding(Ui.dp(this@buildWidgetArea, 18f), Ui.dp(this@buildWidgetArea, 13f),
                Ui.dp(this@buildWidgetArea, 18f), Ui.dp(this@buildWidgetArea, 13f))
            text = builtInCardText()
            setOnClickListener {
                cardIndex++
                text = builtInCardText()
                if (cardIndex % 3 == 1) startActivity(
                    Intent(this@buildWidgetArea, RukoActivity::class.java))
                if (cardIndex % 3 == 2) openTrain()
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = Ui.dp(this@buildWidgetArea, 10f) }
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
            background = Ui.glass(this@buildWidgetArea, 20f, 0x10)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this@buildWidgetArea, heightDp.toFloat())
            ).apply { bottomMargin = Ui.dp(this@buildWidgetArea, 10f) }
            setOnLongClickListener { showWidgetMenu(widgetId); true }
        }
        holder.addView(hostView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        col.addView(holder)
        holder.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            val width = right - left
            if (width > 0 && width != oldRight - oldLeft) {
                updateWidgetSize(widgetId, heightDp, (width / resources.displayMetrics.density).toInt())
            }
        }
    }
    return scroll
}

internal fun MainActivity.builtInCardText(): String = when (cardIndex % 3) {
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

internal fun MainActivity.updateWidgetSize(widgetId: Int, heightDp: Int, widthDp: Int) {
    try {
        val options = android.os.Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }
        widgetManager.updateAppWidgetOptions(widgetId, options)
    } catch (_: Exception) { }
}

internal fun MainActivity.showWidgetMenu(widgetId: Int) {
    showGlassMenu("Widget", listOf(
        "Size: Small" to { setWidgetSize(widgetId, 0) },
        "Size: Medium" to { setWidgetSize(widgetId, 1) },
        "Size: Large" to { setWidgetSize(widgetId, 2) },
        "Remove widget" to {
            try { widgetHost.deleteAppWidgetId(widgetId) } catch (_: Exception) { }
            prefs.homeWidgets = prefs.homeWidgets.filter { it.first != widgetId }
            applyPreferenceChanges()
            Toast.makeText(this, "Widget removed", Toast.LENGTH_SHORT).show()
        }
    ))
}

internal fun MainActivity.setWidgetSize(widgetId: Int, size: Int) {
    prefs.homeWidgets = prefs.homeWidgets.map {
        if (it.first == widgetId) it.first to size else it
    }
    applyPreferenceChanges()
}

/** Long-press home -> Add widget -> system picker -> bind -> configure. */
internal fun MainActivity.addWidget() {
    if (prefs.homeWidgets.size >= 3) {
        Toast.makeText(this, "Home holds up to 3 widgets — remove one first",
            Toast.LENGTH_LONG).show()
        return
    }
    try {
        pendingWidgetId = widgetHost.allocateAppWidgetId()
        val pick = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(pick, MainActivity.REQ_WIDGET_PICK)
    } catch (_: Exception) {
        Toast.makeText(this, "Widget picker could not open on this phone",
            Toast.LENGTH_LONG).show()
    }
}

internal fun MainActivity.finishWidgetBind(widgetId: Int) {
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
            startActivityForResult(configure, MainActivity.REQ_WIDGET_CONFIGURE)
            return
        } catch (_: Exception) { /* fall through: add without configure */ }
    }
    commitWidget(widgetId)
}

internal fun MainActivity.commitWidget(widgetId: Int) {
    if (prefs.homeWidgets.none { it.first == widgetId }) {
        prefs.homeWidgets = prefs.homeWidgets + (widgetId to 1)
    }
    pendingWidgetId = -1
    applyPreferenceChanges()
    Toast.makeText(this, "Widget added to home", Toast.LENGTH_SHORT).show()
}

internal fun MainActivity.cancelPendingWidget() {
    if (pendingWidgetId >= 0) {
        try { widgetHost.deleteAppWidgetId(pendingWidgetId) } catch (_: Exception) { }
        pendingWidgetId = -1
    }
}
