package com.mystify.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mystify.mobile.data.AccentPreset
import com.mystify.mobile.data.AudioQuality
import com.mystify.mobile.data.CoverImageCache
import com.mystify.mobile.data.DownloadConfig
import com.mystify.mobile.data.EqConfig
import com.mystify.mobile.data.MystifyNative
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.data.PageCache
import com.mystify.mobile.data.UiStyle
import com.mystify.mobile.ui.components.ProfileAvatar
import com.mystify.mobile.ui.theme.LocalAccentColor
import com.mystify.mobile.ui.theme.MystifyColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val STORAGE_OPTIONS = listOf(
    1024 to "1 GB",
    5120 to "5 GB",
    10240 to "10 GB",
    20480 to "20 GB",
    51200 to "50 GB",
    0 to "Unlimited"
)

@Composable
fun SettingsScreen(
    state: MystifyUiState,
    onBack: () -> Unit,
    onUpdateConfig: ((DownloadConfig) -> DownloadConfig) -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onSelectUiStyle: (UiStyle) -> Unit = {},
    onSetEqPreset: (String) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit = {},
    onSetEqBand: (Int, Float) -> Unit = { _, _ -> },
    onToggleGridView: () -> Unit,
    onStartSpotifyLogin: () -> Unit,
    onLogoutSpotify: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onClearCache: () -> Unit,
    onClearAllDownloads: () -> Unit
) {
    val accent = LocalAccentColor.current
    val cfg = state.downloadConfig
    val eq = state.player.eq
    val engineVersion = remember { MystifyNative.engineVersion() }
    val deviceId = remember { MystifyNative.deviceId().take(12) }
    var coverCacheMb by remember { mutableLongStateOf(0L) }
    var pageCacheKb by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.statusMessage) {
        withContext(Dispatchers.IO) {
            coverCacheMb = CoverImageCache.diskSizeBytes() / (1024 * 1024)
            pageCacheKb = PageCache.diskSizeBytes() / 1024
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MystifyColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 140.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MystifyColors.TextPrimary)
                }
                Spacer(Modifier.width(4.dp))
                Text("Settings", color = MystifyColors.TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Account Section with real PFP
        item {
            SectionTitle("Account")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProfileAvatar(
                        avatarUrl = state.auth.avatarUrl,
                        name = state.auth.displayName ?: state.auth.username ?: "M",
                        size = 44.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.auth.loggedIn) state.auth.displayName ?: state.auth.username ?: "Spotify User" else "Not signed in",
                            color = MystifyColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (state.auth.loggedIn) "Connected via OAuth Device Flow" else "Sign in to sync your Spotify library",
                            color = MystifyColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (state.auth.loggedIn) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRefreshLibrary, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                            Text("Sync Library")
                        }
                        OutlinedButton(
                            onClick = onLogoutSpotify,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MystifyColors.Danger)
                        ) { Text("Sign Out") }
                    }
                } else {
                    OutlinedButton(
                        onClick = onStartSpotifyLogin,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                    ) { Text("Connect Spotify Account") }
                }
            }
        }

        // Appearance — Clean rounded cards (NOT full pill!) for Spotify Normal vs Apple Music 2026
        item {
            SectionTitle("Appearance")
            SettingsCard {
                Text("Player & UI Style", color = MystifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UiStyle.entries.forEach { style ->
                        val selected = state.uiStyle == style
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectUiStyle(style) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) accent.copy(alpha = 0.16f) else MystifyColors.SurfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.label,
                                        color = if (selected) accent else MystifyColors.TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = style.subtitle,
                                        color = MystifyColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Accent Theme", color = MystifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = state.accentPreset == preset
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectAccent(preset) },
                            color = if (selected) preset.color else MystifyColors.SurfaceElevated
                        ) {
                            Text(
                                text = preset.label,
                                color = if (selected) Color.Black else MystifyColors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Library Grid View",
                    subtitle = "Display playlists & albums in 2-column grid",
                    checked = state.libraryGridView,
                    accent = accent,
                    onChange = { onToggleGridView() }
                )
            }
        }

        // Real 6-Band Equalizer wired to mystify-player DSP
        item {
            SectionTitle("Equalizer (Live Rust DSP)")
            SettingsCard {
                SettingsToggleRow(
                    title = "Enable Equalizer",
                    subtitle = "Active preset: ${eq.preset}",
                    checked = eq.enabled,
                    accent = accent,
                    onChange = onSetEqEnabled
                )
                Spacer(Modifier.height(8.dp))
                val presetKeys = EqConfig.PRESETS.keys.toList()
                presetKeys.chunked(3).forEach { rowPresets ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowPresets.forEach { preset ->
                            val selected = eq.preset == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSetEqPreset(preset) },
                                color = if (selected) accent else MystifyColors.SurfaceElevated
                            ) {
                                Text(
                                    text = preset,
                                    color = if (selected) Color.Black else MystifyColors.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                EqConfig.BAND_LABELS.forEachIndexed { idx, label ->
                    val gain = eq.gains.getOrElse(idx) { 0f }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = MystifyColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(36.dp))
                        Slider(
                            value = gain,
                            onValueChange = { onSetEqBand(idx, it) },
                            valueRange = -6f..6f,
                            enabled = eq.enabled,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = MystifyColors.SurfaceHighlight
                            ),
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                        Text(
                            text = "%+.1f".format(gain),
                            color = if (eq.enabled) MystifyColors.TextPrimary else MystifyColors.TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.width(38.dp)
                        )
                    }
                }
            }
        }

        // Streaming & Download Quality
        item {
            SectionTitle("Playback & Audio Quality")
            SettingsCard {
                AudioQuality.entries.forEach { quality ->
                    val selected = cfg.quality == quality
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateConfig { it.copy(quality = quality) } }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(quality.label, color = if (selected) accent else MystifyColors.TextPrimary, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            Text(quality.bitrate, color = MystifyColors.TextSecondary, fontSize = 11.sp)
                        }
                        if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Offline & Storage up to Unlimited
        item {
            SectionTitle("Offline & Downloads")
            SettingsCard {
                SettingsToggleRow(
                    title = "Offline Mode",
                    subtitle = "Only play downloaded & local songs; gray out the rest",
                    checked = cfg.forceOfflineMode,
                    accent = MystifyColors.OfflineBannerAccent,
                    onChange = { v -> onUpdateConfig { it.copy(forceOfflineMode = v) } }
                )
                SettingsToggleRow(
                    title = "Download over Wi-Fi only",
                    subtitle = "Prevent mobile data usage",
                    checked = cfg.wifiOnly,
                    accent = accent,
                    onChange = { v -> onUpdateConfig { it.copy(wifiOnly = v) } }
                )
                SettingsToggleRow(
                    title = "Auto-download Liked Songs",
                    subtitle = "Keep favorites saved offline",
                    checked = cfg.autoDownloadLiked,
                    accent = accent,
                    onChange = { v -> onUpdateConfig { it.copy(autoDownloadLiked = v) } }
                )
                Spacer(Modifier.height(10.dp))
                val limitLabel = STORAGE_OPTIONS.find { it.first == cfg.storageLimitMb }?.second ?: "${cfg.storageLimitMb / 1024} GB"
                Text("Offline Storage Limit: $limitLabel", color = MystifyColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                STORAGE_OPTIONS.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        row.forEach { (limitMb, text) ->
                            val selected = cfg.storageLimitMb == limitMb
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onUpdateConfig { it.copy(storageLimitMb = limitMb) } },
                                color = if (selected) accent else MystifyColors.SurfaceElevated
                            ) {
                                Text(
                                    text = text,
                                    color = if (selected) Color.Black else MystifyColors.TextPrimary,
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

        // Cache & Storage Management
        item {
            SectionTitle("Cache & Storage")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Cached, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Covers & Page Cache", color = MystifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Covers: ${coverCacheMb} MB • Pages: ${pageCacheKb} KB", color = MystifyColors.TextSecondary, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                    Text("Clear Image & Page Cache")
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onClearAllDownloads,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MystifyColors.Danger)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear All Downloads (${"%.1f".format(state.usedStorageMb)} MB)")
                }
            }
        }

        // About
        item {
            SectionTitle("About")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = MystifyColors.TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(engineVersion, color = MystifyColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text("Device ID: ${deviceId.ifBlank { "local" }}… • ${if (state.isOffline) "Offline" else "Online"}", color = MystifyColors.TextMuted, fontSize = 11.sp)
                    }
                }
                if (state.isOffline) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WifiOff, contentDescription = null, tint = MystifyColors.OfflineBannerAccent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Using local offline library & cached covers", color = MystifyColors.OfflineBannerAccent, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, color = MystifyColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(color = MystifyColors.Surface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MystifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = MystifyColors.TextSecondary, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent))
    }
}
