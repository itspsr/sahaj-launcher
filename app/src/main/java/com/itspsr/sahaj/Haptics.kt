package com.itspsr.sahaj

import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Premium haptic language (v0.7.0): subtle, consistent, never excessive.
 * Uses view haptics — no VIBRATE permission needed. Respects the system
 * haptic-feedback setting and the user's Sahaj level:
 * 0 = Off, 1 = Subtle (long-press + denial only), 2 = On (all).
 */
object Haptics {

    enum class Kind { TAP, LONG_PRESS, TICK, TOGGLE, DENIED, LAUNCH }

    fun perform(view: View, prefs: Prefs, kind: Kind) {
        val level = prefs.hapticLevel
        if (level == 0) return
        if (level == 1 && kind != Kind.LONG_PRESS && kind != Kind.DENIED) return
        try {
            val systemOn = Settings.System.getInt(
                view.context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED, 1
            ) != 0
            if (!systemOn) return
        } catch (_: Exception) { /* assume on */ }
        val constant = when (kind) {
            Kind.TAP -> HapticFeedbackConstants.KEYBOARD_TAP
            Kind.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
            Kind.TICK -> HapticFeedbackConstants.CLOCK_TICK
            Kind.TOGGLE -> HapticFeedbackConstants.KEYBOARD_TAP
            Kind.DENIED -> HapticFeedbackConstants.REJECT
            Kind.LAUNCH -> HapticFeedbackConstants.VIRTUAL_KEY
        }
        try {
            view.performHapticFeedback(
                constant,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            )
        } catch (_: Exception) { /* haptics are never worth a crash */ }
    }
}
