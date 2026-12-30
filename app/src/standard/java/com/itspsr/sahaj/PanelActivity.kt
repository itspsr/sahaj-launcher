package com.itspsr.sahaj

import android.content.Intent
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.Toast

class PanelActivity : PanelBase() {
    override fun addActions(root: LinearLayout) {
        root.addView(row("Back to Home") { finish() })
    }

    override fun refresh() {
        cards.removeAllViews()
        cards.addView(row("Standard edition does not read notifications. Swipe from the top edge to see Android notifications."))
        listOf("Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
            "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
            "Display" to Settings.ACTION_DISPLAY_SETTINGS,
            "Sound" to Settings.ACTION_SOUND_SETTINGS).forEach { (name, action) ->
            cards.addView(row(name) {
                try { startActivity(Intent(action)) }
                catch (_: Exception) { Toast.makeText(this, "Open Android settings", Toast.LENGTH_SHORT).show() }
            })
        }
    }
}
