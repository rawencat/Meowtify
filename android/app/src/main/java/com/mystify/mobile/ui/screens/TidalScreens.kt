package com.mystify.mobile.ui.screens

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import com.mystify.mobile.data.CoverImageCache
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mystify.mobile.data.CollectionKind
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.data.PlaylistCollection
import com.mystify.mobile.data.Track
import com.mystify.mobile.ui.components.ArtworkBox
import com.mystify.mobile.ui.components.OfflineBanner
import com.mystify.mobile.ui.components.QuickPickGridSkeleton
import com.mystify.mobile.ui.components.TidalHexSettingsIcon
import com.mystify.mobile.ui.components.TrackRowSkeleton
import com.mystify.mobile.ui.components.iconForCollection
import com.mystify.mobile.ui.components.springBounceClick
import com.mystify.mobile.ui.theme.LocalUiEnv
import com.mystify.mobile.ui.theme.LocalUiTokens

/**
 * 1:1 TIDAL Home screen matching Screenshot 4.
 */
@Composable
fun TidalHomeScreen(
    state: MystifyUiState,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfileDrawer: () -> Unit,
    onOpenLibrary: () -> Unit = {}
) {
    val tokens = LocalUiTokens.current
    val env = LocalUiEnv.current
    var selectedChip by remember { mutableStateOf("For you") }
    val bg = env.screenBackground(Color.Black)
    val filteredCols = remember(state.collections, selectedChip) {
        when (selectedChip) {
            "Staff Picks" -> state.collections.filter { it.kind == CollectionKind.ALBUM }.ifEmpty { state.collections }
            "Uploads" -> state.collections.filter { it.kind == CollectionKind.PLAYLIST }.ifEmpty { state.collections }
            else -> state.collections
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 148.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Home",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f).clickable { onOpenProfileDrawer() }
                )
                IconButton(onClick = onOpenSettings) {
                    TidalHexSettingsIcon(tint = Color.White, size = 23.dp)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("For you", "Staff Picks", "Uploads").forEach { tab ->
                    val active = selectedChip == tab
                    Surface(
                        color = if (active) Color.White else Color(0xFF1C1C20),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.clickable { selectedChip = tab }
                    ) {
                        Text(
                            text = tab,
                            color = if (active) Color.Black else Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            val quickPicks = filteredCols.take(6)
            if (quickPicks.isEmpty() && state.isLoadingLibrary) {
                QuickPickGridSkeleton()
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPicks.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { col ->
                                Surface(
                                    color = env.panelColor(tokens.surface),
                                    border = env.panelBorder()?.let { androidx.compose.foundation.BorderStroke(0.6.dp, it) },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f).height(52.dp).clickable { onOpenCollection(col) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ArtworkBox(col.artColorStart, col.artColorEnd, 52.dp, 4.dp, icon = iconForCollection(col.kind, col.uri), artUrl = col.artUrl)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                            Text(col.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(col.owner, color = Color(0xFF9A9AA2), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        item {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Albums you'll enjoy", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    "View all",
                    color = Color(0xFF9A9AA2),
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onOpenLibrary() }.padding(vertical = 4.dp, horizontal = 4.dp)
                )
            }
        }
        val enjoy = filteredCols.take(4)
        items(enjoy.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { col ->
                    Column(modifier = Modifier.weight(1f).clickable { onOpenCollection(col) }) {
                        ArtworkBox(
                            colorStart = col.artColorStart,
                            colorEnd = col.artColorEnd,
                            size = 180.dp,
                            cornerRadius = 6.dp,
                            icon = iconForCollection(col.kind, col.uri),
                            artUrl = col.artUrl,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(col.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(col.owner, color = Color(0xFF9A9AA2), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * 1:1 TIDAL Search screen matching Screenshot 3.
 */
@Composable
fun TidalSearchScreen(
    state: MystifyUiState,
    onPlayTrack: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onToggleLike: (Track) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var activeBrowse by remember { mutableStateOf<String?>(null) }
    val env = LocalUiEnv.current
    val bg = env.screenBackground(Color.Black)

    val results = remember(query, activeBrowse, state.tracks, state.stats.topTracks) {
        val q = query.trim().lowercase()
        val list = state.tracks.values.toList()
        when {
            q.isNotEmpty() -> list.filter {
                it.title.lowercase().contains(q) || it.artistNames.lowercase().contains(q) || it.albumName.lowercase().contains(q)
            }
            activeBrowse != null -> when (activeBrowse) {
                "New" -> list.reversed().take(40)
                "Top" -> {
                    val names = state.stats.topTracks.map { it.first.lowercase() }.toSet()
                    if (names.isNotEmpty()) list.filter { it.title.lowercase() in names }.ifEmpty { list.take(30) }
                    else list.sortedByDescending { it.liked }.take(30)
                }
                "Favorites" -> list.filter { it.liked }.ifEmpty { list }
                "Explicit" -> list.filter { it.explicit }.ifEmpty { list }
                "Long" -> list.sortedByDescending { it.durationMs }.take(40)
                else -> {
                    val needle = activeBrowse?.lowercase().orEmpty()
                    list.filter {
                        it.title.lowercase().contains(needle) || it.artistNames.lowercase().contains(needle) || it.albumName.lowercase().contains(needle)
                    }
                }
            }
            else -> emptyList()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = 12.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 148.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    if (it.isNotBlank()) activeBrowse = null
                },
                placeholder = { Text("Search", color = Color(0xFF6A6A72)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Color.Black) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color.Black)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(4.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            )
            Spacer(Modifier.height(10.dp))
        }

        if (query.isBlank() && activeBrowse == null) {
            item {
                TidalChipShelf("Quick Picks", listOf("Favorites", "Top", "New", "Explicit", "Long")) { activeBrowse = it }
                TidalChipShelf("Collections", state.collections.take(6).map { it.title }) { title ->
                    query = ""
                    activeBrowse = title.split(" ").first()
                }
                Spacer(Modifier.height(14.dp))
                TidalBrowseRow(Icons.Filled.CalendarToday, "New") { activeBrowse = "New" }
                TidalBrowseRow(Icons.Filled.EmojiEvents, "Top") { activeBrowse = "Top" }
                TidalBrowseRow(Icons.Filled.Favorite, "Favorites") { activeBrowse = "Favorites" }
                TidalBrowseRow(Icons.Filled.SurroundSound, "Long") { activeBrowse = "Long" }
            }
        } else {
            if (activeBrowse != null && query.isBlank()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeBrowse = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text("$activeBrowse • ${results.size}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            if (results.isEmpty()) {
                item {
                    Text(
                        "No tracks match \"$activeBrowse\"",
                        color = Color(0xFF9A9AA2),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                    )
                }
            }
            items(results, key = { it.uri }) { track ->
                val isGrayed = !state.canPlay(track)
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onPlayTrack(track) }.padding(horizontal = 16.dp, vertical = 9.dp).alpha(if (isGrayed) 0.5f else 1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkBox(track.artColorStart, track.artColorEnd, 48.dp, 4.dp, grayedOut = isGrayed, artUrl = track.artUrl)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artistNames, color = Color(0xFF9A9AA2), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onToggleLike(track) }) {
                        Icon(if (track.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TidalChipShelf(title: String, chips: List<String>, onClickChip: (String) -> Unit) {
    val env = LocalUiEnv.current
    var asList by remember { mutableStateOf(false) }
    Column(modifier = Modifier.padding(vertical = 10.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Surface(
                color = env.panelColor(Color(0xFF1F1F24)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.clickable { asList = !asList }
            ) {
                Text(
                    if (asList) "VIEW AS GRID" else "VIEW AS LIST",
                    color = Color(0xFFB5B5BC),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        if (asList) {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                chips.forEach { label ->
                    Surface(
                        color = env.panelColor(Color(0xFF28282E)),
                        border = env.panelBorder()?.let { androidx.compose.foundation.BorderStroke(0.6.dp, it) },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onClickChip(label) }
                    ) {
                        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
                    }
                }
            }
        } else {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(chips) { label ->
                    Surface(
                        color = env.panelColor(Color(0xFF28282E)),
                        border = env.panelBorder()?.let { androidx.compose.foundation.BorderStroke(0.6.dp, it) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable { onClickChip(label) }
                    ) {
                        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TidalBrowseRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * 1:1 TIDAL Album/Playlist Detail screen matching Screenshots 2 & 5.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TidalPlaylistDetailScreen(
    collection: PlaylistCollection,
    state: MystifyUiState,
    onBack: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onToggleCollectionDownload: () -> Unit,
    onToggleTrackDownload: (Track) -> Unit,
    onToggleLike: (Track) -> Unit
) {
    val tokens = LocalUiTokens.current
    val env = LocalUiEnv.current
    val context = LocalContext.current
    val showExtras = env.showMystifyExtras || state.isOffline
    val tracks = state.tracksFor(collection)
    val dlCount = tracks.count { it.downloaded || it.isLocal }
    val allDone = tracks.isNotEmpty() && dlCount == tracks.size
    val allLiked = tracks.isNotEmpty() && tracks.all { it.liked }
    val tint = Color(collection.artColorStart)
    var showCreditsModal by remember { mutableStateOf(false) }
    var headerArtBmp by remember(collection.artUrl) { mutableStateOf<android.graphics.Bitmap?>(collection.artUrl?.let { CoverImageCache.getMemoryCached(it) }) }
    LaunchedEffect(collection.artUrl) {
        val url = collection.artUrl
        if (!url.isNullOrBlank() && headerArtBmp == null) {
            headerArtBmp = CoverImageCache.load(url)
        }
    }
    val shareCollection: () -> Unit = {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${collection.title} — ${collection.owner}")
        }
        runCatching { context.startActivity(Intent.createChooser(send, "Share")) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (env.hasWallpaper) Brush.verticalGradient(colors = listOf(tint.copy(alpha = 0.36f), Color.Transparent), endY = 650f)
                else Brush.verticalGradient(colors = listOf(tint.copy(alpha = 0.48f), Color.Black, Color.Black), endY = 920f)
            )
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 148.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        item {
            // 1:1 TIDAL Album/Playlist hero with blurred album cover backdrop behind centered crisp artwork
            Box(modifier = Modifier.fillMaxWidth()) {
                headerArtBmp?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .let { m -> if (Build.VERSION.SDK_INT >= 31) m.blur(32.dp) else m }
                            .alpha(0.38f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.25f), if (env.hasWallpaper) Color.Transparent else Color.Black)
                                )
                            )
                    )
                }
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) }
                    IconButton(onClick = { showCreditsModal = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Color.White) }
                }

                ArtworkBox(collection.artColorStart, collection.artColorEnd, 186.dp, 6.dp, icon = iconForCollection(collection.kind, collection.uri), artUrl = collection.artUrl)
                Spacer(Modifier.height(14.dp))
                Text(collection.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (showExtras) "${collection.owner} • $dlCount of ${tracks.size} downloaded" else "Album by ${collection.owner}",
                    color = Color(0xFFB5B5BC),
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(6.dp))
                Surface(color = tokens.qualityBadgeBg, shape = RoundedCornerShape(4.dp)) {
                    Text("HIGH", color = tokens.qualityBadgeFg, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                Spacer(Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(color = Color.White, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(46.dp).clickable { onPlayAll(false) }) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(color = Color(0xFF232328), shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(46.dp).clickable { onPlayAll(true) }) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shuffle, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TidalActionIcon(
                        if (allLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        "Add",
                        tint = if (allLiked) tokens.qualityBadgeFg else Color.White
                    ) {
                        val target = tracks.filter { !it.liked }
                        if (target.isEmpty()) tracks.forEach { onToggleLike(it) }
                        else target.forEach { onToggleLike(it) }
                    }
                    TidalActionIcon(Icons.Filled.Info, "Credits") { showCreditsModal = true }
                    TidalActionIcon(if (allDone) Icons.Filled.CheckCircle else Icons.Filled.ArrowDownward, "Download", tint = if (allDone) tokens.qualityBadgeFg else Color.White) { onToggleCollectionDownload() }
                    TidalActionIcon(Icons.Filled.Share, "Share") { shareCollection() }
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Download", color = Color(0xFF9A9AA2), fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(checked = allDone, onCheckedChange = { onToggleCollectionDownload() }, colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White))
                }
                }
            }
        }

        if (tracks.isEmpty()) {
            if (state.isLoadingCollection) {
                items(8) { TrackRowSkeleton() }
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> t.uri }) { idx, track ->
                val isGrayed = !state.canPlay(track)
                val isCurrent = state.player.currentTrackUri == track.uri
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onPlayTrack(track) }.padding(horizontal = 16.dp, vertical = 11.dp).alpha(if (isGrayed) 0.45f else 1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${idx + 1}", color = if (isCurrent) tokens.qualityBadgeFg else Color(0xFF8C8C94), fontSize = 13.sp, modifier = Modifier.width(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(track.title, color = if (isCurrent) tokens.qualityBadgeFg else Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            if (track.explicit) {
                                Spacer(Modifier.width(5.dp))
                                Surface(color = Color(0xFF2C2C32), shape = RoundedCornerShape(3.dp)) {
                                    Text("E", color = Color(0xFFB5B5BC), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                }
                            }
                        }
                        Text(if (isGrayed) "${track.artistNames} • Not downloaded" else track.artistNames, color = Color(0xFF8C8C94), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (showExtras && (track.downloaded || track.isLocal)) {
                        Icon(Icons.Filled.CheckCircle, null, tint = tokens.qualityBadgeFg, modifier = Modifier.size(16.dp).padding(end = 4.dp))
                    }
                    IconButton(onClick = { onToggleTrackDownload(track) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Color(0xFF8C8C94), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showCreditsModal) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreditsModal = false },
            sheetState = sheetState,
            containerColor = Color(0xFF141418),
            contentColor = Color.White,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Text("Credits & Info", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(10.dp))
                Text("Title: ${collection.title}", color = Color.White, fontSize = 14.sp)
                Text("Curator / Artist: ${collection.owner}", color = Color(0xFFB5B5BC), fontSize = 13.sp)
                Text(
                    text = if (showExtras) "Tracks: ${tracks.size} ($dlCount downloaded)" else "Tracks: ${tracks.size}",
                    color = Color(0xFFB5B5BC),
                    fontSize = 13.sp
                )
                Text("Audio tier: ${state.player.formatLabel.ifBlank { "HIGH • Lossless" }}", color = tokens.qualityBadgeFg, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = Color(0xFF232328),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).clickable {
                            showCreditsModal = false
                            onToggleCollectionDownload()
                        }
                    ) {
                        Row(modifier = Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (allDone) Icons.Filled.DeleteOutline else Icons.Filled.ArrowDownward, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (allDone) "Remove DL" else "Download", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        color = Color(0xFF232328),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).clickable {
                            showCreditsModal = false
                            shareCollection()
                        }
                    ) {
                        Row(modifier = Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Share, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TidalActionIcon(icon: ImageVector, label: String, tint: Color = Color.White, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.springBounceClick { onClick() }.padding(horizontal = 10.dp, vertical = 4.dp)) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color(0xFFB5B5BC), fontSize = 11.sp)
    }
}

/**
 * 1:1 TIDAL Collection / Library screen matching Screenshot 1 (Albums / Playlists list rows).
 */
@Composable
fun TidalLibraryScreen(
    state: MystifyUiState,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfileDrawer: () -> Unit
) {
    val env = LocalUiEnv.current
    val showExtras = env.showMystifyExtras || state.isOffline
    var filterMode by remember { mutableStateOf("All") }
    var sortAlpha by remember { mutableStateOf(false) }

    val filtered = remember(state.collections, filterMode, sortAlpha, state.tracks) {
        state.collections.filter { col ->
            when (filterMode) {
                "Playlists" -> col.kind == CollectionKind.PLAYLIST
                "Albums" -> col.kind == CollectionKind.ALBUM
                "Downloaded" -> state.downloadedCountFor(col) > 0
                else -> true
            }
        }.let { list -> if (sortAlpha) list.sortedBy { it.title.lowercase() } else list }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(Color.Black))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 148.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (filterMode == "All") "Collection" else filterMode,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f).clickable { onOpenProfileDrawer() }
                )
                IconButton(onClick = { sortAlpha = !sortAlpha }) {
                    Icon(Icons.Filled.SwapVert, contentDescription = "Sort", tint = if (sortAlpha) Color(0xFF39E5E5) else Color.White, modifier = Modifier.size(22.dp))
                }
                IconButton(onClick = onOpenSettings) {
                    TidalHexSettingsIcon(tint = Color.White, size = 22.dp)
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                items(listOf("All", "Playlists", "Albums", "Downloaded")) { chip ->
                    val active = filterMode == chip
                    Surface(
                        color = if (active) Color.White else env.panelColor(Color(0xFF1C1C20)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.clickable { filterMode = chip }
                    ) {
                        Text(
                            chip,
                            color = if (active) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
        items(filtered, key = { it.uri }) { col ->
            val dl = state.downloadedCountFor(col)
            val total = state.totalCountFor(col)
            val grayed = state.isOffline && dl == 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCollection(col) }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
                    .alpha(if (grayed) 0.45f else 1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkBox(col.artColorStart, col.artColorEnd, 58.dp, 4.dp, grayedOut = grayed, icon = iconForCollection(col.kind, col.uri), artUrl = col.artUrl)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(col.title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(col.owner, color = Color(0xFFB5B5BC), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = if (showExtras) "$dl of $total downloaded" else col.kind.name.lowercase().replaceFirstChar { it.uppercase() },
                        color = Color(0xFF7D7D85),
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = { onOpenCollection(col) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Color(0xFF8C8C94), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
