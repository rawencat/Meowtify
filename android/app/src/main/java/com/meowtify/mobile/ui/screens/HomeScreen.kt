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
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.AccentPreset
import com.meowtify.mobile.data.CollectionKind
import com.meowtify.mobile.data.MeowtifyUiState
import com.meowtify.mobile.data.PlaylistCollection
import com.meowtify.mobile.data.Track
import com.meowtify.mobile.ui.components.ArtworkBox
import com.meowtify.mobile.ui.components.DownloadCountPill
import com.meowtify.mobile.ui.components.OfflineBanner
import com.meowtify.mobile.ui.components.ProfileAvatar
import com.meowtify.mobile.ui.components.QuickPickGridSkeleton
import com.meowtify.mobile.ui.components.iconForCollection
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.MeowtifyColors
import java.util.Calendar

@Composable
fun HomeScreen(
    state: MeowtifyUiState,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onGoToDownloads: () -> Unit,
    onToggleOfflineMode: () -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenProfileDrawer: () -> Unit = {},
    onPlayTrack: (Track) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val showExtras = env.showMeowtifyExtras || state.isOffline
    var homePill by remember { mutableStateOf("All") }

    val filteredCollections = remember(state.collections, state.recentCollectionUris, homePill) {
        val ordered = state.recentCollectionUris.mapNotNull { u -> state.collections.find { it.uri == u } }
        val combined = (ordered + state.collections).distinctBy { it.uri }
        when (homePill) {
            "Playlists" -> combined.filter { it.kind == CollectionKind.PLAYLIST }
            "Albums" -> combined.filter { it.kind == CollectionKind.ALBUM }
            else -> combined
        }
    }

    // 2 columns × 4 rows = 8 recent playlists/albums (real Spotify mobile Home!)
    val quickEight = remember(filteredCollections) { filteredCollections.take(8) }
    val jumpBackIn = remember(filteredCollections) { filteredCollections.drop(2).take(10).ifEmpty { filteredCollections.take(8) } }
    val yourPlaylists = remember(state.collections) { state.collections.filter { it.kind == CollectionKind.PLAYLIST || it.kind == CollectionKind.LIKED_SONGS } }
    val albumsYouLike = remember(state.collections, state.tracks) {
        val fromCols = state.collections.filter { it.kind == CollectionKind.ALBUM }
        if (fromCols.isNotEmpty()) fromCols.take(10)
        else {
            state.tracks.values
                .filter { it.albumName.isNotBlank() }
                .groupBy { it.albumName }
                .values
                .sortedByDescending { grp -> grp.count { it.liked } * 10 + grp.size }
                .take(10)
                .map { it.first() }
                .let { emptyList() }
        }
    }
    val likedAlbumTracks = remember(state.tracks) {
        state.tracks.values
            .filter { it.albumName.isNotBlank() }
            .distinctBy { it.albumName }
            .sortedByDescending { it.liked }
            .take(10)
    }
    val favoriteArtists = remember(state.tracks, state.stats.topArtists) {
        val artByArtist = mutableMapOf<String, Track>()
        state.tracks.values.forEach { t ->
            val primary = t.artistNames.split(",").firstOrNull()?.trim().orEmpty()
            if (primary.isNotBlank() && primary !in artByArtist) artByArtist[primary] = t
        }
        val ranked = state.stats.topArtists.mapNotNull { (name, _) -> artByArtist[name]?.let { name to it } }
        (ranked + artByArtist.entries.map { it.key to it.value }).distinctBy { it.first }.take(12)
    }
    val recentTracks = remember(state.tracks) {
        state.tracks.values.toList().take(12)
    }
    val recommendedToday = remember(state.tracks) {
        val all = state.tracks.values.toList()
        (all.filter { it.liked }.reversed() + all.reversed()).distinctBy { it.uri }.take(12)
    }
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (env.hasWallpaper) {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                } else {
                    Brush.verticalGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), MeowtifyColors.Background, MeowtifyColors.Background),
                        endY = 520f
                    )
                }
            )
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 140.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        )
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    avatarUrl = state.auth.avatarUrl,
                    name = state.auth.displayName ?: state.auth.username ?: "M",
                    size = 36.dp,
                    onClick = onOpenProfileDrawer
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = greeting,
                    color = MeowtifyColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                // Quick offline mode toggle pill shown when Meowtify extras are enabled or offline
                if (showExtras) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onToggleOfflineMode() },
                        color = if (state.isOffline) MeowtifyColors.OfflineBannerBg else env.panelColor(MeowtifyColors.SurfaceElevated),
                        border = env.panelBorder()?.let { androidx.compose.foundation.BorderStroke(0.8.dp, it) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isOffline) Icons.Filled.WifiOff else Icons.Filled.Wifi,
                                contentDescription = "Toggle offline mode",
                                tint = if (state.isOffline) MeowtifyColors.OfflineBannerAccent else accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (state.isOffline) "Offline" else "Online",
                                color = if (state.isOffline) MeowtifyColors.OfflineBannerAccent else MeowtifyColors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = MeowtifyColors.TextPrimary
                    )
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
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        // Spotify 1:1 interactive filter pills when in Pure mode
        if (!showExtras) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Playlists", "Albums").forEach { label ->
                        val active = homePill == label
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) accent else env.panelColor(MeowtifyColors.SurfaceElevated),
                            border = if (active) null else env.panelBorder()?.let { androidx.compose.foundation.BorderStroke(0.7.dp, it) },
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { homePill = label }
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.Black else Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Spotify-style 2x4 grid: 2 columns × 4 rows = 8 recent playlists/albums
        item {
            if (quickEight.isEmpty() && state.isLoadingLibrary) {
                QuickPickGridSkeleton()
            } else {
                val pairs = quickEight.chunked(2)
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pairs.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { col ->
                                val dl = state.downloadedCountFor(col)
                                val total = state.totalCountFor(col)
                                val unavailableOffline = state.isOffline && dl == 0
                                QuickPickCard(
                                    collection = col,
                                    downloaded = dl,
                                    total = total,
                                    isOffline = state.isOffline,
                                    grayed = unavailableOffline,
                                    onClick = { onOpenCollection(col) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Offline storage summary card (only when Meowtify extras enabled or offline)
        if (showExtras) {
            item {
                Spacer(Modifier.height(20.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onGoToDownloads() },
                    shape = RoundedCornerShape(12.dp),
                    border = env.panelBorder()?.let { androidx.compose.foundation.BorderStroke(0.8.dp, it) },
                    color = env.panelColor(MeowtifyColors.Surface)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DownloadDone,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Downloads Ready",
                                color = MeowtifyColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.downloadedTracksCount} of ${state.totalTracksCount} songs downloaded • ${"%.1f".format(state.usedStorageMb)} MB",
                                color = MeowtifyColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "Configure",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 1. Jump back in (Spotify mobile shelf)
        if (jumpBackIn.isNotEmpty()) {
            item {
                HomeShelfHeader(if (state.isOffline) "Recent Offline" else "Jump back in")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(jumpBackIn, key = { "jbi:${it.uri}" }) { col ->
                        HomeCollectionCard(col, state, showExtras) { onOpenCollection(col) }
                    }
                }
            }
        }

        // 2. Favorite artists (circular cards — real artists from library/stats!)
        if (favoriteArtists.isNotEmpty()) {
            item {
                HomeShelfHeader("Your favorite artists")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(favoriteArtists, key = { "art:${it.first}" }) { (artistName, sampleTrack) ->
                        Column(
                            modifier = Modifier.width(126.dp).clickable { onPlayTrack(sampleTrack) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ArtworkBox(
                                colorStart = sampleTrack.artColorStart,
                                colorEnd = sampleTrack.artColorEnd,
                                size = 122.dp,
                                cornerRadius = 61.dp,
                                grayedOut = !state.canPlay(sampleTrack),
                                artUrl = sampleTrack.artUrl
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = artistName,
                                color = MeowtifyColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Albums featuring songs you like
        if (albumsYouLike.isNotEmpty() || likedAlbumTracks.isNotEmpty()) {
            item {
                HomeShelfHeader("Albums featuring songs you like")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (albumsYouLike.isNotEmpty()) {
                        items(albumsYouLike, key = { "alb:${it.uri}" }) { col ->
                            HomeCollectionCard(col, state, showExtras) { onOpenCollection(col) }
                        }
                    } else {
                        items(likedAlbumTracks, key = { "albt:${it.uri}" }) { track ->
                            HomeTrackCard(track, state.canPlay(track)) { onPlayTrack(track) }
                        }
                    }
                }
            }
        }

        // 4. Recents (tracks)
        if (recentTracks.isNotEmpty()) {
            item {
                HomeShelfHeader("Recents")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentTracks, key = { "rect:${it.uri}" }) { track ->
                        HomeTrackCard(track, state.canPlay(track), size = 122.dp) { onPlayTrack(track) }
                    }
                }
            }
        }

        // 5. Your playlists
        if (yourPlaylists.isNotEmpty()) {
            item {
                HomeShelfHeader("Your playlists")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(yourPlaylists, key = { "ypl:${it.uri}" }) { col ->
                        HomeCollectionCard(col, state, showExtras) { onOpenCollection(col) }
                    }
                }
            }
        }

        // 6. Recommended for today
        if (recommendedToday.isNotEmpty()) {
            item {
                HomeShelfHeader("Recommended for today")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recommendedToday, key = { "rec:${it.uri}" }) { track ->
                        HomeTrackCard(track, state.canPlay(track), size = 142.dp) { onPlayTrack(track) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShelfHeader(title: String) {
    Column {
        Spacer(Modifier.height(22.dp))
        Text(
            text = title,
            color = MeowtifyColors.TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun HomeCollectionCard(
    col: PlaylistCollection,
    state: MeowtifyUiState,
    showExtras: Boolean,
    onClick: () -> Unit
) {
    val dl = state.downloadedCountFor(col)
    val total = state.totalCountFor(col)
    val grayed = state.isOffline && dl == 0
    Column(
        modifier = Modifier
            .width(148.dp)
            .clickable { onClick() }
            .alpha(if (grayed) 0.52f else 1f)
    ) {
        Box {
            ArtworkBox(
                colorStart = col.artColorStart,
                colorEnd = col.artColorEnd,
                size = 148.dp,
                cornerRadius = 8.dp,
                grayedOut = grayed,
                icon = iconForCollection(col.kind, col.uri),
                artUrl = col.artUrl
            )
            if (showExtras) {
                DownloadCountPill(
                    downloaded = dl,
                    total = total,
                    isOffline = state.isOffline,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = col.title,
            color = if (grayed) MeowtifyColors.OfflineGrayText else MeowtifyColors.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (state.isOffline) "$dl of $total downloaded" else col.subtitle,
            color = if (grayed) MeowtifyColors.OfflineGraySubtext else MeowtifyColors.TextSecondary,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeTrackCard(
    track: Track,
    playable: Boolean,
    size: androidx.compose.ui.unit.Dp = 142.dp,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(size)
            .clickable { onClick() }
            .alpha(if (playable) 1f else 0.52f)
    ) {
        ArtworkBox(
            colorStart = track.artColorStart,
            colorEnd = track.artColorEnd,
            size = size,
            cornerRadius = 8.dp,
            grayedOut = !playable,
            artUrl = track.artUrl
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = track.title,
            color = if (playable) MeowtifyColors.TextPrimary else MeowtifyColors.OfflineGrayText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artistNames,
            color = if (playable) MeowtifyColors.TextSecondary else MeowtifyColors.OfflineGraySubtext,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickPickCard(
    collection: PlaylistCollection,
    downloaded: Int,
    total: Int,
    isOffline: Boolean,
    grayed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val env = LocalUiEnv.current
    Surface(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .alpha(if (grayed) 0.55f else 1f),
        shape = RoundedCornerShape(6.dp),
        border = env.panelBorder()?.let { androidx.compose.foundation.BorderStroke(0.7.dp, it) },
        color = env.panelColor(MeowtifyColors.SurfaceElevated)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtworkBox(
                colorStart = collection.artColorStart,
                colorEnd = collection.artColorEnd,
                size = 58.dp,
                cornerRadius = 0.dp,
                grayedOut = grayed,
                icon = iconForCollection(collection.kind, collection.uri),
                artUrl = collection.artUrl
            )
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = collection.title,
                    color = if (grayed) MeowtifyColors.OfflineGrayText else MeowtifyColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    lineHeight = 14.sp,
                    overflow = TextOverflow.Ellipsis
                )
                if (isOffline) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (grayed) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = MeowtifyColors.OfflineGraySubtext,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                        }
                        Text(
                            text = "$downloaded/$total offline",
                            color = if (grayed) MeowtifyColors.OfflineGraySubtext else MeowtifyColors.TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
