package com.meowtify.mobile.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.meowtify.mobile.data.UiStyle

/**
 * Centralized Design System / Theme Manager for Meowtify Mobile.
 * Defines colors, radii, borders, and layout tokens for Spotify, Apple Music 2026, and TIDAL
 * in ONE place so screens never hardcode theme switches everywhere.
 */
@Immutable
data class UiDesignTokens(
    val style: UiStyle,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val cardBorder: Color?,
    val defaultAccent: Color,
    val onAccent: Color,
    val primaryButtonBg: Color,
    val primaryButtonFg: Color,
    val secondaryButtonBg: Color,
    val secondaryButtonFg: Color,
    val qualityBadgeBg: Color,
    val qualityBadgeFg: Color,
    val cardRadius: Dp,
    val artRadius: Dp,
    val playerArtRadius: Dp,
    val miniPlayerRadius: Dp,
    val isFloatingNav: Boolean,
    val isTidalNav: Boolean,
    val navBg: Color,
    val navActivePill: Color,
    val navActiveFg: Color,
    val navInactiveFg: Color,
    val miniPlayCircleBg: Color,
    val miniPlayCircleFg: Color,
    val headerTitleSizeSp: Float,
    val showExplicitBadge: Boolean
)

object UiThemeManager {
    val Spotify = UiDesignTokens(
        style = UiStyle.SPOTIFY,
        background = Color(0xFF121212),
        surface = Color(0xFF181818),
        surfaceElevated = Color(0xFF282828),
        cardBorder = null,
        defaultAccent = Color(0xFF1DB954),
        onAccent = Color.Black,
        primaryButtonBg = Color(0xFF1DB954),
        primaryButtonFg = Color.Black,
        secondaryButtonBg = Color(0xFF282828),
        secondaryButtonFg = Color.White,
        qualityBadgeBg = Color(0xFF1DB954).copy(alpha = 0.2f),
        qualityBadgeFg = Color(0xFF1DB954),
        cardRadius = 10.dp,
        artRadius = 6.dp,
        playerArtRadius = 8.dp,
        miniPlayerRadius = 10.dp,
        isFloatingNav = false,
        isTidalNav = false,
        navBg = Color(0xFF0A0A0A),
        navActivePill = Color.Transparent,
        navActiveFg = Color.White,
        navInactiveFg = Color(0xFFB3B3B3),
        miniPlayCircleBg = Color.Transparent,
        miniPlayCircleFg = Color.White,
        headerTitleSizeSp = 22f,
        showExplicitBadge = false
    )

    val AppleMusic2026 = UiDesignTokens(
        style = UiStyle.APPLE_MUSIC,
        background = Color(0xFF000000),
        surface = Color(0x991C1C1E),
        surfaceElevated = Color(0xCC2C2C2E),
        cardBorder = Color.White.copy(alpha = 0.14f),
        defaultAccent = Color(0xFFFA2D48),
        onAccent = Color.White,
        primaryButtonBg = Color(0xFFFA2D48),
        primaryButtonFg = Color.White,
        secondaryButtonBg = Color(0x662C2C2E),
        secondaryButtonFg = Color.White,
        qualityBadgeBg = Color.White.copy(alpha = 0.14f),
        qualityBadgeFg = Color.White,
        cardRadius = 16.dp,
        artRadius = 10.dp,
        playerArtRadius = 14.dp,
        miniPlayerRadius = 26.dp,
        isFloatingNav = true,
        isTidalNav = false,
        navBg = Color(0xCC1E1E22),
        navActivePill = Color.White.copy(alpha = 0.16f),
        navActiveFg = Color(0xFFFA2D48),
        navInactiveFg = Color.White.copy(alpha = 0.72f),
        miniPlayCircleBg = Color.Transparent,
        miniPlayCircleFg = Color.White,
        headerTitleSizeSp = 28f,
        showExplicitBadge = false
    )

    /** 1:1 TIDAL Hi-Fi dark theme matching all 6 reference screenshots */
    val Tidal = UiDesignTokens(
        style = UiStyle.TIDAL,
        background = Color(0xFF000000),
        surface = Color(0xFF141416),
        surfaceElevated = Color(0xFF1F1F24),
        cardBorder = Color.White.copy(alpha = 0.06f),
        defaultAccent = Color(0xFFFFFFFF),
        onAccent = Color.Black,
        primaryButtonBg = Color(0xFFFFFFFF),
        primaryButtonFg = Color.Black,
        secondaryButtonBg = Color(0xFF232328),
        secondaryButtonFg = Color.White,
        qualityBadgeBg = Color(0xFF0F3B3E),
        qualityBadgeFg = Color(0xFF39E5E5),
        cardRadius = 8.dp,
        artRadius = 4.dp,
        playerArtRadius = 6.dp,
        miniPlayerRadius = 0.dp,
        isFloatingNav = false,
        isTidalNav = true,
        navBg = Color(0xFF000000),
        navActivePill = Color(0xFF1C1C20),
        navActiveFg = Color.White,
        navInactiveFg = Color(0xFF8C8C94),
        miniPlayCircleBg = Color.White,
        miniPlayCircleFg = Color.Black,
        headerTitleSizeSp = 26f,
        showExplicitBadge = true
    )

    fun tokensFor(style: UiStyle): UiDesignTokens = when (style) {
        UiStyle.SPOTIFY -> Spotify
        UiStyle.APPLE_MUSIC -> AppleMusic2026
        UiStyle.TIDAL -> Tidal
    }
}

val LocalUiTokens = staticCompositionLocalOf { UiThemeManager.Spotify }

@Immutable
data class UiEnvironment(
    val tokens: UiDesignTokens = UiThemeManager.Spotify,
    val hasWallpaper: Boolean = false,
    val wallpaperCardAlpha: Float = 0.42f,
    val showMeowtifyExtras: Boolean = false
) {
    /** Returns a translucent glass card background whenever wallpaper or Apple Music Liquid Glass is active. */
    fun panelColor(defaultSolid: Color = tokens.surface): Color = when {
        hasWallpaper -> Color(0xFF141418).copy(alpha = wallpaperCardAlpha.coerceIn(0.18f, 0.85f))
        tokens.style == UiStyle.APPLE_MUSIC -> Color(0xFF1C1C22).copy(alpha = 0.62f)
        else -> defaultSolid
    }

    /** Screen root background — ALWAYS transparent when a custom wallpaper is set. */
    fun screenBackground(defaultSolid: Color = tokens.background): Color =
        if (hasWallpaper) Color.Transparent else defaultSolid

    /** Subtle specular border for glass surfaces & wallpaper contrast. */
    fun panelBorder(): Color? = when {
        hasWallpaper -> Color.White.copy(alpha = 0.16f)
        else -> tokens.cardBorder
    }
}

val LocalUiEnv = staticCompositionLocalOf { UiEnvironment() }
