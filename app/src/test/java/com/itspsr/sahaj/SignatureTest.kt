package com.itspsr.sahaj

import org.junit.Assert.*
import org.junit.Test

class SignatureTest {
    @Test fun homeGeometry() {
        assertEquals(63, Customise.homeIconSize(360,800,0))
        assertEquals(72, Customise.homeIconSize(400,850,72))
        assertEquals(54, Customise.homeIconSize(800,360,88))
        assertEquals(70, Customise.homeIconSize(320,720,88))
        assertEquals("Home row · 1", Customise.slotName(4))
        assertEquals("Dock · 4", Customise.slotName(3))
    }
    @Test fun wrapsInBothDirections() {
        assertEquals(2, SignatureLogic.page(0,-1,3))
        assertEquals(0, SignatureLogic.page(2,1,3))
    }
    @Test fun handlesRemovedWidgets() {
        assertEquals(0, SignatureLogic.page(4,0,0))
        assertEquals(1, SignatureLogic.page(9,0,2))
        assertEquals(0, SignatureLogic.page(-1,-1,1))
    }
    @Test fun motionRequiresEveryCondition() {
        for (mask in 0..15) assertEquals(mask == 7, SignatureLogic.animate(
            mask and 1 != 0, mask and 2 != 0, mask and 4 != 0, mask and 8 != 0))
    }
    @Test fun handlesBatteryScaleAndCharging() {
        assertEquals("Charging  ·  50%", SignatureLogic.power(1,2,true))
        assertEquals("Fully charged", SignatureLogic.power(100,100,true))
        assertEquals("Battery  ·  30%", SignatureLogic.power(3,10,false))
        assertEquals("Battery unavailable", SignatureLogic.power(2,0,true))
    }
}
