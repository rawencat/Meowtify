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
import com.mystify.mobile.data.AccentPreset
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.data.PlaylistCollection
import com.mystify.mobile.ui.components.ArtworkBox
import com.mystify.mobile.ui.components.DownloadCountPill
import com.mystify.mobile.ui.components.OfflineBanner
import com.mystify.mobile.ui.components.ProfileAvatar
import com.mystify.mobile.ui.components.QuickPickGridSkeleton
import com.mystify.mobile.ui.components.iconForCollection
import com.mystify.mobile.ui.theme.LocalAccentColor
import com.mystify.mobile.ui.theme.LocalUiEnv
import com.mystify.mobile.ui.theme.MystifyColors
import java.util.Calendar

@Composable
fun HomeScreen(
    state: MystifyUiState,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onGoToDownloads: () -> Unit,
    onToggleOfflineMode: () -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenProfileDrawer: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val showExtras = env.showMystifyExtras || state.isOffline
    var homePill by remember { mutableStateOf("All") }
    val recentFour = remember(state.collections, state.recentCollectionUris, homePill) {
        val base = when (homePill) {
            "Playlists" -> state.collections.filter { it.kind == com.mystify.mobile.data.CollectionKind.PLAYLIST }
            "Albums" -> state.collections.filter { it.kind == com.mystify.mobile.data.CollectionKind.ALBUM }
            else -> state.recentFourCollections
        }
        base.take(4).ifEmpty { state.recentFourCollections }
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
                        colors = listOf(accent.copy(alpha = 0.22f), MystifyColors.Background, MystifyColors.Background),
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
                    color = MystifyColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                // Quick offline mode toggle pill shown when Mystify extras are enabled or offline
                if (showExtras) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onToggleOfflineMode() },
                        color = if (state.isOffline) MystifyColors.OfflineBannerBg else env.panelColor(MystifyColors.SurfaceElevated),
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
                                tint = if (state.isOffline) MystifyColors.OfflineBannerAccent else accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (state.isOffline) "Offline" else "Online",
                                color = if (state.isOffline) MystifyColors.OfflineBannerAccent else MystifyColors.TextPrimary,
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
                        tint = MystifyColors.TextPrimary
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
                            color = if (active) accent else env.panelColor(MystifyColors.SurfaceElevated),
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

        // Spotify-style 2x2 grid: only 4 recent playlists (or shimmer skeleton while loading)
        item {
            if (recentFour.isEmpty() && state.isLoadingLibrary) {
                QuickPickGridSkeleton()
            } else {
                val pairs = recentFour.chunked(2)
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

        // Offline storage summary card (only when Mystify extras enabled or offline)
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
                    color = env.panelColor(MystifyColors.Surface)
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
                                color = MystifyColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.downloadedTracksCount} of ${state.totalTracksCount} songs downloaded • ${"%.1f".format(state.usedStorageMb)} MB",
                                color = MystifyColors.TextSecondary,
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

        // Keep Home focused: show only the 4 recent playlists above.
        item {
            Spacer(Modifier.height(22.dp))
            Text(
                text = if (state.isOffline) "Recent Offline" else "Recently Played",
                color = MystifyColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(recentFour, key = { it.uri }) { col ->
                    val dl = state.downloadedCountFor(col)
                    val total = state.totalCountFor(col)
                    val grayed = state.isOffline && dl == 0
                    Column(
                        modifier = Modifier
                            .width(148.dp)
                            .clickable { onOpenCollection(col) }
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
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = col.title,
                            color = if (grayed) MystifyColors.OfflineGrayText else MystifyColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.isOffline) "$dl of $total downloaded" else col.subtitle,
                            color = if (grayed) MystifyColors.OfflineGraySubtext else MystifyColors.TextSecondary,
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
        color = env.panelColor(MystifyColors.SurfaceElevated)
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
                    color = if (grayed) MystifyColors.OfflineGrayText else MystifyColors.TextPrimary,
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
                                tint = MystifyColors.OfflineGraySubtext,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                        }
                        Text(
                            text = "$downloaded/$total offline",
                            color = if (grayed) MystifyColors.OfflineGraySubtext else MystifyColors.TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
