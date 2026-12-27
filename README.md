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
  <img alt="Version 0.1.2" src="https://img.shields.io/badge/Version-0.1.2-E6192E?style=flat-square&labelColor=09090B">
</p>

---

## Download & Install

**[Download the latest Wave APK](https://github.com/Against-All-Odds-07/Wave-android/releases/latest)**

Under **Assets**,

Open the downloaded `.apk` file and tap **Install**.

## Screenshots

<p align="center">
  <a href="docs/screenshots/video-player.webp"><img src="docs/screenshots/video-player.webp" width="26.6%" alt="Wave playing a 1440p video in dark mode with the Up next queue open"></a>&emsp;
  <a href="docs/screenshots/audio-player-light.webp"><img src="docs/screenshots/audio-player-light.webp" width="26.6%" alt="Audio-only playback in the light theme with album art and queue controls"></a>&emsp;
  <a href="docs/screenshots/floating-player.webp"><img src="docs/screenshots/floating-player.webp" width="29.56%" alt="Floating player with an RGB border and playback controls over Discover"></a>
</p>

<details>
<summary>More video player screenshots</summary>

<p align="center">
  <a href="docs/screenshots/video-player-01-16.webp"><img src="docs/screenshots/video-player-01-16.webp" width="26.6%" alt="Video at 1:16 with the seek bar and playback controls visible"></a>&emsp;
  <a href="docs/screenshots/video-player-01-23.webp"><img src="docs/screenshots/video-player-01-23.webp" width="28.06%" alt="Video at 1:23 with the current track highlighted in the queue"></a>&emsp;
  <a href="docs/screenshots/video-player-01-34.webp"><img src="docs/screenshots/video-player-01-34.webp" width="27.83%" alt="Video at 1:34 with caption and fullscreen controls visible"></a>
</p>

</details>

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

Release APKs are output to `androidApp/build/outputs/apk/release/`.

### Release Signing (Optional)

Copy [`secrets.properties.example`](secrets.properties.example) to `secrets.properties` to set your release keystore. When omitted, local release builds fall back to Android debug signing. Automated builds are configured in [`.github/workflows/release.yml`](.github/workflows/release.yml).

## License

- **`kmpCommon/`** and **`kmpHttp/`** — [Apache-2.0](kmpCommon/LICENSE) (must not depend on GPL modules)
- **Everything else** — [GNU General Public License v3.0](LICENSE)
