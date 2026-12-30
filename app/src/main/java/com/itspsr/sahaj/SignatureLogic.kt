package com.itspsr.sahaj

object SignatureLogic {
    fun page(current: Int, delta: Int, count: Int) =
        if (count <= 0) 0 else Math.floorMod(current.coerceIn(0, count - 1) + delta, count)

    fun animate(premium: Boolean, visible: Boolean, enabled: Boolean, powerSave: Boolean) =
        premium && visible && enabled && !powerSave

    fun power(level: Int, scale: Int, charging: Boolean): String {
        if (scale <= 0 || level < 0) return "Battery unavailable"
        val pct = (level * 100L / scale).coerceIn(0L, 100L)
        return when {
            pct == 100L -> "Fully charged"
            charging -> "Charging  ·  $pct%"
            else -> "Battery  ·  $pct%"
        }
    }
}
