package com.meowtify.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.meowtify.mobile.data.AccentPreset
import com.meowtify.mobile.data.UiStyle

object MeowtifyColors {
    val Background = Color(0xFF121212)
    val AppleBackground = Color(0xFF000000)
    val AppleAccent = Color(0xFFFA2D48)
    val AppleSurface = Color(0xFF1C1C1E)
    val AppleGlass = Color(0x662C2C2E)
    val AppleGlassBorder = Color(0x33FFFFFF)
    val BackgroundDeep = Color(0xFF0A0A0A)
    val Surface = Color(0xFF181818)
    val SurfaceElevated = Color(0xFF282828)
    val SurfaceHighlight = Color(0xFF333333)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB3B3B3)
    val TextMuted = Color(0xFF727272)
    // Gray/disabled colors used strictly for non-downloaded songs while offline
    val OfflineGrayText = Color(0xFF6B6B6B)
    val OfflineGraySubtext = Color(0xFF525252)
    val OfflineGrayBadge = Color(0xFF444444)
    val OfflineBannerBg = Color(0xFF2A2118)
    val OfflineBannerAccent = Color(0xFFFFB74D)
    val Danger = Color(0xFFE91429)
}

val LocalAccentColor = staticCompositionLocalOf { AccentPreset.SPOTIFY_GREEN.color }
val LocalUiStyle = staticCompositionLocalOf { UiStyle.SPOTIFY }

@Composable
fun MeowtifyTheme(
    accentPreset: AccentPreset = AccentPreset.SPOTIFY_GREEN,
    uiStyle: UiStyle = UiStyle.SPOTIFY,
    customAccentArgb: Long? = null,
    hasWallpaper: Boolean = false,
    wallpaperCardAlpha: Float = 0.42f,
    showMeowtifyExtras: Boolean = false,
    content: @Composable () -> Unit
) {
    val tokens = UiThemeManager.tokensFor(uiStyle)
    val accent = if (customAccentArgb != null) {
        Color((customAccentArgb or 0xFF000000L).toInt())
    } else {
        tokens.defaultAccent
    }
    val env = UiEnvironment(
        tokens = tokens,
        hasWallpaper = hasWallpaper,
        wallpaperCardAlpha = wallpaperCardAlpha,
        showMeowtifyExtras = showMeowtifyExtras
    )
    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = tokens.onAccent,
        secondary = accent.copy(alpha = 0.85f),
        background = env.screenBackground(tokens.background),
        onBackground = MeowtifyColors.TextPrimary,
        surface = env.panelColor(tokens.surface),
        onSurface = MeowtifyColors.TextPrimary,
        surfaceVariant = tokens.surfaceElevated,
        onSurfaceVariant = MeowtifyColors.TextSecondary,
        error = MeowtifyColors.Danger
    )

    CompositionLocalProvider(
        LocalAccentColor provides accent,
        LocalUiStyle provides uiStyle,
        LocalUiTokens provides tokens,
        LocalUiEnv provides env
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
