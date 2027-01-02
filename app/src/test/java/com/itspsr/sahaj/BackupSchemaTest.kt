package com.itspsr.sahaj

import org.junit.Assert.*
import org.junit.Test

class BackupSchemaTest {
    private fun parse(fields: String, version: Int = 9) =
        BackupSchema.decode("""{"app":"sahaj-launcher","version":$version,"prefs":{$fields}}""")
    @Test fun oldSlotsAndFoldersMigrate() {
        val result = parse(""""home_fav_slots":"a\nb\nc\nd\ne","folders":"folder","hidden":["foo"]""",6)
        assertEquals(listOf("a","b","c","d","e","","",""),Customise.decodeFavSlots(result["home_fav_slots"] as String))
        assertEquals(setOf("foo"),result["hidden"])
        assertEquals("folder",result["folders"])
    }
    @Test fun rejectBeforeApplying() {
        for (bad in listOf(""""grid":"true"""",""""drawer_columns":0""",""""hidden":[1]""",""""icon_shape":99""")) {
            assertTrue(runCatching { parse(""""home_fav_on":true,$bad""") }.isFailure)
        }
        assertTrue(runCatching { parse("",10) }.isFailure)
        assertTrue(runCatching { BackupSchema.read(ByteArray(BackupSchema.LIMIT+1).inputStream()) }.isFailure)
    }
    @Test fun deviceStateStaysLocal() {
        for (name in listOf("license_key","license_instance_id","license_last_validated","license_activated_at","pro_test_unlock")) {
            assertFalse(BackupSchema.portable(name))
        }
        assertEquals(mapOf("grid" to true),parse(""""license_key":"fake","pro_test_unlock":true,"launch:x":2,"home_widgets":"5:1","grid":true"""))
    }
}
