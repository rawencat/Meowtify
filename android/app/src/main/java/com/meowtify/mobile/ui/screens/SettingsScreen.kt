package com.meowtify.mobile.ui.screens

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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.AccentPreset
import com.meowtify.mobile.data.AppIconChoice
import com.meowtify.mobile.data.AudioQuality
import com.meowtify.mobile.data.CoverImageCache
import com.meowtify.mobile.data.DownloadConfig
import com.meowtify.mobile.data.DspPreset
import com.meowtify.mobile.data.EqConfig
import com.meowtify.mobile.data.MeowtifyNative
import com.meowtify.mobile.data.MeowtifyUiState
import com.meowtify.mobile.data.PageCache
import com.meowtify.mobile.data.UiStyle
import com.meowtify.mobile.ui.components.AccentColorPicker
import com.meowtify.mobile.ui.components.AppIconGraphic
import com.meowtify.mobile.ui.components.ProfileAvatar
import com.meowtify.mobile.ui.components.UiStyleAppIcon
import com.meowtify.mobile.ui.components.liquidGlassCard
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.LocalUiStyle
import com.meowtify.mobile.ui.theme.MeowtifyColors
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
    state: MeowtifyUiState,
    onBack: () -> Unit,
    onUpdateConfig: ((DownloadConfig) -> DownloadConfig) -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onSelectUiStyle: (UiStyle) -> Unit = {},
    onSelectAppIcon: (AppIconChoice) -> Unit = {},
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
    onSetShowMeowtifyExtras: (Boolean) -> Unit = {},
    onSetLyricsLiquidBg: (Boolean) -> Unit = {},
    onSetLyricsDepthBlur: (Boolean) -> Unit = {},
    onSetLyricsCascadeScroll: (Boolean) -> Unit = {},
    onSetLyricsSoloDots: (Boolean) -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onToggleGridView: () -> Unit,
    onStartSpotifyLogin: () -> Unit,
    onLogoutSpotify: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onClearCache: () -> Unit,
    onClearAllDownloads: () -> Unit,
    onCheckUpdates: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val isApple = LocalUiStyle.current == UiStyle.APPLE_MUSIC
    val cfg = state.downloadConfig
    val eq = state.player.eq
    val engineVersion = remember { MeowtifyNative.engineVersion() }
    val deviceId = remember { MeowtifyNative.deviceId().take(12) }
    var coverCacheMb by remember { mutableLongStateOf(0L) }
    var pageCacheKb by remember { mutableLongStateOf(0L) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
    var pendingIconChoice by remember { mutableStateOf<AppIconChoice?>(null) }
    var showAdvancedDsp by remember { mutableStateOf(false) }
    var showEqBands by remember { mutableStateOf(false) }
    var combineMode by remember { mutableStateOf(true) }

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

    // Explicit consent confirmation before modifying Android launcher activity-alias
    pendingIconChoice?.let { chosen ->
        AlertDialog(
            onDismissRequest = { pendingIconChoice = null },
            containerColor = Color(0xFF1A1A20),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD0D0D8),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconGraphic(chosen, size = 32.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Change app icon?", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Text(
                    "Your launcher may briefly close or restart Meowtify to apply the ${chosen.label} icon. Your active theme will stay unchanged.",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingIconChoice = null
                        onSelectAppIcon(chosen)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Text("Apply Icon", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingIconChoice = null }) {
                    Text("Cancel", color = MeowtifyColors.TextSecondary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(env.screenBackground(if (isApple) Color.Black else MeowtifyColors.Background))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding(),
            bottom = 160.dp + WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MeowtifyColors.TextPrimary)
                }
                Spacer(Modifier.width(2.dp))
                Text(
                    "Settings",
                    color = MeowtifyColors.TextPrimary,
                    fontSize = if (isApple) 28.sp else 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 1. Account
        item {
            SectionHeader("Account", null)
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProfileAvatar(
                        avatarUrl = state.auth.avatarUrl,
                        name = state.auth.displayName ?: state.auth.username ?: "M",
                        size = 46.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.auth.loggedIn) state.auth.displayName ?: state.auth.username ?: "Spotify User" else "Not signed in",
                            color = MeowtifyColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.auth.loggedIn) "Connected to Spotify" else "Sign in to sync your library",
                            color = MeowtifyColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (state.auth.loggedIn) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRefreshLibrary, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                            Text("Sync Library", fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = onLogoutSpotify,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MeowtifyColors.Danger)
                        ) { Text("Sign Out", fontSize = 12.5.sp) }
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

        // 2. Theme & Layout (decoupled from launcher icon!)
        item {
            SectionHeader("Theme & Look", "Switches interface style without touching your app icon")
            SettingsCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UiStyle.entries.forEach { style ->
                        val selected = state.uiStyle == style
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectUiStyle(style) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.055f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UiStyleAppIcon(style = style, size = 38.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.label,
                                        color = if (selected) accent else MeowtifyColors.TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = style.subtitle,
                                        color = MeowtifyColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
                SettingsDivider()
                SettingsToggleRow(
                    title = "Show Meowtify & Download Badges",
                    subtitle = if (state.showMeowtifyExtras) "Showing offline counts & badges" else "Pure 1:1 mode — hides extra labels",
                    checked = state.showMeowtifyExtras,
                    accent = accent,
                    onChange = onSetShowMeowtifyExtras
                )
                SettingsToggleRow(
                    title = "Library Grid View",
                    subtitle = "Display playlists & albums in 2-column grid",
                    checked = state.libraryGridView,
                    accent = accent,
                    onChange = { onToggleGridView() }
                )
            }
        }

        // 3. Decoupled App Icon Selector (explicit confirmation before launcher alias swap)
        item {
            SectionHeader("App Icon", "Changes home screen icon only — asks before applying")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Apps, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Current icon: ${state.appIcon.label}",
                        color = MeowtifyColors.TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(10.dp))
                AppIconChoice.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { choice ->
                            val selected = state.appIcon == choice
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (!selected) pendingIconChoice = choice
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.055f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppIconGraphic(choice = choice, size = 34.dp)
                                    Spacer(Modifier.width(9.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = choice.label,
                                            color = if (selected) accent else MeowtifyColors.TextPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (selected) "Active" else "Tap to apply",
                                            color = if (selected) accent.copy(alpha = 0.9f) else MeowtifyColors.TextMuted,
                                            fontSize = 10.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Wallpaper & Accent Color
        item {
            SectionHeader("Wallpaper & Colors", null)
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Custom Wallpaper", color = MeowtifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (state.customWallpaperPath != null) "Panels turn translucent automatically so your wallpaper shows through" else "Use an image from your gallery behind the app",
                    color = MeowtifyColors.TextSecondary,
                    fontSize = 11.5.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { wallpaperPicker.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                    ) { Text(if (state.customWallpaperPath != null) "Change Image" else "Choose Image", fontSize = 12.5.sp) }
                    if (state.customWallpaperPath != null) {
                        OutlinedButton(
                            onClick = onClearWallpaper,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MeowtifyColors.Danger)
                        ) { Text("Remove", fontSize = 12.5.sp) }
                    }
                }
                if (state.customWallpaperPath != null) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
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
                                        if (state.wallpaperBlurDp > 0f && Build.VERSION.SDK_INT >= 31) m.blur(state.wallpaperBlurDp.dp) else m
                                    }
                            )
                        }
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = state.wallpaperDim)))
                        Surface(
                            color = env.panelColor(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)).background(accent))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Preview glass panel", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Dim ${(state.wallpaperDim * 100).toInt()}% • Blur ${state.wallpaperBlurDp.toInt()}dp • Alpha ${(state.wallpaperCardAlpha * 100).toInt()}%", color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    WallpaperSliderRow("Dim", state.wallpaperDim, 0.05f..0.90f, "${(state.wallpaperDim * 100).toInt()}%", accent, onSetWallpaperDim)
                    WallpaperSliderRow("Blur", state.wallpaperBlurDp, 0f..24f, "${state.wallpaperBlurDp.toInt()}dp", accent, onSetWallpaperBlur)
                    WallpaperSliderRow("Panels", state.wallpaperCardAlpha, 0.16f..0.85f, "${(state.wallpaperCardAlpha * 100).toInt()}%", accent, onSetWallpaperCardAlpha)
                }
                SettingsDivider()
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Accent Color", color = MeowtifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                AccentColorPicker(
                    currentColor = accent,
                    isCustom = state.customAccentArgb != null,
                    onColorChanged = { onSetCustomAccentArgb(it) },
                    onResetDefault = { onSetCustomAccentArgb(null) }
                )
            }
        }

        // 5. Lyrics
        item {
            SectionHeader("Lyrics", "Word-by-word progression stays always enabled")
            SettingsCard {
                SettingsToggleRow("Animated Liquid Background", "Drifting cover colors behind lyrics", state.lyricsLiquidBg, accent, onSetLyricsLiquidBg)
                SettingsToggleRow("Depth Blur", "Soft focus blur on distant lines (Android 12+)", state.lyricsDepthBlur, accent, onSetLyricsDepthBlur)
                SettingsToggleRow("Cascade Scroll", "Staggered spring motion between verses", state.lyricsCascadeScroll, accent, onSetLyricsCascadeScroll)
                SettingsToggleRow("Instrumental Dots", "Pulse indicator during long gaps (≥ 5 s)", state.lyricsSoloDots, accent, onSetLyricsSoloDots)
            }
        }

        // 6. Audio, Speed & EQ (collapsible details keep Settings super scannable)
        item {
            SectionHeader("Audio & Playback", "Tip: Speed & FX is also one tap inside Now Playing")
            SettingsCard {
                // Quality selector
                Text("Streaming & Download Quality", color = MeowtifyColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                AudioQuality.entries.forEach { quality ->
                    val selected = cfg.quality == quality
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateConfig { it.copy(quality = quality) } }
                            .padding(vertical = 6.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(quality.label, color = if (selected) accent else MeowtifyColors.TextPrimary, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            Text(quality.bitrate, color = MeowtifyColors.TextSecondary, fontSize = 11.sp)
                        }
                        if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }

                SettingsDivider()

                // Expandable Speed, Pitch & Multi-FX
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showAdvancedDsp = !showAdvancedDsp }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Speed, Pitch & FX Presets", color = MeowtifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("%.2fx • %+.1f st • ${if (eq.effectMask == 0) "No FX" else "FX active"}".format(eq.speed, eq.pitchSemitones), color = MeowtifyColors.TextSecondary, fontSize = 11.sp)
                    }
                    Icon(if (showAdvancedDsp) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = MeowtifyColors.TextSecondary)
                }
                if (showAdvancedDsp) {
                    Spacer(Modifier.height(6.dp))
                    EqConfig.DSP_PRESETS.chunked(4).forEach { rowPresets ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            rowPresets.forEach { preset ->
                                val selected = kotlin.math.abs(eq.speed - preset.speed) < 0.025f &&
                                    eq.linkPitchSpeed == preset.linkPitchSpeed &&
                                    (if (preset.id == "normal") eq.effectMask == 0 else (eq.effectMask and preset.addMask) == preset.addMask)
                                Surface(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onApplyDspPreset(preset, combineMode && preset.id != "normal") },
                                    color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                                ) {
                                    Text(preset.label, color = if (selected) Color.White else MeowtifyColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 7.dp, horizontal = 3.dp), maxLines = 1)
                                }
                            }
                        }
                    }
                    SettingsToggleRow("Vinyl Link (Pitch + Speed)", "Smooth turntable resample for Slowed/Nightcore", eq.linkPitchSpeed, accent, onSetLinkPitchSpeed)
                    SettingsToggleRow("Combine Effects", "Stack Reverb, 8D, Bass+ & Lo-Fi", combineMode, accent) { combineMode = it }
                    WallpaperSliderRow("Speed", eq.speed, 0.5f..2.0f, "%.2fx".format(eq.speed), accent, onSetSpeed)
                    WallpaperSliderRow("Pitch", eq.pitchSemitones, -12f..12f, "%+.1fst".format(eq.pitchSemitones), accent, onSetPitch)
                    if (eq.hasEffect(EqConfig.FX_REVERB)) {
                        WallpaperSliderRow("Reverb", eq.reverbMix, 0f..0.75f, "${(eq.reverbMix * 100).toInt()}%", accent, onSetReverbMix)
                    }
                    if (eq.hasEffect(EqConfig.FX_8D)) {
                        WallpaperSliderRow("8D Spin", eq.rotation8dSecs, 4f..16f, "%.1fs".format(eq.rotation8dSecs), accent, onSetRotation8d)
                    }
                    Spacer(Modifier.height(4.dp))
                    EqConfig.EFFECT_FLAGS.chunked(4).forEach { rowFx ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowFx.forEach { (flag, name) ->
                                val selected = eq.hasEffect(flag)
                                Surface(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onToggleEffectFlag(flag) },
                                    color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                                ) {
                                    Text(name, color = if (selected) Color.White else MeowtifyColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp), maxLines = 1)
                                }
                            }
                        }
                    }
                    TextButton(onClick = onResetSpeedPitch) {
                        Text("Reset Speed & Effects", color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                SettingsDivider()

                // 6-Band EQ header with toggle + expandable sliders
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { showEqBands = !showEqBands }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("6-Band Equalizer", color = MeowtifyColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Preset: ${eq.preset}", color = MeowtifyColors.TextSecondary, fontSize = 11.sp)
                    }
                    Switch(checked = eq.enabled, onCheckedChange = onSetEqEnabled, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent))
                    Icon(if (showEqBands) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = MeowtifyColors.TextSecondary, modifier = Modifier.padding(start = 4.dp))
                }
                if (showEqBands) {
                    Spacer(Modifier.height(6.dp))
                    EqConfig.PRESETS.keys.toList().chunked(3).forEach { rowPresets ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowPresets.forEach { preset ->
                                val selected = eq.preset == preset
                                Surface(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onSetEqPreset(preset) },
                                    color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                                ) {
                                    Text(preset, color = if (selected) Color.White else MeowtifyColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp), maxLines = 1)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    EqConfig.BAND_LABELS.forEachIndexed { idx, label ->
                        val gain = eq.gains.getOrElse(idx) { 0f }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(label, color = MeowtifyColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(36.dp))
                            Slider(
                                value = gain,
                                onValueChange = { onSetEqBand(idx, it) },
                                valueRange = -6f..6f,
                                enabled = eq.enabled,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier.weight(1f).height(26.dp)
                            )
                            Text("%+.1f".format(gain), color = if (eq.enabled) MeowtifyColors.TextPrimary else MeowtifyColors.TextMuted, fontSize = 11.sp, modifier = Modifier.width(38.dp))
                        }
                    }
                }
            }
        }

        // 7. Offline & Downloads
        item {
            SectionHeader("Offline & Downloads", null)
            SettingsCard {
                SettingsToggleRow("Offline Mode", "Only play downloaded & local tracks", cfg.forceOfflineMode, MeowtifyColors.OfflineBannerAccent) { v -> onUpdateConfig { it.copy(forceOfflineMode = v) } }
                SettingsToggleRow("Wi-Fi Only", "Prevent mobile data downloads", cfg.wifiOnly, accent) { v -> onUpdateConfig { it.copy(wifiOnly = v) } }
                SettingsToggleRow("Auto-download Liked Songs", "Save favorites offline automatically", cfg.autoDownloadLiked, accent) { v -> onUpdateConfig { it.copy(autoDownloadLiked = v) } }
                SettingsDivider()
                val limitLabel = STORAGE_OPTIONS.find { it.first == cfg.storageLimitMb }?.second ?: "${cfg.storageLimitMb / 1024} GB"
                Text("Storage Limit: $limitLabel", color = MeowtifyColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                STORAGE_OPTIONS.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        row.forEach { (limitMb, text) ->
                            val selected = cfg.storageLimitMb == limitMb
                            Surface(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onUpdateConfig { it.copy(storageLimitMb = limitMb) } },
                                color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                            ) {
                                Text(text, color = if (selected) Color.White else MeowtifyColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp), maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenDownloads,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                ) {
                    Text("Manage Downloads (${state.downloadedTracksCount}/${state.totalTracksCount})", fontSize = 12.5.sp)
                }
            }
        }

        // 8. Storage, Updates & About
        item {
            SectionHeader("Storage, Updates & About", null)
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Cached, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cache & Downloads", color = MeowtifyColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("Covers ${coverCacheMb} MB • Pages ${pageCacheKb} KB • Audio ${"%.1f".format(state.usedStorageMb)} MB", color = MeowtifyColors.TextSecondary, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text("Clear Cache", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onClearAllDownloads,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MeowtifyColors.Danger)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Audio", fontSize = 12.sp)
                    }
                }
                SettingsDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = MeowtifyColors.TextSecondary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(engineVersion, color = MeowtifyColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text("Device: ${deviceId.ifBlank { "local" }}… • ${if (state.isOffline) "Offline" else "Online"}", color = MeowtifyColors.TextMuted, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                    Text("Check for updates (GitHub)", color = MeowtifyColors.TextPrimary, fontSize = 12.5.sp)
                }
                if (state.isOffline) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WifiOff, contentDescription = null, tint = MeowtifyColors.OfflineBannerAccent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Using local offline library & cached covers", color = MeowtifyColors.OfflineBannerAccent, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String?) {
    Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp)) {
        Text(
            text = title.uppercase(),
            color = MeowtifyColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = MeowtifyColors.TextMuted,
                fontSize = 10.5.sp
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        thickness = 0.7.dp,
        color = Color.White.copy(alpha = 0.08f)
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
        Text(label, color = MeowtifyColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.width(50.dp))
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
        Text(readout, color = MeowtifyColors.TextPrimary, fontSize = 11.sp, modifier = Modifier.width(46.dp))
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
                    fillColor = env.panelColor(if (isApple) Color(0x881C1C22) else MeowtifyColors.Surface),
                    highlightAlpha = if (isApple) 0.28f else 0.18f
                )
                .padding(14.dp)
        ) {
            Column { content() }
        }
    } else {
        Surface(
            color = env.panelColor(MeowtifyColors.Surface),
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
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = MeowtifyColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = MeowtifyColors.TextSecondary, fontSize = 11.sp, lineHeight = 14.5.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent))
    }
}
