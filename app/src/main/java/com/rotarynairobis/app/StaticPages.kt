package com.rotarynairobis.app

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

// 🎨 Local Color Tokens matching Obsidian + Gold CSS Design System
val ObsidianBg = Color(0xFF07152C) // Deep dark obsidian background
val StaticPanelBg = Color(0xBF0A1E46) // rgba(10, 30, 70, 0.75)
val StaticBorderSubtle = Color(0x4D0067C8) // rgba(0, 103, 200, 0.3)
val StaticBorderFocus = Color(0x990067C8) // rgba(0, 103, 200, 0.6)
val StaticCopperGold = Color(0xFFE5A93C) // Warm Copper Gold
val StaticTextPrimary = Color(0xFFF3F2F0)
val StaticTextSecondary = Color(0xFFC8C7C5)
val StaticTextMuted = Color(0xFF91908E)

// Helper to load JSON checking local storage first, then falling back to assets
fun loadJsonFromAsset(context: Context, fileName: String): String {
    val file = java.io.File(context.filesDir, fileName)
    return if (file.exists()) {
        try {
            file.readText()
        } catch (e: Exception) {
            e.printStackTrace()
            context.assets.open(fileName).bufferedReader().use { it.readText() }
        }
    } else {
        context.assets.open(fileName).bufferedReader().use { it.readText() }
    }
}

// Helper to get image URL
fun getImageUrl(path: String): String {
    return if (path.startsWith("/")) {
        "https://rotarynairobis.com$path"
    } else {
        path
    }
}

// Helper to get name initials stripping prefixes
fun getInitials(name: String): String {
    val cleaned = name
        .replace("Rtn\\.?".toRegex(RegexOption.IGNORE_CASE), "")
        .replace("(?:Dr|Prof|Mr|Mrs|Ms)\\.?".toRegex(RegexOption.IGNORE_CASE), "")
        .trim()
    val words = cleaned.split("\\s+".toRegex()).filter { it.isNotEmpty() }
    if (words.isEmpty()) return ""
    if (words.size == 1) return words[0].take(1).uppercase(Locale.ROOT)
    return (words[0].take(1) + words[1].take(1)).uppercase(Locale.ROOT)
}

@Composable
fun StaticGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = StaticBorderSubtle,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(StaticPanelBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(16.dp),
        content = content
    )
}

// -------------------------------------------------------------
// 1. ABOUT PAGE COMPOSABLE
// -------------------------------------------------------------
@Composable
fun InsightDrawerContent(insightObj: JSONObject) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x1F0067C8))
            .border(1.dp, StaticBorderSubtle, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val overview = insightObj.optString("overview", "")
        if (overview.isNotEmpty()) {
            Text(
                text = overview,
                color = StaticTextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }

        val keyFacts = insightObj.optJSONArray("keyFacts")
        if (keyFacts != null && keyFacts.length() > 0) {
            Text(
                text = "📋 Key Facts",
                color = StaticCopperGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until keyFacts.length()) {
                    val fact = keyFacts.optString(i, "")
                    if (fact.isNotEmpty()) {
                        Text(
                            text = "• $fact",
                            color = StaticTextPrimary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }
        }

        val whyItMatters = insightObj.optString("whyItMatters", "")
        if (whyItMatters.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x1AE5A93C))
                    .border(1.dp, StaticCopperGold.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "💡 Why It Matters",
                        color = StaticCopperGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = whyItMatters,
                        color = StaticTextPrimary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        val districtConnection = insightObj.optString("districtConnection", "")
        if (districtConnection.isNotEmpty()) {
            Text(
                text = "🌍 District Connection",
                color = StaticCopperGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = districtConnection,
                color = StaticTextPrimary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }

        val tip = insightObj.optString("tip", "")
        if (tip.isNotEmpty()) {
            Text(
                text = "⭐ Pro Tip: $tip",
                color = StaticCopperGold,
                fontSize = 11.sp,
                fontStyle = FontStyle.Italic,
                lineHeight = 15.sp
            )
        }
    }
}

// -------------------------------------------------------------
// 1. ABOUT PAGE COMPOSABLE
// -------------------------------------------------------------
@Composable
fun AboutPage(context: Context) {
    val rawJson = remember { loadJsonFromAsset(context, "rotary-basics.json") }
    val json = remember(rawJson) { JSONObject(rawJson) }

    val welcomeTitle = remember(json) { json.getString("welcomeTitle") }
    val welcomeMessage = remember(json) { json.getString("welcomeMessage") }
    val fourWayTestTitle = remember(json) { json.getString("fourWayTestTitle") }
    val fourWayTestIntro = remember(json) { json.getString("fourWayTestIntro") }
    val fourWayTestArray = remember(json) { json.getJSONArray("fourWayTest") }

    val avenuesOfServiceTitle = remember(json) { json.getString("avenuesOfServiceTitle") }
    val avenuesOfServiceIntro = remember(json) { json.getString("avenuesOfServiceIntro") }
    val avenuesOfServiceArray = remember(json) { json.getJSONArray("avenuesOfService") }

    val areasOfFocusTitle = remember(json) { json.getString("areasOfFocusTitle") }
    val areasOfFocusArray = remember(json) { json.getJSONArray("areasOfFocus") }

    val committeesTitle = remember(json) { json.optString("committeesTitle", "Club Leadership & Committees") }
    val committeesIntro = remember(json) { json.optString("committeesIntro", "") }
    val committeesArray = remember(json) { json.optJSONArray("committees") }

    val districtTransition = remember(json) { json.optJSONObject("districtTransition") }

    val foundationFacts = remember(json) { json.getJSONObject("foundationFacts") }
    val polioEradication = remember(json) { json.getJSONObject("polioEradication") }
    val numbers = remember(json) { json.getJSONObject("numbers") }
    val glossaryTitle = remember(json) { json.getString("glossaryTitle") }
    val glossaryArray = remember(json) { json.getJSONArray("glossary") }

    var activeAvenueId by remember { mutableStateOf("club") }
    var glossarySearchQuery by remember { mutableStateOf("") }
    
    val expandedFourWay = remember { mutableStateMapOf<Int, Boolean>() }
    val expandedAvenues = remember { mutableStateMapOf<String, Boolean>() }
    val expandedFocus = remember { mutableStateMapOf<String, Boolean>() }
    val expandedCommittees = remember { mutableStateMapOf<String, Boolean>() }
    var expandedDistrictTransition by remember { mutableStateOf(false) }
    val expandedGlossaryTerms = remember { mutableStateMapOf<String, Boolean>() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Hero Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ROTARY INTERNATIONAL",
                    color = StaticCopperGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = welcomeTitle,
                    color = StaticCopperGold,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = welcomeMessage,
                    color = StaticTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                StaticGlassCard(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    borderColor = StaticBorderFocus
                ) {
                    Text(
                        text = "\"Every Rotary club in the world, no matter how big or small, has one thing in common: friendship. And it’s from this base of friendship that we serve others.\"",
                        color = StaticCopperGold,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Numbers Grid (2 items per row layout)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Rotary by the Numbers",
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )
                Spacer(modifier = Modifier.height(4.dp))

                val numberKeys = listOf(
                    Pair("membersCount", "Members"),
                    Pair("clubsCount", "Clubs"),
                    Pair("interactCount", "Interact Clubs"),
                    Pair("rotaractCount", "Rotaract Clubs"),
                    Pair("rccCount", "Community Corps"),
                    Pair("districtsCount", "Districts"),
                    Pair("zonesCount", "Zones")
                )

                // Chunk into pairs of rows
                val rows = numberKeys.chunked(2)
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (key, label) ->
                            val value = numbers.optString(key, "")
                            StaticGlassCard(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = value,
                                    color = StaticCopperGold,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    color = StaticTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (rowItems.size < 2) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // The Four-Way Test
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = fourWayTestTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )
                Text(
                    text = fourWayTestIntro,
                    color = StaticTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                for (i in 0 until fourWayTestArray.length()) {
                    val itemObj = fourWayTestArray.getJSONObject(i)
                    val id = itemObj.getInt("id")
                    val question = itemObj.getString("question")
                    val desc = itemObj.getString("description")
                    val insight = itemObj.optJSONObject("insight")
                    val isExpanded = expandedFourWay[id] ?: false

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StaticPanelBg)
                            .border(1.dp, if (isExpanded) StaticBorderFocus else StaticBorderSubtle, RoundedCornerShape(16.dp))
                            .clickable(enabled = insight != null) {
                                expandedFourWay[id] = !isExpanded
                            }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Giant ghost number watermark
                            Text(
                                text = "0$id",
                                color = Color(0x0DE5A93C), // ultra transparent gold
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )

                            Column(modifier = Modifier.padding(end = 40.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = question,
                                        color = StaticCopperGold,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (insight != null) {
                                        Text(
                                            text = if (isExpanded) "▲" else "▼",
                                            color = StaticCopperGold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Text(
                                    text = desc,
                                    color = StaticTextSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }

                        if (insight != null) {
                            AnimatedVisibility(visible = isExpanded) {
                                InsightDrawerContent(insightObj = insight)
                            }
                        }
                    }
                }
            }
        }

        // Avenues of Service
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = avenuesOfServiceTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )
                Text(
                    text = avenuesOfServiceIntro,
                    color = StaticTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                // Render tabs for avenues
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 0 until avenuesOfServiceArray.length()) {
                        val avenue = avenuesOfServiceArray.getJSONObject(i)
                        val id = avenue.getString("id")
                        val icon = avenue.getString("icon")
                        val title = avenue.getString("title")

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (activeAvenueId == id) StaticCopperGold else StaticPanelBg)
                                .border(1.dp, if (activeAvenueId == id) StaticCopperGold else StaticBorderSubtle, RoundedCornerShape(8.dp))
                                .clickable { activeAvenueId = id }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = icon, fontSize = 18.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = title.split(" ")[0],
                                    color = if (activeAvenueId == id) ObsidianBg else StaticTextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Show selected avenue card
                val activeAvenue = remember(activeAvenueId, avenuesOfServiceArray) {
                    var selected = avenuesOfServiceArray.getJSONObject(0)
                    for (i in 0 until avenuesOfServiceArray.length()) {
                        val av = avenuesOfServiceArray.getJSONObject(i)
                        if (av.getString("id") == activeAvenueId) {
                            selected = av
                            break
                        }
                    }
                    selected
                }
                val avenueInsight = activeAvenue.optJSONObject("insight")
                val isAvenueExpanded = expandedAvenues[activeAvenueId] ?: false

                StaticGlassCard(
                    modifier = Modifier.clickable(enabled = avenueInsight != null) {
                        expandedAvenues[activeAvenueId] = !isAvenueExpanded
                    },
                    borderColor = if (isAvenueExpanded) StaticBorderFocus else StaticBorderSubtle
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color(0x33E5A93C), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = activeAvenue.getString("icon"), fontSize = 24.sp)
                            }
                            Text(
                                text = activeAvenue.getString("title"),
                                color = StaticCopperGold,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (avenueInsight != null) {
                            Text(
                                text = if (isAvenueExpanded) "Hide Insights ▲" else "View Insights ▼",
                                color = StaticCopperGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = activeAvenue.getString("description"),
                        color = StaticTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )

                    if (avenueInsight != null) {
                        AnimatedVisibility(visible = isAvenueExpanded) {
                            InsightDrawerContent(insightObj = avenueInsight)
                        }
                    }
                }
            }
        }

        // Areas of Focus
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = areasOfFocusTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )

                // List areas of focus
                for (i in 0 until areasOfFocusArray.length()) {
                    val focus = areasOfFocusArray.getJSONObject(i)
                    val id = focus.getString("id")
                    val title = focus.getString("title")
                    val desc = focus.getString("description")
                    val icon = focus.getString("icon")
                    val insight = focus.optJSONObject("insight")
                    val isExpanded = expandedFocus[id] ?: false

                    StaticGlassCard(
                        modifier = Modifier.clickable(enabled = insight != null) {
                            expandedFocus[id] = !isExpanded
                        },
                        borderColor = if (isExpanded) StaticBorderFocus else StaticBorderSubtle
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(text = icon, fontSize = 28.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = title,
                                        color = StaticCopperGold,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (insight != null) {
                                        Text(
                                            text = if (isExpanded) "▲" else "▼",
                                            color = StaticCopperGold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Text(
                                    text = desc,
                                    color = StaticTextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        if (insight != null) {
                            AnimatedVisibility(visible = isExpanded) {
                                InsightDrawerContent(insightObj = insight)
                            }
                        }
                    }
                }
            }
        }

        // Club Leadership & Committees
        if (committeesArray != null && committeesArray.length() > 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = committeesTitle,
                        color = StaticCopperGold,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic
                    )
                    if (committeesIntro.isNotEmpty()) {
                        Text(
                            text = committeesIntro,
                            color = StaticTextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }

                    for (i in 0 until committeesArray.length()) {
                        val comm = committeesArray.getJSONObject(i)
                        val id = comm.getString("id")
                        val title = comm.getString("title")
                        val desc = comm.getString("description")
                        val icon = comm.getString("icon")
                        val insight = comm.optJSONObject("insight")
                        val isExpanded = expandedCommittees[id] ?: false

                        StaticGlassCard(
                            modifier = Modifier.clickable(enabled = insight != null) {
                                expandedCommittees[id] = !isExpanded
                            },
                            borderColor = if (isExpanded) StaticCopperGold else StaticBorderSubtle
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(0x1AE5A93C), CircleShape)
                                        .border(1.dp, StaticCopperGold.copy(alpha = 0.4f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = icon, fontSize = 20.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            color = StaticCopperGold,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (insight != null) {
                                            Text(
                                                text = if (isExpanded) "▲" else "▼",
                                                color = StaticCopperGold,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    Text(
                                        text = desc,
                                        color = StaticTextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            if (insight != null) {
                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0x1F0067C8))
                                            .border(1.dp, StaticBorderSubtle, RoundedCornerShape(8.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val overview = insight.optString("overview", "")
                                        if (overview.isNotEmpty()) {
                                            Text(
                                                text = overview,
                                                color = StaticTextSecondary,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp
                                            )
                                        }

                                        val howTheyDoIt = insight.optJSONArray("howTheyDoIt")
                                        if (howTheyDoIt != null && howTheyDoIt.length() > 0) {
                                            Text(
                                                text = "⚙️ How They Do It",
                                                color = StaticCopperGold,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                for (j in 0 until howTheyDoIt.length()) {
                                                    val step = howTheyDoIt.optString(j, "")
                                                    Text(
                                                        text = "• $step",
                                                        color = StaticTextPrimary,
                                                        fontSize = 11.sp,
                                                        lineHeight = 15.sp
                                                    )
                                                }
                                            }
                                        }

                                        val topAchievements = insight.optJSONArray("topAchievements")
                                        if (topAchievements != null && topAchievements.length() > 0) {
                                            Text(
                                                text = "🏆 Key Achievements",
                                                color = StaticCopperGold,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                for (j in 0 until topAchievements.length()) {
                                                    val ach = topAchievements.optString(j, "")
                                                    Text(
                                                        text = "• $ach",
                                                        color = StaticTextPrimary,
                                                        fontSize = 11.sp,
                                                        lineHeight = 15.sp
                                                    )
                                                }
                                            }
                                        }

                                        val example = insight.optString("example", "")
                                        if (example.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0x16E5A93C))
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = "💡 Example: $example",
                                                    color = StaticTextPrimary,
                                                    fontSize = 11.sp,
                                                    fontStyle = FontStyle.Italic,
                                                    lineHeight = 15.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Historic District Reorganization
        if (districtTransition != null) {
            item {
                val transTitle = districtTransition.optString("title", "Historic District Reorganization")
                val transIntro = districtTransition.optString("intro", "")
                val transRationale = districtTransition.optString("rationale", "")
                val transAssignment = districtTransition.optString("rcnsAssignment", "")
                val transOldDist = districtTransition.optString("oldDistrict", "")
                val newDistArray = districtTransition.optJSONArray("newDistricts")

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = transTitle,
                        color = StaticCopperGold,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic
                    )
                    Text(
                        text = transIntro,
                        color = StaticTextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )

                    StaticGlassCard(
                        modifier = Modifier.clickable {
                            expandedDistrictTransition = !expandedDistrictTransition
                        },
                        borderColor = if (expandedDistrictTransition) StaticBorderFocus else StaticBorderSubtle
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(text = "🗺️", fontSize = 22.sp)
                                Column {
                                    Text(
                                        text = "Effective July 1, 2026",
                                        color = StaticCopperGold,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Reorganization of $transOldDist",
                                        color = StaticTextPrimary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Text(
                                text = if (expandedDistrictTransition) "▲" else "▼",
                                color = StaticCopperGold,
                                fontSize = 12.sp
                            )
                        }

                        AnimatedVisibility(visible = expandedDistrictTransition) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (transRationale.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Why the Reorganization?",
                                            color = StaticCopperGold,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = transRationale,
                                            color = StaticTextSecondary,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }

                                if (newDistArray != null && newDistArray.length() > 0) {
                                    Text(
                                        text = "New District Split Structure",
                                        color = StaticCopperGold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        for (j in 0 until newDistArray.length()) {
                                            val dist = newDistArray.getJSONObject(j)
                                            val dName = dist.optString("name", "")
                                            val dCoverage = dist.optString("coverage", "")
                                            val dFocus = dist.optString("focus", "")

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0x1F0067C8))
                                                    .border(1.dp, StaticBorderSubtle, RoundedCornerShape(8.dp))
                                                    .padding(10.dp)
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = dName,
                                                        color = StaticCopperGold,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "Coverage: $dCoverage",
                                                        color = StaticTextPrimary,
                                                        fontSize = 11.sp
                                                    )
                                                    Text(
                                                        text = "Strategic Focus: $dFocus",
                                                        color = StaticTextSecondary,
                                                        fontSize = 11.sp,
                                                        lineHeight = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (transAssignment.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0x1AE5A93C))
                                            .border(1.dp, StaticCopperGold.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                            .padding(10.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "🌍 RCNS Assignment Details",
                                                color = StaticCopperGold,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = transAssignment,
                                                color = StaticTextPrimary,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Impact Split Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "Global Impact & Eradication",
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )

                // Left: Foundation Facts
                StaticGlassCard(borderColor = StaticBorderFocus) {
                    Text(
                        text = "THE ROTARY FOUNDATION",
                        color = StaticCopperGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = foundationFacts.getString("totalContributed") + " Contributed",
                        color = StaticTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = foundationFacts.getString("description"),
                        color = StaticTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = StaticBorderSubtle)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("PEACE FELLOWSHIPS", fontSize = 9.sp, color = StaticTextMuted, fontWeight = FontWeight.Bold)
                            Text(foundationFacts.getString("peaceFellowshipYears"), fontSize = 12.sp, color = StaticTextPrimary, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("FELLOWS TRAINED", fontSize = 9.sp, color = StaticTextMuted, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${foundationFacts.getString("peaceFellowsCount")} (${foundationFacts.getString("peaceFellowsCost")})",
                                fontSize = 12.sp,
                                color = StaticCopperGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Right: Polio Eradication
                StaticGlassCard(borderColor = StaticBorderFocus) {
                    Text(
                        text = polioEradication.getString("topPriority").uppercase(Locale.ROOT),
                        color = StaticCopperGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    // Progress bar for 99%
                    val percentText = polioEradication.getString("casesDroppedPercentage")
                    Text(
                        text = "$percentText Cases Dropped Globally",
                        color = StaticTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(Color(0x33E5A93C))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.99f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(StaticCopperGold)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CHALLENGE GOAL", fontSize = 9.sp, color = StaticTextMuted, fontWeight = FontWeight.Bold)
                            Text(polioEradication.getString("challengeGoal"), fontSize = 13.sp, color = StaticTextPrimary, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("GATES FUND MATCH", fontSize = 9.sp, color = StaticTextMuted, fontWeight = FontWeight.Bold)
                            Text(polioEradication.getString("gatesFoundationGrant"), fontSize = 13.sp, color = StaticCopperGold, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("GPEI Partners:", fontSize = 9.sp, color = StaticTextMuted, fontWeight = FontWeight.Bold)
                    val partners = polioEradication.getJSONArray("partners")
                    for (pIdx in 0 until partners.length()) {
                        Text(
                            text = "• " + partners.getString(pIdx),
                            color = StaticTextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                        )
                    }
                }
            }
        }

        // Glossary Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = glossaryTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )

                // Glossary search
                OutlinedTextField(
                    value = glossarySearchQuery,
                    onValueChange = { glossarySearchQuery = it },
                    placeholder = { Text("Search glossary terms...", color = StaticTextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = StaticTextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = StaticPanelBg,
                        unfocusedContainerColor = StaticPanelBg,
                        focusedBorderColor = StaticBorderFocus,
                        unfocusedBorderColor = StaticBorderSubtle,
                        focusedTextColor = StaticTextPrimary,
                        unfocusedTextColor = StaticTextPrimary
                    ),
                    shape = RoundedCornerShape(9999.dp)
                )

                // Parse & Filter Glossary
                val glossaryItems = remember(glossaryArray) {
                    val list = mutableListOf<JSONObject>()
                    for (i in 0 until glossaryArray.length()) {
                        list.add(glossaryArray.getJSONObject(i))
                    }
                    list
                }

                val filteredGlossary = glossaryItems.filter { item ->
                    val q = glossarySearchQuery.lowercase(Locale.ROOT)
                    item.getString("term").lowercase(Locale.ROOT).contains(q) ||
                            item.getString("definition").lowercase(Locale.ROOT).contains(q)
                }

                if (filteredGlossary.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No glossary terms match your query.", color = StaticTextMuted, fontSize = 13.sp)
                    }
                } else {
                    filteredGlossary.forEach { item ->
                        val term = item.getString("term")
                        val definition = item.getString("definition")
                        val icon = item.optString("icon", "📖")
                        val isExpanded = expandedGlossaryTerms[term] ?: false

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StaticPanelBg)
                                .border(1.dp, if (isExpanded) StaticBorderFocus else StaticBorderSubtle, RoundedCornerShape(12.dp))
                                .clickable { expandedGlossaryTerms[term] = !isExpanded }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(text = icon, fontSize = 20.sp)
                                    Text(
                                        text = term,
                                        color = StaticCopperGold,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f)
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                                    tint = StaticCopperGold,
                                    modifier = Modifier.rotate(rotation)
                                )
                            }

                            Text(
                                text = definition,
                                color = StaticTextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )

                            AnimatedVisibility(visible = isExpanded) {
                                val insight = item.optJSONObject("insight")
                                if (insight != null) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0x330067C8))
                                            .border(1.dp, StaticBorderSubtle, RoundedCornerShape(8.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = insight.getString("overview"),
                                            color = StaticTextSecondary,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        )

                                        Text(
                                            text = "Key Facts:",
                                            color = StaticCopperGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val keyFacts = insight.getJSONArray("keyFacts")
                                        for (kfIdx in 0 until keyFacts.length()) {
                                            Text(
                                                text = "• " + keyFacts.getString(kfIdx),
                                                color = StaticTextSecondary,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp,
                                                modifier = Modifier.padding(start = 4.dp)
                                            )
                                        }

                                        Text(
                                            text = "Why It Matters:",
                                            color = StaticCopperGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = insight.getString("whyItMatters"),
                                            color = StaticTextSecondary,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )

                                        Text(
                                            text = "District Connection:",
                                            color = StaticCopperGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = insight.getString("districtConnection"),
                                            color = StaticTextSecondary,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )

                                        Text(
                                            text = "Pro Tip: " + insight.getString("tip"),
                                            color = StaticCopperGold,
                                            fontSize = 11.sp,
                                            fontStyle = FontStyle.Italic,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 2. RCNS CLUB PROFILE COMPOSABLE
// -------------------------------------------------------------
@Composable
fun RcnsPage(context: Context) {
    val rawJson = remember { loadJsonFromAsset(context, "rcns-profile.json") }
    val json = remember(rawJson) { JSONObject(rawJson) }

    val welcomeTitle = remember(json) { json.getString("welcomeTitle") }
    val charterBadge = remember(json) { json.getString("charterBadge") }
    val history = remember(json) { json.getJSONObject("history") }
    val charterText = remember(history) { history.getString("charterText") }
    val notableMembersText = remember(history) { history.getString("notableMembersText") }
    val districtsText = remember(history) { history.getString("districtsText") }
    val successText = remember(history) { history.getString("successText") }

    val awardsTitle = remember(json) { json.getString("awardsTitle") }
    val awardsArray = remember(json) { json.getJSONArray("awards") }

    val newGenerationsTitle = remember(json) { json.getString("newGenerationsTitle") }
    val newGenerations = remember(json) { json.getJSONObject("newGenerations") }

    val membersTitle = remember(json) { json.getString("membersTitle") }
    val membersArray = remember(json) { json.getJSONArray("members") }

    var memberSearchQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Hero Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9999.dp))
                        .background(Color(0x33E5A93C))
                        .border(1.dp, StaticCopperGold, RoundedCornerShape(9999.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = charterBadge,
                        color = StaticCopperGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = welcomeTitle,
                    color = StaticCopperGold,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = charterText,
                    color = StaticTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // History Sections (3 cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Historical Roots & Growth",
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )

                // Founding & Roots
                StaticGlassCard {
                    Text(
                        text = "FOUNDING & INTEGRATION",
                        color = StaticCopperGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = notableMembersText,
                        color = StaticTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                // District Alignment
                StaticGlassCard {
                    Text(
                        text = "DISTRICT 9212 ALIGNMENT",
                        color = StaticCopperGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = districtsText,
                        color = StaticTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                // Sustainability
                StaticGlassCard {
                    Text(
                        text = "SUSTAINABILITY PHILOSOPHY",
                        color = StaticCopperGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = successText,
                        color = StaticTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Awards Section (2 per row grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = awardsTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )
                Spacer(modifier = Modifier.height(2.dp))

                val list = mutableListOf<JSONObject>()
                for (i in 0 until awardsArray.length()) {
                    list.add(awardsArray.getJSONObject(i))
                }

                list.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { award ->
                            val title = award.getString("title")
                            val period = award.getString("period")
                            val desc = award.getString("description")

                            StaticGlassCard(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = period,
                                    color = StaticCopperGold,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = title,
                                    color = StaticTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = desc,
                                    color = StaticTextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rowItems.size < 2) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Youth Programs (Rotaract / Interact Split Layout)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = newGenerationsTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )
                Text(
                    text = newGenerations.getString("programsText"),
                    color = StaticTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                // Rotaract Card
                StaticGlassCard(borderColor = StaticBorderFocus) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ROTARACT: KENYATTA UNIVERSITY",
                            color = StaticCopperGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x33E5A93C))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("100+ Members", color = StaticCopperGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = newGenerations.getString("rotaractText"),
                        color = StaticTextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }

                // Interact Card
                StaticGlassCard(borderColor = StaticBorderFocus) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "INTERACT: STATE HOUSE & UPPER HILL",
                            color = StaticCopperGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x33E5A93C))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("30 Students Sponsored", color = StaticCopperGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = newGenerations.getString("interactText"),
                        color = StaticTextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = newGenerations.getString("babyClubsText"),
                        color = StaticTextSecondary,
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Club Roster
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = membersTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )

                // Roster search
                OutlinedTextField(
                    value = memberSearchQuery,
                    onValueChange = { memberSearchQuery = it },
                    placeholder = { Text("Search members or roles...", color = StaticTextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = StaticTextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = StaticPanelBg,
                        unfocusedContainerColor = StaticPanelBg,
                        focusedBorderColor = StaticBorderFocus,
                        unfocusedBorderColor = StaticBorderSubtle,
                        focusedTextColor = StaticTextPrimary,
                        unfocusedTextColor = StaticTextPrimary
                    ),
                    shape = RoundedCornerShape(9999.dp)
                )

                val membersList = remember(membersArray) {
                    val list = mutableListOf<JSONObject>()
                    for (i in 0 until membersArray.length()) {
                        list.add(membersArray.getJSONObject(i))
                    }
                    list
                }

                val filteredMembers = membersList.filter { m ->
                    val q = memberSearchQuery.lowercase(Locale.ROOT)
                    m.getString("name").lowercase(Locale.ROOT).contains(q) ||
                            m.getString("role").lowercase(Locale.ROOT).contains(q)
                }

                val officers = filteredMembers.filter { it.getString("role") != "Active Member" }
                val activeMembers = filteredMembers.filter { it.getString("role") == "Active Member" }

                if (filteredMembers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No members match your search criteria.", color = StaticTextMuted, fontSize = 13.sp)
                    }
                } else {
                    if (officers.isNotEmpty()) {
                        Text(
                            text = "Club Leadership & Officers",
                            color = StaticCopperGold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        officers.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { officer ->
                                    val name = officer.getString("name")
                                    val role = officer.getString("role")
                                    StaticGlassCard(
                                        modifier = Modifier.weight(1f),
                                        borderColor = StaticCopperGold
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .background(StaticCopperGold, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = getInitials(name),
                                                    color = ObsidianBg,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                            Column {
                                                Text(name, color = StaticTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text(role, color = StaticCopperGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                if (rowItems.size < 2) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (activeMembers.isNotEmpty()) {
                        Text(
                            text = "Active Members",
                            color = StaticTextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        activeMembers.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { member ->
                                    val name = member.getString("name")
                                    StaticGlassCard(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .background(StaticBorderSubtle, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = getInitials(name),
                                                    color = StaticTextSecondary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                            Column {
                                                Text(name, color = StaticTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text("Active Member", color = StaticTextMuted, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                                if (rowItems.size < 2) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 3. RI HISTORY COMPOSABLE
// -------------------------------------------------------------
data class TimelineStage(
    val title: String,
    val paragraphs: List<String>,
    val icon: String
)

@Composable
fun RiHistoryPage(context: Context) {
    val rawJson = remember { loadJsonFromAsset(context, "ri-history.json") }
    val json = remember(rawJson) { JSONObject(rawJson) }

    val pageTitle = remember(json) { json.getString("pageTitle") }
    val pageSubtitle = remember(json) { json.getString("pageSubtitle") }
    val mottosTitle = remember(json) { json.getString("mottosTitle") }
    val mottos = remember(json) { json.getJSONObject("mottos") }

    val fourWayTestHistoryTitle = remember(json) { json.getString("fourWayTestHistoryTitle") }
    val fourWayTest = remember(json) { json.getJSONObject("fourWayTest") }
    val creatorInfo = remember(fourWayTest) { fourWayTest.getString("creatorInfo") }
    val detailedStory = remember(fourWayTest) { fourWayTest.getJSONArray("detailedStory") }

    val bellHistoryTitle = remember(json) { json.getString("bellHistoryTitle") }
    val bell = remember(json) { json.getJSONObject("bell") }
    val images = remember(json) { json.getJSONObject("images") }

    val timelineStages = remember(detailedStory) {
        listOf(
            TimelineStage("1932: The Bankruptcy Challenge", listOf(detailedStory.getString(0), detailedStory.getString(1), detailedStory.getString(2)), "📉"),
            TimelineStage("Building Character & Service", listOf(detailedStory.getString(3), detailedStory.getString(4)), "🌱"),
            TimelineStage("Formulating the Four Questions", listOf(detailedStory.getString(5), detailedStory.getString(6)), "📝"),
            TimelineStage("The Desk Test & Unifying Faiths", listOf(detailedStory.getString(7), detailedStory.getString(8)), "🤝"),
            TimelineStage("Applying the Philosophy & Success", listOf(detailedStory.getString(9), detailedStory.getString(10), detailedStory.getString(11), detailedStory.getString(12), detailedStory.getString(13)), "🏆")
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Hero Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = pageTitle,
                    color = StaticCopperGold,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = pageSubtitle,
                    color = StaticTextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Mottoes section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = mottosTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )

                // Service Above Self
                StaticGlassCard(borderColor = StaticBorderFocus) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PRIMARY MOTTO",
                            color = StaticCopperGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x33E5A93C))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Service Above Self", color = StaticCopperGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val mottoImageUrl = getImageUrl(images.getString("mottoImage"))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StaticBorderSubtle)
                    ) {
                        AsyncImage(
                            model = mottoImageUrl,
                            contentDescription = "Service Above Self Badge",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = mottos.getString("collinsStory"),
                        color = StaticTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = mottos.getString("legislation1989"),
                        color = StaticTextSecondary,
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 16.sp
                    )
                }

                // He Profits Most Who Serves Best
                StaticGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SECONDARY MOTTO",
                            color = StaticCopperGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x1Ac8c7c5))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("He Profits Most Who Serves Best", color = StaticTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = mottos.getString("sheldonSpeech"),
                        color = StaticTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = mottos.getString("sheldonMottoDescription"),
                        color = StaticTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = mottos.getString("formalization1950"),
                        color = StaticTextMuted,
                        fontSize = 11.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // Four Way Test Timeline History
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = fourWayTestHistoryTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )
                Text(
                    text = creatorInfo,
                    color = StaticTextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                // Large Banner Image
                val bannerUrl = getImageUrl(images.getString("bannersImage"))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(StaticBorderSubtle)
                ) {
                    AsyncImage(
                        model = bannerUrl,
                        contentDescription = "Rotary Banners",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                // Timeline stages list layout
                timelineStages.forEach { stage ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Timeline Left Indicator
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(32.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0x33E5A93C), CircleShape)
                                    .border(1.dp, StaticCopperGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = stage.icon, fontSize = 16.sp)
                            }
                            // Line connecting stages
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(180.dp)
                                    .background(StaticBorderSubtle)
                            )
                        }

                        // Content card
                        StaticGlassCard(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stage.title,
                                color = StaticCopperGold,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            // List paragraphs
                            stage.paragraphs.forEach { paragraph ->
                                Text(
                                    text = paragraph,
                                    color = StaticTextPrimary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bell & Gavel section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = bellHistoryTitle,
                    color = StaticCopperGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic
                )

                // Image on top
                val bellUrl = getImageUrl(images.getString("bellImage"))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(StaticBorderSubtle)
                ) {
                    AsyncImage(
                        model = bellUrl,
                        contentDescription = "Rotary Bell & Gavel",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                // Ship Bell Origin
                StaticGlassCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "🔔", fontSize = 22.sp)
                        Text(
                            text = "1922 SHIP BELL ORIGIN",
                            color = StaticCopperGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = bell.getString("origin1922"),
                        color = StaticTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                // Symbolism
                StaticGlassCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "🎯", fontSize = 22.sp)
                        Text(
                            text = "ORDER & DISCIPLINE",
                            color = StaticCopperGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = bell.getString("symbolism"),
                        color = StaticTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                // Gavel
                StaticGlassCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "🔨", fontSize = 22.sp)
                        Text(
                            text = "TRANSFER OF AUTHORITY",
                            color = StaticCopperGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = bell.getString("gavelSymbolism"),
                        color = StaticTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
