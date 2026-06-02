package com.rotarynairobis.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import coil.compose.AsyncImage
import com.rotarynairobis.app.db.RcnsDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import android.widget.Toast
import android.content.Context


// Unified Post Model mapped from SQLite facts
data class PostItem(
    val id: Long,
    val text: String?,
    val account: String?,
    val photos: List<String>,
    val hashtags: List<String>,
    val createdAt: String?,
    val type: String?,
    val snippet: String?,
    val displayMedia: String?,
    val displayContent: String
)

class MainActivity : ComponentActivity() {

    private lateinit var database: RcnsDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Ensure the pre-populated database is copied from assets
        DatabaseHelper.copyDatabaseIfNeeded(this)

        // 2. Initialize SQLDelight database driver
        val driver = AndroidSqliteDriver(
            schema = RcnsDatabase.Schema,
            context = this,
            name = DatabaseHelper.DATABASE_NAME
        )
        database = RcnsDatabase(driver)

        setContent {
            RotaryNairobisApp(database)
        }
    }
}

// 🎨 Theme Tokens matching Obsidian + Gold CSS Design System
val ObsidianBlue = Color(0xFF17458F)
val PanelBg = Color(0xBF0A1E46) // rgba(10, 30, 70, 0.75)
val BorderSubtle = Color(0x4D0067C8) // rgba(0, 103, 200, 0.3)
val BorderFocus = Color(0x990067C8) // rgba(0, 103, 200, 0.6)
val CopperGold = Color(0xFFE5A93C) // OKLCH equivalent Warm Copper Gold
val TextPrimary = Color(0xFFF3F2F0)
val TextSecondary = Color(0xFFC8C7C5)
val TextMuted = Color(0xFF91908E)

enum class TabItem(val title: String, val icon: String) {
    HOME("Home", "🏠"),
    PHOTOS("Photos", "📷"),
    EVENTS("Events", "📅"),
    BIRTHDAYS("Birthdays", "🎂"),
    RECAPS("Recaps", "🎞️"),
    SEARCH("Search", "🔍"),
    ABOUT("About", "ℹ️"),
    RCNS("RCNS", "🛡️"),
    RI_HISTORY("RI History", "📜")
}

enum class SyncStatusState(val label: String, val color: Color) {
    IDLE("Up to Date", Color(0xFF4CAF50)),
    SYNCING("Syncing...", Color(0xFFE5A93C)),
    ERROR("Sync Failed", Color(0xFFF44336)),
    OFFLINE("Offline", Color(0xFF9E9E9E))
}

@Composable
fun RotaryNairobisApp(database: RcnsDatabase) {
    var currentTab by remember { mutableStateOf(TabItem.HOME) }
    var selectedPostForDrawer by remember { mutableStateOf<PostItem?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Sync status states
    var syncStatus by remember { mutableStateOf(SyncStatusState.IDLE) }
    var lastSyncText by remember { mutableStateOf("Never synced") }

    val sharedPrefs = remember { context.getSharedPreferences("rcns_sync_prefs", Context.MODE_PRIVATE) }

    fun formatLastSyncTime(isoString: String): String {
        return try {
            val instant = java.time.Instant.parse(isoString)
            val zdt = instant.atZone(java.time.ZoneId.systemDefault())
            val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM dd, HH:mm", Locale.getDefault())
            zdt.format(formatter)
        } catch (e: Exception) {
            isoString.take(16).replace("T", " ")
        }
    }

    LaunchedEffect(Unit) {
        val lastTime = sharedPrefs.getString("last_sync_timestamp", null)
        if (lastTime != null) {
            lastSyncText = "Synced: " + formatLastSyncTime(lastTime)
        }
        // Autonomously register the periodic sync task
        SyncWorker.schedulePeriodicSync(context)
    }

    // Observe database queries reactively (Hickey Epochal state stream pattern)
    val queries = remember(database) { database.rcnsDatabaseQueries }

    val postsList by remember(currentTab, searchQuery) {
        val flow = when (currentTab) {
            TabItem.HOME -> {
                queries.getTwitterEvents().asFlow().mapToList(Dispatchers.IO).map { list ->
                    val seenIds = mutableSetOf<Long>()
                    val seenTexts = mutableSetOf<String>()
                    val uniqueList = mutableListOf<PostItem>()
                    list.forEach { row ->
                        val photos = parseJsonArray(row.photos_json)
                        val mainPhoto = if (!row.file_name.isNullOrEmpty()) row.file_name else photos.firstOrNull()
                        val finalPhotos = if (mainPhoto != null) listOf(mainPhoto) + photos.filter { it != mainPhoto } else photos
                        val formattedContent = EventParser.reformatEventText(row.text, row.account, row.created_at)
                        
                        val textVal = row.text ?: ""
                        val normalizedText = textVal.trim().lowercase(Locale.ROOT).replace("\\s+".toRegex(), " ")
                        
                        if (!seenIds.contains(row.id) && !seenTexts.contains(normalizedText)) {
                            seenIds.add(row.id)
                            seenTexts.add(normalizedText)
                            uniqueList.add(
                                PostItem(
                                    id = row.id,
                                    text = row.text,
                                    account = row.account,
                                    photos = finalPhotos,
                                    hashtags = parseJsonArray(row.hashtags_json),
                                    createdAt = row.created_at,
                                    type = row.type,
                                    snippet = row.snippet,
                                    displayMedia = mainPhoto,
                                    displayContent = formattedContent
                                )
                            )
                        }
                    }
                    uniqueList
                }
            }
            TabItem.PHOTOS -> {
                queries.getInstagramPhotos().asFlow().mapToList(Dispatchers.IO).map { list ->
                    list.map { row ->
                        PostItem(
                            id = row.id,
                            text = row.text,
                            account = row.account,
                            photos = listOf(row.photo_src),
                            hashtags = parseJsonArray(row.hashtags_json),
                            createdAt = row.created_at,
                            type = "PHOTO",
                            snippet = null,
                            displayMedia = row.photo_src,
                            displayContent = row.text ?: ""
                        )
                    }
                }
            }
            TabItem.EVENTS -> {
                queries.getEventPosters().asFlow().mapToList(Dispatchers.IO).map { list ->
                    list.map { row ->
                        PostItem(
                            id = row.id,
                            text = row.text,
                            account = row.account,
                            photos = listOf(row.file_name),
                            hashtags = parseJsonArray(row.hashtags_json),
                            createdAt = row.created_at,
                            type = "EVENT_POSTER",
                            snippet = null,
                            displayMedia = row.file_name,
                            displayContent = row.text ?: ""
                        )
                    }
                }
            }
            TabItem.BIRTHDAYS -> {
                queries.getBirthdays().asFlow().mapToList(Dispatchers.IO).map { list ->
                    list.map { row ->
                        PostItem(
                            id = row.id,
                            text = row.text,
                            account = row.account,
                            photos = listOf(row.file_name),
                            hashtags = parseJsonArray(row.hashtags_json),
                            createdAt = row.created_at,
                            type = "BIRTHDAY",
                            snippet = null,
                            displayMedia = row.file_name,
                            displayContent = row.text ?: ""
                        )
                    }
                }
            }
            TabItem.RECAPS -> {
                queries.getRecaps().asFlow().mapToList(Dispatchers.IO).map { list ->
                    list.map { row ->
                        PostItem(
                            id = row.id,
                            text = row.text,
                            account = row.account,
                            photos = listOf(row.file_name),
                            hashtags = parseJsonArray(row.hashtags_json),
                            createdAt = row.created_at,
                            type = "EVENT_RECAP",
                            snippet = null,
                            displayMedia = row.file_name,
                            displayContent = row.text ?: ""
                        )
                    }
                }
            }
            TabItem.SEARCH -> {
                queries.getAllPosts().asFlow().mapToList(Dispatchers.IO).map { list ->
                    val all = list.map { row ->
                        val photos = parseJsonArray(row.photos_json)
                        PostItem(
                            id = row.id,
                            text = row.text,
                            account = row.account,
                            photos = photos,
                            hashtags = parseJsonArray(row.hashtags_json),
                            createdAt = row.created_at,
                            type = null,
                            snippet = null,
                            displayMedia = photos.firstOrNull(),
                            displayContent = EventParser.cleanPostText(row.text ?: "")
                        )
                    }
                    if (searchQuery.trim().isEmpty()) {
                        emptyList()
                    } else {
                        val q = searchQuery.lowercase(Locale.ROOT)
                        all.filter {
                            (it.text?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                                    (it.account?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                                    (it.displayContent.lowercase(Locale.ROOT).contains(q))
                        }
                    }
                }
            }
            else -> kotlinx.coroutines.flow.flowOf(emptyList())
        }
        flow
    }.collectAsState(initial = emptyList())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlue)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBlue)
                    .padding(top = 28.dp, bottom = 8.dp)
            ) {
                // Brand logo container with sync status and action
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val imageResId = context.resources.getIdentifier("logo", "drawable", context.packageName)
                        if (imageResId != 0) {
                            Image(
                                painter = painterResource(id = imageResId),
                                contentDescription = "Rotary Club of Nairobi South",
                                modifier = Modifier.height(36.dp),
                                contentScale = ContentScale.Inside
                            )
                        } else {
                            Text(
                                text = "RotaryNairobis",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = CopperGold,
                                fontFamily = FontFamily.Serif
                            )
                        }

                        // Status Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(syncStatus.color.copy(alpha = 0.15f))
                                .border(1.dp, syncStatus.color.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(syncStatus.color, CircleShape)
                                )
                                Text(
                                    text = syncStatus.label,
                                    color = TextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = lastSyncText,
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    syncStatus = SyncStatusState.SYNCING
                                    val result = SyncService.performSync(context, database)
                                    result.onSuccess { summary ->
                                        syncStatus = SyncStatusState.IDLE
                                        val lastTime = sharedPrefs.getString("last_sync_timestamp", null)
                                        if (lastTime != null) {
                                            lastSyncText = "Synced: " + formatLastSyncTime(lastTime)
                                        }
                                        Toast.makeText(
                                            context,
                                            "Sync completed! Synced ${summary.postsSynced} posts, ${summary.mediaSynced} media files.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }.onFailure { error ->
                                        syncStatus = SyncStatusState.ERROR
                                        Toast.makeText(context, "Sync failed: ${error.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        ) {
                            Text("🔄", fontSize = 16.sp)
                        }
                    }
                }


                // Category selection pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TabItem.values().forEach { tab ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(if (currentTab == tab) CopperGold else Color.Transparent)
                                .border(
                                    width = 1.dp,
                                    color = if (currentTab == tab) CopperGold else BorderSubtle,
                                    shape = RoundedCornerShape(9999.dp)
                                )
                                .clickable { currentTab = tab }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tab.title,
                                color = if (currentTab == tab) ObsidianBlue else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (currentTab == tab) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderSubtle, modifier = Modifier.fillMaxWidth())

            // Main Content Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (currentTab) {
                    TabItem.HOME -> HomeFeed(postsList) { selectedPostForDrawer = it }
                    TabItem.PHOTOS -> PhotoGrid(postsList) { selectedPostForDrawer = it }
                    TabItem.EVENTS -> EventGrid(postsList, "No event posters found", "📅") { selectedPostForDrawer = it }
                    TabItem.BIRTHDAYS -> EventGrid(postsList, "No birthday celebrations found", "🎂") { selectedPostForDrawer = it }
                    TabItem.RECAPS -> EventGrid(postsList, "No event recaps found yet", "🎞️") { selectedPostForDrawer = it }
                    TabItem.SEARCH -> SearchFeed(
                        postsList,
                        searchQuery,
                        onQueryChange = { searchQuery = it },
                        onItemClick = { selectedPostForDrawer = it }
                    )
                    TabItem.ABOUT -> AboutPage(context)
                    TabItem.RCNS -> RcnsPage(context)
                    TabItem.RI_HISTORY -> RiHistoryPage(context)
                }
            }

        }

        // Slide-up Detail Drawer Overlay (Hickey Context-Driven Sliding Drawer Pattern)
        AnimatedVisibility(
            visible = selectedPostForDrawer != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            val post = selectedPostForDrawer
            if (post != null) {
                DetailDrawer(post = post, onClose = { selectedPostForDrawer = null })
            }
        }
    }
}

@Composable
fun HomeFeed(posts: List<PostItem>, onItemClick: (PostItem) -> Unit) {
    val today = remember { LocalDate.now() }
    val upcoming = remember(posts) {
        posts.filterIndexed { index, post ->
            val eventDate = EventParser.parseEventDate(post.text, post.createdAt)
            if (eventDate != null) {
                eventDate >= today
            } else {
                // Heuristic fallback for upcoming keyword matching
                val text = (post.text ?: "").lowercase(Locale.ROOT)
                val hasFutureKeyword = listOf("join us", "register", "upcoming", "save the date", "invites you", "tomorrow", "this coming", "no fellowship").any { text.contains(it) }
                index < 6 && hasFutureKeyword
            }
        }
    }
    val previous = remember(posts) { posts.filter { !upcoming.contains(it) } }

    if (posts.isEmpty()) {
        EmptyState(title = "No Events Loaded", desc = "No event announcements are currently available.")
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Upcoming Events (${upcoming.size})",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontFamily = FontFamily.Serif,
                    color = CopperGold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            if (upcoming.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No upcoming events scheduled.", color = TextMuted, fontSize = 14.sp)
                    }
                }
            } else {
                items(upcoming) { post ->
                    EventCard(post = post, isUpcoming = true, onClick = { onItemClick(post) })
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Previous Events (${previous.size})",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontFamily = FontFamily.Serif,
                    color = CopperGold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            if (previous.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No past events in the ledger.", color = TextMuted, fontSize = 14.sp)
                    }
                }
            } else {
                items(previous) { post ->
                    EventCard(post = post, isUpcoming = false, onClick = { onItemClick(post) })
                }
            }
        }
    }
}

@Composable
fun EventCard(post: PostItem, isUpcoming: Boolean, onClick: () -> Unit) {
    val eventDate = remember(post) { EventParser.parseEventDate(post.text, post.createdAt) }
    val displayDate = remember(eventDate) { EventParser.formatExtractedDate(eventDate) }
    val venue = remember(post) { EventParser.extractVenue(post.text) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PanelBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "@${post.account ?: "rcns"}",
                color = TextMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isUpcoming) Color(0x33E5A93C) else Color(0x1Ac8c7c5))
                    .border(
                        1.dp,
                        if (isUpcoming) Color(0x66E5A93C) else Color(0x33c8c7c5),
                        RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isUpcoming) "Upcoming" else "Past Event",
                    color = if (isUpcoming) CopperGold else TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (displayDate.isNotEmpty()) {
                Text(text = displayDate, color = CopperGold, fontSize = 16.sp, fontStyle = FontStyle.Italic, fontFamily = FontFamily.Serif)
            }
            if (!venue.isNullOrEmpty()) {
                Text(text = "📍 $venue", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text(
            text = post.displayContent,
            color = TextPrimary,
            fontSize = 14.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 20.sp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Read details", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(4.dp))
            Text("→", color = TextMuted, fontSize = 14.sp)
        }
    }
}

@Composable
fun PhotoGrid(posts: List<PostItem>, onItemClick: (PostItem) -> Unit) {
    if (posts.isEmpty()) {
        EmptyState(title = "No Photos Loaded", desc = "No photos are currently available in the ledger.")
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(1.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            items(posts) { post ->
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .background(PanelBg)
                        .clickable { onItemClick(post) }
                ) {
                    val file = post.displayMedia
                    if (!file.isNullOrEmpty()) {
                        AsyncImage(
                            model = "https://rotarynairobis.com/photos/$file",
                            contentDescription = post.displayContent,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EventGrid(
    posts: List<PostItem>,
    emptyMessage: String,
    emptyIcon: String,
    onItemClick: (PostItem) -> Unit
) {
    if (posts.isEmpty()) {
        EmptyState(title = emptyMessage, desc = "No records found.", icon = emptyIcon)
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(posts) { post ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(PanelBg)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                        .clickable { onItemClick(post) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .background(ObsidianBlue)
                    ) {
                        val file = post.displayMedia
                        if (!file.isNullOrEmpty()) {
                            AsyncImage(
                                model = "https://rotarynairobis.com/photos/$file",
                                contentDescription = post.text,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = when (post.type) {
                                "BIRTHDAY" -> "Birthday Celebration"
                                "EVENT_POSTER" -> "Event Poster"
                                "EVENT_RECAP" -> "Event Recap"
                                else -> "Club Photo"
                            },
                            color = CopperGold,
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic,
                            fontFamily = FontFamily.Serif
                        )
                        Text(
                            text = post.text ?: "",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchFeed(
    posts: List<PostItem>,
    query: String,
    onQueryChange: (String) -> Unit,
    onItemClick: (PostItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Search Input Bar
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search fellowship, activities, milestones...", color = TextMuted) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = TextMuted,
                        modifier = Modifier.clickable { onQueryChange("") }
                    )
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PanelBg,
                unfocusedContainerColor = PanelBg,
                focusedBorderColor = BorderFocus,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(9999.dp)
        )

        if (query.trim().isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📂", fontSize = 48.sp)
                    Text("Start searching to explore the archive", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
                    Text("Enter a keyword above to search the club's history, events, and photo archives.", color = TextMuted, fontSize = 13.sp)
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Or try searching for:", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("fellowship", "birthday", "tree", "recap").forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .clip(RoundedCornerShape(9999.dp))
                                    .background(Color(0x330067C8))
                                    .border(1.dp, Color(0x660067C8), RoundedCornerShape(9999.dp))
                                    .clickable { onQueryChange(tag) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("#$tag", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else if (posts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("No results found for \"$query\"", color = TextMuted, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(posts) { post ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PanelBg)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                            .clickable { onItemClick(post) }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // User Avatar
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BorderSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("R", color = CopperGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        // Post detail columns
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = post.account ?: "rcns",
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "@${post.account?.lowercase(Locale.ROOT) ?: "rcns"}",
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                Text(
                                    text = "Fact #${post.id}",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }

                            Text(
                                text = post.displayContent,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )

                            // Media preview grid
                            if (post.photos.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    post.photos.take(4).forEach { photo ->
                                        AsyncImage(
                                            model = "https://rotarynairobis.com/photos/$photo",
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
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

@Composable
fun DetailDrawer(post: PostItem, onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable { onClose() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .clickable(enabled = false, onClick = {}) // prevent close propagation
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(PanelBg)
                .border(1.dp, BorderSubtle, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .padding(20.dp)
        ) {
            // Close Button header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = when (post.type) {
                            "BIRTHDAY" -> "Birthday Celebration"
                            "EVENT_POSTER" -> "Event Poster"
                            "EVENT_RECAP" -> "Event Recap"
                            else -> "Club Photo"
                        },
                        color = CopperGold,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        text = "Fact Ledger Detail",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(36.dp)
                        .background(BorderSubtle, CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextPrimary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main scroll body
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Media preview if present
                if (post.photos.isNotEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianBlue)
                                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = "https://rotarynairobis.com/photos/${post.photos.first()}",
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }

                // Description Title Section
                item {
                    Text(
                        text = "DESCRIPTION & DETAILS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianBlue)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = post.displayContent,
                            color = TextSecondary,
                            fontSize = 14.sp,
                            lineHeight = 22.sp
                        )
                    }
                }

                // Date/Time meta if present
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!post.createdAt.isNullOrEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PanelBg)
                                    .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Text("LEDGER DATE", fontSize = 9.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                                    Text(post.createdAt.substring(0, 10), fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PanelBg)
                                .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                textTagLabel(post.hashtags)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun textTagLabel(tags: List<String>) {
    Text("HASHTAGS", fontSize = 9.sp, color = TextMuted, fontWeight = FontWeight.Bold)
    Text(
        text = if (tags.isNotEmpty()) tags.joinToString(" ") { "#$it" } else "None",
        fontSize = 13.sp,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun EmptyState(title: String, desc: String, icon: String = "📷") {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(icon, fontSize = 48.sp)
            Text(title, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
            Text(desc, color = TextMuted, fontSize = 13.sp)
        }
    }
}

// Utility function to parse JSON string array e.g. ["photo.jpg"]
fun parseJsonArray(jsonStr: String?): List<String> {
    if (jsonStr.isNullOrEmpty()) return emptyList()
    return try {
        jsonStr
            .replace("[", "")
            .replace("]", "")
            .replace("\"", "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    } catch (e: Exception) {
        emptyList()
    }
}
