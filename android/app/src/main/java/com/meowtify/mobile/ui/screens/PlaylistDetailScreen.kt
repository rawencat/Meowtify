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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.MeowtifyUiState
import com.meowtify.mobile.data.PlaylistCollection
import com.meowtify.mobile.data.Track
import com.meowtify.mobile.ui.components.ArtworkBox
import com.meowtify.mobile.ui.components.OfflineBanner
import com.meowtify.mobile.ui.components.TrackRow
import com.meowtify.mobile.ui.components.TrackRowSkeleton
import com.meowtify.mobile.ui.components.iconForCollection
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.MeowtifyColors

@Composable
fun PlaylistDetailScreen(
    collection: PlaylistCollection,
    state: MeowtifyUiState,
    onBack: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onToggleCollectionDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onToggleTrackDownload: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit = {},
    onGoToDownloads: () -> Unit
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val showExtras = env.showMeowtifyExtras
    val tracks = state.tracksFor(collection)
    val downloadedCount = tracks.count { it.downloaded || it.isLocal }
    val totalCount = tracks.size
    val allDownloaded = totalCount > 0 && downloadedCount == totalCount
    val activeHere = state.activeDownload?.takeIf { it.collectionUri == collection.uri }
    val headerTint = Color(collection.artColorStart)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (env.hasWallpaper) {
                    Brush.verticalGradient(
                        colors = listOf(headerTint.copy(alpha = 0.36f), Color.Transparent),
                        endY = 680f
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            headerTint.copy(alpha = 0.55f),
                            MeowtifyColors.Background,
                            MeowtifyColors.Background
                        ),
                        endY = 900f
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Spacer(Modifier.height(8.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkBox(
                        colorStart = collection.artColorStart,
                        colorEnd = collection.artColorEnd,
                        size = 196.dp,
                        cornerRadius = 10.dp,
                        grayedOut = state.isOffline && downloadedCount == 0,
                        icon = iconForCollection(collection.kind, collection.uri),
                        artUrl = collection.artUrl
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = collection.title,
                    color = MeowtifyColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${collection.owner} • ${collection.subtitle}",
                    color = MeowtifyColors.TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(8.dp))

                // Prominent "N of M songs downloaded" status bar (only when Meowtify extras enabled or offline)
                if (showExtras) {
                    Surface(
                        color = if (allDownloaded) accent.copy(alpha = 0.16f) else env.panelColor(MeowtifyColors.SurfaceElevated),
                        border = env.panelBorder()?.let { androidx.compose.foundation.BorderStroke(0.7.dp, it) },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (allDownloaded) Icons.Filled.CheckCircle else Icons.Filled.ArrowDownward,
                                    contentDescription = null,
                                    tint = if (allDownloaded) accent else MeowtifyColors.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$downloadedCount of $totalCount songs downloaded",
                                    color = if (allDownloaded) accent else MeowtifyColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (state.isOffline && downloadedCount < totalCount) {
                                    Text(
                                        text = "${totalCount - downloadedCount} grayed out",
                                        color = MeowtifyColors.OfflineBannerAccent,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { if (totalCount > 0) downloadedCount.toFloat() / totalCount else 0f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = if (allDownloaded) accent else if (state.isOffline) MeowtifyColors.OfflineBannerAccent else accent,
                                trackColor = MeowtifyColors.SurfaceHighlight
                            )
                        }
                    }
                } else {
                    Text(
                        text = "$totalCount songs",
                        color = MeowtifyColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                if (activeHere != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = MeowtifyColors.Surface,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Downloading ${activeHere.done}/${activeHere.total} • ${activeHere.currentTrackTitle}",
                                    color = MeowtifyColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = {
                                        if (activeHere.total > 0) activeHere.done.toFloat() / activeHere.total else 0f
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = accent,
                                    trackColor = MeowtifyColors.SurfaceHighlight
                                )
                            }
                            IconButton(onClick = onCancelDownload) {
                                Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = MeowtifyColors.TextSecondary)
                            }
                        }
                    }
                }

                if (state.isOffline && showExtras) {
                    Spacer(Modifier.height(10.dp))
                    OfflineBanner(
                        downloadedCount = downloadedCount,
                        totalCount = totalCount,
                        isForced = state.downloadConfig.forceOfflineMode,
                        onGoToDownloads = onGoToDownloads
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Action Row: Download toggle + Shuffle + Big Green Play FAB
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (allDownloaded) accent else MeowtifyColors.SurfaceElevated)
                                .clickable { onToggleCollectionDownload() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (allDownloaded) Icons.Filled.CheckCircle else Icons.Filled.ArrowDownward,
                                contentDescription = if (allDownloaded) "Remove downloads" else "Download playlist",
                                tint = if (allDownloaded) Color.Black else MeowtifyColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = when {
                                activeHere != null -> "Downloading..."
                                allDownloaded -> "Downloaded"
                                collection.downloadEnabled -> "Partially saved"
                                else -> "Download all"
                            },
                            color = if (allDownloaded) accent else MeowtifyColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable { onToggleCollectionDownload() }
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onPlayAll(true) }) {
                            Icon(
                                imageVector = Icons.Filled.Shuffle,
                                contentDescription = "Shuffle play",
                                tint = accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FloatingActionButton(
                            onClick = { onPlayAll(false) },
                            containerColor = accent,
                            contentColor = Color.Black,
                            shape = CircleShape,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play",
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            if (state.isLoadingCollection) {
                items(8) { TrackRowSkeleton() }
            } else {
                item {
                    Text(
                        text = if (state.isOffline) "No downloaded songs in this collection." else "No songs in this collection yet.",
                        color = MeowtifyColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp)
                    )
                }
            }
        } else {
            items(tracks, key = { it.uri }) { track ->
                TrackRow(
                    track = track,
                    isCurrent = state.player.currentTrackUri == track.uri,
                    isOffline = state.isOffline,
                    isPlaying = state.player.isPlaying,
                    onPlay = { onPlayTrack(track) },
                    onToggleDownload = { onToggleTrackDownload(track) },
                    onToggleLike = { onToggleLike(track) },
                    onAddToQueue = { onAddToQueue(track) }
                )
            }
        }
    }
}
