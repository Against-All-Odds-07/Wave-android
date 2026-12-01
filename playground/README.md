# `:playground`

Android **MSE YouTube** test lab: `engine-js` (`DynamicEnginePlayer`) + C leftover/ffmpeg + MediaCodec/TextureView (`YtMsePlayerScreen`).

## Run

- `./gradlew :playground-android:installDebug` (requires an Android device/emulator and `../ffmpeg-build/out/android-<abi>`)

## Layout

- `commonMain` — `YtMsePlayerScreen`, `MseNativeVideo`, `MseSession`
- `androidMain` — `TextureView` + `ANativeWindow` (`setVideoSurface`)
- `:playground-android` — Android application shell hosting `:playground`
