package com.itspsr.sahaj

import org.junit.Assert.*
import org.junit.Test

class WindowPolicyTest {
    @Test fun backClearsThenClosesAndNeverExitsHome() {
        assertEquals(HomeBack.CLEAR, WindowPolicy.back(true, true, true))
        assertEquals(HomeBack.CLOSE, WindowPolicy.back(false, true, true))
        assertEquals(HomeBack.STAY, WindowPolicy.back(false, false, true))
        assertEquals(HomeBack.STAY, WindowPolicy.back(false, true, false))
    }

    @Test fun adaptToWindowInsteadOfDeviceName() {
        assertFalse(WindowPolicy.twoColumns(411, 891))
        assertFalse(WindowPolicy.twoColumns(599, 400))
        assertTrue(WindowPolicy.twoColumns(720, 980))
        assertTrue(WindowPolicy.twoColumns(640, 360))
        assertFalse(WindowPolicy.compact(540))
    }
}
