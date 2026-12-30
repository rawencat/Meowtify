package com.mystify.mobile.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import com.mystify.mobile.data.AccentPreset
import com.mystify.mobile.data.LibraryFilter
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.data.PlaylistCollection
import com.mystify.mobile.data.Track
import com.mystify.mobile.data.UiStyle
import com.mystify.mobile.ui.screens.AppleMusicCollectionDetailScreen
import com.mystify.mobile.ui.screens.AppleMusicHomeScreen
import com.mystify.mobile.ui.screens.AppleMusicLibraryScreen
import com.mystify.mobile.ui.screens.AppleMusicSearchScreen
import com.mystify.mobile.ui.screens.HomeScreen
import com.mystify.mobile.ui.screens.LibraryScreen
import com.mystify.mobile.ui.screens.PlaylistDetailScreen
import com.mystify.mobile.ui.screens.SearchScreen
import com.mystify.mobile.ui.screens.TidalHomeScreen
import com.mystify.mobile.ui.screens.TidalLibraryScreen
import com.mystify.mobile.ui.screens.TidalPlaylistDetailScreen
import com.mystify.mobile.ui.screens.TidalSearchScreen

/**
 * Component-variant dispatcher: each logical screen groups all 3 true 1:1 variants
 * (Spotify / Apple Music 2026 Liquid Glass / TIDAL Hi-Fi) with smooth fade transitions.
 */

@Composable
fun HomeVariant(
    style: UiStyle,
    state: MystifyUiState,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onGoToDownloads: () -> Unit,
    onToggleOfflineMode: () -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfileDrawer: () -> Unit,
    onOpenLibrary: () -> Unit = {},
    onPlayTrack: (Track) -> Unit = {}
) {
    AnimatedContent(
        targetState = style,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
        label = "homeVariant"
    ) { active ->
        when (active) {
            UiStyle.SPOTIFY -> HomeScreen(
                state = state,
                onOpenCollection = onOpenCollection,
                onGoToDownloads = onGoToDownloads,
                onToggleOfflineMode = onToggleOfflineMode,
                onSelectAccent = onSelectAccent,
                onOpenSettings = onOpenSettings,
                onOpenProfileDrawer = onOpenProfileDrawer,
                onPlayTrack = onPlayTrack
            )
            UiStyle.APPLE_MUSIC -> AppleMusicHomeScreen(
                state = state,
                onOpenCollection = onOpenCollection,
                onOpenSettings = onOpenSettings,
                onOpenProfileDrawer = onOpenProfileDrawer
            )
            UiStyle.TIDAL -> TidalHomeScreen(
                state = state,
                onOpenCollection = onOpenCollection,
                onOpenSettings = onOpenSettings,
                onOpenProfileDrawer = onOpenProfileDrawer,
                onOpenLibrary = onOpenLibrary
            )
        }
    }
}

@Composable
fun SearchVariant(
    style: UiStyle,
    state: MystifyUiState,
    onPlayTrack: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onGoToDownloads: () -> Unit,
    onOpenProfileDrawer: () -> Unit = {},
    onOpenStats: () -> Unit = {}
) {
    AnimatedContent(
        targetState = style,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
        label = "searchVariant"
    ) { active ->
        when (active) {
            UiStyle.SPOTIFY -> SearchScreen(
                state = state,
                onPlayTrack = onPlayTrack,
                onToggleDownload = onToggleDownload,
                onToggleLike = onToggleLike,
                onGoToDownloads = onGoToDownloads,
                onOpenProfileDrawer = onOpenProfileDrawer,
                onOpenStats = onOpenStats
            )
            UiStyle.APPLE_MUSIC -> AppleMusicSearchScreen(state, onPlayTrack, onToggleLike)
            UiStyle.TIDAL -> TidalSearchScreen(state, onPlayTrack, onToggleDownload, onToggleLike)
        }
    }
}

@Composable
fun LibraryVariant(
    style: UiStyle,
    state: MystifyUiState,
    onOpenCollection: (PlaylistCollection) -> Unit,
    onSetFilter: (LibraryFilter) -> Unit,
    onCycleSort: () -> Unit,
    onToggleGridView: () -> Unit,
    onGoToDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfileDrawer: () -> Unit
) {
    AnimatedContent(
        targetState = style,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
        label = "libraryVariant"
    ) { active ->
        when (active) {
            UiStyle.SPOTIFY -> LibraryScreen(
                state = state,
                onOpenCollection = onOpenCollection,
                onSetFilter = onSetFilter,
                onCycleSort = onCycleSort,
                onToggleGridView = onToggleGridView,
                onGoToDownloads = onGoToDownloads,
                onOpenSettings = onOpenSettings,
                onOpenProfileDrawer = onOpenProfileDrawer
            )
            UiStyle.APPLE_MUSIC -> AppleMusicLibraryScreen(state, onOpenCollection, onOpenSettings, onOpenProfileDrawer)
            UiStyle.TIDAL -> TidalLibraryScreen(state, onOpenCollection, onOpenSettings, onOpenProfileDrawer)
        }
    }
}

@Composable
fun CollectionDetailVariant(
    style: UiStyle,
    collection: PlaylistCollection,
    state: MystifyUiState,
    onBack: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onToggleCollectionDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onToggleTrackDownload: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onGoToDownloads: () -> Unit
) {
    when (style) {
        UiStyle.SPOTIFY -> PlaylistDetailScreen(
            collection = collection,
            state = state,
            onBack = onBack,
            onPlayTrack = onPlayTrack,
            onPlayAll = onPlayAll,
            onToggleCollectionDownload = onToggleCollectionDownload,
            onCancelDownload = onCancelDownload,
            onToggleTrackDownload = onToggleTrackDownload,
            onToggleLike = onToggleLike,
            onGoToDownloads = onGoToDownloads
        )
        UiStyle.APPLE_MUSIC -> AppleMusicCollectionDetailScreen(
            collection = collection,
            state = state,
            onBack = onBack,
            onPlayTrack = onPlayTrack,
            onPlayAll = onPlayAll,
            onToggleCollectionDownload = onToggleCollectionDownload,
            onToggleTrackDownload = onToggleTrackDownload,
            onToggleLike = onToggleLike
        )
        UiStyle.TIDAL -> TidalPlaylistDetailScreen(
            collection = collection,
            state = state,
            onBack = onBack,
            onPlayTrack = onPlayTrack,
            onPlayAll = onPlayAll,
            onToggleCollectionDownload = onToggleCollectionDownload,
            onToggleTrackDownload = onToggleTrackDownload,
            onToggleLike = onToggleLike
        )
    }
}
