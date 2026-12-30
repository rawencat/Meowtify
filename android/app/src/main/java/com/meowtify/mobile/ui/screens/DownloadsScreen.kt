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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.AudioQuality
import com.meowtify.mobile.data.DownloadConfig
import com.meowtify.mobile.data.MeowtifyNative
import com.meowtify.mobile.data.MeowtifyUiState
import com.meowtify.mobile.data.PlaylistCollection
import com.meowtify.mobile.ui.components.ArtworkBox
import com.meowtify.mobile.ui.components.iconForCollection
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.MeowtifyColors

@Composable
fun DownloadsScreen(
    state: MeowtifyUiState,
    onUpdateConfig: ((DownloadConfig) -> DownloadConfig) -> Unit,
    onToggleCollectionDownload: (PlaylistCollection) -> Unit,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onCancelActiveDownload: () -> Unit,
    onClearAllDownloads: () -> Unit,
    onStartSpotifyLogin: () -> Unit = {},
    onLogoutSpotify: () -> Unit = {},
    onRefreshLibrary: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val cardBorder = env.panelBorder()?.let { androidx.compose.foundation.BorderStroke(0.8.dp, it) }
    val cfg = state.downloadConfig
    val isUnlimited = cfg.storageLimitMb == 0
    val storageRatio = if (isUnlimited) 0f else (state.usedStorageMb / cfg.storageLimitMb.coerceAtLeast(1)).coerceIn(0f, 1f)
    val nativeVersion = remember { MeowtifyNative.engineVersion() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(MeowtifyColors.Background))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 140.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Downloads & Offline",
                    color = MeowtifyColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${state.downloadedTracksCount} of ${state.totalTracksCount} songs available offline",
                    color = if (state.isOffline) MeowtifyColors.OfflineBannerAccent else MeowtifyColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Active download progress card
        state.activeDownload?.let { active ->
            item {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Downloading ${active.collectionTitle}",
                                color = MeowtifyColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${active.done} of ${active.total} • ${active.currentTrackTitle}",
                                color = MeowtifyColors.TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = {
                                    if (active.total > 0) active.done.toFloat() / active.total else 0f
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = accent,
                                trackColor = MeowtifyColors.SurfaceHighlight
                            )
                        }
                        IconButton(onClick = onCancelActiveDownload) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = MeowtifyColors.TextPrimary)
                        }
                    }
                }
            }
        }

        // Spotify Account (OAuth 2.0 Device Flow via real meowtify-core)
        item {
            val auth = state.auth
            val deviceAuth = auth.deviceAuth
            Surface(
                color = env.panelColor(MeowtifyColors.Surface),
                border = cardBorder,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (auth.loggedIn) "Spotify Connected" else "Spotify Account",
                                color = if (auth.loggedIn) accent else MeowtifyColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (auth.loggedIn) {
                                    "Signed in as ${auth.username ?: "Spotify User"} • Real catalog & audio"
                                } else {
                                    "Sign in via device code to sync your real library & downloads"
                                },
                                color = MeowtifyColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (auth.loggedIn) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onRefreshLibrary,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50)
                            ) { Text("Sync Library") }
                            OutlinedButton(
                                onClick = onLogoutSpotify,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MeowtifyColors.Danger)
                            ) { Text("Sign Out") }
                        }
                    } else if (deviceAuth != null && deviceAuth.userCode.isNotBlank()) {
                        Surface(
                            color = MeowtifyColors.SurfaceElevated,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Enter code on Spotify:",
                                    color = MeowtifyColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = deviceAuth.userCode,
                                    color = accent,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = deviceAuth.verificationUrl,
                                    color = MeowtifyColors.TextPrimary,
                                    fontSize = 11.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    } else {
                        if (deviceAuth?.error != null) {
                            Text(
                                text = deviceAuth.error,
                                color = MeowtifyColors.Danger,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = onStartSpotifyLogin,
                            enabled = deviceAuth?.isLoading != true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                        ) {
                            Text(if (deviceAuth?.isLoading == true) "Starting Spotify Login..." else "Connect Spotify Account")
                        }
                    }
                }
            }
        }

        // Offline Mode toggle card
        item {
            Surface(
                color = if (state.isOffline) MeowtifyColors.OfflineBannerBg else env.panelColor(MeowtifyColors.Surface),
                border = cardBorder,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.WifiOff,
                        contentDescription = null,
                        tint = if (state.isOffline) MeowtifyColors.OfflineBannerAccent else MeowtifyColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Mode",
                            color = MeowtifyColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (state.hasNetworkConnection) {
                                "Force offline to test grayed-out library tracks"
                            } else {
                                "Auto-activated (no internet connection)"
                            },
                            color = MeowtifyColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = cfg.forceOfflineMode,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(forceOfflineMode = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = MeowtifyColors.OfflineBannerAccent
                        )
                    )
                }
            }
        }

        // Storage usage card
        item {
            Surface(
                color = env.panelColor(MeowtifyColors.Surface),
                border = cardBorder,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Offline Storage",
                            color = MeowtifyColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (isUnlimited) {
                                "${"%.1f".format(state.usedStorageMb)} MB • Unlimited"
                            } else {
                                "${"%.1f".format(state.usedStorageMb)} / ${cfg.storageLimitMb / 1024} GB"
                            },
                            color = MeowtifyColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    if (!isUnlimited) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { storageRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accent,
                            trackColor = MeowtifyColors.SurfaceHighlight
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    STORAGE_OPTIONS.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { (limit, text) ->
                                val selected = cfg.storageLimitMb == limit
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onUpdateConfig { it.copy(storageLimitMb = limit) } },
                                    color = if (selected) accent else MeowtifyColors.SurfaceElevated
                                ) {
                                    Text(
                                        text = text,
                                        color = if (selected) Color.Black else MeowtifyColors.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Audio quality selector
        item {
            Surface(
                color = env.panelColor(MeowtifyColors.Surface),
                border = cardBorder,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Download Audio Quality",
                        color = MeowtifyColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(10.dp))
                    AudioQuality.entries.forEach { quality ->
                        val selected = cfg.quality == quality
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateConfig { it.copy(quality = quality) } }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = quality.label,
                                    color = if (selected) accent else MeowtifyColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = "${quality.bitrate} • ~${quality.avgTrackMb} MB/song",
                                    color = MeowtifyColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Download behavior toggles
        item {
            Surface(
                color = env.panelColor(MeowtifyColors.Surface),
                border = cardBorder,
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ConfigToggleRow(
                        title = "Download over Wi-Fi only",
                        subtitle = "Pause downloads when on cellular data",
                        checked = cfg.wifiOnly,
                        accent = accent,
                        onChange = { v -> onUpdateConfig { it.copy(wifiOnly = v) } }
                    )
                    ConfigToggleRow(
                        title = "Auto-download Liked Songs",
                        subtitle = "Keep liked tracks available offline",
                        checked = cfg.autoDownloadLiked,
                        accent = accent,
                        onChange = { v -> onUpdateConfig { it.copy(autoDownloadLiked = v) } }
                    )
                    ConfigToggleRow(
                        title = "Auto-sync on reconnect",
                        subtitle = "Resume missing songs when back online",
                        checked = cfg.autoSyncOnReconnect,
                        accent = accent,
                        onChange = { v -> onUpdateConfig { it.copy(autoSyncOnReconnect = v) } }
                    )
                }
            }
        }

        // Manage playlists offline
        item {
            Text(
                text = "Playlists & Albums",
                color = MeowtifyColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(state.collections, key = { it.uri }) { col ->
            val dl = state.downloadedCountFor(col)
            val total = state.totalCountFor(col)
            val allDone = total > 0 && dl == total

            Surface(
                color = env.panelColor(MeowtifyColors.Surface),
                border = cardBorder,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCollection(col) }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkBox(
                        colorStart = col.artColorStart,
                        colorEnd = col.artColorEnd,
                        size = 48.dp,
                        cornerRadius = 6.dp,
                        grayedOut = state.isOffline && dl == 0,
                        icon = iconForCollection(col.kind, col.uri),
                        artUrl = col.artUrl
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = col.title,
                            color = MeowtifyColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$dl of $total songs downloaded",
                            color = if (allDone) accent else MeowtifyColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = { onToggleCollectionDownload(col) }) {
                        Icon(
                            imageVector = if (allDone) Icons.Filled.CheckCircle else Icons.Filled.ArrowDownward,
                            contentDescription = if (allDone) "Remove download" else "Download",
                            tint = if (allDone) accent else MeowtifyColors.TextSecondary
                        )
                    }
                }
            }
        }

        // Clear all + Rust engine badge
        item {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onClearAllDownloads,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MeowtifyColors.Danger)
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Clear All Downloads")
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Memory,
                    contentDescription = null,
                    tint = MeowtifyColors.TextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = nativeVersion,
                    color = MeowtifyColors.TextMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun ConfigToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MeowtifyColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = MeowtifyColors.TextSecondary,
                fontSize = 11.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = accent
            )
        )
    }
}
