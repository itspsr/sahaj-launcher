package com.itspsr.sahaj

import org.junit.Assert.*
import org.junit.Test

class DrawerLogicTest {
    @Test fun railSkipsPinnedRowsAndAbsentLetters() {
        assertEquals(mapOf("#" to 5, "A" to 7, "Z" to 9),
            DrawerLogic.index(listOf("123", "खोज", " alpha", "Apps", "Zoom"), 5))
        assertTrue(DrawerLogic.index(emptyList(), 3).isEmpty())
    }

    @Test fun profileKeysKeepLegacyPrivacy() {
        val personal = DrawerLogic.profileKey("pkg/Main", null)
        val work = DrawerLogic.profileKey("pkg/Main", 12L)
        assertEquals("pkg/Main", personal)
        assertNotEquals(personal, work)
        assertFalse(DrawerLogic.visible(work, setOf(personal)))
        assertFalse(DrawerLogic.visible(work, setOf(work)))
        assertTrue(DrawerLogic.visible(personal, setOf(work)))
    }

    @Test fun initialsPunctuationAndHinglish() {
        assertTrue(SearchAliases.matches("Google-Pay", "gp"))
        assertTrue(SearchAliases.matches("Google Pay", "googlepay"))
        assertTrue(SearchAliases.matches("Gallery", "open  photo wala"))
        assertFalse(SearchAliases.matches("Chrome", "networking"))
        assertFalse(SearchAliases.matches("Maps", "-"))
    }

    @Test fun keypadRanksLiteralMatchesFirst() {
        val score = SearchAliases.matcher("9428")
        assertTrue(score("WhatsApp") > 0)
        assertTrue(score("9428") > score("WhatsApp"))
        assertEquals(-1, score("Camera"))
        assertFalse(SearchAliases.matches("WhatsApp", "9"))
    }
}
