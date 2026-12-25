<p align="center">
  <img src="docs/wave-logo.png" alt="wave logo" width="112" height="112">
</p>

<h1 align="center">wave</h1>

<p align="center">
  A modern Android music and video player built with Kotlin, Jetpack Compose, Media3 ExoPlayer, QuickJS, and FFmpeg.
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: GPL-3.0" src="https://img.shields.io/badge/License-GPL--3.0-E6192E?style=flat-square&labelColor=09090B"></a>
  <img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-18181D?style=flat-square&labelColor=09090B">
  <img alt="Latest release" src="https://img.shields.io/github/v/release/Against-All-Odds-07/Wave-android?style=flat-square&label=Version&color=E6192E&labelColor=09090B">
</p>

---

## Download & Install

**[Download Wave for Android](https://against-all-odds-07.github.io/Wave-android/#download)** · [GitHub Releases](https://github.com/Against-All-Odds-07/Wave-android/releases/latest)

**Wave Release v0.1.2 (build 39)** uses one APK (`wave-release.apk`) for both 32-bit and 64-bit ARM phones running Android 7.0 or newer. Download the file, open it, and tap **Install**.

**Switching from an original split APK?** The original downloads used temporary signing keys. The new v0.1.2 uses Wave’s permanent release key. Android requires a one-time reinstall for the old split APKs. Both releases display v0.1.2, so download the new file manually.

1. In **Library → Playlists**, open the three-dot menu at the top and tap **Back up playlists**. Save the JSON file in Documents. This option appears if you have custom playlists.
2. Save downloaded media separately outside Wave's app folder. Check that you can open your files before uninstalling. Uninstalling removes app data, including settings and history.
3. Make sure you have the new `wave-release.apk` from [GitHub Releases](https://github.com/Against-All-Odds-07/Wave-android/releases/latest). Uninstall the old Wave app and install the new APK.
4. Open **Library → Playlists → Restore backup** and select your JSON file. You can also use **Restore playlists** in the three-dot menu.

If your installed copy already uses the permanent Wave key, install newer releases directly over it. Keep the app installed when Android offers **Update**.

## Features

- **Crimson & Black Design** — Dark-first and true-AMOLED (`#000000`) UI with a crimson red accent, light theme support, and custom accent colors.
- **Discover & Search** — Home feeds, curated shelves, live suggestions, voice search, search history, and paged results.
- **Now Playing & Video** — Docked mini-player expanding into a full-screen player with artwork-matched colors, audio-only mode, in-player video, queue controls, and Picture-in-Picture.
- **Local Library** — Browse songs, playlists, albums, artists, and folders with SAF folder scanning and playlist backup/restore.
- **Download Manager** — Track active, paused, completed, and failed downloads with multi-select batch actions and progress controls.
- **Audio Extras & Android Integrations** — Equalizer, bass boost, virtualizer, speed control, sleep timer, SponsorBlock skipping, home-screen widgets, Android TV, and Android Auto.

## Project Structure

Android application and supporting modules:

- `:androidApp` — Android app entry point, playback/download services, widgets, and Android Auto
- `:commonUi` — Jetpack Compose screens, theme, mini-player, Now Playing, and localization
- `:player` & `:mse` — Media3 ExoPlayer (local files) + native FFmpeg/MediaCodec MSE playback
- `:quickjs`, `:dynamic-engine`, `:engine-js` — Embedded QuickJS runtime and TypeScript/Closure engine
- `:yt-media` & `:download` — Streaming client and offline download manager
- `:media-store`, `:media-scanner`, `:kmpFfmpeg` — SQLDelight media database, SAF scanner, and FFmpeg tools
- `:image-loader`, `:settings`, `:kmpHttp`, `:kmpCommon` — Image cache, preferences, and networking

See [`AGENTS.md`](AGENTS.md) for architecture conventions and module docs.

## Building

### Requirements

- **JDK 17+** (CI builds with JDK 21)
- **Node.js 22+** (for building `:engine-js`)
- **Android SDK** (API 36), **NDK r28**, and **CMake**
- **FFmpeg Android packs** built next to this folder in `../ffmpeg-build`

### Steps

1. **Build FFmpeg Android packs** (for `arm64-v8a` and `armeabi-v7a`):

```sh
cd ../ffmpeg-build
scripts/build-android.sh arm64-v8a
scripts/build-android.sh armeabi-v7a
cd -
```

2. **Build or install the debug APK**:

```sh
./gradlew :androidApp:assembleDebug
./gradlew :androidApp:installDebug
```

3. **Build the R8-optimized release APK**:

```sh
./gradlew -Pproduction=true :androidApp:assembleRelease -x :androidApp:uploadSentryProguardMappingsRelease
```

The single output is `androidApp/build/outputs/apk/release/wave-release.apk`. Both native packs are required. To check the packaged libraries with Python 3.11 or later, run:

```sh
python3 scripts/verify_release_apk.py androidApp/build/outputs/apk/release
```

### Release signing

For the new v0.1.2 (build 39) and later, verify the signing certificate with `apksigner verify --print-certs wave-release.apk`. The Wave certificate's SHA-256 fingerprint is `cfc51a1cfd5f67897eb319cdcc1f385057b2f112a083a2ad7e22bfec23482a72`.

For local builds, copy [`secrets.properties.example`](secrets.properties.example) to `secrets.properties` and configure your keystore. Without it, builds use a debug certificate for testing only.

For locally signed releases, use a numeric tag such as `0.1.2` and attach the signed `wave-release.apk` and `SHA256SUMS` to the release. Keep the private key off GitHub.

[Automated tag builds](.github/workflows/release.yml) require the repository secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_STORE_PASSWORD`, and `ANDROID_KEY_ALIAS`. Set `ANDROID_KEY_PASSWORD` if it differs from the store password. Keep the same signing key for updates and back it up privately.

## License

- **`kmpCommon/`** and **`kmpHttp/`** — [Apache-2.0](kmpCommon/LICENSE) (must not depend on GPL modules)
- **Everything else** — [GNU General Public License v3.0](LICENSE)
