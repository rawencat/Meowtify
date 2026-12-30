<div align="center">

<img src="assets/logo-256.png" width="96" alt="Meowtify logo">

# Meowtify

**Native Spotify client for Windows and Android — built in Rust with Jetpack Compose on mobile.**

[![Latest release](https://img.shields.io/github/v/release/rawencat/Meowtify?style=flat-square&color=b69aff&label=release)](https://github.com/rawencat/Meowtify/releases/latest)
[![Platforms](https://img.shields.io/badge/Platforms-Windows%20%7C%20Android-3787e5?style=flat-square)](#downloads)
[![Built with Rust](https://img.shields.io/badge/built%20with-Rust-dea584?style=flat-square)](#building-from-source)
[![License](https://img.shields.io/badge/license-Apache--2.0-48c6a9?style=flat-square)](LICENSE)

[**Releases**](https://github.com/rawencat/Meowtify/releases/latest) · [**Features**](#features) · [**Project layout**](#project-layout) · [**Building from source**](#building-from-source) · [**License**](#license)

</div>

> **Fork notice:** Meowtify is an independent fork of [Mystify](https://github.com/Angelydapeely56/Mystify), extended with an Android client (Rust core via JNI + Jetpack Compose UI), multi-platform UI themes, varispeed/multi-FX DSP presets, sleep timer, shareable lyric cards, and GitHub auto-updates for Windows and Android.

---

## Downloads

Download the latest binaries from [GitHub Releases](https://github.com/rawencat/Meowtify/releases/latest):

- **Windows:** `Meowtify-<version>-Portable.exe` (auto-updates directly inside the app via GitHub Releases).
- **Android (`arm64-v8a`):** `Meowtify-<version>.apk` (checks GitHub Releases and installs updates directly inside the app).

---

## Features

### Windows Desktop (`crates/meowtify`)
- GPU-rendered native interface (`wgpu` / `rust-glass`), no Electron or Chromium.
- Spotify Connect playback, local file library, gapless streaming, loudness normalization, and smart crossfade.
- **Equalizer & DSP:** 6/12-band EQ, real-time pitch & key shifter (Camelot notation), **varispeed speed control**, **Vinyl Link**, **combinable multi-FX** (Reverb, 8D Audio, Bass Boost, Lo-Fi, Chorus, Echo, Underwater, Telephone), and 8 presets (`Normal`, `Slowed+Rev`, `Nightcore`, `Sped Up`, `Daycore`, `Vaporwave`, `8D Spatial`, `Underwater`).
- **Sleep timer** (minutes or end of track).
- Word-by-word synced lyrics, Friend Activity, listening stats, casting (Google Cast, Sonos, DLNA/UPnP), CSS/JS themes, and extensions.
- **GitHub auto-updater** checking `rawencat/Meowtify` releases with in-place `.exe` replacement and SHA-256 verification when `SHA256SUMS.txt` is present.

### Android (`android/` + `crates/meowtify-android`)
- Full Rust core (`meowtify-core`, `meowtify-audio`, `meowtify-player`) bridged via JNI (`libmeowtify_android.so`).
- **Spotify Connect presence** (TLS WebSocket + protobuf `PutStateRequest` + Discord Rich Presence compatibility).
- **3 switchable 1:1 UI themes** (`Spotify`, `Apple Music`, `TIDAL`) with brand icons, HSV accent picker, custom translucent wallpaper support (blur/dim/card opacity), and a Pure 1:1 toggle.
- Full Spotify-style **Home** (2×4 recent grid + 6 carousels) and **Search** (quick tiles, picked-for-you track, hashtag discover row, 2026 Wrapped, Genres, Podcasts, Audiobooks, Moods & Activities).
- **Offline downloads** with pinned cache storage up to Unlimited, offline-aware library dimming, and persistent last playback with shimmer skeletons.
- **Word-by-word synced lyrics** with smooth feathered sweep, optional liquid aurora background, depth blur, cascade scroll, instrumental dots, and **theme-matched PNG lyric card export**.
- **Sleep timer modal**, **Spotify Connect device picker**, **Profile drawer** with chats & listening stats.
- **GitHub auto-updater** checking `rawencat/Meowtify` releases, downloading `.apk` with live progress, launching the installer, and reopening after update.

---

## Project Layout

```text
.
├── Cargo.toml                 # Rust workspace
├── LICENSE                    # Apache-2.0 (+ upstream MIT notice)
├── NOTICE                     # Attribution notice
├── crates/
│   ├── meowtify-proto/        # Spotify protobuf definitions
│   ├── meowtify-core/         # Auth, API client, cache, lyrics, local files
│   ├── meowtify-audio/        # Audio decode, EQ, varispeed & combinable DSP FX
│   ├── meowtify-player/       # Playback engine, queue, transitions
│   ├── meowtify-android/      # JNI bridge + Spotify Connect WebSocket
│   └── meowtify/              # Windows / desktop GPU client
├── android/
│   └── app/src/main/java/com/meowtify/mobile/
│       ├── MainActivity.kt
│       ├── data/              # Native bridge, repository, caches, updater
│       └── ui/
│           ├── theme/         # Theme specs & colors
│           ├── components/    # Reusable UI, icons, glass, lyric cards
│           └── screens/       # Core screens, themes/, modals/
├── assets/                    # Icons, logos, fonts
├── docs/                      # Documentation & screenshots
├── packaging/                 # Platform packaging assets
├── scripts/                   # Helper scripts
├── themes/                    # Desktop CSS themes
└── vendor/                    # Patched third-party crates
```

---

## Building from Source

### Prerequisites
- Rust toolchain (`x86_64-pc-windows-msvc` for Windows; `aarch64-linux-android` for Android).
- JDK 21, Android SDK (API 35), Android NDK 28.x, Gradle 8.10.2 for Android builds.

### Windows Desktop
```powershell
cargo build --release -p meowtify
```

### Android (`arm64-v8a`)
```powershell
# 1. Build the Rust JNI library using NDK clang
rustup target add aarch64-linux-android
cargo build --release -p meowtify-android --target aarch64-linux-android
Copy-Item target\aarch64-linux-android\release\libmeowtify_android.so `
  android\app\src\main\jniLibs\arm64-v8a\libmeowtify_android.so -Force

# 2. Build debug APK
gradle -p android assembleDebug
```

---

## License

Meowtify is licensed under the **Apache License 2.0** (see [LICENSE](LICENSE) and [NOTICE](NOTICE)). Derivative distributions must retain the license and `NOTICE` attribution. The names **Meowtify** and **rawencat** are protected under Section 6 of Apache-2.0.
