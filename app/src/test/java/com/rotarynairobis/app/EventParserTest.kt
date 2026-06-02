package com.rotarynairobis.app

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class EventParserTest {

    @Test
    fun testParseEventDate_explicitDate() {
        val date = EventParser.parseEventDate("scheduled for 16 April 2026", null)
        assertNotNull(date)
        assertEquals(2026, date!!.year)
        assertEquals(4, date.monthValue) // April is 4
        assertEquals(16, date.dayOfMonth)
    }

    @Test
    fun testParseEventDate_explicitDateSuffix() {
        val date = EventParser.parseEventDate("25th July 2026", null)
        assertNotNull(date)
        assertEquals(2026, date!!.year)
        assertEquals(7, date.monthValue) // July is 7
        assertEquals(25, date.dayOfMonth)
    }

    @Test
    fun testParseEventDate_numericFormat() {
        val date = EventParser.parseEventDate("on 09/02/2026", null)
        assertNotNull(date)
        assertEquals(2026, date!!.year)
        assertEquals(2, date.monthValue) // Feb is 2
        assertEquals(9, date.dayOfMonth)
    }

    @Test
    fun testReformatEventText_syokimauAssembly() {
        val text = "Rotary Club of Syokimau club assembly, members only meeting, scheduled for 16 April 2026, 7:00pm – 8:00pm at 67 Airport Hotel."
        val formatted = EventParser.reformatEventText(text, "rotaryclubofsyokimau", null)

        assertTrue(formatted.contains("The Rotary Club of Syokimau"))
        assertTrue(formatted.contains("Club assembly"))
        assertTrue(formatted.contains("at 67 Airport Hotel"))
        assertTrue(formatted.contains("from 7:00 PM"))
        assertTrue(formatted.contains("on Thursday, April 16, 2026"))
    }

    @Test
    fun testReformatEventText_jabaliInstallation() {
        val text = "The Jabali Installation, Rotary and Rotaract Jabali, 25th July 2026, featuring Presidents Mutie Mule and Emmah Tei"
        val formatted = EventParser.reformatEventText(text, "rcns", null)

        assertTrue(formatted.contains("The Rotary Club of Nairobi South"))
        assertTrue(formatted.contains("hosting Mutie Mule and Emmah Tei"))
        assertTrue(formatted.contains("present on 'The Jabali Installation'"))
        assertTrue(formatted.contains("on Saturday, July 25, 2026"))
    }

    @Test
    fun testReformatEventText_preserveAlreadyFormatted() {
        val text = "The Rotary Club of Nairobi will be hosting Eugene Maina to present on 'Celebrating all the love in your life' at Braeburn Theatre, Gitanga Road from 6:00 PM on Friday, February 20, 2026."
        val formatted = EventParser.reformatEventText(text, "rcns", null)
        assertEquals(text, formatted)
    }

    @Test
    fun testReformatEventText_stripHeaders() {
        val text = "'rotarymuthaiga' on Instagram\n\nIt’s time to align, connect, and move forward—together. 🔔✨\nour Club Assembly, an important moment where we reflect, plan, and strengthen the vision of the Rotary Club of Muthaiga. This is where ideas come alive, voices are heard, and impact begins.\n📍 Jacaranda Hotel, Westlands\n🗓️ 30th March 2026\n⏰ 6:00 PM – 8:00 PM"
        val formatted = EventParser.reformatEventText(text, "rotarymuthaiga", null)
        assertTrue(formatted.contains("The Rotary Club of Nairobi Muthaiga"))
        assertTrue(formatted.contains("Club assembly"))
        assertTrue(formatted.contains("at Jacaranda Hotel, Westlands"))
        assertTrue(formatted.contains("from 6:00 PM"))
        assertTrue(formatted.contains("on Monday, March 30, 2026"))
    }

    @Test
    fun testReformatEventText_fallbackKeywordMatching() {
        val text = "We invite all members to our upcoming movie night fellowship this Saturday at K1 Parklands starting from 7 PM."
        val formatted = EventParser.reformatEventText(text, "rotarygachie", null)
        assertTrue(formatted.contains("The Rotary Club of Gachie"))
        assertTrue(formatted.contains("Movie night fellowship"))
        assertTrue(formatted.contains("at K1 Parklands"))
        assertTrue(formatted.contains("from 7:00 PM"))
    }

    @Test
    fun testReformatEventText_relativeDateCancellation() {
        // Tuesday, May 19, 2026 is baseline. "this Thursday" is May 21.
        val text = "'rcngongroad' on Instagram\n\nNo fellowship this Thursday, because the Rotary Club of Ngong Road will be joining..."
        val formatted = EventParser.reformatEventText(text, "rcns", "2026-05-19T12:00:00Z")
        assertTrue(formatted.contains("The Rotary Club of Ngong Road has no regular fellowship"))
        assertTrue(formatted.contains("on Thursday, May 21, 2026"))
    }

    @Test
    fun testReformatEventText_relativeWeekCancellation() {
        val text = "'rotaryclubofnairobithikard' on Instagram\n\nNo fellowship this week, People of Action. We are pausing our regular rhythm..."
        val formatted = EventParser.reformatEventText(text, "rcns", "2026-05-19T12:00:00Z")
        assertTrue(formatted.contains("The Rotary Club of Nairobi Thika Road has no regular fellowship"))
        assertTrue(formatted.contains("on Thursday, May 21, 2026"))
    }

    @Test
    fun testExtractVenue_emoji() {
        val venue = EventParser.extractVenue("📍 Venue: Argyle Hotel\nDate: 27th June")
        assertEquals("Argyle Hotel", venue)
    }

    @Test
    fun testExtractVenue_bondsGarden() {
        val venue = EventParser.extractVenue("Venue: Bonds Garden, Upper Hill\nDate: Friday")
        assertEquals("Bonds Garden, Upper Hill", venue)
    }

    @Test
    fun testExtractVenue_jacaranda() {
        val venue = EventParser.extractVenue("📍 Jacaranda Hotel, Westlands\n🗓️ 30th March")
        assertEquals("Jacaranda Hotel, Westlands", venue)
    }

    @Test
    fun testExtractVenue_preposition() {
        val venue = EventParser.extractVenue("We invite all members to our fellowship at K1 Parklands starting from 7 PM.")
        assertEquals("K1 Parklands", venue)
    }

    @Test
    fun testExtractVenue_fallbackBraeburn() {
        val venue = EventParser.extractVenue("Join us for a grand meeting at our favorite spot braeburn on Gitanga Road")
        assertEquals("Braeburn Theatre, Gitanga Road", venue)
    }

    @Test
    fun testExtractVenue_zoom() {
        val venue = EventParser.extractVenue("Join us online via Zoom meeting ID 123")
        assertEquals("Zoom (Virtual)", venue)
    }

    @Test
    fun testCoverage_formatExtractedDate() {
        assertEquals("", EventParser.formatExtractedDate(null))
        val localDate = LocalDate.of(2026, 4, 16)
        assertEquals("April 16, 2026", EventParser.formatExtractedDate(localDate))
    }

    @Test
    fun testCoverage_relativeWeekdayShifts() {
        // May 21, 2026 is a Thursday. "this Tuesday" (diff < 0 -> shift +7) target date is May 26.
        val date = EventParser.parseEventDate("this Tuesday", "2026-05-21T12:00:00Z")
        assertNotNull(date)
        assertEquals(26, date!!.dayOfMonth)
    }

    @Test
    fun testCoverage_todayAndTomorrow() {
        val today = EventParser.parseEventDate("today", "2026-05-21T12:00:00Z")
        assertEquals(21, today!!.dayOfMonth)

        val tomorrow = EventParser.parseEventDate("tomorrow", "2026-05-21T12:00:00Z")
        assertEquals(22, tomorrow!!.dayOfMonth)
    }

    @Test
    fun testCoverage_thisWeekKeywords() {
        // Wednesday (3) -> Wednesday of this week (diff = 0)
        val wed = EventParser.parseEventDate("this week", "2026-05-20T12:00:00Z")
        assertEquals(20, wed!!.dayOfMonth)

        // Friday (5) -> Thursday of next week
        val fri = EventParser.parseEventDate("this week", "2026-05-22T12:00:00Z")
        assertEquals(28, fri!!.dayOfMonth)
    }

    @Test
    fun testCoverage_regex1MonthPatterns() {
        val date = EventParser.parseEventDate("scheduled for Apr 15 2026", "2026-05-21T12:00:00Z")
        assertEquals(4, date!!.monthValue)
        assertEquals(15, date.dayOfMonth)
    }

    @Test
    fun testCoverage_clubNameStartingWithRotary() {
        val txt1 = EventParser.reformatEventText("fellowship gathering", "rotarycluboflavington", null)
        assertTrue(txt1.contains("The Rotary Club of Lavington"))

        val txt2 = EventParser.reformatEventText("fellowship gathering", "rotarygachie", null)
        assertTrue(txt2.contains("The Rotary Club of Gachie"))
    }

    @Test
    fun testCoverage_clubNameFromBodyMatches() {
        val txtMetropolitan = EventParser.reformatEventText("rotary club of metropolitan hosts", "rcns", null)
        assertTrue(txtMetropolitan.contains("The Rotary Club of Nairobi Metropolitan"))

        val txtSouth = EventParser.reformatEventText("rotary club of nairobi south will", "rcns", null)
        assertTrue(txtSouth.contains("The Rotary Club of Nairobi South"))

        val txtEast = EventParser.reformatEventText("rotary club of nairobi east is", "rcns", null)
        assertTrue(txtEast.contains("The Rotary Club of Nairobi East"))
    }

    @Test
    fun testCoverage_extractTopicDifferentPatterns() {
        val txtQuotes = EventParser.reformatEventText("speaking on \"Future of AI\"", "rcns", null)
        assertTrue(txtQuotes.contains("an event on 'Future of AI'"))

        val txtOn = EventParser.reformatEventText("speaking on Future of AI", "rcns", null)
        assertTrue(txtOn.contains("an event on 'Future of AI'"))

        val txtFallback = EventParser.reformatEventText("This is a Fellowship. Join us for tea.", "rcns", null)
        assertTrue(txtFallback.contains("Fellowship"))
    }

    @Test
    fun testCoverage_cancellationNaivashaDCA() {
        val txtCancel = EventParser.reformatEventText("no meeting due to Naivasha DCA", "rcns", "2026-04-15T12:00:00.000Z")
        assertTrue(txtCancel.contains("no regular fellowship"))
        assertTrue(txtCancel.contains("for the District Conference (DCA) in Naivasha"))
    }

    @Test
    fun testCoverage_fluidFormattingBranches() {
        val txtSpeakerOnly = EventParser.reformatEventText("Weekly fellowship featuring John Doe", "rcns", "2026-04-15T12:00:00.000Z")
        assertTrue(txtSpeakerOnly.contains("will be hosting John Doe"))
        assertFalse(txtSpeakerOnly.contains("present on"))

        val txtSpecialTopicOnly = EventParser.reformatEventText("speaking on Board assembly", "rcns", "2026-04-15T12:00:00.000Z")
        assertTrue(txtSpecialTopicOnly.contains("hosting the 'Board assembly' event"))

        val txtTopicOnly = EventParser.reformatEventText("speaking on Dynamic Programming", "rcns", "2026-04-15T12:00:00.000Z")
        assertTrue(txtTopicOnly.contains("hosting an event on 'Dynamic Programming'"))
    }

    @Test
    fun testCoverage_ignoreForbiddenSpeaker() {
        val txtForbidden = EventParser.reformatEventText("featuring President Zoom", "rcns", "2026-04-15T12:00:00.000Z")
        assertFalse(txtForbidden.contains("hosting President Zoom"))
    }

    @Test
    fun testCoverage_instagramHeaderAttribution() {
        val text = "'rotarycluboflangata' on Instagram\n\nWeekly fellowship gathering.\nVenue: Bonds Garden, Upper Hill\nDate: 22nd May 2026"
        val formatted = EventParser.reformatEventText(text, "rcns", "2026-05-19T12:00:00.000Z")
        assertTrue(formatted.contains("The Rotary Club of Lang'ata"))
        assertFalse(formatted.contains("Nairobi Upper Hill"))
    }

    @Test
    fun testCoverage_instagramHeaderMadaraka() {
        val text = "'rotary_madaraka' on Instagram\n\nWeekly fellowship gathering."
        val formatted = EventParser.reformatEventText(text, "rcns", "2026-05-19T12:00:00.000Z")
        assertTrue(formatted.contains("The Rotary Club of Nairobi Madaraka"))
    }

    @Test
    fun testCoverage_upcomingEventsIndexBounding() {
        val today = LocalDate.of(2026, 6, 2)
        
        // Helper inline representation of the filter logic
        fun filterPosts(posts: List<PostItem>): List<PostItem> {
            return posts.filterIndexed { index, post ->
                val eventDate = EventParser.parseEventDate(post.text, post.createdAt)
                if (eventDate != null) {
                    eventDate >= today
                } else {
                    val text = (post.text ?: "").lowercase(Locale.ROOT)
                    val hasFutureKeyword = listOf("join us", "register", "upcoming", "save the date", "invites you", "tomorrow", "this coming", "no fellowship").any { text.contains(it) }
                    index < 6 && hasFutureKeyword
                }
            }
        }

        // Prepare test data
        // Post 0: Future explicit date -> should be included
        val p0 = PostItem(0, "Join us on 15 June 2026", "rcns", emptyList(), emptyList(), "2026-06-01T00:00:00Z", "social", null, null, "")
        // Post 1: Past explicit date -> should be excluded
        val p1 = PostItem(1, "Join us on 1 May 2026", "rcns", emptyList(), emptyList(), "2026-06-01T00:00:00Z", "social", null, null, "")
        // Post 2: No explicit date, has future keyword, index 2 (<6) -> should be included
        val p2 = PostItem(2, "Register for fellowship", "rcns", emptyList(), emptyList(), "2026-06-01T00:00:00Z", "social", null, null, "")
        // Post 7: No explicit date, has future keyword, but index 7 (>=6) -> should be excluded
        val p7 = PostItem(7, "Register for fellowship", "rcns", emptyList(), emptyList(), "2026-06-01T00:00:00Z", "social", null, null, "")

        val list = listOf(p0, p1, p2, p0, p0, p0, p0, p7) // list size is 8. p7 is at index 7
        val filtered = filterPosts(list)

        assertTrue(filtered.contains(p0))
        assertFalse(filtered.contains(p1))
        assertTrue(filtered.contains(p2))
        assertFalse(filtered.contains(p7))
    }
}
