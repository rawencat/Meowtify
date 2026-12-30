# Meowtify 1.0.0

First major release of **Meowtify** (Windows & Android). Includes everything from **Mystify 0.9.9** plus the new Android client, DSP upgrades, UI themes, lyric tools, and GitHub auto-updating.

---

## Included from Mystify 0.9.9

- **Native Spotify Jam:** Host/join Jams from Devices or search bar, live participant updates over Dealer WebSocket, and playback permission controls.
- **Pitch & Key Shifter:** Stereo-linked WSOLA shifter (`-12` to `+12` semitones) with 4-point cubic Hermite interpolation, 12-key piano popup, Camelot readout, and **All tracks / Current song** scope.
- **Dedicated Local Music view:** Overview, Songs, Albums, and Artists tabs, folder manager, deduplication, and fast scroll without redundant scans.
- **Listening stats & offline indicators:** Weekly navigation, insights, past-week recaps, offline playlist badges, incremental sync, and Downloaded filter.
- **Desktop polish:** Full Arabic (`العربية`) translation, collaborative playlist avatars, borderless Windows 11 `F11` fullscreen, Grid/List Library toggle, casting (Google Cast, Sonos, DLNA/UPnP), CSS/JS themes, and extensions.

---

## New in Meowtify 1.0.0

### Android Client (`arm64-v8a`)
- Full Rust engine (`meowtify-core`, `meowtify-audio`, `meowtify-player`) bridged via JNI (`libmeowtify_android.so`).
- **Spotify Connect presence:** Persistent TLS WebSocket + protobuf `PutStateRequest` so playback reports directly to Spotify and Discord Rich Presence.
- **Reliable device login:** Automatic retries with fresh sockets and explicit timeouts so switching back from the Spotify app no longer drops `accounts.spotify.com/api/token`.
- **Three 1:1 switchable UI themes:** **Spotify**, **Apple Music**, and **TIDAL** with brand icons, HSV accent color picker, translucent custom wallpaper (blur, dim, and card opacity sliders), and Pure 1:1 toggle.
- **Full Spotify Home & Search:** 2×4 recent grid + 6 carousels on Home; compact quick tiles, Picked for you card, Discover hashtag row, 2026 Wrapped, Genres, Podcasts, Audiobooks, and Moods & Activities (with expandable `See all`) on Search.
- **Offline downloads & library UX:** Pinned disk cache with storage limits up to Unlimited, offline-aware dimming, shimmer skeletons while loading, persistent last playback bar (swipe to dismiss), profile drawer with chats & listening stats, notch/cutout safe insets, and proper Android back navigation.

### Audio, Lyrics & Player (Windows & Android)
- **Speed & Multi-FX Studio (PC & Android):** True varispeed playback (`0.50x–2.00x`), **Vinyl Link**, **8 combinable effects** (`Reverb`, `8D Audio`, `Bass Boost`, `Lo-Fi`, `Chorus`, `Echo`, `Underwater`, `Phone`), **Reverb mix** & **8D cycle** controls, and **8 presets** (`Normal`, `Slowed+Rev`, `Nightcore`, `Sped Up`, `Daycore`, `Vaporwave`, `8D Spatial`, `Underwater`).
- **Sleep Timer modal:** Set minutes, end of track, or turn off directly from the player.
- **Synced lyrics & PNG Lyric Cards:** Smooth feathered gradient sweep (no zoom/elastic bounce), optional liquid aurora background (seamless radial blobs), depth blur, cascade scroll, instrumental dots, and theme-matched PNG lyric card export/share.
- **Sleek scrub bars:** Custom thin progress bars on Spotify and Apple Music players (plus TIDAL vertical pill thumb).

### Project & Auto-Update
- **Rebrand & License:** Renamed to **Meowtify** under **Apache License 2.0** with `NOTICE` attribution (preserving upstream MIT copyright notices).
- **GitHub Auto-Updater (`rawencat/Meowtify`):**
  - **Windows:** Checks GitHub Releases, downloads `Meowtify-1.0.0-Portable.exe` (with optional `SHA256SUMS.txt` verification), replaces in place, and relaunches.
  - **Android:** Checks GitHub Releases on launch and from **Settings → Check for updates (GitHub)**, downloads the APK with live progress, opens the installer via `FileProvider`, and handles `ACTION_MY_PACKAGE_REPLACED` to reopen.

---

## Downloads

| File | Platform | Description |
| --- | --- | --- |
| `Meowtify-1.0.0-Portable.exe` | Windows 10/11 | Standalone portable executable (auto-updates via GitHub) |
| `Meowtify-1.0.0.apk` | Android (`arm64-v8a`) | Installable Android APK (checks & installs updates via GitHub) |
| `SHA256SUMS.txt` | Optional | SHA-256 checksums for verification |

Windows builds are currently unsigned. When `SHA256SUMS.txt` is attached to a release, verify your download hash before running it.
