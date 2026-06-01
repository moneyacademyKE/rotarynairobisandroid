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

    @Test
    fun testBuildSyncUrl() {
        val baseUrl = "https://rotarynairobis.com/api/sync"
        
        // Test normal incremental sync with includeStatic default
        val url1 = SyncService.buildSyncUrl(baseUrl, 10L, 20L, since = null, includeStatic = true)
        assertEquals("https://rotarynairobis.com/api/sync?posts_tx_id=10&media_tx_id=20&include_static=true", url1)
        
        // Test incremental sync with includeStatic = false
        val url2 = SyncService.buildSyncUrl(baseUrl, 5L, 8L, since = null, includeStatic = false)
        assertEquals("https://rotarynairobis.com/api/sync?posts_tx_id=5&media_tx_id=8&include_static=false", url2)
        
        // Test fallback sync with since timestamp
        val url3 = SyncService.buildSyncUrl(baseUrl, 0L, 0L, since = "2026-06-01T12:00:00Z", includeStatic = false)
        assertEquals("https://rotarynairobis.com/api/sync?posts_tx_id=0&media_tx_id=0&since=2026-06-01T12%3A00%3A00Z&include_static=false", url3)
    }
}

