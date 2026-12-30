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

class PanelActivity : PanelBase() {
    override fun addActions(root: LinearLayout) {
        root.addView(row("Manage notification access") {
            try { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(this,"Open Notification access in Android Settings",Toast.LENGTH_LONG).show() }
        })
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

    override fun refresh() {
        if (isFinishing) return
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
