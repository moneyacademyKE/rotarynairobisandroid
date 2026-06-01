package com.rotarynairobis.app

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SyncServiceTest {

    @Test
    fun testOptNullableString() {
        val json = JSONObject("""{ "valid": "hello", "nullVal": null }""")
        with(SyncService) {
            assertEquals("hello", json.optNullableString("valid"))
            assertNull(json.optNullableString("nullVal"))
            assertNull(json.optNullableString("missing"))
        }
    }

    @Test
    fun testOptRetraction() {
        val json = JSONObject("""{ "boolTrue": true, "boolFalse": false, "numOne": 1, "numZero": 0, "nullVal": null }""")
        with(SyncService) {
            assertEquals(1L, json.optRetraction("boolTrue"))
            assertEquals(0L, json.optRetraction("boolFalse"))
            assertEquals(1L, json.optRetraction("numOne"))
            assertEquals(0L, json.optRetraction("numZero"))
            assertEquals(0L, json.optRetraction("nullVal"))
            assertEquals(0L, json.optRetraction("missing"))
        }
    }
}
