package com.itspsr.sahaj

/** Index only the alphabetical section, never a pinned copy of an app. */
object DrawerLogic {
    fun section(label: String): String =
        label.trimStart().firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' }
            ?.toString() ?: "#"

    fun index(labels: List<String>, offset: Int): Map<String, Int> {
        val positions = linkedMapOf<String, Int>()
        labels.forEachIndexed { i, label -> positions.putIfAbsent(section(label), offset + i) }
        return positions
    }

    fun profileKey(component: String, serial: Long?): String =
        if (serial == null) component else "$component@$serial"

    fun visible(key: String, hidden: Set<String>): Boolean =
        key !in hidden && key.substringBefore('@') !in hidden
}
