# Changelog

## 4.0.27

### NEW
- Rebranded Android application to **wave** (`com.wave.music`) with updated adaptive, round, monochrome, and TV banner launcher icons and crimson/black visual styling.
- Removed desktop (Windows/macOS/Linux/Rust), iOS, and native benchmark/cinterop targets for a focused Android release.

### IMPROVED
- Eliminated scroll jank across Discover, Search, Library, Downloads, and Now Playing queue by fixing list thumbnail sizing, deferring overflow menu construction (`LazyMoreMenu`), replacing `BoxWithConstraints` with `WidthBox`, removing per-item `pressScale` wrappers, stabilizing keys/`contentType`, and scoping playback progress updates to bar/slider leaves.
- Streamlined Drawer navigation, Settings, Feedback, and About screens for production Android builds.
