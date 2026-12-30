package com.mystify.mobile.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mystify.mobile.data.AccentPreset
import com.mystify.mobile.data.AudioQuality
import com.mystify.mobile.data.CoverImageCache
import com.mystify.mobile.data.DownloadConfig
import com.mystify.mobile.data.DspPreset
import com.mystify.mobile.data.EqConfig
import com.mystify.mobile.data.MystifyNative
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.data.PageCache
import com.mystify.mobile.data.UiStyle
import com.mystify.mobile.ui.components.AccentColorPicker
import com.mystify.mobile.ui.components.ProfileAvatar
import com.mystify.mobile.ui.components.UiStyleAppIcon
import com.mystify.mobile.ui.components.liquidGlassCard
import com.mystify.mobile.ui.theme.LocalAccentColor
import com.mystify.mobile.ui.theme.LocalUiEnv
import com.mystify.mobile.ui.theme.LocalUiStyle
import com.mystify.mobile.ui.theme.LocalUiTokens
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
    onSetPitch: (Float) -> Unit = {},
    onSetSpeed: (Float) -> Unit = {},
    onSetLinkPitchSpeed: (Boolean) -> Unit = {},
    onToggleEffectFlag: (Int) -> Unit = {},
    onSetReverbMix: (Float) -> Unit = {},
    onSetRotation8d: (Float) -> Unit = {},
    onApplyDspPreset: (DspPreset, Boolean) -> Unit = { _, _ -> },
    onSetEffect: (Int) -> Unit = {},
    onResetSpeedPitch: () -> Unit = {},
    onPickWallpaper: (Uri) -> Unit = {},
    onSetWallpaperDim: (Float) -> Unit = {},
    onSetWallpaperBlur: (Float) -> Unit = {},
    onSetWallpaperCardAlpha: (Float) -> Unit = {},
    onClearWallpaper: () -> Unit = {},
    onSetCustomAccentArgb: (Long?) -> Unit = {},
    onSetShowMystifyExtras: (Boolean) -> Unit = {},
    onSetLyricsLiquidBg: (Boolean) -> Unit = {},
    onSetLyricsDepthBlur: (Boolean) -> Unit = {},
    onSetLyricsLongNoteFx: (Boolean) -> Unit = {},
    onSetLyricsCascadeScroll: (Boolean) -> Unit = {},
    onSetLyricsSoloDots: (Boolean) -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onToggleGridView: () -> Unit,
    onStartSpotifyLogin: () -> Unit,
    onLogoutSpotify: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onClearCache: () -> Unit,
    onClearAllDownloads: () -> Unit
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val isApple = LocalUiStyle.current == UiStyle.APPLE_MUSIC
    val cfg = state.downloadConfig
    val eq = state.player.eq
    val engineVersion = remember { MystifyNative.engineVersion() }
    val deviceId = remember { MystifyNative.deviceId().take(12) }
    var coverCacheMb by remember { mutableLongStateOf(0L) }
    var pageCacheKb by remember { mutableLongStateOf(0L) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) onPickWallpaper(uri)
    }

    LaunchedEffect(state.customWallpaperPath) {
        val rawPath = state.customWallpaperPath?.substringBefore("?")
        previewBmp = if (rawPath != null) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeFile(rawPath, opts)
                }.getOrNull()
            }
        } else null
    }

    LaunchedEffect(state.statusMessage) {
        withContext(Dispatchers.IO) {
            coverCacheMb = CoverImageCache.diskSizeBytes() / (1024 * 1024)
            pageCacheKb = PageCache.diskSizeBytes() / 1024
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(if (isApple) Color.Black else MystifyColors.Background))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 160.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MystifyColors.TextPrimary)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    "Settings",
                    color = MystifyColors.TextPrimary,
                    fontSize = if (isApple) 28.sp else 24.sp,
                    fontWeight = FontWeight.Bold
                )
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

        // Appearance — UI Style + Custom Wallpaper + Accent
        item {
            SectionTitle("Appearance")
            SettingsCard {
                Text("Player & UI Style", color = MystifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                // Brand App Icon selector for Spotify, Apple Music 2026 & TIDAL
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UiStyle.entries.forEach { style ->
                        val selected = state.uiStyle == style
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectUiStyle(style) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UiStyleAppIcon(style = style, size = 40.dp)
                                Spacer(Modifier.width(12.dp))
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
                                        fontSize = 11.5.sp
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

                // Pure 1:1 Replica vs Mystify Extras toggle
                SettingsToggleRow(
                    title = "Show Mystify & Download Labels",
                    subtitle = if (state.showMystifyExtras) {
                        "Showing download counts (e.g. 12 of 1800), Offline tab & badges"
                    } else {
                        "Pure 1:1 Mode active — looks identical to the selected app"
                    },
                    checked = state.showMystifyExtras,
                    accent = accent,
                    onChange = onSetShowMystifyExtras
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenDownloads,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                ) {
                    Text("Open Downloads & Offline Manager (${state.downloadedTracksCount}/${state.totalTracksCount})")
                }

                Spacer(Modifier.height(16.dp))

                // Custom Wallpaper Picker with Live Preview + Dim / Blur / Panel Opacity
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Custom Wallpaper", color = MystifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (state.customWallpaperPath != null) "Panels turn translucent automatically so your wallpaper shines through" else "Pick an image from your gallery as background",
                    color = MystifyColors.TextSecondary,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { wallpaperPicker.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                    ) { Text(if (state.customWallpaperPath != null) "Change Image" else "Choose Wallpaper") }
                    if (state.customWallpaperPath != null) {
                        OutlinedButton(
                            onClick = onClearWallpaper,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MystifyColors.Danger)
                        ) { Text("Remove") }
                    }
                }
                if (state.customWallpaperPath != null) {
                    Spacer(Modifier.height(10.dp))
                    // Live mini wallpaper preview with simulated glass panel
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        previewBmp?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Wallpaper preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .let { m ->
                                        if (state.wallpaperBlurDp > 0f && Build.VERSION.SDK_INT >= 31) {
                                            m.blur(state.wallpaperBlurDp.dp)
                                        } else m
                                    }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = state.wallpaperDim))
                        )
                        Surface(
                            color = env.panelColor(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(accent))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Sample glass card", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Dim ${(state.wallpaperDim * 100).toInt()}% • Blur ${state.wallpaperBlurDp.toInt()}dp • Panel ${(state.wallpaperCardAlpha * 100).toInt()}%", color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    WallpaperSliderRow("Dim", state.wallpaperDim, 0.05f..0.90f, "${(state.wallpaperDim * 100).toInt()}%", accent, onSetWallpaperDim)
                    WallpaperSliderRow("Blur", state.wallpaperBlurDp, 0f..24f, "${state.wallpaperBlurDp.toInt()}dp", accent, onSetWallpaperBlur)
                    WallpaperSliderRow("Panels", state.wallpaperCardAlpha, 0.16f..0.85f, "${(state.wallpaperCardAlpha * 100).toInt()}%", accent, onSetWallpaperCardAlpha)
                }

                Spacer(Modifier.height(16.dp))
                AccentColorPicker(
                    currentColor = accent,
                    isCustom = state.customAccentArgb != null,
                    onColorChanged = { onSetCustomAccentArgb(it) },
                    onResetDefault = { onSetCustomAccentArgb(null) }
                )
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

        // Lyrics Effects (word-by-word progression stays ALWAYS ON)
        item {
            SectionTitle("Lyrics")
            SettingsCard {
                Text(
                    "Singing progression gradient is always active. Toggle extra effects below:",
                    color = MystifyColors.TextSecondary,
                    fontSize = 11.5.sp
                )
                Spacer(Modifier.height(6.dp))
                SettingsToggleRow(
                    title = "Animated Liquid Background",
                    subtitle = "Drifting cover colors behind lyrics & Apple Music player",
                    checked = state.lyricsLiquidBg,
                    accent = accent,
                    onChange = onSetLyricsLiquidBg
                )
                SettingsToggleRow(
                    title = "Depth Blur on Distant Lines",
                    subtitle = "Subtle focus blur on verses far from the active line (Android 12+)",
                    checked = state.lyricsDepthBlur,
                    accent = accent,
                    onChange = onSetLyricsDepthBlur
                )
                SettingsToggleRow(
                    title = "Long-Note Elastic Motion",
                    subtitle = "Gentle breathing lift when a verse is held",
                    checked = state.lyricsLongNoteFx,
                    accent = accent,
                    onChange = onSetLyricsLongNoteFx
                )
                SettingsToggleRow(
                    title = "Cascade Scroll Motion",
                    subtitle = "Staggered spring follow between lyric lines",
                    checked = state.lyricsCascadeScroll,
                    accent = accent,
                    onChange = onSetLyricsCascadeScroll
                )
                SettingsToggleRow(
                    title = "Instrumental Dots",
                    subtitle = "Show animated 3-dot pulse during long gaps (≥ 5 s)",
                    checked = state.lyricsSoloDots,
                    accent = accent,
                    onChange = onSetLyricsSoloDots
                )
            }
        }

        // Custom Speed, Pitch & Audio Effects (Rust WSOLA DSP)
        item {
            SectionTitle("Speed, Pitch & Effects")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Custom Speed & Pitch", color = MystifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(
                        text = "Reset",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onResetSpeedPitch() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                var settingsCombineMode by remember { androidx.compose.runtime.mutableStateOf(true) }
                // Standard researched audio version presets (Slowed+Rev, Nightcore, Sped Up, Daycore, Vaporwave, 8D...)
                EqConfig.DSP_PRESETS.chunked(4).forEach { rowPresets ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        rowPresets.forEach { preset ->
                            val selected = kotlin.math.abs(eq.speed - preset.speed) < 0.025f &&
                                eq.linkPitchSpeed == preset.linkPitchSpeed &&
                                (if (preset.id == "normal") eq.effectMask == 0 else (eq.effectMask and preset.addMask) == preset.addMask)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onApplyDspPreset(preset, settingsCombineMode && preset.id != "normal") },
                                color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = preset.label,
                                    color = if (selected) Color.White else MystifyColors.TextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 3.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                SettingsToggleRow(
                    title = "Vinyl Link (Pitch + Speed)",
                    subtitle = "Smooth turntable resample (zero stutter) for Slowed & Nightcore",
                    checked = eq.linkPitchSpeed,
                    accent = accent,
                    onChange = onSetLinkPitchSpeed
                )
                SettingsToggleRow(
                    title = "Combine Effects on Preset",
                    subtitle = "Stack Slowed + Reverb + 8D + Bass+ + Lo-Fi together",
                    checked = settingsCombineMode,
                    accent = accent,
                    onChange = { settingsCombineMode = it }
                )
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Speed", color = MystifyColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(48.dp))
                    Slider(
                        value = eq.speed,
                        onValueChange = onSetSpeed,
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                    Text("%.2fx".format(eq.speed), color = MystifyColors.TextPrimary, fontSize = 11.sp, modifier = Modifier.width(50.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Pitch", color = MystifyColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(48.dp))
                    Slider(
                        value = eq.pitchSemitones,
                        onValueChange = onSetPitch,
                        valueRange = -12f..12f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                    Text("%+.1f st".format(eq.pitchSemitones), color = MystifyColors.TextPrimary, fontSize = 11.sp, modifier = Modifier.width(50.dp))
                }
                if (eq.hasEffect(EqConfig.FX_REVERB)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Reverb", color = MystifyColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(48.dp))
                        Slider(
                            value = eq.reverbMix,
                            onValueChange = onSetReverbMix,
                            valueRange = 0f..0.75f,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                        Text("${(eq.reverbMix * 100).toInt()}%", color = MystifyColors.TextPrimary, fontSize = 11.sp, modifier = Modifier.width(50.dp))
                    }
                }
                if (eq.hasEffect(EqConfig.FX_8D)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("8D Spin", color = MystifyColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(48.dp))
                        Slider(
                            value = eq.rotation8dSecs,
                            onValueChange = onSetRotation8d,
                            valueRange = 4f..16f,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                        Text("%.1fs".format(eq.rotation8dSecs), color = MystifyColors.TextPrimary, fontSize = 11.sp, modifier = Modifier.width(50.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Combine Studio Effects", color = MystifyColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                EqConfig.EFFECT_FLAGS.chunked(4).forEach { rowFx ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowFx.forEach { (flag, name) ->
                            val selected = eq.hasEffect(flag)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onToggleEffectFlag(flag) },
                                color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = name,
                                    color = if (selected) Color.White else MystifyColors.TextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Real 6-Band Equalizer wired to mystify-player DSP
        item {
            SectionTitle("Equalizer (Live Rust DSP)")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("6-Band EQ", color = MystifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = eq.enabled,
                        onCheckedChange = onSetEqEnabled,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent)
                    )
                }
                Spacer(Modifier.height(6.dp))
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
                                color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = preset,
                                    color = if (selected) Color.White else MystifyColors.TextPrimary,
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
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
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
                                color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(
                                    text = text,
                                    color = if (selected) Color.White else MystifyColors.TextPrimary,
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
    Text(
        text = text.uppercase(),
        color = MystifyColors.TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
    )
}

@Composable
private fun WallpaperSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MystifyColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(52.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.18f)
            ),
            modifier = Modifier.weight(1f).height(26.dp)
        )
        Text(readout, color = MystifyColors.TextPrimary, fontSize = 11.sp, modifier = Modifier.width(42.dp))
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val env = LocalUiEnv.current
    val isApple = LocalUiStyle.current == UiStyle.APPLE_MUSIC
    val shape = RoundedCornerShape(if (isApple) 16.dp else 12.dp)
    if (isApple || env.hasWallpaper) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassCard(
                    shape = shape,
                    fillColor = env.panelColor(if (isApple) Color(0x881C1C22) else MystifyColors.Surface),
                    highlightAlpha = if (isApple) 0.28f else 0.18f
                )
                .padding(14.dp)
        ) {
            Column { content() }
        }
    } else {
        Surface(
            color = env.panelColor(MystifyColors.Surface),
            shape = shape,
            border = env.panelBorder()?.let { BorderStroke(0.8.dp, it) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) { content() }
        }
    }
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MystifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = MystifyColors.TextSecondary, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent))
    }
}
