package com.rotarynairobis.app

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class StaticPagesTest {

    private fun getAssetFile(fileName: String): File {
        val file1 = File("src/main/assets/$fileName")
        if (file1.exists()) return file1
        val file2 = File("app/src/main/assets/$fileName")
        if (file2.exists()) return file2
        return file1 // fallback to show failure in assertion if neither exists
    }

    @Test
    fun testGetInitials_variousFormats() {
        assertEquals("IK", getInitials("Rtn Insight King'ori"))
        assertEquals("RK", getInitials("Rtn Dr. Rasik Kantaria"))
        assertEquals("FN", getInitials("Rtn Fortune Nyakoe"))
        assertEquals("CN", getInitials("Rtn Catherine Ngengi"))
        assertEquals("JD", getInitials("John Doe"))
        assertEquals("A", getInitials("Rtn Albert"))
        assertEquals("", getInitials("   "))
    }

    @Test
    fun testRotaryBasicsJsonStructure() {
        val file = getAssetFile("rotary-basics.json")
        assertTrue("rotary-basics.json should exist in assets", file.exists())
        val content = file.readText()
        val json = JSONObject(content)
        assertNotNull(json.getString("welcomeTitle"))
        assertNotNull(json.getString("welcomeMessage"))
        val fourWay = json.getJSONArray("fourWayTest")
        assertEquals(4, fourWay.length())
        assertEquals("Is it the TRUTH?", fourWay.getJSONObject(0).getString("question"))
    }

    @Test
    fun testRcnsProfileJsonStructure() {
        val file = getAssetFile("rcns-profile.json")
        assertTrue("rcns-profile.json should exist in assets", file.exists())
        val content = file.readText()
        val json = JSONObject(content)
        assertNotNull(json.getString("welcomeTitle"))
        assertEquals("Chartered 1963", json.getString("charterBadge"))
        val members = json.getJSONArray("members")
        assertTrue(members.length() > 0)
    }

    @Test
    fun testRiHistoryJsonStructure() {
        val file = getAssetFile("ri-history.json")
        assertTrue("ri-history.json should exist in assets", file.exists())
        val content = file.readText()
        val json = JSONObject(content)
        assertNotNull(json.getString("pageTitle"))
        val mottos = json.getJSONObject("mottos")
        assertEquals("Service Above Self", mottos.getString("collinsMotto"))
    }
}
