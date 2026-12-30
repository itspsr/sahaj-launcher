package com.itspsr.sahaj

import android.app.Activity
import android.app.KeyguardManager
import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.lang.ref.WeakReference

/** Never retain notification history. Read the active list only while the panel is visible. */
class PanelListener : NotificationListenerService() {
    companion object {
        var active: PanelListener? = null
            private set
        var observer = WeakReference<PanelActivity>(null)
    }
    override fun onListenerConnected() {
        active = this
        observer.get()?.refresh()
    }
    override fun onNotificationPosted(sbn: StatusBarNotification) { observer.get()?.refresh() }
    override fun onNotificationRemoved(sbn: StatusBarNotification) { observer.get()?.refresh() }
    override fun onListenerDisconnected() {
        if (active === this) active = null
        observer.get()?.refresh()
    }
    override fun onDestroy() {
        onListenerDisconnected()
        super.onDestroy()
    }
}

class PanelActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var list: ScrollView
    private lateinit var cards: LinearLayout
    private var ink = Color.WHITE
    private var tile = Color.DKGRAY
    private fun dp(n: Int) = Ui.dp(this, n.toFloat())

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        prefs = Prefs(this)
        drawPanel()
    }

    private fun row(label: String, onTap: (() -> Unit)? = null) = TextView(this).apply {
        text = label
        setTextColor(ink)
        textSize = 15f
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(50)
        setPadding(dp(16),dp(12),dp(16),dp(12))
        background = GradientDrawable().apply {
            setColor(tile)
            cornerRadius = dp(18).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(8) }
        if (onTap != null) setOnClickListener { onTap() }
    }

    private fun drawPanel() {
        val mode = prefs.panelStyle
        ink = if (mode == 3) 0xFF141720.toInt() else Color.WHITE
        tile = intArrayOf(0xFF334569.toInt(),0xFF272932.toInt(),0xFF111111.toInt(),Color.WHITE)[mode]
        val bg = intArrayOf(0xFF182747.toInt(),0xFF15161B.toInt(),Color.BLACK,0xFFEDEFF5.toInt())[mode]
        val root = Ui.column(this).apply {
            setBackgroundColor(bg)
            setPadding(dp(16),dp(20),dp(16),dp(8))
        }
        root.addView(row("‹   Notifications") { finish() }.apply { textSize = 21f })
        val modes = Ui.row(this)
        Studio.panels.forEachIndexed { i, name ->
            modes.addView(row(name) {
                prefs.panelStyle = i
                drawPanel()
            }.apply {
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(0,0,0,0)
                if (mode == i) {
                    isSelected = true
                    setBackgroundColor(0xFFFFD58C.toInt())
                    setTextColor(Color.BLACK)
                }
                layoutParams = LinearLayout.LayoutParams(0,dp(48),1f).apply {
                    marginEnd = dp(3)
                    bottomMargin = dp(12)
                }
            })
        }
        root.addView(modes)
        cards = Ui.column(this)
        list = ScrollView(this).apply { addView(cards) }
        root.addView(list,LinearLayout.LayoutParams(-1,0,1f))
        root.addView(row("Manage notification access") {
            try { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(this,"Open Notification access in Android Settings",Toast.LENGTH_LONG).show() }
        })
        setContentView(root)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        PanelListener.observer = WeakReference(this)
        refresh()
    }
    override fun onPause() {
        PanelListener.observer.clear()
        cards.removeAllViews()
        super.onPause()
    }

    fun refresh() {
        if (!::cards.isInitialized || isFinishing) return
        cards.removeAllViews()
        if (getSystemService(KeyguardManager::class.java)?.isDeviceLocked == true) return
        val listener = PanelListener.active
        val entries = try { listener?.activeNotifications } catch (_: SecurityException) { null }
        if (entries == null) {
            cards.addView(row("Optional access lets Sahaj show and open your current notifications here. Nothing is saved or sent. You can keep using Home without it."))
            return
        }
        val visible = entries.filter { it.user == android.os.Process.myUserHandle() &&
            it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }.sortedByDescending { it.postTime }
        if (visible.isEmpty()) cards.addView(row("No current notifications"))
        for (item in visible) {
            val notification = item.notification
            val name = try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(item.packageName,0)).toString() }
                catch (_: Exception) { item.packageName }
            val detail = if (notification.visibility == Notification.VISIBILITY_SECRET) "Content hidden"
                else listOf(Notification.EXTRA_TITLE,Notification.EXTRA_TEXT).mapNotNull {
                    notification.extras?.getCharSequence(it)?.toString()?.take(180)
                }.joinToString("\n")
            val action = notification.contentIntent
            val tap: (() -> Unit)? = if (action == null) null else ({
                try { action.send(); finish() }
                catch (_: PendingIntent.CanceledException) { refresh() }
            })
            cards.addView(row(listOf(name, detail).filter { it.isNotBlank() }.joinToString("\n"),tap))
        }
    }
}
