package com.meowtify.mobile.ui.screens.themes

import android.content.Intent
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.CollectionKind
import com.meowtify.mobile.data.MeowtifyUiState
import com.meowtify.mobile.data.PlaylistCollection
import com.meowtify.mobile.data.Track
import com.meowtify.mobile.ui.components.AnimatedEqualizerBars
import com.meowtify.mobile.ui.components.ArtworkBox
import com.meowtify.mobile.ui.components.DownloadCountPill
import com.meowtify.mobile.ui.components.LibraryRowSkeleton
import com.meowtify.mobile.ui.components.ProfileAvatar
import com.meowtify.mobile.ui.components.QuickPickGridSkeleton
import com.meowtify.mobile.ui.components.TrackRowSkeleton
import com.meowtify.mobile.ui.components.iconForCollection
import com.meowtify.mobile.ui.components.liquidGlassCard
import com.meowtify.mobile.ui.components.springBounceClick
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.MeowtifyColors

/**
 * 1:1 Apple Music (iOS 26 Liquid Glass) screens:
 * Large bold editorial titles, translucent frosted glass cards with specular rim edges,
 * crisp accent CTAs, animated equalizer bars, and full wallpaper/pure-mode support.
 */
@Composable
fun AppleMusicHomeScreen(
    state: MeowtifyUiState,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfileDrawer: () -> Unit
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val showExtras = env.showMeowtifyExtras || state.isOffline
    val recentFour = remember(state.collections, state.recentCollectionUris) { state.recentFourCollections }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(Color.Black))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 160.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        // Large iOS 26 Home Header + Profile Avatar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Home",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White.copy(alpha = 0.85f))
                }
                Spacer(Modifier.width(4.dp))
                ProfileAvatar(
                    avatarUrl = state.auth.avatarUrl,
                    name = state.auth.displayName ?: state.auth.username ?: "M",
                    size = 36.dp,
                    onClick = onOpenProfileDrawer
                )
            }
        }

        // Top Picks for You — large Apple Music hero carousel
        item {
            Text(
                text = "Top Picks for You",
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            if (state.collections.isEmpty() && state.isLoadingLibrary) {
                QuickPickGridSkeleton(Modifier.padding(horizontal = 4.dp))
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.collections.take(6), key = { it.uri }) { col ->
                        val dl = state.downloadedCountFor(col)
                        val total = state.totalCountFor(col)
                        val shape = RoundedCornerShape(18.dp)
                        Box(
                            modifier = Modifier
                                .width(236.dp)
                                .height(292.dp)
                                .liquidGlassCard(shape = shape, fillColor = env.panelColor(Color(0xFF1C1C22)))
                                .springBounceClick { onOpenCollection(col) }
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                ArtworkBox(
                                    colorStart = col.artColorStart,
                                    colorEnd = col.artColorEnd,
                                    size = 236.dp,
                                    cornerRadius = 0.dp,
                                    icon = iconForCollection(col.kind, col.uri),
                                    artUrl = col.artUrl,
                                    modifier = Modifier.fillMaxWidth().weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xAA16161C))
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = if (col.kind == CollectionKind.ALBUM) "ALBUM" else "PLAYLIST",
                                            color = accent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        )
                                        Text(
                                            text = col.title,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (showExtras) "$dl of $total downloaded" else col.owner,
                                            color = Color.White.copy(alpha = 0.7f),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        // Recently Played — 4 compact square cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recently Played", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(recentFour, key = { "rec:${it.uri}" }) { col ->
                    val dl = state.downloadedCountFor(col)
                    val total = state.totalCountFor(col)
                    Column(
                        modifier = Modifier
                            .width(152.dp)
                            .springBounceClick { onOpenCollection(col) }
                    ) {
                        Box {
                            ArtworkBox(
                                colorStart = col.artColorStart,
                                colorEnd = col.artColorEnd,
                                size = 152.dp,
                                cornerRadius = 12.dp,
                                icon = iconForCollection(col.kind, col.uri),
                                artUrl = col.artUrl
                            )
                            if (showExtras) {
                                DownloadCountPill(dl, total, state.isOffline, Modifier.align(Alignment.BottomEnd).padding(6.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(col.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(col.owner, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun AppleMusicSearchScreen(
    state: MeowtifyUiState,
    onPlayTrack: (Track) -> Unit,
    onToggleLike: (Track) -> Unit
) {
    val env = LocalUiEnv.current
    var query by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf<String?>(null) }
    val categories = remember {
        listOf(
            Triple("Top Songs", 0xFFFA2D48L, 0xFF5A1020L),
            Triple("Favorites", 0xFF3A5A78L, 0xFF1A2838L),
            Triple("Recently Added", 0xFF2E8B78L, 0xFF10322BL),
            Triple("Explicit", 0xFFB85C2EL, 0xFF421C0EL),
            Triple("Long Tracks", 0xFF6A4C93L, 0xFF27183CL),
            Triple("Local Vault", 0xFF495057L, 0xFF1A1C20L)
        )
    }
    val results = remember(query, activeCategory, state.tracks, state.stats.topTracks) {
        val q = query.trim().lowercase()
        val list = state.tracks.values.toList()
        when {
            q.isNotEmpty() -> list.filter {
                it.title.lowercase().contains(q) || it.artistNames.lowercase().contains(q) || it.albumName.lowercase().contains(q)
            }
            activeCategory != null -> when (activeCategory) {
                "Top Songs" -> {
                    val names = state.stats.topTracks.map { it.first.lowercase() }.toSet()
                    if (names.isNotEmpty()) list.filter { it.title.lowercase() in names }.ifEmpty { list.take(30) }
                    else list.sortedByDescending { it.liked }.take(30)
                }
                "Favorites" -> list.filter { it.liked }.ifEmpty { list }
                "Recently Added" -> list.reversed().take(40)
                "Explicit" -> list.filter { it.explicit }.ifEmpty { list }
                "Long Tracks" -> list.sortedByDescending { it.durationMs }.take(40)
                "Local Vault" -> list.filter { it.isLocal }
                else -> list
            }
            else -> emptyList()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(Color.Black))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = 12.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 160.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text("Search", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        if (it.isNotBlank()) activeCategory = null
                    },
                    placeholder = { Text("Artists, Songs, Lyrics and More", color = Color.White.copy(alpha = 0.55f)) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = Color.White.copy(alpha = 0.7f)) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color.White.copy(alpha = 0.75f))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = env.panelColor(Color(0xFF1C1C22)),
                        unfocusedContainerColor = env.panelColor(Color(0xFF1C1C22)),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White.copy(alpha = 0.25f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
            }
        }
        if (query.isBlank() && activeCategory == null) {
            item {
                Text("Browse Categories", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    categories.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (title, c1, c2) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(98.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    Color(c1).copy(alpha = if (env.hasWallpaper) 0.58f else 0.92f),
                                                    Color(c2).copy(alpha = if (env.hasWallpaper) 0.62f else 0.95f)
                                                )
                                            )
                                        )
                                        .liquidGlassCard(
                                            shape = RoundedCornerShape(14.dp),
                                            fillColor = Color.Transparent,
                                            highlightAlpha = 0.30f
                                        )
                                        .springBounceClick { activeCategory = title }
                                        .padding(14.dp)
                                ) {
                                    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (activeCategory != null && query.isBlank()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeCategory = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text("$activeCategory • ${results.size}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(results, key = { it.uri }) { track ->
                val isCurrent = state.player.currentTrackUri == track.uri
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayTrack(track) }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkBox(track.artColorStart, track.artColorEnd, 48.dp, 8.dp, artUrl = track.artUrl)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, color = if (isCurrent) LocalAccentColor.current else Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artistNames, color = Color.White.copy(alpha = 0.62f), fontSize = 12.5.sp, maxLines = 1)
                    }
                    IconButton(onClick = { onToggleLike(track) }) {
                        Icon(if (track.liked) Icons.Filled.Star else Icons.Outlined.StarOutline, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AppleMusicLibraryScreen(
    state: MeowtifyUiState,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfileDrawer: () -> Unit
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val showExtras = env.showMeowtifyExtras || state.isOffline
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val displayedCollections = remember(state.collections, selectedCategory, state.tracks) {
        when (selectedCategory) {
            "PLAYLISTS" -> state.collections.filter { it.kind == CollectionKind.PLAYLIST }
            "ALBUMS" -> state.collections.filter { it.kind == CollectionKind.ALBUM }
            "DOWNLOADED" -> state.collections.filter { state.downloadedCountFor(it) > 0 }
            else -> state.collections
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(Color.Black))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 160.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, modifier = Modifier.weight(1f))
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, null, tint = accent)
                }
                ProfileAvatar(state.auth.avatarUrl, state.auth.displayName ?: "M", 34.dp, onOpenProfileDrawer)
            }
        }

        // Apple Music classic category rows (real working filters)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .liquidGlassCard(RoundedCornerShape(16.dp), env.panelColor(Color(0xFF141418)))
            ) {
                AppleCategoryRow(Icons.AutoMirrored.Filled.QueueMusic, "Playlists", accent, selectedCategory == "PLAYLISTS") {
                    selectedCategory = if (selectedCategory == "PLAYLISTS") null else "PLAYLISTS"
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(start = 52.dp))
                AppleCategoryRow(Icons.Filled.LibraryMusic, "Albums", accent, selectedCategory == "ALBUMS") {
                    selectedCategory = if (selectedCategory == "ALBUMS") null else "ALBUMS"
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(start = 52.dp))
                AppleCategoryRow(Icons.Filled.ArrowDownward, "Downloaded", accent, selectedCategory == "DOWNLOADED") {
                    selectedCategory = if (selectedCategory == "DOWNLOADED") null else "DOWNLOADED"
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (selectedCategory) {
                        "PLAYLISTS" -> "Playlists"
                        "ALBUMS" -> "Albums"
                        "DOWNLOADED" -> "Downloaded"
                        else -> "Recently Added"
                    },
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (selectedCategory != null) {
                    Text(
                        text = "Show all",
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { selectedCategory = null }
                    )
                }
            }
        }

        if (displayedCollections.isEmpty() && state.isLoadingLibrary) {
            items(4) { LibraryRowSkeleton() }
        } else {
            items(displayedCollections.chunked(2)) { pair ->
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    pair.forEach { col ->
                        val dl = state.downloadedCountFor(col)
                        val total = state.totalCountFor(col)
                        Column(modifier = Modifier.weight(1f).springBounceClick { onOpenCollection(col) }) {
                            Box {
                                ArtworkBox(col.artColorStart, col.artColorEnd, 180.dp, 12.dp, icon = iconForCollection(col.kind, col.uri), artUrl = col.artUrl, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                                if (showExtras) {
                                    DownloadCountPill(dl, total, state.isOffline, Modifier.align(Alignment.BottomEnd).padding(8.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(col.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (showExtras) "$dl of $total downloaded" else col.owner, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AppleCategoryRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) accent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = if (selected) accent else Color.White, fontSize = 16.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.weight(1f))
        Icon(
            imageVector = if (selected) Icons.Filled.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = if (selected) accent else Color.White.copy(alpha = 0.45f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleMusicCollectionDetailScreen(
    collection: PlaylistCollection,
    state: MeowtifyUiState,
    onBack: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onToggleCollectionDownload: () -> Unit,
    onToggleTrackDownload: (Track) -> Unit,
    onToggleLike: (Track) -> Unit
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val context = LocalContext.current
    val showExtras = env.showMeowtifyExtras || state.isOffline
    val tracks = state.tracksFor(collection)
    val dlCount = tracks.count { it.downloaded || it.isLocal }
    val allDone = tracks.isNotEmpty() && dlCount == tracks.size
    val tint = Color(collection.artColorStart)
    var showMenu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (env.hasWallpaper) Brush.verticalGradient(listOf(tint.copy(alpha = 0.35f), Color.Transparent), endY = 600f)
                else Brush.verticalGradient(listOf(tint.copy(alpha = 0.55f), Color.Black, Color.Black), endY = 920f)
            )
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 160.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
                    Row {
                        IconButton(onClick = onToggleCollectionDownload) {
                            Icon(if (allDone) Icons.Filled.CheckCircle else Icons.Filled.ArrowDownward, null, tint = if (allDone) accent else Color.White)
                        }
                        IconButton(onClick = { showMenu = true }) { Icon(Icons.Filled.MoreHoriz, null, tint = Color.White) }
                    }
                }
                ArtworkBox(collection.artColorStart, collection.artColorEnd, 224.dp, 16.dp, icon = iconForCollection(collection.kind, collection.uri), artUrl = collection.artUrl)
                Spacer(Modifier.height(16.dp))
                Text(collection.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(collection.owner, color = accent, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                if (showExtras) {
                    Spacer(Modifier.height(4.dp))
                    Text("$dlCount of ${tracks.size} downloaded", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                }
                Spacer(Modifier.height(16.dp))
                // Apple Music frosted Play + Shuffle buttons
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = env.panelColor(Color(0xFF1F1F24)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).springBounceClick { onPlayAll(false) }
                    ) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PlayArrow, null, tint = accent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play", color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        color = env.panelColor(Color(0xFF1F1F24)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).springBounceClick { onPlayAll(true) }
                    ) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shuffle, null, tint = accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle", color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        if (tracks.isEmpty()) {
            if (state.isLoadingCollection) items(8) { TrackRowSkeleton() }
        } else {
            itemsIndexed(tracks, key = { _, t -> t.uri }) { idx, track ->
                val isCurrent = state.player.currentTrackUri == track.uri
                val isGrayed = !state.canPlay(track)
                Column(modifier = Modifier.padding(horizontal = 20.dp).alpha(if (isGrayed) 0.45f else 1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onPlayTrack(track) }.padding(vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isCurrent) {
                            AnimatedEqualizerBars(accent, state.player.isPlaying, 16.dp)
                            Spacer(Modifier.width(10.dp))
                        } else {
                            Text("${idx + 1}", color = Color.White.copy(alpha = 0.48f), fontSize = 13.sp, modifier = Modifier.width(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, color = if (isCurrent) accent else Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (isGrayed) "${track.artistNames} • Not downloaded" else track.artistNames,
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onToggleLike(track) }, modifier = Modifier.size(34.dp)) {
                            Icon(if (track.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null, tint = if (track.liked) accent else Color.White.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onToggleTrackDownload(track) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.MoreHoriz, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }
            }
        }
    }

    if (showMenu) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            sheetState = sheetState,
            containerColor = Color(0xF51C1C22),
            contentColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Text(collection.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("${collection.owner} • ${tracks.size} songs", color = Color.White.copy(alpha = 0.65f), fontSize = 12.5.sp)
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                AppleCategoryRow(Icons.Filled.Shuffle, "Shuffle Play", accent) {
                    showMenu = false
                    onPlayAll(true)
                }
                AppleCategoryRow(
                    if (allDone) Icons.Filled.DeleteOutline else Icons.Filled.ArrowDownward,
                    if (allDone) "Remove Downloads" else "Download for Offline",
                    if (allDone) MeowtifyColors.Danger else accent
                ) {
                    showMenu = false
                    onToggleCollectionDownload()
                }
                AppleCategoryRow(Icons.Filled.Share, "Share", Color.White) {
                    showMenu = false
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${collection.title} — ${collection.owner}")
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Share")) }
                }
            }
        }
    }
}
