package com.rotarynairobis.app

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.regex.Pattern

object EventParser {

    fun cleanPostText(text: String?): String {
        if (text == null) return ""
        val regex = Pattern.compile("^'[^']+'\\s+on\\s+(Instagram|Twitter|Telegram|Social)\\s*", Pattern.CASE_INSENSITIVE)
        return regex.matcher(text).replaceFirst("").trim()
    }

    fun parseEventDate(text: String?, createdAt: String?): LocalDate? {
        if (text == null) return null
        val cleaned = cleanPostText(text)
        val lowercase = cleaned.lowercase(Locale.ROOT)

        val baseDate = if (!createdAt.isNullOrEmpty()) {
            try {
                // Try ISO offset date time or standard date
                LocalDate.parse(createdAt.substring(0, 10))
            } catch (e: Exception) {
                LocalDate.of(2026, 5, 19)
            }
        } else {
            LocalDate.of(2026, 5, 19)
        }

        // 1. Explicit Relative Weekdays
        val weekdays = listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday")
        for (i in weekdays.indices) {
            val dayName = weekdays[i]
            val regex = Pattern.compile("\\b(?:this|coming|next|on|today's)\\s+$dayName\\b", Pattern.CASE_INSENSITIVE)
            if (regex.matcher(lowercase).find() || lowercase.contains("no fellowship this $dayName")) {
                val baseDay = baseDate.dayOfWeek.value % 7 // Kotlin 1-7 (Mon-Sun), we want 0-6 (Sun-Sat)
                val targetDayOfWeek = i // 0-6 (Sun-Sat)
                var diff = targetDayOfWeek - baseDay
                if (diff < 0) {
                    diff += 7
                }
                return baseDate.plusDays(diff.toLong())
            }
        }

        // 2. Relative Keywords
        if (lowercase.contains("tomorrow")) {
            return baseDate.plusDays(1)
        }
        if (lowercase.contains("today")) {
            return baseDate
        }
        if (lowercase.contains("this week") || lowercase.contains("no fellowship this week")) {
            val baseDay = baseDate.dayOfWeek.value % 7
            val targetDay = if (baseDay == 3) 3 else 4 // default to Wed if Wed, else Thu (4)
            var diff = targetDay - baseDay
            if (diff < 0) {
                diff += 7
            }
            return baseDate.plusDays(diff.toLong())
        }

        val months = listOf(
            "january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december",
            "jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"
        )

        // Try numeric date formats first (e.g. 09.02.2026 or 09/02/2026)
        val numericRegex = Pattern.compile("(\\d{1,2})[./-](\\d{1,2})[./-](\\d{4})")
        val numericMatcher = numericRegex.matcher(lowercase)
        if (numericMatcher.find()) {
            try {
                val day = numericMatcher.group(1)!!.toInt()
                val month = numericMatcher.group(2)!!.toInt()
                val year = numericMatcher.group(3)!!.toInt()
                return LocalDate.of(year, month, day)
            } catch (e: Exception) {
                // ignore and fallback
            }
        }

        // Regex 1: month day, year (e.g. Feb 9, 2026)
        val regex1 = Pattern.compile("(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\.?\\s+(\\d{1,2})(?!\\d)(?:st|nd|rd|th)?(?:\\s*(?:,\\s*)?(\\d{4}))?", Pattern.CASE_INSENSITIVE)
        val matcher1 = regex1.matcher(lowercase)
        if (matcher1.find()) {
            try {
                val monthStr = matcher1.group(1)!!.lowercase(Locale.ROOT).substring(0, 3)
                val monthIndex = (months.indexOf(monthStr) % 12) + 1
                val day = matcher1.group(2)!!.toInt()
                val yearStr = matcher1.group(3)
                val year = yearStr?.toInt() ?: baseDate.year
                return LocalDate.of(year, monthIndex, day)
            } catch (e: Exception) {
                // ignore
            }
        }

        // Regex 2: day of month (e.g. 9th of Feb 2026)
        val regex2 = Pattern.compile("(\\d{1,2})(?!\\d)(?:st|nd|rd|th)?(?:\\s+of)?\\s+(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*(?:\\s*(?:,\\s*)?(\\d{4}))?", Pattern.CASE_INSENSITIVE)
        val matcher2 = regex2.matcher(lowercase)
        if (matcher2.find()) {
            try {
                val day = matcher2.group(1)!!.toInt()
                val monthStr = matcher2.group(2)!!.lowercase(Locale.ROOT).substring(0, 3)
                val monthIndex = (months.indexOf(monthStr) % 12) + 1
                val yearStr = matcher2.group(3)
                val year = yearStr?.toInt() ?: baseDate.year
                return LocalDate.of(year, monthIndex, day)
            } catch (e: Exception) {
                // ignore
            }
        }

        return null
    }

    fun formatExtractedDate(date: LocalDate?): String {
        if (date == null) return ""
        return date.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US))
    }

    fun extractVenue(text: String?): String? {
        if (text == null) return null
        val cleaned = cleanPostText(text)
        val lowercase = cleaned.lowercase(Locale.ROOT)

        if (lowercase.contains("zoom")) {
            return "Zoom (Virtual)"
        }

        val venueRegex = Pattern.compile(
            "(?:📍\\s*(?:venue\\b[:\\-]?\\s*)?|\\bvenue\\b[:\\-]?\\s*|\\bat\\b\\s*)([A-Z0-9][A-Za-z0-9\\s,':-]{2,50}?)(?=\\s+(?:\\b(?:from|on|at|fellowship|date|time|kes|rotarians|starting|join|register|save|tomorrow|this)\\b|🗓️|⏰)|\\.|\\n|$)",
            Pattern.CASE_INSENSITIVE
        )
        val matcher = venueRegex.matcher(cleaned)
        if (matcher.find()) {
            var valStr = matcher.group(1)!!.trim().replace("\\s+".toRegex(), " ")
            val forbidden = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday", "Zoom", "Date", "Time", "From", "Rotarians")
            if (!forbidden.any { valStr.contains(it, ignoreCase = true) }) {
                val valLower = valStr.lowercase(Locale.ROOT)
                if (valLower.contains("braeburn")) return "Braeburn Theatre, Gitanga Road"
                if (valLower.contains("radisson")) return "Radisson Blu, Upper Hill"
                if (valLower.contains("laico")) return "Laico Regency"
                if (valLower.contains("serena")) return "Nairobi Serena Hotel"
                if (valLower.contains("jacaranda")) return "Jacaranda Hotel, Westlands"
                if (valLower.contains("bonds garden")) return "Bonds Garden, Upper Hill"
                if (valLower.contains("argyle")) return "Argyle Hotel"
                if (valLower.contains("67 airport")) return "67 Airport Hotel"

                return valStr
            }
        }

        if (lowercase.contains("braeburn")) return "Braeburn Theatre, Gitanga Road"
        if (lowercase.contains("radisson")) return "Radisson Blu, Upper Hill"
        if (lowercase.contains("laico")) return "Laico Regency"
        if (lowercase.contains("serena")) return "Nairobi Serena Hotel"
        if (lowercase.contains("jacaranda")) return "Jacaranda Hotel, Westlands"
        if (lowercase.contains("bonds garden")) return "Bonds Garden, Upper Hill"
        if (lowercase.contains("argyle")) return "Argyle Hotel"
        if (lowercase.contains("67 airport")) return "67 Airport Hotel"

        return null
    }

    fun reformatEventText(text: String?, account: String?, createdAt: String?): String {
        if (text.isNullOrEmpty()) return ""
        val cleaned = cleanPostText(text)

        // If already formatted, return directly
        val alreadyFormattedPattern = Pattern.compile("^the\\s+rotary\\s+club\\s+of\\s+.*(?:will\\s+be\\s+hosting|invites\\s+you\\s+to)", Pattern.CASE_INSENSITIVE)
        if (alreadyFormattedPattern.matcher(cleaned.trim()).find()) {
            val trimmed = cleaned.trim()
            return trimmed.substring(0, 1).uppercase(Locale.ROOT) + trimmed.substring(1)
        }

        val lowercase = cleaned.lowercase(Locale.ROOT)
        val rawTextLower = text.lowercase(Locale.ROOT)

        // 1. Extract Club Name
        var derivedAccount = account ?: ""
        val headerRegex = Pattern.compile("^'([^']+)'\\s+on\\s+(Instagram|Twitter|Telegram|Social)", Pattern.CASE_INSENSITIVE)
        val headerMatcher = headerRegex.matcher(text)
        if (headerMatcher.find() && headerMatcher.group(1) != null) {
            val genericAccounts = listOf("rcns", "social", "bot", "twitter", "instagram", "telegram", "facebook")
            val isGeneric = derivedAccount.isEmpty() || genericAccounts.contains(derivedAccount.lowercase(Locale.ROOT).replace("[^a-z0-9]".toRegex(), ""))
            if (isGeneric) {
                derivedAccount = headerMatcher.group(1)!!
            }
        }

        var clubName = "Nairobi South"
        val accountClean = derivedAccount.lowercase(Locale.ROOT).replace("[^a-z0-9]".toRegex(), "")

        when {
            accountClean.contains("muthaiga") -> clubName = "Nairobi Muthaiga"
            accountClean.contains("upperhill") -> clubName = "Nairobi Upper Hill"
            accountClean.contains("ngong") -> clubName = "Ngong Road"
            accountClean.contains("syokimau") -> clubName = "Syokimau"
            accountClean.contains("thika") -> clubName = "Nairobi Thika Road"
            accountClean.contains("metropolitan") -> clubName = "Nairobi Metropolitan"
            accountClean.contains("langata") -> clubName = "Lang'ata"
            accountClean.contains("madaraka") -> clubName = "Nairobi Madaraka"
            accountClean.contains("nairobi") -> clubName = "Nairobi"
            accountClean.startsWith("rotaryclubof") -> {
                val rawName = accountClean.replace("rotaryclubof", "")
                if (rawName.length > 2) {
                    clubName = rawName.substring(0, 1).uppercase(Locale.ROOT) + rawName.substring(1)
                }
            }
            accountClean.startsWith("rotary") -> {
                val rawName = accountClean.replace("rotary", "")
                if (rawName.length > 2) {
                    clubName = rawName.substring(0, 1).uppercase(Locale.ROOT) + rawName.substring(1)
                }
            }
        }

        // Fallback scan of the raw text headers
        if (accountClean == "rcns" || derivedAccount.isEmpty()) {
            val venueLower = (extractVenue(text) ?: "").lowercase(Locale.ROOT)
            val isVenueUpperHill = venueLower.contains("upper hill") || venueLower.contains("upperhill") || venueLower.contains("bonds garden") || venueLower.contains("radisson")
            val isVenueThikaRoad = venueLower.contains("thika road") || venueLower.contains("thikard")
            val isVenueNgongRoad = venueLower.contains("ngong road")

            when {
                rawTextLower.contains("rcnairobieast") || rawTextLower.contains("nairobi east") -> clubName = "Nairobi East"
                rawTextLower.contains("rotaryclubofnairobithikard") || (!isVenueThikaRoad && rawTextLower.contains("thika road")) -> clubName = "Nairobi Thika Road"
                rawTextLower.contains("rcngongroad") || (!isVenueNgongRoad && rawTextLower.contains("ngong road")) -> clubName = "Ngong Road"
                rawTextLower.contains("rotaryjabali") -> clubName = "Jabali"
                rawTextLower.contains("rotarymuthaiga") || rawTextLower.contains("muthaiga") -> clubName = "Nairobi Muthaiga"
                rawTextLower.contains("rotary_madaraka") || rawTextLower.contains("madaraka") -> clubName = "Nairobi Madaraka"
                rawTextLower.contains("syokimau") -> clubName = "Syokimau"
                rawTextLower.contains("langata") || rawTextLower.contains("lang'ata") -> clubName = "Lang'ata"
                rawTextLower.contains("rcupperhill") || (!isVenueUpperHill && (rawTextLower.contains("upperhill") || rawTextLower.contains("upper hill"))) -> clubName = "Nairobi Upper Hill"
                rawTextLower.contains("metropolitan") -> clubName = "Nairobi Metropolitan"
            }
        }

        // Body text scan fallback
        val clubRegex = Pattern.compile("rotary\\s+club\\s+of\\s+([A-Za-z\\s]+?)(?:\\s+hosts|\\s+invites|\\s+will|\\s+is|\\.|\\n)", Pattern.CASE_INSENSITIVE)
        val clubMatcher = clubRegex.matcher(cleaned)
        if (clubMatcher.find() && clubMatcher.group(1) != null && clubMatcher.group(1)!!.trim().length in 4..29) {
            val rawClub = clubMatcher.group(1)!!.trim()
            val rawClubLower = rawClub.lowercase(Locale.ROOT)
            when {
                rawClubLower.contains("muthaiga") -> clubName = "Nairobi Muthaiga"
                rawClubLower.contains("upperhill") || rawClubLower.contains("upper hill") -> clubName = "Nairobi Upper Hill"
                rawClubLower.contains("ngong") -> clubName = "Ngong Road"
                rawClubLower.contains("syokimau") -> clubName = "Syokimau"
                rawClubLower.contains("thika") -> clubName = "Nairobi Thika Road"
                rawClubLower.contains("metropolitan") -> clubName = "Nairobi Metropolitan"
                rawClubLower.contains("south") && rawClubLower.contains("nairobi") -> clubName = "Nairobi South"
                rawClubLower.contains("east") && rawClubLower.contains("nairobi") -> clubName = "Nairobi East"
                else -> clubName = rawClub
            }
        }

        // 2. Extract Speaker
        var speaker = ""
        val speakerRegexes = listOf(
            Pattern.compile("(?:featuring|facilitated\\s+by|speaker|keynote\\s+by):?\\s*([A-Z][a-zA-Z\\s.,&]+?)(?=\\s+at|\\s+from|\\s+on|\\.|\\n|$)", Pattern.CASE_INSENSITIVE)
        )
        for (regex in speakerRegexes) {
            val sMatcher = regex.matcher(cleaned)
            if (sMatcher.find() && sMatcher.group(1) != null) {
                val valStr = sMatcher.group(1)!!.trim().replace("^(?:presidents?|rtn\\.?|dr\\.?|mr\\.?|mrs\\.?|ms\\.?|prof\\.?)\\s+".toRegex(RegexOption.IGNORE_CASE), "").trim()
                val forbidden = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday",
                    "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December",
                    "Rotary", "Club", "Nairobi", "District", "Fellowship", "Join", "Zoom", "Meeting")
                val hasForbidden = forbidden.any { valStr.contains(it, ignoreCase = true) }
                if (!hasForbidden && valStr.length > 2) {
                    speaker = valStr
                    break
                }
            }
        }

        // 3. Extract Topic
        var topic = ""
        val topicQuotesRegex = Pattern.compile("['\"“‘]([^'\"”’\\n]{5,100})['\"”’]")
        val topicOnRegex = Pattern.compile("(?:present\\s+on|speaking\\s+on|topic:?)\\s+['\"“‘]?([^'\"”’\\n.]{5,100})['\"”']?", Pattern.CASE_INSENSITIVE)

        val quotesMatcher = topicQuotesRegex.matcher(cleaned)
        if (quotesMatcher.find() && quotesMatcher.group(1) != null) {
            topic = quotesMatcher.group(1)!!.trim()
        } else {
            val onMatcher = topicOnRegex.matcher(cleaned)
            if (onMatcher.find() && onMatcher.group(1) != null) {
                topic = onMatcher.group(1)!!.trim()
            } else {
                val commonTopics = listOf(
                    Pair("club\\s+assembly".toRegex(RegexOption.IGNORE_CASE), "Club assembly"),
                    Pair("board\\s+game".toRegex(RegexOption.IGNORE_CASE), "Board game fellowship"),
                    Pair("movie\\s+night".toRegex(RegexOption.IGNORE_CASE), "Movie night fellowship"),
                    Pair("sunshine\\s+rally".toRegex(RegexOption.IGNORE_CASE), "Sunshine rally"),
                    Pair("koroga".toRegex(RegexOption.IGNORE_CASE), "Koroga fellowship"),
                    Pair("karaoke".toRegex(RegexOption.IGNORE_CASE), "Karaoke night"),
                    Pair("induction".toRegex(RegexOption.IGNORE_CASE), "Induction ceremony"),
                    Pair("charity\\s+walk|walk\\s+at".toRegex(RegexOption.IGNORE_CASE), "Charity walk"),
                    Pair("joint\\s+fellowship".toRegex(RegexOption.IGNORE_CASE), "Joint fellowship"),
                    Pair("family\\s+wellbeing|wellbeing".toRegex(RegexOption.IGNORE_CASE), "Family wellbeing"),
                    Pair("mental\\s+health".toRegex(RegexOption.IGNORE_CASE), "Mental health fellowship"),
                    Pair("digital\\s+literacy|elimika".toRegex(RegexOption.IGNORE_CASE), "Digital literacy project"),
                    Pair("blood\\s+drive".toRegex(RegexOption.IGNORE_CASE), "Blood donation drive"),
                    Pair("redistricting".toRegex(RegexOption.IGNORE_CASE), "Redistricting town hall")
                )
                for (item in commonTopics) {
                    if (item.first.containsMatchIn(cleaned)) {
                        topic = item.second
                        break
                    }
                }

                if (topic.isEmpty()) {
                    val segments = cleaned.split("[.,\\n]".toRegex()).map { it.trim() }.filter { it.isNotEmpty() }
                    if (segments.isNotEmpty()) {
                        var candidate = segments[0]
                        val clubEscaped = Pattern.quote(clubName)
                        val clubPrefixRegex = Pattern.compile("^(?:the\\s+)?rotary\\s+club\\s+of\\s+(?:$clubEscaped|[A-Za-z0-9]+)\\s*(?:to\\s+host|hosts)?", Pattern.CASE_INSENSITIVE)
                        candidate = clubPrefixRegex.matcher(candidate).replaceFirst("").trim()

                        val forbiddenTopics = listOf(
                            "this wednesday", "this thursday", "this tuesday", "this monday", "this week",
                            "no fellowship", "happy birthday", "join us", "we are", "save the date",
                            "weekly fellowship", "fellowship today", "fellowship this", "headline", "it's time to"
                        )
                        val isForbidden = forbiddenTopics.any { candidate.contains(it, ignoreCase = true) }
                        if (!isForbidden && candidate.length in 4..60) {
                            topic = candidate.substring(0, 1).uppercase(Locale.ROOT) + candidate.substring(1)
                        }
                    }
                }
            }
        }

        // 4. Extract Venue
        val extractedVenue = extractVenue(text)
        val venue = extractedVenue ?: "our fellowship venue"

        // 5. Extract Time
        var time = "6:00 PM"
        val timeRegex = Pattern.compile("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(AM|PM|am|pm)\\b", Pattern.CASE_INSENSITIVE)
        val timeMatcher = timeRegex.matcher(cleaned)
        if (timeMatcher.find()) {
            val hours = timeMatcher.group(1)
            val mins = timeMatcher.group(2) ?: "00"
            val ampm = timeMatcher.group(3)!!.uppercase(Locale.ROOT)
            time = "$hours:$mins $ampm"
        }

        // 6. Extract Day and Date
        val monthsList = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        var dayDate = ""
        val parsed = parseEventDate(cleaned, createdAt)
        if (parsed != null) {
            val monthName = monthsList[parsed.monthValue - 1]
            val dayOfWeek = parsed.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
            dayDate = "$dayOfWeek, $monthName ${parsed.dayOfMonth}, ${parsed.year}"
        } else {
            val dateRegex = Pattern.compile("on\\s+([A-Z][a-z]+\\s+\\d{1,2}(?:st|nd|rd|th)?(?:\\s*,\\s*\\d{4})?)", Pattern.CASE_INSENSITIVE)
            val dateMatcher = dateRegex.matcher(cleaned)
            if (dateMatcher.find() && dateMatcher.group(1) != null) {
                val matchVal = dateMatcher.group(1)!!.trim()
                dayDate = try {
                    val parsedMatch = LocalDate.parse(matchVal, DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US))
                    val dayOfWeek = parsedMatch.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
                    "$dayOfWeek, $matchVal"
                } catch (e: Exception) {
                    matchVal
                }
            } else if (!createdAt.isNullOrEmpty()) {
                try {
                    val parsedFallback = LocalDate.parse(createdAt.substring(0, 10))
                    val monthName = monthsList[parsedFallback.monthValue - 1]
                    val dayOfWeek = parsedFallback.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
                    dayDate = "$dayOfWeek, $monthName ${parsedFallback.dayOfMonth}, ${parsedFallback.year}"
                } catch (e: Exception) {
                    // ignore
                }
            }
        }

        if (dayDate.isEmpty()) {
            val defaultDate = if (!createdAt.isNullOrEmpty()) {
                try {
                    LocalDate.parse(createdAt.substring(0, 10))
                } catch (e: Exception) {
                    LocalDate.of(2026, 5, 19)
                }
            } else {
                LocalDate.of(2026, 5, 19)
            }
            val monthName = monthsList[defaultDate.monthValue - 1]
            val dayOfWeek = defaultDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
            dayDate = "$dayOfWeek, $monthName ${defaultDate.dayOfMonth}, ${defaultDate.year}"
        }

        // 7. Cancellation Notice Formatting
        val isNoFellowship = lowercase.contains("no fellowship") || lowercase.contains("no meeting") || lowercase.contains("pausing our regular")
        if (isNoFellowship) {
            var destination = ""
            if (lowercase.contains("naivasha") || lowercase.contains("dca")) {
                destination = " for the District Conference (DCA) in Naivasha"
            }
            return "Please note: The Rotary Club of $clubName has no regular fellowship on $dayDate$destination."
        }

        // FLUID FORMATTING
        return when {
            speaker.isNotEmpty() && topic.isNotEmpty() -> {
                "The Rotary Club of $clubName will be hosting $speaker to present on '$topic' at $venue from $time on $dayDate."
            }
            speaker.isNotEmpty() && topic.isEmpty() -> {
                "The Rotary Club of $clubName will be hosting $speaker at $venue from $time on $dayDate."
            }
            speaker.isEmpty() && topic.isNotEmpty() -> {
                val isSpecialEvent = listOf("assembly", "visit", "night", "project", "celebration", "fellowship", "calendar", "board", "installation").any { topic.contains(it, ignoreCase = true) }
                if (isSpecialEvent) {
                    "The Rotary Club of $clubName will be hosting the '$topic' event at $venue from $time on $dayDate."
                } else {
                    "The Rotary Club of $clubName will be hosting an event on '$topic' at $venue from $time on $dayDate."
                }
            }
            else -> {
                "The Rotary Club of $clubName invites you to a fellowship gathering at $venue from $time on $dayDate."
            }
        }
    }
}
