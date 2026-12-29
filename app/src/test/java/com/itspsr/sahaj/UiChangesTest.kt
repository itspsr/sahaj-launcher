package com.itspsr.sahaj

import org.junit.Assert.*
import org.junit.Test

class UiChangesTest {
    private fun change(key: String) = UiChanges(emptyMap<String, Any>(), mapOf(key to 1), false)
    @Test fun localChangesKeepUnrelatedViews() {
        assertTrue(change("clock_style").home)
        assertFalse(change("clock_style").drawer)
        assertTrue(change("grid").drawer)
        assertFalse(change("grid").home)
        assertTrue(change("rename:pkg").dock)
        assertTrue(change("launch:pkg").rows)
        assertFalse(change("launch:pkg").home)
        assertFalse(change("weather_cache").rows)
        assertTrue(UiChanges(mapOf("home_widgets" to "123"), emptyMap<String, Any>(), false).home)
    }

    @Test fun preparedLabelsRetainRankingAcrossQueries() {
        val label = SearchAliases.Label("Google Pay")
        for ((q, score) in mapOf("Google Pay" to 100, "goo" to 90, "pay" to 80, "oog" to 70,
                "googlep" to 65, "gp" to 50, "466" to 45, "zz" to -1)) {
            assertEquals(q, score, SearchAliases.preparedMatcher(q)(label))
        }
    }
}
