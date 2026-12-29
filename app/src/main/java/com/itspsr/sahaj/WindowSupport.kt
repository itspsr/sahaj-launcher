package com.itspsr.sahaj

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedDispatcher

internal fun Activity.fitContent() {
    if (Build.VERSION.SDK_INT < 30) return // legacy decor fits system bars
    window.setDecorFitsSystemWindows(false)
    val content = findViewById<View>(android.R.id.content) ?: return
    content.setOnApplyWindowInsetsListener { view, insets ->
        val safe = insets.getInsets(WindowInsets.Type.systemBars() or
            WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
        view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
        WindowInsets.CONSUMED
    }
    content.requestApplyInsets()
}

internal fun Activity.handleBack(progress: (Float) -> Unit = {}, commit: () -> Unit) {
    if (Build.VERSION.SDK_INT < 33) return
    val priority = OnBackInvokedDispatcher.PRIORITY_DEFAULT
    if (Build.VERSION.SDK_INT >= 34) {
        onBackInvokedDispatcher.registerOnBackInvokedCallback(priority, object : OnBackAnimationCallback {
            override fun onBackStarted(backEvent: BackEvent) = progress(0f)
            override fun onBackProgressed(backEvent: BackEvent) = progress(backEvent.progress)
            override fun onBackCancelled() = progress(0f)
            override fun onBackInvoked() {
                progress(0f)
                commit()
            }
        })
    } else onBackInvokedDispatcher.registerOnBackInvokedCallback(priority) { commit() }
}
