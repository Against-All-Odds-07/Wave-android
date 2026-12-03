# AGENTS.md

This file provides guidance to AI coding agents working with code in this repository.

## Project Overview

**wave** (`com.wave.music`) is an Android music and video application built on Kotlin + Jetpack Compose with a QuickJS + FFmpeg MSE playback/extraction engine and Media3 ExoPlayer.

## Modules

Each module has a one-line summary here; deeper detail lives in the module's own doc (linked).

- **`:kmpHttp`** — coroutine-based OkHttp API wrapper (`:core`, `:json`, `:testing`). → [`kmpHttp/ARCHITECTURE.md`](kmpHttp/ARCHITECTURE.md)
- **`:kmpCommon`** — shared primitives (`Uri`/`UriBuilder`, `AsyncSource`/`AsyncSink` + `BufferedAsyncSource`).
- **`:projectCommon`** — app-wide helpers (`projectcommon.json`, `projectcommon.error`, `projectcommon.log`). → [`projectCommon/README.md`](projectCommon/README.md)
- **`:kmpFfmpeg`** — Android FFmpeg CLI/process runner and metadata extractor.
- **`:media-store`** — SQLDelight-backed SQLite database for buckets, media items, and content-addressed playlists.
- **`:media-scanner`** — SAF-backed document scanner reconciling local media into `:media-store` via `:kmpFfmpeg`.
- **`:engine-js`** — TypeScript → esbuild → Closure ADVANCED JS bundles (`engine.js`, `player.js`, `engine-test.js`). → [`engine-js/README.md`](engine-js/README.md)
- **`:dynamic-engine`** — QuickJS host runtime, remote JS updater, and JS MSE bridge (`DynamicEngine` / `DynamicEnginePlayer`). → [`dynamic-engine/README.md`](dynamic-engine/README.md), protocol spec [`quickjs/HOST_PROTOCOLS.md`](quickjs/HOST_PROTOCOLS.md)
- **`:quickjs`** — Bellard QuickJS JNI binding (`quickjs/native`) with multiplexed pipe streaming and native JSON codecs. → [`quickjs/README.md`](quickjs/README.md)
- **`:player`** — Playback facade (`Player`, `MediaEngine` SPI, `PlaybackConfig`) over Media3 ExoPlayer and YouTube MSE. → [`player/README.md`](player/README.md)
- **`:mse`** — Native C FFmpeg/MediaCodec MSE host (`mse/native`) and audio DSP effects for Android. → [`mse/README.md`](mse/README.md)
- **`:yt-media`** — Googlevideo SABR/UMP streaming client, player cache, and download primitives. → [`yt-media/README.md`](yt-media/README.md)
- **`:download`** — Offline Download Manager over `:media-store`, `:yt-media`, and `:kmpFfmpeg`.
- **`:image-loader`** — Compose image loader with view-size scaled decoding, memory/disk caches, and `AsyncImage`. → [`image-loader/README.md`](image-loader/README.md)
- **`:commonUi`** — Jetpack Compose UI screens, design system, navigation, and localized resources (`values*`). → [`commonUi/README.md`](commonUi/README.md)
- **`:androidApp`** — Android application shell (`com.wave.music`), foreground playback/download services, widgets, Android Auto, and WebView cookie store. → [`androidApp/README.md`](androidApp/README.md)
- **`:log-store`** — SQLite diagnostics log store (`logs.db`). → [`log-store/README.md`](log-store/README.md)
- **`:settings`** — Typed `SettingsStore` descriptors (`hl`/`gl`/accent/UI language) persisted via Android `SharedPreferences`.
- **`:playground` & `:playground-android`** — Standalone Android MSE YouTube test lab (`./gradlew :playground-android:installDebug`). → [`playground/README.md`](playground/README.md)

## Coding Rules

### Code style
- **Kotlin**: official Kotlin style (4-space indent), enforced by ktlint via Spotless — run `./gradlew spotlessApply` after Kotlin changes; `spotlessCheck` must pass.
- **TS** (`engine-js/src/`): TypeScript strict + statically-analyzable conventions for Closure ADVANCED (`npx prettier@3 --write <file>`).
  - Declared interfaces/classes use dotted access; wire JSON objects and `Record`s use bracket access / quoted keys so Closure ADVANCED never corrupts wire contracts.
- **C** (`quickjs/native/*.c/.h`, `mse/native/*.c/.h`): 4-space indent, K&R braces; never reformat vendored `quickjs/native/quickjs/`.

### Error Handling
- Never catch and silently swallow exceptions. Propagate failures via typed categories or unique `E#####` error codes tracked in [`error-codes.txt`](error-codes.txt).
- Across Kotlin ↔ JS boundaries, pass errors up via `{code, userMessage?}` and fork logging `Crumb` trails down.

### Backward compatibility (engine JS ↔ host)
- Before editing `engine-js/`, QuickJS/`:mse` natives, host protocols, or `:dynamic-engine` decoders, review [`engine-js/README.md`](engine-js/README.md) and bump `Versions.engineJsVersion` / `Versions.playerJsVersion` in `buildSrc/src/main/kotlin/Dependencies.kt`.

### Coroutines & Engine Threading
- Keep `suspend` functions main-safe (`Dispatchers.IO` / `Dispatchers.Default`); do not wrap blocking SQLite/file calls in pointless `withContext` when callers already dispatch off main.
- Never block on the `DynamicEngine`/`QuickJsRuntime` thread; offload host-protocol I/O (cookies, SQLite, SharedPreferences, files) via `withContext(Dispatchers.IO)`.

### Git / Commits & Releases
- Never commit secrets, keystores, `local.properties`, `secrets.properties`, `signing/`, `*.apk`, `*.aab`, or captured session logs.
- Use `.githooks/pre-commit` for automated ktlint/prettier checks if enabled (`git config core.hooksPath .githooks`).
- Releases bump `ymusic.versionName` / `ymusic.versionCode` in `gradle.properties`, update `CHANGELOG.md`, and flip shipped rows in `error-codes.txt` from `-` to `D`.
