# Changelog

## 0.1.3

- This is the first version signed with Wave's dedicated release key. If you use v0.1.2 or earlier, back up playlists and downloads outside the app, uninstall Wave, then install the new APK once.
- Wave now ships one APK for both 32-bit and 64-bit ARM phones. Android chooses the matching native libraries at install time.
- The download page offers one file named `wave-release.apk` for both ARM versions.

## 0.1.2

### NEW
- Added an iOS-smooth RGB Dynamic Island with centered punch-hole sizing, outside-app overlay mode, and an under-camera grab bar for reliable tap/pull expansion.
- Rebranded Android application to **wave** (`com.wave.music`) with updated adaptive, round, monochrome, and TV banner launcher icons and crimson/black visual styling.
- Removed desktop (Windows/macOS/Linux/Rust), iOS, and `x86`/`x86_64` targets in favor of focused `arm64-v8a` and `armeabi-v7a` Android builds.

### IMPROVED
- Refined Light mode contrast so elevated white cards and soft off-white backgrounds clearly separate from dark charcoal video/media playback stages without full-white glare.
- Improved YouTube-style fullscreen orientation & edge-to-edge behavior, full-title video details dialogs, and automatic infinite feed/queue loading without manual "Show more" prompts.
- Eliminated scroll jank across Discover, Search, Library, Downloads, and Now Playing queue.
