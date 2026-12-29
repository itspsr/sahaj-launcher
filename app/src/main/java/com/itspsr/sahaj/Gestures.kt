package com.itspsr.sahaj

import android.content.Intent
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.AbsListView

// ---------- gestures ----------

internal fun MainActivity.attachGestures() {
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
                if (velocityY > 900) { expandNotifications(); return true }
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

internal fun MainActivity.runGestureAction(action: String) {
    when (action) {
        "velvet" -> openVelvet()
        "themes" -> startActivity(Intent(this, ThemesActivity::class.java))
        "pro" -> startActivity(Intent(this, ProActivity::class.java))
        "settings" -> startActivity(Intent(this, SettingsActivity::class.java))
        "search" -> { if (cleanEnabled() && !drawerOpen) openDrawer(); focusSearch() }
    }
}

/** Best-effort shade expand; silently no-ops where OEMs block it. */
internal fun MainActivity.expandNotifications() {
    try {
        val sb = getSystemService("statusbar")
        val clazz = Class.forName("android.app.StatusBarManager")
        val method = clazz.getMethod("expandNotificationsPanel")
        method.invoke(sb)
    } catch (_: Exception) { /* fail silently by design */ }
}

// ---------- data ----------
