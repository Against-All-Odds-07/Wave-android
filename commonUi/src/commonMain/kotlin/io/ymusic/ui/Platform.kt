package io.ymusic.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Hardware top-edge / display-cutout geometry used to anchor the Dynamic Island safely on every device. */
@Immutable
data class DisplayCutoutAnchor(
    val statusBarHeight: Dp = 0.dp,
    val cutoutTop: Dp = 0.dp,
    val cutoutBottom: Dp = 0.dp,
    val cutoutWidth: Dp = 0.dp,
    val cutoutCenterXOffset: Dp = 0.dp,
    val cutoutLeftGap: Dp = 0.dp,
    val cutoutRightGap: Dp = 0.dp,
    val isCenteredPunchHole: Boolean = false,
    val hasWideCenterCutout: Boolean = false,
) {
    val cutoutHeight: Dp get() = (cutoutBottom - cutoutTop).coerceAtLeast(0.dp)
}

@Composable
internal expect fun rememberDisplayCutoutAnchor(): DisplayCutoutAnchor

/** True where a system-wide floating overlay window is available (Android). */
internal expect val supportsExternalDynamicIsland: Boolean

/** True when OS permission to draw over other apps is currently granted (live-updated on resume). */
@Composable
internal expect fun rememberCanDrawSystemOverlays(): Boolean

/** Launches the OS settings screen to grant "Display over other apps" permission. */
@Composable
internal expect fun rememberOpenOverlaySettingsAction(): () -> Unit

/** True where the primary pointer is a finger (Android/iOS). Mouse-driven platforms disable
 *  touch idioms like edge-swipe — Compose's mouse drag slop is ~0.1dp, so a whole-screen drag
 *  gesture would steal any click whose press wanders a pixel. */
internal expect val platformUsesTouch: Boolean

/** A TV: driven by a D-pad from across the room. */
internal expect val platformIsTelevision: Boolean

/** Desktop Compose UI uses a transparent window with a layout hole over a video-only Frame. */
internal expect val desktopLayoutHole: Boolean

/** The keyboard's context-menu key (the Menu / Application key; Macs have none). */
internal expect val contextMenuKey: Key

/** A key-down the system repeats while the key is held; false where repeats are not reported. */
internal expect val KeyEvent.isKeyRepeat: Boolean

/** The repeat that marks a key held past the long-press timeout (Android's `FLAG_LONG_PRESS`); false elsewhere. */
internal expect val KeyEvent.isLongPress: Boolean

/** The system back gesture/button (Android's BackHandler): while [enabled], [onBack] intercepts
 *  it instead of finishing the app. No-op on platforms without a system back concept. */
@Composable
internal expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/** Whether a touch screen reader (Android TalkBack) is exploring the screen; false where none is tracked. */
@Composable
internal expect fun rememberTouchExplorationEnabled(): Boolean

/** Whether the OS requests reduced motion (animation duration scale 0 on Android, Reduce Motion on iOS). */
@Composable
internal expect fun rememberReducedMotionEnabled(): Boolean

/** Keeps OS chrome legible against the active theme — on Android, flips the status/navigation
 *  bar icon appearance to contrast the edge-to-edge app background. No-op elsewhere. */
@Composable
internal expect fun SyncSystemBars(dark: Boolean)

/** Fullscreen video: hide status/nav bars; a swipe at the bar edge shows them (system). */
@Composable
internal expect fun SyncImmersiveSystemBars(immersive: Boolean)

/** How full-screen video follows the phone: rotating freely, or held in landscape or portrait. */
enum class VideoRotation { Free, Landscape, Portrait }

/** Fullscreen video: follow the phone's rotation, or hold landscape or portrait (either way up). */
@Composable
internal expect fun SyncSensorRotation(rotation: VideoRotation)

/** Whether [SyncSensorRotation] can hold an orientation against the system lock. */
internal expect val rotationLockSupported: Boolean

/** Holds the display awake (no idle dim/lock) while [enabled]. No-op on desktop. */
@Composable
internal expect fun KeepScreenOn(enabled: Boolean)

/** Fullscreen overlay title: below the status bar even while bars are hidden, sides as [fullscreenSidePadding]. No-op on desktop. */
@Composable
internal expect fun Modifier.keepBelowStatusBar(): Modifier

/** Fullscreen chrome sides: clear of a side nav bar and the display cutout, equal on both sides so a one-sided
 *  cutout leaves the chrome symmetric. The bottom stays free: taps reach the app over the gesture strip, and the
 *  seek bar sits a button row above it. No-op on desktop. */
@Composable
internal expect fun Modifier.fullscreenSidePadding(): Modifier

/** Android gesture nav: claims a vertically centred slice of the start-edge back-gesture strip (the
 *  OS-maximum 200dp) so a swipe there opens the nav drawer instead of going back. No-op elsewhere. */
@Composable
internal expect fun Modifier.drawerEdgeGestureExclusion(enabled: Boolean): Modifier

/** Attach [label] as the screen-reader-announced label on an icon-only button, worked around for
 *  Compose Desktop's a11y bridge: it maps `contentDescription` to BOTH JAB `name` and
 *  `description`, so NVDA/JAWS read it twice ("Download Download"). On JVM we set the `text`
 *  semantic instead — `name` falls back to it, `description` stays null, reads once. On
 *  Android/iOS the native assistive techs don't have this double-read, so contentDescription
 *  is still the right channel. [label] may be null for a decorative glyph. Never on a node whose
 *  merged children already show the label as Text: desktop joins the texts and reads it twice. */
expect fun Modifier.a11yActionLabel(label: String?): Modifier

/** A slider as screen readers see it: [label] names it, [value] says in words where it stands, and the
 *  reader's adjust gesture sets a new [fraction] (0..1) through [onSet]. Compose Desktop's bridge speaks
 *  no stateDescription and reads a range only as a bare number, so on JVM both go into the name. */
internal expect fun Modifier.a11ySlider(
    label: String?,
    value: String,
    fraction: Float,
    enabled: Boolean,
    onSet: (Float) -> Unit,
): Modifier
