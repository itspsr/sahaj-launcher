package com.itspsr.sahaj

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Flip Classic clock: digit split, flip trigger, flap maths, gating. */
class FlipClassicTest {

    @Test
    fun flipTilesSplitHourAndMinute24h() {
        assertEquals("09" to "41", Customise.flipTiles(9, 41, is24Hour = true))
        assertEquals("00" to "00", Customise.flipTiles(0, 0, is24Hour = true))
        assertEquals("23" to "59", Customise.flipTiles(23, 59, is24Hour = true))
    }

    @Test
    fun flipTilesSplitHourAndMinute12h() {
        assertEquals("9" to "41", Customise.flipTiles(21, 41, is24Hour = false))
        assertEquals("12" to "05", Customise.flipTiles(0, 5, is24Hour = false))
        assertEquals("12" to "30", Customise.flipTiles(12, 30, is24Hour = false))
        assertEquals("1" to "07", Customise.flipTiles(13, 7, is24Hour = false))
    }

    @Test
    fun flipAnimatesOnlyWhenACardChanges() {
        // Minute tick: animate.
        assertTrue(Customise.flipShouldAnimate("09", "41", "09", "42"))
        // Hour rollover: animate.
        assertTrue(Customise.flipShouldAnimate("09", "59", "10", "00"))
        // Same time re-drawn: no animation.
        assertFalse(Customise.flipShouldAnimate("09", "41", "09", "41"))
        // First draw / style switch (no previous value): no animation.
        assertFalse(Customise.flipShouldAnimate("", "", "09", "41"))
        assertFalse(Customise.flipShouldAnimate("", "41", "09", "42"))
    }

    @Test
    fun onlyTheChangedCardFlips() {
        assertEquals(false to true,
            Customise.flipCardsChanged("09", "41", "09", "42"))
        assertEquals(true to true,
            Customise.flipCardsChanged("09", "59", "10", "00"))
        assertEquals(false to false,
            Customise.flipCardsChanged("09", "41", "09", "41"))
    }

    @Test
    fun flapScaleFoldsThenUnfolds() {
        assertEquals(1f, Customise.flipFlapScaleY(0f), 0.001f)
        assertEquals(0.5f, Customise.flipFlapScaleY(0.25f), 0.001f)
        assertEquals(0f, Customise.flipFlapScaleY(0.5f), 0.001f)
        assertEquals(0.5f, Customise.flipFlapScaleY(0.75f), 0.001f)
        assertEquals(1f, Customise.flipFlapScaleY(1f), 0.001f)
        // Out-of-range progress is clamped, never negative scale.
        assertEquals(1f, Customise.flipFlapScaleY(-0.5f), 0.001f)
        assertEquals(1f, Customise.flipFlapScaleY(1.5f), 0.001f)
        assertTrue(Customise.flipIsFolding(0.25f))
        assertFalse(Customise.flipIsFolding(0.5f))
        assertFalse(Customise.flipIsFolding(0.9f))
    }

    @Test
    fun flipClassicIsFreeAndCountStaysTen() {
        assertEquals("Flip Classic", Customise.clockStyleName(Customise.CLOCK_FLIP))
        assertEquals(10, Customise.CLOCK_STYLE_NAMES.size)
        assertEquals(10, ProGate.TOTAL_CLOCK_STYLES)
        assertEquals(2, ProGate.FREE_CLOCK_STYLES)
        assertTrue(ProGate.clockFree(Customise.CLOCK_FLIP))
        assertTrue(ProGate.clockAllowed(isPro = false, Customise.CLOCK_FLIP))
        assertEquals(2, ProGate.clockStyleCount(isPro = false))
        assertEquals(10, ProGate.clockStyleCount(isPro = true))
    }
}
