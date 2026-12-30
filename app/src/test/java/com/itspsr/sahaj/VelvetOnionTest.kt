package com.itspsr.sahaj

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.7.0: .onion routing logic + readable accents (pure, no Android). */
class VelvetOnionTest {

    @Test fun onionDetection() {
        assertTrue(VelvetOnion.isOnionUrl("http://abcdefghijklmnop.onion/"))
        assertTrue(VelvetOnion.isOnionUrl("http://sub.example.onion/path?q=1"))
        assertFalse(VelvetOnion.isOnionUrl("https://example.com/"))
        assertFalse(VelvetOnion.isOnionUrl("https://onion.example.com/"))
        assertTrue(VelvetOnion.isOnionInput("abcdefghijklmnop.onion"))
        assertTrue(VelvetOnion.isOnionInput("https://abcdefghijklmnop.onion/page"))
        assertFalse(VelvetOnion.isOnionInput("duckduckgo.com"))
    }

    @Test fun normalizeAddress() {
        val home = "https://duckduckgo.com/"
        assertEquals(home, VelvetOnion.normalizeAddress("  ", home))
        assertEquals("http://abcdefghijklmnop.onion",
            VelvetOnion.normalizeAddress("abcdefghijklmnop.onion", home))
        assertEquals("http://abcdefghijklmnop.onion/page",
            VelvetOnion.normalizeAddress("https://abcdefghijklmnop.onion/page", home))
        assertEquals("https://example.com",
            VelvetOnion.normalizeAddress("example.com", home))
        assertTrue(VelvetOnion.normalizeAddress("sahaj launcher", home)
            .startsWith("https://duckduckgo.com/?q="))
    }

    @Test fun socksRequestShape() {
        val req = VelvetOnion.socksConnectRequest("example.onion", 80)
        // greeting
        assertEquals(5, req[0].toInt()); assertEquals(1, req[1].toInt())
        assertEquals(0, req[2].toInt())
        // CONNECT, domain atyp
        assertEquals(5, req[3].toInt()); assertEquals(1, req[4].toInt())
        assertEquals(3, req[6].toInt())
        assertEquals(13, req[7].toInt())
        assertEquals("example.onion", String(req, 8, 13, Charsets.UTF_8))
        assertEquals(0, req[21].toInt()); assertEquals(80, req[22].toInt())
    }

    @Test fun parseHeadAndDechunk() {
        val (status, headers) = VelvetOnion.parseHead(
            "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\n" +
                "Transfer-Encoding: chunked")
        assertEquals(200, status)
        assertEquals("text/html; charset=utf-8", headers["content-type"])
        val chunked = "5\r\nhello\r\n6\r\n world\r\n0\r\n\r\n"
            .toByteArray(Charsets.US_ASCII)
        assertEquals("hello world",
            String(VelvetOnion.dechunk(chunked), Charsets.US_ASCII))
    }

    @Test fun readableAccentContrastAndNoPinkClip() {
        fun lin(v: Int): Double {
            val x = v / 255.0
            return if (x <= 0.03928) x / 12.92
            else Math.pow((x + 0.055) / 1.055, 2.4)
        }
        for (wp in Data100.wallpapersForPicker) {
            val a = Data100.readableAccent(wp.glowColor)
            val r = (a shr 16) and 0xFF
            val g = (a shr 8) and 0xFF
            val b = a and 0xFF
            assertTrue("channel clip ${wp.name}", r <= 242 && g <= 242 && b <= 242)
            val lum = 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
            val contrast = (lum + 0.05) / 0.055
            assertTrue("contrast ${wp.name} = $contrast", contrast >= 4.5)
        }
    }

    @Test fun classicCatalogueIsFree() {
        assertEquals(112, Data100.wallpapersForPicker.size)
        assertEquals(100, Data100.themes.size)
        assertEquals(100, Data100.themes.count { ProGate.themeFree(it.id) })
        assertEquals(112, Data100.wallpapersForPicker.count { ProGate.wallpaperFree(it.id) })
        // theme names distinct
        assertEquals(100, Data100.themes.map { it.name }.distinct().size)
    }
}
