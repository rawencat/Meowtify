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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mystify.mobile.data.CollectionKind
import com.mystify.mobile.data.LibraryFilter
import com.mystify.mobile.data.LibrarySort
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.data.PlaylistCollection
import com.mystify.mobile.ui.components.ArtworkBox
import com.mystify.mobile.ui.components.DownloadCountPill
import com.mystify.mobile.ui.components.LibraryRowSkeleton
import com.mystify.mobile.ui.components.OfflineBanner
import com.mystify.mobile.ui.components.ProfileAvatar
import com.mystify.mobile.ui.components.iconForCollection
import com.mystify.mobile.ui.theme.LocalAccentColor
import com.mystify.mobile.ui.theme.MystifyColors

/**
 * Your Library screen — works fully offline.
 * Always displays the complete library with exact "N of M downloaded" counts
 * and renders playlists with zero downloaded songs in gray when offline.
 */
@Composable
fun LibraryScreen(
    state: MystifyUiState,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onSetFilter: (LibraryFilter) -> Unit,
    onCycleSort: () -> Unit,
    onToggleGridView: () -> Unit,
    onGoToDownloads: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenProfileDrawer: () -> Unit = {},
    onOpenGeminiDj: () -> Unit = {}
) {
    val accent = LocalAccentColor.current

    val filtered = remember(state.collections, state.libraryFilter, state.librarySort, state.tracks) {
        state.collections.filter { col ->
            when (state.libraryFilter) {
                LibraryFilter.ALL -> true
                LibraryFilter.PLAYLISTS -> col.kind == CollectionKind.PLAYLIST
                LibraryFilter.ALBUMS -> col.kind == CollectionKind.ALBUM
                LibraryFilter.LIKED -> col.kind == CollectionKind.LIKED_SONGS
                LibraryFilter.DOWNLOADED -> state.downloadedCountFor(col) > 0
            }
        }.let { list ->
            when (state.librarySort) {
                LibrarySort.RECENTS -> list
                LibrarySort.ALPHABETICAL -> list.sortedBy { it.title.lowercase() }
                LibrarySort.DOWNLOADED -> list.sortedByDescending { state.downloadedCountFor(it) }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MystifyColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 140.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        // Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MystifyColors.Background)
                    .padding(top = 14.dp, bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(
                        avatarUrl = state.auth.avatarUrl,
                        name = state.auth.displayName ?: state.auth.username ?: "M",
                        size = 36.dp,
                        onClick = onOpenProfileDrawer
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your Library",
                            color = MystifyColors.TextPrimary,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.downloadedTracksCount} of ${state.totalTracksCount} songs downloaded",
                            color = if (state.isOffline) MystifyColors.OfflineBannerAccent else MystifyColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    if (state.isOffline) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = "Offline",
                            tint = MystifyColors.OfflineBannerAccent,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(20.dp)
                        )
                    }
                    IconButton(onClick = onToggleGridView) {
                        Icon(
                            imageVector = if (state.libraryGridView) Icons.Filled.ViewList else Icons.Filled.GridView,
                            contentDescription = "Toggle grid/list",
                            tint = MystifyColors.TextPrimary
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = MystifyColors.TextPrimary
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Filter chips (Spotify style)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(LibraryFilter.entries) { filter ->
                        val selected = state.libraryFilter == filter
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSetFilter(filter) },
                            color = if (selected) accent else MystifyColors.SurfaceElevated
                        ) {
                            Text(
                                text = filter.label,
                                color = if (selected) Color.Black else MystifyColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.isOffline) {
            item {
                OfflineBanner(
                    downloadedCount = state.downloadedTracksCount,
                    totalCount = state.totalTracksCount,
                    isForced = state.downloadConfig.forceOfflineMode,
                    onGoToDownloads = onGoToDownloads,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Sort bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCycleSort() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapVert,
                    contentDescription = "Sort",
                    tint = MystifyColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = state.librarySort.label,
                    color = MystifyColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${filtered.size} items",
                    color = MystifyColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Pinned AI DJ • Gemini playlist card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenGeminiDj() }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(Color(0xFF2E7DF6), Color(0xFF8B5CF6))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI DJ • Gemini",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Playlist • Free Gemini Web + Edge-TTS voice",
                        color = MystifyColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (filtered.isEmpty() && state.isLoadingLibrary) {
            items(7) { LibraryRowSkeleton() }
        } else if (state.libraryGridView) {
            val rows = filtered.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { col ->
                        val dl = state.downloadedCountFor(col)
                        val total = state.totalCountFor(col)
                        val grayed = state.isOffline && dl == 0
                        LibraryGridCard(
                            collection = col,
                            downloaded = dl,
                            total = total,
                            isOffline = state.isOffline,
                            grayed = grayed,
                            onClick = { onOpenCollection(col) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(filtered, key = { it.uri }) { col ->
                val dl = state.downloadedCountFor(col)
                val total = state.totalCountFor(col)
                val grayed = state.isOffline && dl == 0
                LibraryListRow(
                    collection = col,
                    downloaded = dl,
                    total = total,
                    isOffline = state.isOffline,
                    grayed = grayed,
                    onClick = { onOpenCollection(col) }
                )
            }
        }
    }
}

@Composable
private fun LibraryListRow(
    collection: PlaylistCollection,
    downloaded: Int,
    total: Int,
    isOffline: Boolean,
    grayed: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalAccentColor.current
    val allDownloaded = total > 0 && downloaded == total
    val progress = if (total > 0) downloaded.toFloat() / total.toFloat() else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp)
            .alpha(if (grayed) 0.50f else 1f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkBox(
            colorStart = collection.artColorStart,
            colorEnd = collection.artColorEnd,
            size = 62.dp,
            cornerRadius = 6.dp,
            grayedOut = grayed,
            icon = iconForCollection(collection.kind, collection.uri),
            artUrl = collection.artUrl
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = collection.title,
                color = if (grayed) MystifyColors.OfflineGrayText else MystifyColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    allDownloaded -> {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDownward,
                                contentDescription = "Downloaded",
                                tint = Color.Black,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    isOffline && downloaded == 0 -> {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = "Not downloaded",
                            tint = MystifyColors.OfflineGraySubtext,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                }
                Text(
                    text = "${collection.owner} • $downloaded of $total downloaded",
                    color = if (grayed) MystifyColors.OfflineGraySubtext else MystifyColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (downloaded in 1 until total) {
                Spacer(Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = accent,
                    trackColor = MystifyColors.SurfaceHighlight
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        DownloadCountPill(downloaded = downloaded, total = total, isOffline = isOffline)
    }
}

@Composable
private fun LibraryGridCard(
    collection: PlaylistCollection,
    downloaded: Int,
    total: Int,
    isOffline: Boolean,
    grayed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable { onClick() }
            .alpha(if (grayed) 0.50f else 1f)
    ) {
        Box {
            ArtworkBox(
                colorStart = collection.artColorStart,
                colorEnd = collection.artColorEnd,
                size = 160.dp,
                cornerRadius = 8.dp,
                grayedOut = grayed,
                icon = iconForCollection(collection.kind, collection.uri),
                artUrl = collection.artUrl,
                modifier = Modifier.fillMaxWidth()
            )
            DownloadCountPill(
                downloaded = downloaded,
                total = total,
                isOffline = isOffline,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = collection.title,
            color = if (grayed) MystifyColors.OfflineGrayText else MystifyColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$downloaded of $total downloaded",
            color = if (grayed) MystifyColors.OfflineGraySubtext else MystifyColors.TextSecondary,
            fontSize = 11.sp
        )
    }
}
