# Changelog

## 0.1.2

### Android release (build 39)

- Download `wave-release.apk` for both 32-bit and 64-bit ARM phones. Android chooses the matching libraries automatically.
- This build uses Wave’s permanent release key. If you installed one of the original split APKs, save your playlists and downloads outside Wave before the one-time reinstall. The version name is unchanged, so get the new file from the download page.
- Install future releases signed with this key over this build.

### NEW
- Added an iOS-smooth RGB Dynamic Island with centered punch-hole sizing, outside-app overlay mode, and an under-camera grab bar for reliable tap/pull expansion.
- Rebranded Android application to **wave** (`com.wave.music`) with updated adaptive, round, monochrome, and TV banner launcher icons and crimson/black visual styling.
- Removed desktop (Windows/macOS/Linux/Rust), iOS, and `x86`/`x86_64` targets in favor of focused `arm64-v8a` and `armeabi-v7a` Android builds.

### IMPROVED
- Refined Light mode contrast so elevated white cards and soft off-white backgrounds clearly separate from dark charcoal video/media playback stages without full-white glare.
- Improved YouTube-style fullscreen orientation & edge-to-edge behavior, full-title video details dialogs, and automatic infinite feed/queue loading without manual "Show more" prompts.
- Eliminated scroll jank across Discover, Search, Library, Downloads, and Now Playing queue.
