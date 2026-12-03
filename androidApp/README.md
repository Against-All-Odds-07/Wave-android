# `:androidApp`

Android application shell (`com.wave.music`) over `:commonUi`.

- **Architecture** — Plain AGP 9 Android application module booting `App` over Media3 ExoPlayer (local files) + YouTube MSE (`:mse` / `:quickjs` / `:engine-js`). WebView handles optional Google sign-in and stores session cookies in Android `CookieManager`.
- **Services & Integrations** — Foreground `PlaybackService` (`MediaSessionService` + Android Auto `MediaBrowseTree`), `DownloadForegroundService`, `PlayerWidgets`, `VoiceSearchActivity`, `ShareActivity`, `QrScanActivity`, and optional SAF `StorageCompanion`.
- **SDK** — `compileSdk = 36`, `minSdk = 24`, `targetSdk = 35`.
