package com.meowtify.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.MeowtifyUiState
import com.meowtify.mobile.data.Track
import com.meowtify.mobile.ui.components.ArtworkBox
import com.meowtify.mobile.ui.components.OfflineBanner
import com.meowtify.mobile.ui.components.ProfileAvatar
import com.meowtify.mobile.ui.components.TrackRow
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.MeowtifyColors

private data class BrowseTile(
    val title: String,
    val bgColor: Long,
    val filterKey: String,
    val keywords: List<String> = emptyList(),
    val isStatsAction: Boolean = false
)

private data class BrowseSection(
    val id: String,
    val title: String,
    val items: List<BrowseTile>,
    val extraItems: List<BrowseTile> = emptyList(),
    val showSeeAll: Boolean = false
)

private data class DiscoverCard(
    val tag: String,
    val filterKey: String,
    val keywords: List<String>,
    val c1: Long,
    val c2: Long
)

@Composable
fun SearchScreen(
    state: MeowtifyUiState,
    onPlayTrack: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onGoToDownloads: () -> Unit,
    onOpenProfileDrawer: () -> Unit = {},
    onOpenStats: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var activeTile by remember { mutableStateOf<BrowseTile?>(null) }
    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
    val env = LocalUiEnv.current
    val accent = LocalAccentColor.current
    val showExtras = env.showMeowtifyExtras || state.isOffline

    val allTracks = remember(state.tracks) { state.tracks.values.toList() }

    // Real cover pool pulled from library tracks & collections for tilted category thumbnails
    val coverPool = remember(state.tracks, state.collections) {
        val fromTracks = state.tracks.values
            .filter { !it.artUrl.isNullOrBlank() }
            .distinctBy { it.artUrl }
            .map { Triple(it.artUrl, it.artColorStart, it.artColorEnd) }
        val fromCols = state.collections
            .filter { !it.artUrl.isNullOrBlank() }
            .distinctBy { it.artUrl }
            .map { Triple(it.artUrl, it.artColorStart, it.artColorEnd) }
        (fromTracks + fromCols).ifEmpty {
            listOf(Triple(null, 0xFF282828L, 0xFF181818L))
        }
    }

    val topQuickTiles = remember(showExtras) {
        listOf(
            BrowseTile("Music", 0xFFE8115B, "__music__"),
            BrowseTile("Podcasts", 0xFF006450, "__podcasts__", listOf("podcast", "episode", "talk", "show", "cast")),
            BrowseTile("Audiobooks", 0xFF1E3264, "__audiobooks__", listOf("book", "chapter", "story", "audio")),
            BrowseTile("Live Events", 0xFF7B2CBF, "__live__", listOf("live", "vivo", "concert", "session", "acoustic")),
            if (showExtras) BrowseTile("Downloaded", 0xFF1DB954, "__downloaded__")
            else BrowseTile("Made For You", 0xFF8D67AB, "__liked__")
        )
    }

    val discoverCards = remember {
        listOf(
            DiscoverCard("#reggaeton mexa", "#reggaeton mexa", listOf("reggaeton", "mexa", "bellakeo", "perreo", "peso", "natanael"), 0xFF154E5A, 0xFF091B20),
            DiscoverCard("#indiecore", "#indiecore", listOf("indie", "alt", "dream", "bedroom", "mac", "vaguens"), 0xFF3E3E44, 0xFF161618),
            DiscoverCard("#corridos", "#corridos", listOf("corrido", "tumbado", "junior", "fuerza", "gabito", "luis"), 0xFF5A3D1E, 0xFF1B140C),
            DiscoverCard("#synthpop", "#synthpop", listOf("synth", "pop", "disco", "retro", "neon", "80"), 0xFF5F2366, 0xFF1D0D21),
            DiscoverCard("#lofi chill", "#lofi chill", listOf("lofi", "chill", "ambient", "sleep", "piano", "calm"), 0xFF1E4C3E, 0xFF0C1A16),
            DiscoverCard("#hip-hop", "#hip-hop", listOf("hip", "rap", "trap", "drill", "boom"), 0xFF4F2B1D, 0xFF19100C)
        )
    }

    val wrappedTiles = remember {
        listOf(
            BrowseTile("2026 in\nMusic", 0xFF1E1E1E, "__stats__", isStatsAction = true),
            BrowseTile("2026 in\nPodcasts", 0xFF1E1E1E, "__podcasts__", listOf("podcast", "talk", "show", "cast"))
        )
    }

    val sections = remember(showExtras) {
        listOf(
            BrowseSection(
                id = "more",
                title = "More for you",
                items = listOf(
                    BrowseTile("New\nReleases", 0xFF5A780B, "__recent__"),
                    BrowseTile("New Year's", 0xFFE9145F, "__party__", listOf("party", "fiesta", "dance", "club", "year")),
                    BrowseTile("Happy\nHolidays", 0xFF8B1D36, "__holidays__", listOf("holiday", "christmas", "navidad", "winter", "snow")),
                    BrowseTile("Upcoming\nReleases", 0xFF0B6E5B, "__recent__"),
                    BrowseTile("Charts", 0xFF8D67AB, "__top__"),
                    if (showExtras) BrowseTile("Local\nVault", 0xFF4E5D6C, "__local__")
                    else BrowseTile("Spotify\nSessions", 0xFFE1118C, "__live__", listOf("live", "session", "acoustic", "vivo"))
                )
            ),
            BrowseSection(
                id = "genres",
                title = "Genres",
                showSeeAll = true,
                items = listOf(
                    BrowseTile("Indie", 0xFFE11132, "Indie", listOf("indie", "bedroom", "garage", "alt")),
                    BrowseTile("Alternative", 0xFFD94111, "Alternative", listOf("alternative", "alt", "grunge", "emo")),
                    BrowseTile("Hip-Hop", 0xFF4F7B94, "Hip-Hop", listOf("hip", "hop", "rap", "trap")),
                    BrowseTile("Dance/\nElectronic", 0xFF467891, "Dance/Electronic", listOf("dance", "electronic", "house", "edm", "techno")),
                    BrowseTile("Latin", 0xFF1D6BE3, "Latin", listOf("latin", "reggaeton", "salsa", "bachata", "cumbia", "corrido")),
                    BrowseTile("Pop", 0xFF45738F, "Pop", listOf("pop", "main", "synth"))
                ),
                extraItems = listOf(
                    BrowseTile("Rock", 0xFFE61E32, "Rock", listOf("rock", "punk", "metal", "guitar")),
                    BrowseTile("R&B", 0xFFDC148C, "R&B", listOf("r&b", "soul", "neo")),
                    BrowseTile("K-Pop", 0xFF148A08, "K-Pop", listOf("kpop", "k-pop", "korean")),
                    BrowseTile("Regional\nMexicano", 0xFF7D4B32, "Regional Mexicano", listOf("corrido", "banda", "norteño", "mex")),
                    BrowseTile("Anime", 0xFF6B2CA0, "Anime", listOf("anime", "ost", "jp", "vocaloid")),
                    BrowseTile("Jazz", 0xFF477D95, "Jazz", listOf("jazz", "blues", "sax"))
                )
            ),
            BrowseSection(
                id = "podcasts",
                title = "Podcasts",
                showSeeAll = true,
                items = listOf(
                    BrowseTile("Podcast\nCharts", 0xFF1D376E, "Podcast Charts", listOf("podcast", "chart", "top")),
                    BrowseTile("Music", 0xFFE91463, "__music__"),
                    BrowseTile("Arts &\nEntertain-\nment", 0xFFD81159, "Arts & Entertainment", listOf("art", "movie", "film", "show")),
                    BrowseTile("Business &\nTechnology", 0xFF1F345C, "Business & Technology", listOf("tech", "news", "biz")),
                    BrowseTile("Comedy", 0xFFE11E87, "Comedy", listOf("comedy", "funny", "humor")),
                    BrowseTile("Educational", 0xFF3B46C8, "Educational", listOf("learn", "science", "history", "edu"))
                ),
                extraItems = listOf(
                    BrowseTile("True Crime", 0xFF535353, "True Crime", listOf("crime", "mystery", "dark")),
                    BrowseTile("Sports", 0xFF006450, "Sports", listOf("sport", "futbol", "nba"))
                )
            ),
            BrowseSection(
                id = "audiobooks",
                title = "Audiobooks",
                showSeeAll = true,
                items = listOf(
                    BrowseTile("Biography &\nMemoir", 0xFF007B6B, "Biography & Memoir", listOf("bio", "life", "memoir")),
                    BrowseTile("Fiction &\nLiterature", 0xFF4F7F96, "Fiction & Literature", listOf("fiction", "novel", "story")),
                    BrowseTile("History", 0xFF7A7A7A, "History", listOf("history", "war", "past")),
                    BrowseTile("Kids &\nFamily", 0xFFB41E8E, "Kids & Family", listOf("kids", "family", "disney")),
                    BrowseTile("LGBTQ+", 0xFF8E67AD, "LGBTQ+", listOf("pride", "queer", "love")),
                    BrowseTile("Mystery &\nThriller", 0xFF1E73D8, "Mystery & Thriller", listOf("mystery", "dark", "night"))
                ),
                extraItems = listOf(
                    BrowseTile("Self-Help", 0xFF2B6F52, "Self-Help", listOf("focus", "calm", "mind")),
                    BrowseTile("Sci-Fi", 0xFF3B368F, "Sci-Fi", listOf("space", "sci", "future"))
                )
            ),
            BrowseSection(
                id = "moods",
                title = "Moods & Activities",
                showSeeAll = true,
                items = listOf(
                    BrowseTile("In the car", 0xFF2B3EBA, "In the car", listOf("drive", "car", "road", "highway", "ride")),
                    BrowseTile("Sleep", 0xFF2A344B, "Sleep", listOf("sleep", "night", "noche", "soft", "ambient", "lullaby")),
                    BrowseTile("Mood", 0xFFE1118C, "Mood", listOf("mood", "sad", "feel", "love", "amor", "heart")),
                    BrowseTile("Party", 0xFF8E67B0, "Party", listOf("party", "fiesta", "club", "dance", "remix")),
                    BrowseTile("Workout", 0xFF7D7D7D, "Workout", listOf("gym", "run", "power", "hard", "bass")),
                    BrowseTile("Chill", 0xFF4A7A6F, "Chill", listOf("chill", "lofi", "calm", "relax", "sunday"))
                ),
                extraItems = listOf(
                    BrowseTile("Focus", 0xFF503750, "Focus", listOf("focus", "study", "piano", "instrumental")),
                    BrowseTile("Explicit\nHits", 0xFF9C1B2B, "__explicit__")
                )
            )
        )
    }

    // Picked real track from library (like Spotify's featured banner in Search, zero fake ads)
    val pickedTrack = remember(allTracks, state.player.currentTrackUri) {
        allTracks.firstOrNull { it.uri != state.player.currentTrackUri && !it.artUrl.isNullOrBlank() }
            ?: allTracks.firstOrNull()
    }

    val results = remember(query, activeTile, allTracks, state.stats.topTracks) {
        val q = query.trim().lowercase()
        when {
            q.isNotEmpty() -> allTracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artistNames.lowercase().contains(q) ||
                    it.albumName.lowercase().contains(q)
            }
            activeTile != null -> {
                val tile = activeTile!!
                when (tile.filterKey) {
                    "__music__" -> allTracks
                    "__liked__" -> allTracks.filter { it.liked }.ifEmpty { allTracks }
                    "__downloaded__" -> allTracks.filter { it.downloaded || it.isLocal }
                    "__local__" -> allTracks.filter { it.isLocal }
                    "__explicit__" -> allTracks.filter { it.explicit }.ifEmpty { allTracks }
                    "__recent__" -> allTracks.reversed().take(40)
                    "__top__" -> {
                        val topNames = state.stats.topTracks.map { it.first.lowercase() }.toSet()
                        if (topNames.isNotEmpty()) allTracks.filter { it.title.lowercase() in topNames }.ifEmpty { allTracks.take(30) }
                        else allTracks.sortedByDescending { it.liked }.take(30)
                    }
                    else -> {
                        val kws = tile.keywords
                        val matched = if (kws.isNotEmpty()) {
                            allTracks.filter { t ->
                                val hay = "${t.title} ${t.artistNames} ${t.albumName}".lowercase()
                                kws.any { kw -> hay.contains(kw) }
                            }
                        } else emptyList()
                        // Always show real curated fallback if library doesn't carry genre metadata
                        matched.ifEmpty { allTracks.take(25) }
                    }
                }
            }
            else -> emptyList()
        }
    }

    val handleTileClick: (BrowseTile) -> Unit = { tile ->
        if (tile.isStatsAction) {
            onOpenStats()
        } else {
            // Keep search input blank when browsing categories
            query = ""
            activeTile = tile
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(MeowtifyColors.Background))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 148.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        // Header with PFP + Search title
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    avatarUrl = state.auth.avatarUrl,
                    name = state.auth.displayName ?: state.auth.username ?: "M",
                    size = 34.dp,
                    onClick = onOpenProfileDrawer
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Search",
                    color = MeowtifyColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Crisp white search bar
        item {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isNotBlank()) activeTile = null
                },
                placeholder = {
                    Text(
                        text = if (showExtras) "Songs, artists, or browse..." else "What do you want to listen to?",
                        color = Color(0xFF4B4B4B),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFF181818), modifier = Modifier.size(24.dp))
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color.Black)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(6.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(14.dp))
        }

        if (state.isOffline) {
            item {
                OfflineBanner(
                    downloadedCount = state.downloadedTracksCount,
                    totalCount = state.totalTracksCount,
                    isForced = state.downloadConfig.forceOfflineMode,
                    onGoToDownloads = onGoToDownloads,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        if (query.isBlank() && activeTile == null) {
            // 1. Compact top 2-column category grid (Music, Podcasts, Audiobooks, Live Events, Made For You)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    topQuickTiles.chunked(2).forEachIndexed { rowIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEachIndexed { colIdx, tile ->
                                val art = coverPool[(rowIdx * 2 + colIdx) % coverPool.size]
                                SpotifyCategoryTile(
                                    tile = tile,
                                    art = art,
                                    heightDp = 56,
                                    hasWallpaper = env.hasWallpaper,
                                    modifier = Modifier.weight(1f),
                                    onClick = { handleTileClick(tile) }
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }

            // 2. Picked for you card (real library track, zero fake ads)
            if (pickedTrack != null) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = "Picked for you",
                            color = MeowtifyColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "From your library",
                            color = MeowtifyColors.TextSecondary,
                            fontSize = 11.5.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = Color(pickedTrack.artColorStart).copy(alpha = if (env.hasWallpaper) 0.55f else 0.34f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clickable { onPlayTrack(pickedTrack) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ArtworkBox(
                                    colorStart = pickedTrack.artColorStart,
                                    colorEnd = pickedTrack.artColorEnd,
                                    size = 116.dp,
                                    cornerRadius = 8.dp,
                                    artUrl = pickedTrack.artUrl
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Single • ${pickedTrack.artistNames}",
                                            color = Color.White.copy(alpha = 0.80f),
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = pickedTrack.title,
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onToggleLike(pickedTrack) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (pickedTrack.liked) Icons.Filled.CheckCircle else Icons.Filled.AddCircleOutline,
                                                contentDescription = "Like",
                                                tint = if (pickedTrack.liked) accent else Color.White.copy(alpha = 0.90f),
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                                .clickable { onPlayTrack(pickedTrack) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.PlayArrow,
                                                contentDescription = "Play",
                                                tint = Color.Black,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                }
            }

            // 3. Discover something new horizontal hashtag cards
            item {
                Text(
                    text = "Discover something new",
                    color = MeowtifyColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(discoverCards) { idx, card ->
                        val art = coverPool[(idx + 2) % coverPool.size]
                        Box(
                            modifier = Modifier
                                .width(126.dp)
                                .height(186.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    query = ""
                                    activeTile = BrowseTile(card.tag, card.c1, card.filterKey, card.keywords)
                                }
                        ) {
                            ArtworkBox(
                                colorStart = card.c1,
                                colorEnd = card.c2,
                                size = 186.dp,
                                cornerRadius = 10.dp,
                                artUrl = art.first,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.55f to Color.Black.copy(alpha = 0.15f),
                                            1.0f to Color.Black.copy(alpha = 0.86f)
                                        )
                                    )
                            )
                            Text(
                                text = card.tag,
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }

            // 4. 2026 Wrapped dark duo tiles
            item {
                Text(
                    text = "2026 Wrapped",
                    color = MeowtifyColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    wrappedTiles.forEachIndexed { idx, tile ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(94.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clipToBounds()
                                .background(Color(tile.bgColor).copy(alpha = if (env.hasWallpaper) 0.78f else 1f))
                                .clickable { handleTileClick(tile) }
                        ) {
                            Text(
                                text = tile.title,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 18.sp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 12.dp, y = 10.dp)
                                    .rotate(24f)
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.linearGradient(
                                            if (idx == 0) listOf(Color(0xFF42F59B), Color(0xFF6B5BFF), Color(0xFFE91E63))
                                            else listOf(Color(0xFFFFD54F), Color(0xFF26C6DA), Color(0xFFAB47BC))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "2026",
                                    color = Color(0xFF0A0A0A),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }

            // 5. All browse sections matching Spotify (More for you, Genres, Podcasts, Audiobooks, Moods & Activities)
            sections.forEachIndexed { secIdx, section ->
                item(key = "sec_${section.id}") {
                    val isExpanded = expandedSections[section.id] == true
                    val visibleItems = if (isExpanded) section.items + section.extraItems else section.items
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = section.title,
                                color = MeowtifyColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (section.showSeeAll && section.extraItems.isNotEmpty()) {
                                Text(
                                    text = if (isExpanded) "Show less" else "See all",
                                    color = MeowtifyColors.TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { expandedSections[section.id] = !isExpanded }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            visibleItems.chunked(2).forEachIndexed { rowIdx, pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEachIndexed { colIdx, tile ->
                                        val art = coverPool[(secIdx * 7 + rowIdx * 2 + colIdx) % coverPool.size]
                                        SpotifyCategoryTile(
                                            tile = tile,
                                            art = art,
                                            heightDp = 96,
                                            hasWallpaper = env.hasWallpaper,
                                            modifier = Modifier.weight(1f),
                                            onClick = { handleTileClick(tile) }
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeTile != null && query.isBlank()) {
                        IconButton(onClick = { activeTile = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MeowtifyColors.TextPrimary)
                        }
                        Text(
                            text = "${activeTile?.title?.replace("-\n", "")?.replace("\n", " ")} • ${results.size}",
                            color = MeowtifyColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = if (results.isEmpty()) "No matching tracks" else "${results.size} results",
                            color = MeowtifyColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            items(results, key = { it.uri }) { track ->
                TrackRow(
                    track = track,
                    isCurrent = state.player.currentTrackUri == track.uri,
                    isOffline = state.isOffline,
                    isPlaying = state.player.isPlaying,
                    onPlay = { onPlayTrack(track) },
                    onToggleDownload = { onToggleDownload(track) },
                    onToggleLike = { onToggleLike(track) }
                )
            }
        }
    }
}

@Composable
private fun SpotifyCategoryTile(
    tile: BrowseTile,
    art: Triple<String?, Long, Long>,
    heightDp: Int,
    hasWallpaper: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = Color(tile.bgColor).copy(alpha = if (hasWallpaper) 0.78f else 1f)
    val thumbSize = if (heightDp <= 60) 46.dp else 70.dp
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .clipToBounds()
            .background(bg)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = tile.title,
            color = Color.White,
            fontSize = if (heightDp <= 60) 13.5.sp else 15.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 18.sp,
            maxLines = if (heightDp <= 60) 2 else 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(if (heightDp <= 60) Alignment.CenterStart else Alignment.TopStart)
                .fillMaxWidth(0.66f)
                .padding(start = 11.dp, top = if (heightDp <= 60) 0.dp else 11.dp, end = 4.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = if (heightDp <= 60) 8.dp else 6.dp)
                .rotate(24f)
                .size(thumbSize)
                .shadow(6.dp, RoundedCornerShape(6.dp))
        ) {
            ArtworkBox(
                colorStart = art.second,
                colorEnd = art.third,
                size = thumbSize,
                cornerRadius = 6.dp,
                artUrl = art.first
            )
        }
    }
}
