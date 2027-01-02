package com.itspsr.sahaj

import org.junit.Assert.*
import org.junit.Test

class StudioTest {
    @Test fun studioIsFreeAndStable() {
        assertEquals(12, Studio.looks.map { it.id }.distinct().size)
        for (look in Studio.looks) {
            assertTrue(ProGate.themeFree(look.id))
            assertTrue(ProGate.wallpaperFree(look.id))
            assertTrue(ProGate.iconStyleFree(look.shape,0))
            assertTrue(ProGate.clockFree(look.clock))
            assertTrue(ProGate.searchBarStyleFree(look.bar))
            assertEquals(look.name,Data100.wallpaperById(look.id).name)
            assertTrue(look.motion in Studio.motions.indices)
        }
    }
    @Test fun classicSelectionsStillResolve() {
        Data100.allWallpapers.forEach { assertEquals(it,Data100.wallpaperById(it.id)) }
        assertEquals(4,Studio.panels.distinct().size)
        assertEquals(4,Studio.motions.distinct().size)
        assertEquals(12,Studio.papers.map { it.topColor to it.glowColor }.distinct().size)
    }
}
