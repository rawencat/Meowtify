package com.mystify.mobile.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.data.Track
import com.mystify.mobile.ui.components.OfflineBanner
import com.mystify.mobile.ui.components.TrackRow
import com.mystify.mobile.ui.theme.LocalUiEnv
import com.mystify.mobile.ui.theme.MystifyColors

private data class BrowseCategory(val title: String, val c1: Long, val c2: Long, val query: String)

@Composable
fun SearchScreen(
    state: MystifyUiState,
    onPlayTrack: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onGoToDownloads: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf<BrowseCategory?>(null) }
    val env = LocalUiEnv.current
    val showExtras = env.showMystifyExtras || state.isOffline

    val categories = remember(showExtras) {
        buildList {
            add(BrowseCategory("Liked & Favorites", 0xFF1DB954, 0xFF0E4D2E, "__liked__"))
            add(BrowseCategory("Recently Added", 0xFF00B4D8, 0xFF023E8A, "__recent__"))
            add(BrowseCategory("Local Vault", 0xFF6C757D, 0xFF212529, "__local__"))
            add(BrowseCategory("Explicit Hits", 0xFFFF6B6B, 0xFF591C21, "__explicit__"))
            add(BrowseCategory("Top Tracks", 0xFF9B5DE5, 0xFF3C096C, "__top__"))
            if (showExtras) add(BrowseCategory("Downloaded", 0xFF48C6A9, 0xFF164A41, "__downloaded__"))
            else add(BrowseCategory("Long Sessions", 0xFFE91429, 0xFF581018, "__long__"))
        }
    }

    val results = remember(query, activeCategory, state.tracks, state.stats.topTracks) {
        val q = query.trim().lowercase()
        val list = state.tracks.values.toList()
        when {
            q.isNotEmpty() -> list.filter {
                it.title.lowercase().contains(q) ||
                    it.artistNames.lowercase().contains(q) ||
                    it.albumName.lowercase().contains(q)
            }
            activeCategory != null -> when (activeCategory?.query) {
                "__liked__" -> list.filter { it.liked }.ifEmpty { list }
                "__downloaded__" -> list.filter { it.downloaded || it.isLocal }
                "__local__" -> list.filter { it.isLocal }
                "__explicit__" -> list.filter { it.explicit }.ifEmpty { list }
                "__long__" -> list.sortedByDescending { it.durationMs }.take(40)
                "__recent__" -> list.reversed().take(40)
                "__top__" -> {
                    val topNames = state.stats.topTracks.map { it.first.lowercase() }.toSet()
                    if (topNames.isNotEmpty()) list.filter { it.title.lowercase() in topNames }.ifEmpty { list.take(30) }
                    else list.sortedByDescending { it.liked }.take(30)
                }
                else -> list
            }
            else -> emptyList()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(MystifyColors.Background))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 140.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    text = "Search",
                    color = MystifyColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        if (it.isNotBlank()) activeCategory = null
                    },
                    placeholder = { Text(if (showExtras) "Songs, artists, or 'downloaded'" else "What do you want to listen to?") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Color.Black)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color.Black)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                        focusedPlaceholderColor = Color.DarkGray,
                        unfocusedPlaceholderColor = Color.DarkGray
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
                Spacer(Modifier.height(8.dp))
            }
        }

        if (query.isBlank() && activeCategory == null) {
            item {
                Text(
                    text = "Browse all",
                    color = MystifyColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    categories.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { cat ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    Color(cat.c1).copy(alpha = if (env.hasWallpaper) 0.72f else 1f),
                                                    Color(cat.c2).copy(alpha = if (env.hasWallpaper) 0.72f else 1f)
                                                )
                                            )
                                        )
                                        .clickable { activeCategory = cat }
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = cat.title,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.align(Alignment.TopStart)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .rotate(22f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White.copy(alpha = 0.22f))
                                            .height(48.dp)
                                            .fillMaxWidth(0.38f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeCategory != null && query.isBlank()) {
                        IconButton(onClick = { activeCategory = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MystifyColors.TextPrimary)
                        }
                        Text(
                            text = "${activeCategory?.title} • ${results.size}",
                            color = MystifyColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = if (results.isEmpty()) "No matching tracks" else "${results.size} results",
                            color = MystifyColors.TextSecondary,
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
