package io.ymusic.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ymusic.player.LoopMode
import io.ymusic.player.PlayableItem
import io.ymusic.player.PlaybackState
import io.ymusic.player.PlaybackStatus
import io.ymusic.player.Player
import io.ymusic.player.QueueState
import io.ymusic.player.VideoQualityState
import io.ymusic.settings.AppSettings
import io.ymusic.settings.flow
import io.ymusic.settings.put
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.a11y_now_playing
import io.ymusic.ui.resources.audio_only
import io.ymusic.ui.resources.cd_next
import io.ymusic.ui.resources.cd_pause
import io.ymusic.ui.resources.cd_play
import io.ymusic.ui.resources.cd_previous
import io.ymusic.ui.resources.cd_repeat_all
import io.ymusic.ui.resources.cd_repeat_off
import io.ymusic.ui.resources.cd_repeat_one
import io.ymusic.ui.resources.cd_shuffle
import io.ymusic.ui.resources.island_allow_overlay
import io.ymusic.ui.resources.island_hide_overlay
import io.ymusic.ui.resources.island_open_details
import io.ymusic.ui.resources.island_queue_position
import io.ymusic.ui.resources.island_source_live
import io.ymusic.ui.resources.island_source_local
import io.ymusic.ui.resources.island_source_stream
import io.ymusic.ui.resources.island_up_next
import io.ymusic.ui.resources.video_quality_auto
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class IslandStage {
    Compact,
    Pulse,
    Expanded,
    ;

    val isOpen: Boolean get() = this == Expanded
}

@Immutable
data class IslandLayoutMetrics(
    val compactTop: Dp,
    val compactHeight: Dp,
    val compactWidth: Dp,
    val compactOffsetX: Dp,
    val compactArtSize: Dp,
    val holeBridgeWidth: Dp,
    val belowBarTop: Dp,
    val grabberTop: Dp,
    val showGrabber: Boolean,
    val pulseWidth: Dp,
    val pulseHeight: Dp,
    val expandedWidth: Dp,
    val expandedHeight: Dp,
)

private val IslandCompactFill = Color.Black
private val IslandExpandedFill = Color(0xFF07070C)
private val IslandPanel = Color(0x18FFFFFF)
private val IslandRim = Color(0x30FFFFFF)
private val IslandInkStrong = Color(0xFFFAFAFC)
private val IslandInkMuted = Color(0xFFAEAEB8)
private val SpeedCycle = floatArrayOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

/**
 * Tightly wraps centered punch-hole cameras using strictly measured left/right safe gaps so
 * clock, notifications, Bluetooth, network speed, signal bars, and battery stay 100% clear.
 */
fun computeIslandLayoutMetrics(
    anchor: DisplayCutoutAnchor,
    availWidth: Dp,
    availHeight: Dp,
): IslandLayoutMetrics {
    val belowBarTop = maxOf(anchor.statusBarHeight, anchor.cutoutBottom, 24.dp) + 6.dp
    val compactHeight: Dp
    val compactTop: Dp
    val holeBridgeWidth: Dp
    val compactWidth: Dp
    val compactOffsetX: Dp
    val compactArtSize: Dp

    if (anchor.isCenteredPunchHole) {
        val holeW = anchor.cutoutWidth.coerceIn(18.dp, 32.dp)
        val holeH = (anchor.cutoutBottom - anchor.cutoutTop).coerceAtLeast(18.dp)
        val maxBarH = (anchor.statusBarHeight - 3.dp).coerceIn(26.dp, 30.dp)
        compactHeight = if (anchor.cutoutTop > 2.dp) {
            (holeH + 4.dp).coerceIn(26.dp, maxBarH)
        } else {
            (anchor.cutoutBottom - 3.dp).coerceIn(26.dp, maxBarH)
        }
        compactTop = if (anchor.cutoutTop > 2.dp) {
            ((anchor.cutoutTop + anchor.cutoutBottom) / 2f - compactHeight / 2f).coerceAtLeast(2.dp)
        } else {
            ((anchor.cutoutBottom - compactHeight) * 0.65f).coerceIn(2.dp, 8.dp)
        }
        compactArtSize = (compactHeight - 10.dp).coerceIn(16.dp, 18.dp)

        // Reserve full room on both sides for OEM status bars (Bluetooth, speed meter, VoLTE, dual SIM, battery).
        val leftReserve = (availWidth * 0.31f).coerceIn(104.dp, 140.dp)
        val rightReserve = (availWidth * 0.39f).coerceIn(136.dp, 168.dp)
        val measuredLeftGap = if (anchor.cutoutLeftGap > 0.dp) anchor.cutoutLeftGap else (availWidth - holeW) / 2f
        val measuredRightGap = if (anchor.cutoutRightGap > 0.dp) anchor.cutoutRightGap else (availWidth - holeW) / 2f
        val safeWingFromGap = minOf(
            (measuredLeftGap - leftReserve).coerceAtLeast(19.dp),
            (measuredRightGap - rightReserve).coerceAtLeast(19.dp),
        )
        val maxCompactW = if (availWidth > 540.dp) 116.dp else 88.dp
        val wingSpace = safeWingFromGap.coerceIn(21.dp, if (availWidth > 540.dp) 40.dp else 26.dp)
        val bridge = holeW + 4.dp
        compactWidth = (bridge + wingSpace * 2f).coerceIn(holeW + 44.dp, maxCompactW)
        holeBridgeWidth = (compactWidth - compactArtSize * 2f - 18.dp).coerceAtLeast(holeW + 2.dp)
        compactOffsetX = anchor.cutoutCenterXOffset
    } else {
        compactHeight = 30.dp
        compactTop = belowBarTop
        compactArtSize = 18.dp
        holeBridgeWidth = 0.dp
        compactWidth = (availWidth * 0.44f).coerceIn(144.dp, 192.dp)
        compactOffsetX = 0.dp
    }

    val pulseWidth = (availWidth - 48.dp).coerceIn(228.dp, 300.dp)
    val expandedWidth = (availWidth - 20.dp).coerceIn(300.dp, 392.dp)
    val maxModalHeight = if (availHeight > 0.dp && availHeight < Dp.Infinity) {
        (availHeight - belowBarTop - 22.dp).coerceAtLeast(220.dp)
    } else {
        280.dp
    }
    val expandedHeight = minOf(246.dp, maxModalHeight)
    val statusBarBottom = maxOf(anchor.statusBarHeight, anchor.cutoutBottom, 24.dp)
    val grabberTop = maxOf(compactTop + compactHeight + 4.dp, statusBarBottom + 3.dp)
    return IslandLayoutMetrics(
        compactTop = compactTop,
        compactHeight = compactHeight,
        compactWidth = compactWidth,
        compactOffsetX = compactOffsetX,
        compactArtSize = compactArtSize,
        holeBridgeWidth = holeBridgeWidth,
        belowBarTop = belowBarTop,
        grabberTop = grabberTop,
        showGrabber = anchor.isCenteredPunchHole,
        pulseWidth = pulseWidth,
        pulseHeight = 46.dp,
        expandedWidth = expandedWidth,
        expandedHeight = expandedHeight,
    )
}

/**
 * In-app RGB Dynamic Island anchored tightly around centered punch-hole cameras at rest and
 * expanding directly into a complete detailed song-info & playback control card on click.
 */
@Composable
internal fun DynamicIslandHost(
    graph: AppGraph,
    coordinator: PlaybackCoordinator,
    visible: Boolean,
    onOpenNowPlaying: () -> Unit,
    onOpenVideoDetails: ((PlayableItem.YtMedia) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val enabled by remember(graph) { graph.settings.flow(AppSettings.dynamicIsland) }.collectAsStateWithLifecycle()
    val rgbEnabled by remember(graph) { graph.settings.flow(AppSettings.dynamicIslandRgb) }.collectAsStateWithLifecycle()
    val outsideEnabled by remember(graph) { graph.settings.flow(AppSettings.dynamicIslandOutsideApp) }.collectAsStateWithLifecycle()
    val canDrawOverlays = rememberCanDrawSystemOverlays()
    val openOverlaySettings = rememberOpenOverlaySettingsAction()
    val queue by coordinator.player.queue.collectAsStateWithLifecycle()
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    val anchor = rememberDisplayCutoutAnchor()
    val shouldShow = visible && enabled && queue.currentItem != null
    val requestOverlayPerm = if (supportsExternalDynamicIsland && outsideEnabled && !canDrawOverlays) {
        openOverlaySettings
    } else {
        null
    }

    DynamicIslandContainer(
        graph = graph,
        coordinator = coordinator,
        queue = queue,
        status = status,
        rgbEnabled = rgbEnabled,
        shouldShow = shouldShow,
        anchor = anchor,
        isExternalOverlay = false,
        handleBackKey = true,
        onOpenPlayer = onOpenNowPlaying,
        onOpenVideoDetails = onOpenVideoDetails,
        onAllowOverlay = requestOverlayPerm,
        modifier = modifier.fillMaxSize(),
    )
}

/**
 * System-wide floating RGB Dynamic Island surface rendered above other apps from [PlaybackService]
 * while playback continues outside wave.
 */
@Composable
fun DynamicIslandExternalHost(
    graph: AppGraph,
    coordinator: PlaybackCoordinator,
    anchor: DisplayCutoutAnchor,
    screenWidth: Dp,
    screenHeight: Dp,
    expandSignal: Int = 0,
    collapseSignal: Int,
    onOpenPlayer: () -> Unit,
    onOpenVideoDetails: (PlayableItem.YtMedia) -> Unit,
    onMinimize: () -> Unit,
    onStageChanged: (stageIndex: Int, metrics: IslandLayoutMetrics) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rgbEnabled by remember(graph) { graph.settings.flow(AppSettings.dynamicIslandRgb) }.collectAsStateWithLifecycle()
    val queue by coordinator.player.queue.collectAsStateWithLifecycle()
    val status by coordinator.player.status.collectAsStateWithLifecycle()
    DynamicIslandContainer(
        graph = graph,
        coordinator = coordinator,
        queue = queue,
        status = status,
        rgbEnabled = rgbEnabled,
        shouldShow = queue.currentItem != null,
        anchor = anchor,
        forcedWidth = screenWidth,
        forcedHeight = screenHeight,
        isExternalOverlay = true,
        handleBackKey = false,
        expandSignal = expandSignal,
        collapseSignal = collapseSignal,
        onOpenPlayer = onOpenPlayer,
        onOpenVideoDetails = onOpenVideoDetails,
        onMinimize = onMinimize,
        onStageChanged = onStageChanged,
        modifier = modifier,
    )
}

@Composable
private fun DynamicIslandContainer(
    graph: AppGraph,
    coordinator: PlaybackCoordinator,
    queue: QueueState,
    status: PlaybackStatus,
    rgbEnabled: Boolean,
    shouldShow: Boolean,
    anchor: DisplayCutoutAnchor,
    forcedWidth: Dp? = null,
    forcedHeight: Dp? = null,
    isExternalOverlay: Boolean,
    handleBackKey: Boolean,
    expandSignal: Int = 0,
    collapseSignal: Int = 0,
    onOpenPlayer: () -> Unit,
    onOpenVideoDetails: ((PlayableItem.YtMedia) -> Unit)? = null,
    onAllowOverlay: (() -> Unit)? = null,
    onMinimize: (() -> Unit)? = null,
    onStageChanged: ((stageIndex: Int, metrics: IslandLayoutMetrics) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val item = queue.currentItem
    var stage by remember { mutableStateOf(IslandStage.Compact) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var lastTrackKey by remember { mutableStateOf<String?>(null) }

    val trackKey = item?.let { "${it.videoId ?: it.displayTitle}:${queue.currentIndex}" }
    LaunchedEffect(trackKey, shouldShow) {
        if (!shouldShow || trackKey == null) {
            stage = IslandStage.Compact
            lastTrackKey = trackKey
            return@LaunchedEffect
        }
        val changed = lastTrackKey != null && lastTrackKey != trackKey
        lastTrackKey = trackKey
        if (changed && !stage.isOpen) {
            stage = IslandStage.Pulse
            delay(2_400L)
            if (stage == IslandStage.Pulse) stage = IslandStage.Compact
        }
    }

    LaunchedEffect(expandSignal) {
        if (expandSignal > 0 && !stage.isOpen) {
            interactionTick++
            stage = IslandStage.Expanded
        }
    }

    LaunchedEffect(collapseSignal) {
        if (collapseSignal > 0 && stage.isOpen) {
            stage = IslandStage.Compact
        }
    }

    LaunchedEffect(stage, interactionTick) {
        if (stage == IslandStage.Expanded) {
            delay(10_000L)
            stage = IslandStage.Compact
        }
    }

    if (handleBackKey) {
        PlatformBackHandler(enabled = shouldShow && stage.isOpen) {
            stage = IslandStage.Compact
        }
    }

    val reducedMotion = LocalReducedMotion.current
    // Read strictly inside DrawScope / Canvas lambdas — keeps composition 0-overhead at 60/120fps.
    val rgbPhaseState: State<Float>? = if (rgbEnabled && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "islandRgbCycle")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
            label = "islandRgbHue",
        )
    } else {
        null
    }
    val rgbPhaseProvider: () -> Float = remember(rgbPhaseState) { { rgbPhaseState?.value ?: 0f } }

    AnimatedVisibility(
        visible = shouldShow,
        enter = fadeIn(tween(if (reducedMotion) 1 else 180)) + scaleIn(
            initialScale = if (reducedMotion) 1f else 0.92f,
            animationSpec = tween(if (reducedMotion) 1 else 220),
        ),
        exit = fadeOut(tween(if (reducedMotion) 1 else 150)) + scaleOut(
            targetScale = if (reducedMotion) 1f else 0.92f,
            animationSpec = tween(if (reducedMotion) 1 else 150),
        ),
        modifier = modifier,
    ) {
        val currentItem = item ?: return@AnimatedVisibility
        val scrimAlpha by animateFloatAsState(
            targetValue = if (!isExternalOverlay && stage.isOpen) 0.36f else 0f,
            animationSpec = tween(if (reducedMotion) 1 else 220),
            label = "islandScrim",
        )

        BoxWithConstraints(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (!isExternalOverlay && scrimAlpha > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = scrimAlpha))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { stage = IslandStage.Compact },
                )
            }

            val availW = forcedWidth ?: if (maxWidth > 0.dp && maxWidth < Dp.Infinity) maxWidth else 390.dp
            val availH = forcedHeight ?: if (maxHeight > 0.dp && maxHeight < Dp.Infinity) maxHeight else 800.dp
            val metrics = remember(anchor, availW, availH) { computeIslandLayoutMetrics(anchor, availW, availH) }

            LaunchedEffect(stage, metrics) {
                onStageChanged?.invoke(stage.ordinal, metrics)
            }

            val transition = updateTransition(targetState = stage, label = "dynamicIsland")
            val pillTop by transition.animateDp(
                transitionSpec = { islandSpringDp(reducedMotion, initialState, targetState) },
                label = "top",
            ) { s ->
                when (s) {
                    IslandStage.Compact -> if (isExternalOverlay) 0.dp else metrics.compactTop
                    IslandStage.Pulse, IslandStage.Expanded ->
                        if (isExternalOverlay) (metrics.belowBarTop - metrics.compactTop).coerceAtLeast(0.dp) else metrics.belowBarTop
                }
            }
            val pillOffsetX by transition.animateDp(
                transitionSpec = { islandSpringDp(reducedMotion, initialState, targetState) },
                label = "offsetX",
            ) { s ->
                when (s) {
                    IslandStage.Compact -> if (isExternalOverlay) 0.dp else metrics.compactOffsetX
                    else -> 0.dp
                }
            }
            val pillWidth by transition.animateDp(
                transitionSpec = { islandSpringDp(reducedMotion, initialState, targetState) },
                label = "width",
            ) { s ->
                when (s) {
                    IslandStage.Compact -> metrics.compactWidth
                    IslandStage.Pulse -> metrics.pulseWidth
                    IslandStage.Expanded -> metrics.expandedWidth
                }
            }
            val pillHeight by transition.animateDp(
                transitionSpec = { islandSpringDp(reducedMotion, initialState, targetState) },
                label = "height",
            ) { s ->
                when (s) {
                    IslandStage.Compact -> metrics.compactHeight
                    IslandStage.Pulse -> metrics.pulseHeight
                    IslandStage.Expanded -> metrics.expandedHeight
                }
            }
            val pillCorner by transition.animateDp(
                transitionSpec = { islandSpringDp(reducedMotion, initialState, targetState) },
                label = "corner",
            ) { s ->
                when (s) {
                    IslandStage.Compact -> metrics.compactHeight / 2
                    IslandStage.Pulse -> metrics.pulseHeight / 2
                    IslandStage.Expanded -> 28.dp
                }
            }
            val expandedReveal by transition.animateFloat(
                transitionSpec = { tween(if (reducedMotion) 1 else 210, easing = FastOutSlowInEasing) },
                label = "reveal",
            ) { s -> if (s.isOpen) 1f else 0f }

            val density = LocalDensity.current
            val safeCorner = pillCorner.coerceAtLeast(0.dp)
            val safeWidth = pillWidth.coerceAtLeast(1.dp)
            val safeHeight = pillHeight.coerceAtLeast(1.dp)
            val shape = RoundedCornerShape(safeCorner)
            val accent = DesignColors.Accent
            val glow = rememberArtworkAtmosphere(currentItem.displayThumbnailUrl)
            val playing = status.showsPause()
            val buffering = status.isIslandBuffering()
            val surfaceTint = if (stage.isOpen) IslandExpandedFill else IslandCompactFill
            val tapInteraction = remember { MutableInteractionSource() }

            val collapseGesture = if (stage.isOpen) {
                Modifier.pointerInput(Unit) {
                    var dragAccum = 0f
                    detectVerticalDragGestures(
                        onDragEnd = { dragAccum = 0f },
                        onDragCancel = { dragAccum = 0f },
                    ) { _, dragAmount ->
                        dragAccum += dragAmount
                        if (dragAccum < -42f) {
                            stage = IslandStage.Compact
                            dragAccum = 0f
                        }
                    }
                }
            } else {
                Modifier
            }

            // Keep compact pill size untouched around the camera; tapping either the pill or the sleek
            // centered grab bar directly below SystemUI's dead top zone expands cleanly.
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            x = with(density) { pillOffsetX.roundToPx() },
                            y = with(density) { pillTop.roundToPx().coerceAtLeast(0) },
                        )
                    }
                    .clickable(
                        enabled = !stage.isOpen,
                        interactionSource = tapInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = stringResource(Res.string.a11y_now_playing),
                    ) {
                        interactionTick++
                        stage = IslandStage.Expanded
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    Modifier
                        .size(width = safeWidth, height = safeHeight)
                        .graphicsLayer {
                            this.shape = shape
                            this.clip = true
                            this.shadowElevation = with(density) { (if (stage.isOpen) 18.dp else 8.dp).toPx() }
                        }
                        .background(surfaceTint)
                        .then(
                            if (!rgbEnabled && expandedReveal > 0.02f) {
                                Modifier.background(
                                    Brush.radialGradient(
                                        colors = listOf(glow.primary.copy(alpha = 0.24f * expandedReveal), Color.Transparent),
                                        center = Offset(130f, 120f),
                                        radius = 540f,
                                    ),
                                )
                            } else {
                                Modifier
                            },
                        )
                        .drawDynamicIslandRimAndGlow(
                            rgbEnabled = rgbEnabled,
                            rgbPhaseProvider = rgbPhaseProvider,
                            cornerRadius = safeCorner,
                            expandedReveal = expandedReveal,
                            fallbackBorder = when {
                                stage.isOpen -> IslandRim
                                playing && !anchor.isCenteredPunchHole -> accent.copy(alpha = 0.44f)
                                else -> IslandRim
                            },
                            strokeWidth = if (stage.isOpen) 1.5.dp else 1.25.dp,
                        )
                        .then(collapseGesture),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (stage.isOpen || expandedReveal > 0.05f) {
                        Box(
                            Modifier
                                .requiredWidth(metrics.expandedWidth)
                                .requiredHeight(metrics.expandedHeight)
                                .graphicsLayer {
                                    alpha = expandedReveal
                                    val scale = 0.92f + 0.08f * expandedReveal
                                    scaleX = scale
                                    scaleY = scale
                                    translationY = (1f - expandedReveal) * -12f
                                },
                        ) {
                            DetailedExpandedIslandContent(
                                graph = graph,
                                coordinator = coordinator,
                                item = currentItem,
                                queue = queue,
                                status = status,
                                accent = accent,
                                rgbEnabled = rgbEnabled,
                                rgbPhaseProvider = rgbPhaseProvider,
                                isExternalOverlay = isExternalOverlay,
                                reducedMotion = reducedMotion,
                                onInteract = { interactionTick++ },
                                onCollapse = { stage = IslandStage.Compact },
                                onOpenPlayer = {
                                    stage = IslandStage.Compact
                                    onOpenPlayer()
                                },
                                onOpenVideoDetails = onOpenVideoDetails?.let { handler ->
                                    { yt ->
                                        stage = IslandStage.Compact
                                        handler(yt)
                                    }
                                },
                                onAllowOverlay = onAllowOverlay,
                                onMinimize = onMinimize?.let { minimize ->
                                    {
                                        stage = IslandStage.Compact
                                        minimize()
                                    }
                                },
                            )
                        }
                    } else if (stage == IslandStage.Pulse) {
                        Box(
                            Modifier
                                .requiredWidth(metrics.pulseWidth)
                                .fillMaxSize(),
                        ) {
                            PulseIslandContent(
                                player = coordinator.player,
                                item = currentItem,
                                status = status,
                                playing = playing,
                                buffering = buffering,
                                accent = accent,
                                rgbEnabled = rgbEnabled,
                                rgbPhaseProvider = rgbPhaseProvider,
                                reducedMotion = reducedMotion,
                            )
                        }
                    } else {
                        CompactIslandContent(
                            player = coordinator.player,
                            item = currentItem,
                            playing = playing,
                            buffering = buffering,
                            accent = accent,
                            rgbEnabled = rgbEnabled,
                            rgbPhaseProvider = rgbPhaseProvider,
                            punchHoleMode = anchor.isCenteredPunchHole,
                            artSize = metrics.compactArtSize,
                            holeBridgeWidth = metrics.holeBridgeWidth,
                            reducedMotion = reducedMotion,
                        )
                    }
                }
            }

            if (metrics.showGrabber && stage == IslandStage.Compact) {
                val grabY = if (isExternalOverlay) {
                    (metrics.grabberTop - metrics.compactTop - 6.dp).coerceAtLeast(0.dp)
                } else {
                    (metrics.grabberTop - 6.dp).coerceAtLeast(0.dp)
                }
                val grabX = if (isExternalOverlay) 0.dp else metrics.compactOffsetX
                IslandGrabBar(
                    offsetX = grabX,
                    offsetY = grabY,
                    playing = playing,
                    accent = accent,
                    rgbEnabled = rgbEnabled,
                    rgbPhaseProvider = rgbPhaseProvider,
                    onOpen = {
                        interactionTick++
                        stage = IslandStage.Expanded
                    },
                )
            }
        }
    }
}

@Composable
private fun IslandGrabBar(
    offsetX: Dp,
    offsetY: Dp,
    playing: Boolean,
    accent: Color,
    rgbEnabled: Boolean,
    rgbPhaseProvider: () -> Float,
    onOpen: () -> Unit,
) {
    val density = LocalDensity.current
    val currentOnOpen by rememberUpdatedState(onOpen)
    val grabInteraction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .offset {
                IntOffset(
                    x = with(density) { offsetX.roundToPx() },
                    y = with(density) { offsetY.roundToPx().coerceAtLeast(0) },
                )
            }
            .size(width = 84.dp, height = 28.dp)
            .clickable(
                interactionSource = grabInteraction,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(Res.string.a11y_now_playing),
            ) { currentOnOpen() }
            .pointerInput(Unit) {
                var dragDown = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragDown = 0f },
                    onDragEnd = { dragDown = 0f },
                    onDragCancel = { dragDown = 0f },
                ) { _, dragAmount ->
                    dragDown += dragAmount
                    if (dragDown > 14f) {
                        dragDown = 0f
                        currentOnOpen()
                    }
                }
            }
            .padding(top = 6.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            Modifier
                .size(width = 38.dp, height = 4.5.dp)
                .graphicsLayer {
                    this.shape = CircleShape
                    this.clip = true
                    this.shadowElevation = with(density) { 4.dp.toPx() }
                }
                .drawGrabberBar(
                    playing = playing,
                    accent = accent,
                    rgbEnabled = rgbEnabled,
                    rgbPhaseProvider = rgbPhaseProvider,
                ),
        )
    }
}

private fun Modifier.drawGrabberBar(
    playing: Boolean,
    accent: Color,
    rgbEnabled: Boolean,
    rgbPhaseProvider: () -> Float,
): Modifier = drawWithContent {
    val cr = size.height / 2f
    val radius = CornerRadius(cr, cr)
    drawRoundRect(
        color = Color(0xCC0A0A10),
        cornerRadius = radius,
    )
    if (rgbEnabled) {
        val phase = rgbPhaseProvider()
        val colors = listOf(
            Color.hsv(phase % 360f, 0.90f, 1f).copy(alpha = 0.88f),
            Color.hsv((phase + 90f) % 360f, 0.90f, 1f).copy(alpha = 0.88f),
            Color.hsv((phase + 180f) % 360f, 0.90f, 1f).copy(alpha = 0.88f),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(colors),
            cornerRadius = radius,
        )
    } else {
        drawRoundRect(
            color = if (playing) accent.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.56f),
            cornerRadius = radius,
        )
    }
    val strokePx = 0.75.dp.toPx()
    val inset = strokePx / 2f
    drawRoundRect(
        color = Color.White.copy(alpha = 0.24f),
        topLeft = Offset(inset, inset),
        size = Size((size.width - strokePx).coerceAtLeast(1f), (size.height - strokePx).coerceAtLeast(1f)),
        cornerRadius = CornerRadius((cr - inset).coerceAtLeast(1f), (cr - inset).coerceAtLeast(1f)),
        style = Stroke(width = strokePx),
    )
    drawContent()
}

private fun Modifier.drawDynamicIslandRimAndGlow(
    rgbEnabled: Boolean,
    rgbPhaseProvider: () -> Float,
    cornerRadius: Dp,
    expandedReveal: Float,
    fallbackBorder: Color,
    strokeWidth: Dp,
): Modifier = drawWithContent {
    val cr = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
    val radius = CornerRadius(cr, cr)
    if (rgbEnabled && expandedReveal > 0.02f) {
        val phase = rgbPhaseProvider()
        val c0 = Color.hsv(phase % 360f, 0.88f, 1f).copy(alpha = 0.20f * expandedReveal)
        val c1 = Color.hsv((phase + 140f) % 360f, 0.88f, 1f).copy(alpha = 0.14f * expandedReveal)
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(c0, c1, Color.Transparent),
                center = Offset(size.width * 0.24f, size.height * 0.22f),
                radius = size.maxDimension * 0.85f,
            ),
            cornerRadius = radius,
        )
    }
    drawContent()
    val strokePx = strokeWidth.toPx()
    val inset = strokePx / 2f
    if (rgbEnabled) {
        val phase = rgbPhaseProvider()
        val angle = (phase * (PI / 180.0)).toFloat()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val reach = size.maxDimension * 0.58f
        val dx = cos(angle) * reach
        val dy = sin(angle) * reach
        val colors = listOf(
            Color.hsv(phase % 360f, 0.92f, 1f),
            Color.hsv((phase + 72f) % 360f, 0.92f, 1f),
            Color.hsv((phase + 144f) % 360f, 0.92f, 1f),
            Color.hsv((phase + 216f) % 360f, 0.92f, 1f),
            Color.hsv((phase + 288f) % 360f, 0.92f, 1f),
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = colors,
                start = Offset(cx - dx, cy - dy),
                end = Offset(cx + dx, cy + dy),
            ),
            topLeft = Offset(inset, inset),
            size = Size((size.width - strokePx).coerceAtLeast(1f), (size.height - strokePx).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((cr - inset).coerceAtLeast(1f), (cr - inset).coerceAtLeast(1f)),
            style = Stroke(width = strokePx),
        )
    } else {
        drawRoundRect(
            color = fallbackBorder,
            topLeft = Offset(inset, inset),
            size = Size((size.width - strokePx).coerceAtLeast(1f), (size.height - strokePx).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((cr - inset).coerceAtLeast(1f), (cr - inset).coerceAtLeast(1f)),
            style = Stroke(width = strokePx),
        )
    }
}

@Composable
private fun CompactIslandContent(
    player: Player,
    item: PlayableItem,
    playing: Boolean,
    buffering: Boolean,
    accent: Color,
    rgbEnabled: Boolean,
    rgbPhaseProvider: () -> Float,
    punchHoleMode: Boolean,
    artSize: Dp,
    holeBridgeWidth: Dp,
    reducedMotion: Boolean,
) {
    if (punchHoleMode) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier
                    .size(artSize)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1A22)),
                contentAlignment = Alignment.Center,
            ) {
                ArtImage(item.displayThumbnailUrl, shape = null, size = DpSize(artSize, artSize)) {
                    Icon(Icons.Outlined.MusicNote, null, Modifier.size(10.dp), tint = IslandInkMuted)
                }
                if (buffering) {
                    CircularProgressIndicator(
                        Modifier.size(artSize),
                        color = accent,
                        strokeWidth = 1.5.dp,
                    )
                }
            }
            Spacer(Modifier.width(holeBridgeWidth))
            IslandWaveformBars(
                player = player,
                playing = playing,
                accent = accent,
                rgbEnabled = rgbEnabled,
                rgbPhaseProvider = rgbPhaseProvider,
                reducedMotion = reducedMotion,
                modifier = Modifier.size(width = artSize, height = 11.dp),
            )
        }
    } else {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1A22)),
                contentAlignment = Alignment.Center,
            ) {
                ArtImage(item.displayThumbnailUrl, shape = null, size = DpSize(18.dp, 18.dp)) {
                    Icon(Icons.Outlined.MusicNote, null, Modifier.size(11.dp), tint = IslandInkMuted)
                }
                if (buffering) {
                    CircularProgressIndicator(
                        Modifier.size(18.dp),
                        color = accent,
                        strokeWidth = 1.5.dp,
                    )
                }
            }
            Spacer(Modifier.width(7.dp))
            Text(
                item.displayTitle,
                color = IslandInkStrong,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(7.dp))
            IslandWaveformBars(
                player = player,
                playing = playing,
                accent = accent,
                rgbEnabled = rgbEnabled,
                rgbPhaseProvider = rgbPhaseProvider,
                reducedMotion = reducedMotion,
                modifier = Modifier.size(width = 16.dp, height = 12.dp),
            )
        }
    }
}

@Composable
private fun PulseIslandContent(
    player: Player,
    item: PlayableItem,
    status: PlaybackStatus,
    playing: Boolean,
    buffering: Boolean,
    accent: Color,
    rgbEnabled: Boolean,
    rgbPhaseProvider: () -> Float,
    reducedMotion: Boolean,
) {
    Row(
        Modifier.fillMaxSize().padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1A1A22)),
            contentAlignment = Alignment.Center,
        ) {
            ArtImage(item.displayThumbnailUrl, shape = null, size = DpSize(28.dp, 28.dp)) {
                Icon(Icons.Outlined.MusicNote, null, Modifier.size(14.dp), tint = IslandInkMuted)
            }
            if (buffering) {
                CircularProgressIndicator(
                    Modifier.size(28.dp),
                    color = accent,
                    strokeWidth = 1.75.dp,
                )
            }
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.displayTitle,
                color = IslandInkStrong,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            artistText(item, status)?.let { artist ->
                Text(
                    artist,
                    color = IslandInkMuted,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(9.dp))
        IslandWaveformBars(
            player = player,
            playing = playing,
            accent = accent,
            rgbEnabled = rgbEnabled,
            rgbPhaseProvider = rgbPhaseProvider,
            reducedMotion = reducedMotion,
            modifier = Modifier.size(width = 22.dp, height = 15.dp),
        )
    }
}

/** Clean, concise Expanded Dynamic Island card with essential track info and playback controls. */
@Composable
private fun DetailedExpandedIslandContent(
    graph: AppGraph,
    coordinator: PlaybackCoordinator,
    item: PlayableItem,
    queue: QueueState,
    status: PlaybackStatus,
    accent: Color,
    rgbEnabled: Boolean,
    rgbPhaseProvider: () -> Float,
    isExternalOverlay: Boolean,
    reducedMotion: Boolean,
    onInteract: () -> Unit,
    onCollapse: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenVideoDetails: ((PlayableItem.YtMedia) -> Unit)?,
    onAllowOverlay: (() -> Unit)?,
    onMinimize: (() -> Unit)?,
) {
    val player = coordinator.player
    val scope = rememberCoroutineScope()
    val progress by player.progress.collectAsStateWithLifecycle()
    val config by player.config.collectAsStateWithLifecycle()
    val quality by player.videoQuality.collectAsStateWithLifecycle()
    val sleepMs by player.sleepTimerMs.collectAsStateWithLifecycle()
    val sleepAfterCurrent by player.sleepAfterCurrent.collectAsStateWithLifecycle()
    val skipSegments by player.skipSegments.collectAsStateWithLifecycle()

    var scrubMs by remember { mutableStateOf<Long?>(null) }
    val displayPos = scrubMs ?: progress.positionMs
    val duration = progress.durationMs
    val playing = status.showsPause()
    val buffering = status.isIslandBuffering()
    val streamed = item !is PlayableItem.LocalMedia

    val ytItem = item as? PlayableItem.YtMedia
    val upNext = queue.items.getOrNull(queue.currentIndex + 1)

    val artPop = remember { Animatable(1f) }
    LaunchedEffect(item.videoId ?: item.displayTitle) {
        if (!reducedMotion) {
            artPop.snapTo(1.06f)
            artPop.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 420f))
        }
    }

    val qualityBadge = when {
        config.audioOnly -> stringResource(Res.string.audio_only)
        quality.actualQuality == VideoQualityState.AUTO -> stringResource(Res.string.video_quality_auto)
        quality.actualQuality == VideoQualityState.AUDIO_ONLY -> stringResource(Res.string.audio_only)
        quality.actualQuality.isNotBlank() -> quality.options.firstOrNull { it.quality == quality.actualQuality }?.label
            ?: quality.actualQuality
        else -> null
    }
    val sourceLabel = when {
        ytItem != null && ytItem.live -> stringResource(Res.string.island_source_live)
        ytItem != null -> stringResource(Res.string.island_source_stream)
        else -> stringResource(Res.string.island_source_local)
    }
    val trackPosLabel = if (queue.currentIndex >= 0) {
        val total = if (queue.more?.hasMore == true) "${queue.items.size}+" else "${queue.items.size}"
        stringResource(Res.string.island_queue_position, queue.currentIndex + 1, total)
    } else {
        null
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header: Artwork + Song Title + Artist + Wave + Full Player + Collapse
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .size(50.dp)
                    .graphicsLayer {
                        scaleX = artPop.value
                        scaleY = artPop.value
                    }
                    .border(0.75.dp, accent.copy(alpha = 0.45f), DesignShapes.Md)
                    .clickable(onClick = onOpenPlayer),
                contentAlignment = Alignment.Center,
            ) {
                ArtImage(item.displayThumbnailUrl, shape = DesignShapes.Md, size = DpSize(50.dp, 50.dp)) {
                    ThumbPlaceholder(Icons.Outlined.MusicNote, 20.dp)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    item.displayTitle,
                    style = DesignType.CardTitle.copy(fontSize = 14.sp, lineHeight = 18.sp, color = IslandInkStrong),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                artistText(item, status)?.let { sub ->
                    Text(
                        sub,
                        style = DesignType.Subtitle.copy(fontSize = 12.sp, color = IslandInkMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            IslandWaveformBars(
                player = player,
                playing = playing,
                accent = accent,
                rgbEnabled = rgbEnabled,
                rgbPhaseProvider = rgbPhaseProvider,
                reducedMotion = reducedMotion,
                modifier = Modifier.size(width = 20.dp, height = 16.dp),
            )
            IconButton(
                onClick = onOpenPlayer,
                modifier = Modifier
                    .size(30.dp)
                    .pressScale()
                    .a11yActionLabel(stringResource(Res.string.a11y_now_playing)),
            ) {
                Icon(Icons.Default.OpenInFull, null, Modifier.size(16.dp), tint = IslandInkStrong)
            }
            IconButton(
                onClick = onCollapse,
                modifier = Modifier.size(30.dp).pressScale(),
            ) {
                Icon(Icons.Default.KeyboardArrowUp, null, Modifier.size(18.dp), tint = IslandInkMuted)
            }
        }

        // Concise 1-line summary (source · quality · track position · sleep / up next)
        val summaryText = buildList {
            add(sourceLabel)
            qualityBadge?.let(::add)
            trackPosLabel?.let(::add)
            val currentSleepMs = sleepMs
            if (currentSleepMs != null) {
                add("Sleep ${formatMillis(currentSleepMs)}")
            } else if (sleepAfterCurrent) {
                add("Sleep: track end")
            } else if (upNext != null) {
                add("${stringResource(Res.string.island_up_next)}: ${upNext.displayTitle}")
            }
        }.joinToString(" · ")
        Text(
            summaryText,
            color = IslandInkMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Compact Action Chips
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IslandInfoChip(
                text = formatSpeedLabel(config.speed),
                selected = config.speed != 1f,
                accent = accent,
                onClick = {
                    onInteract()
                    player.speed = nextSpeedInCycle(config.speed)
                },
            )
            IslandInfoChip(
                text = if (rgbEnabled) "RGB On" else "RGB Off",
                selected = rgbEnabled,
                accent = accent,
                leadingIcon = Icons.Outlined.Palette,
                onClick = {
                    onInteract()
                    scope.launch { graph.settings.put(AppSettings.dynamicIslandRgb, !rgbEnabled) }
                },
            )
            if (ytItem != null && onOpenVideoDetails != null) {
                IslandInfoChip(
                    text = stringResource(Res.string.island_open_details),
                    selected = false,
                    accent = accent,
                    leadingIcon = Icons.Outlined.Info,
                    onClick = { onOpenVideoDetails(ytItem) },
                )
            }
            if (!isExternalOverlay && onAllowOverlay != null) {
                IslandInfoChip(
                    text = stringResource(Res.string.island_allow_overlay),
                    selected = false,
                    accent = accent,
                    leadingIcon = Icons.Outlined.Layers,
                    onClick = onAllowOverlay,
                )
            }
            if (isExternalOverlay && onMinimize != null) {
                IslandInfoChip(
                    text = stringResource(Res.string.island_hide_overlay),
                    selected = false,
                    accent = accent,
                    leadingIcon = Icons.Outlined.VisibilityOff,
                    onClick = onMinimize,
                )
            }
        }

        // Seekbar + Transport
        MediaLtr {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    formatMillis(displayPos),
                    style = DesignType.Micro.copy(fontSize = 10.5.sp, color = IslandInkMuted),
                )
                SlimSeekBar(
                    fraction = if (duration > 0) displayPos.toFloat() / duration else 0f,
                    bufferedFraction = if (streamed && duration > 0) progress.bufferedPositionMs.toFloat() / duration else 0f,
                    bufferedColor = Color.White.copy(alpha = 0.36f),
                    enabled = progress.seekable && duration > 0,
                    onSeek = { f ->
                        onInteract()
                        player.seekTo((f * duration).toLong())
                    },
                    onScrub = { f ->
                        onInteract()
                        scrubMs = if (f == null || duration <= 0) null else (f * duration).toLong()
                    },
                    trackColor = Color.White.copy(alpha = 0.18f),
                    thumbSize = 10.dp,
                    trackHeight = 3.5.dp,
                    skipFractions = skipSegmentFractions(skipSegments, duration),
                    modifier = Modifier.weight(1f),
                    a11y = seekBarA11y(progress),
                )
                Text(
                    if (duration > 0) formatMillis(duration) else "--:--",
                    style = DesignType.Micro.copy(fontSize = 10.5.sp, color = IslandInkMuted),
                )
            }
        }

        MediaLtr {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        onInteract()
                        player.setShuffle(!queue.shuffle)
                    },
                    modifier = Modifier.size(34.dp).pressScale().a11yActionLabel(stringResource(Res.string.cd_shuffle)),
                ) {
                    Icon(
                        Icons.Default.Shuffle,
                        null,
                        Modifier.size(18.dp),
                        tint = if (queue.shuffle) accent else IslandInkMuted,
                    )
                }
                IconButton(
                    onClick = {
                        onInteract()
                        player.skipPrev()
                    },
                    modifier = Modifier.size(38.dp).pressScale().a11yActionLabel(stringResource(Res.string.cd_previous)),
                ) {
                    Icon(Icons.Default.SkipPrevious, null, Modifier.size(24.dp), tint = IslandInkStrong)
                }
                Box(
                    Modifier
                        .pressScale(pressedScale = 0.90f)
                        .size(42.dp)
                        .background(accent, CircleShape)
                        .clickable(role = Role.Button) {
                            onInteract()
                            player.togglePlay()
                        }
                        .a11yActionLabel(stringResource(if (playing) Res.string.cd_pause else Res.string.cd_play)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        null,
                        Modifier.size(23.dp),
                        tint = Color.White,
                    )
                    if (buffering) {
                        CircularProgressIndicator(
                            Modifier.size(42.dp),
                            color = Color.White.copy(alpha = 0.7f),
                            strokeWidth = 2.dp,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        onInteract()
                        player.skipNext()
                    },
                    modifier = Modifier.size(38.dp).pressScale().a11yActionLabel(stringResource(Res.string.cd_next)),
                ) {
                    Icon(Icons.Default.SkipNext, null, Modifier.size(24.dp), tint = IslandInkStrong)
                }
                val nextLoop = when (queue.loopMode) {
                    LoopMode.None -> LoopMode.All
                    LoopMode.All -> LoopMode.One
                    LoopMode.One -> LoopMode.None
                }
                val loopLabel = stringResource(
                    when (queue.loopMode) {
                        LoopMode.None -> Res.string.cd_repeat_off
                        LoopMode.All -> Res.string.cd_repeat_all
                        LoopMode.One -> Res.string.cd_repeat_one
                    },
                )
                IconButton(
                    onClick = {
                        onInteract()
                        player.setLoopMode(nextLoop)
                    },
                    modifier = Modifier.size(34.dp).pressScale().a11yActionLabel(loopLabel),
                ) {
                    Icon(
                        if (queue.loopMode == LoopMode.One) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        null,
                        Modifier.size(18.dp),
                        tint = if (queue.loopMode != LoopMode.None) accent else IslandInkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun IslandInfoChip(
    text: String,
    selected: Boolean,
    accent: Color,
    leadingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val bg = if (selected) accent.copy(alpha = 0.22f) else IslandPanel
    val stroke = if (selected) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)
    val ink = if (selected) IslandInkStrong else IslandInkMuted
    Row(
        Modifier
            .background(bg, CircleShape)
            .border(0.65.dp, stroke, CircleShape)
            .let { mod -> if (onClick != null) mod.pressScale().clickable(onClick = onClick) else mod }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, null, Modifier.size(12.dp), tint = if (selected) accent else ink)
        }
        Text(
            text,
            color = ink,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun IslandWaveformBars(
    player: Player,
    playing: Boolean,
    accent: Color,
    rgbEnabled: Boolean,
    rgbPhaseProvider: () -> Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    // Smoothed 4-band audio energy sampled safely on main (never races native tearDown) + fluid wave motion.
    val bandsState = remember { mutableStateOf(FloatArray(4)) }
    LaunchedEffect(player, playing, reducedMotion) {
        if (!playing || reducedMotion) {
            bandsState.value = FloatArray(4)
            return@LaunchedEffect
        }
        val raw = FloatArray(8)
        val smoothed = FloatArray(4)
        while (true) {
            val count = runCatching { player.pcmLevels(raw) }.getOrDefault(0)
            if (count > 0) {
                for (band in 0 until 4) {
                    val start = (band * count) / 4
                    val end = (((band + 1) * count) / 4).coerceAtLeast(start + 1).coerceAtMost(count)
                    var peak = 0f
                    for (j in start until end) {
                        val v = raw[j].coerceIn(0f, 1f)
                        if (v > peak) peak = v
                    }
                    val boosted = (peak * 2.2f).coerceIn(0f, 1f)
                    smoothed[band] = smoothed[band] * 0.45f + boosted * 0.55f
                }
                bandsState.value = smoothed.copyOf()
            } else {
                var anyLeft = false
                for (band in 0 until 4) {
                    smoothed[band] *= 0.72f
                    if (smoothed[band] > 0.01f) anyLeft = true
                }
                bandsState.value = if (anyLeft) smoothed.copyOf() else FloatArray(4)
            }
            delay(40L)
        }
    }

    val activeWeight by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = tween(220),
        label = "waveWeight",
    )
    val phase = if (playing && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "islandWave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(920, easing = LinearEasing), RepeatMode.Restart),
            label = "wavePhase",
        ).value
    } else {
        0.9f
    }

    Canvas(modifier) {
        val bands = bandsState.value
        val rgbBase = if (rgbEnabled) rgbPhaseProvider() else 0f
        val barCount = 4
        val gap = size.width * 0.14f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        val minHeight = barWidth.coerceAtLeast(2.5f)
        val freqs = floatArrayOf(1f, 2f, 1f, 2f)
        val shifts = floatArrayOf(0.0f, 1.4f, 2.7f, 4.1f)
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

        val avgEnergy = (bands[0] + bands[1] + bands[2] + bands[3]) * 0.25f
        for (i in 0 until barCount) {
            val wave = (sin(phase * freqs[i] + shifts[i]) + 1f) * 0.5f
            val baseWaveFrac = 0.24f + 0.76f * wave
            val bandEnergy = bands[i]
            val targetFrac = if (avgEnergy > 0.015f) {
                (bandEnergy * 0.58f + baseWaveFrac * (0.42f + 0.25f * avgEnergy)).coerceIn(0.22f, 1f)
            } else {
                baseWaveFrac
            }
            val h = minHeight + (size.height - minHeight) * targetFrac * activeWeight
            val top = (size.height - h) / 2f
            val left = i * (barWidth + gap)
            val tint = if (rgbEnabled) {
                Color.hsv((rgbBase + i * 54f) % 360f, 0.90f, 1f)
            } else if (i % 2 == 0) {
                accent
            } else {
                accent.copy(alpha = 0.85f)
            }
            drawRoundRect(
                color = tint,
                topLeft = Offset(left, top),
                size = Size(barWidth, h),
                cornerRadius = radius,
            )
        }
    }
}

private fun islandSpringDp(
    reducedMotion: Boolean,
    from: IslandStage,
    to: IslandStage,
): FiniteAnimationSpec<Dp> = when {
    reducedMotion -> tween(1)
    to.isOpen || to == IslandStage.Pulse -> spring(dampingRatio = 0.80f, stiffness = 400f)
    from.isOpen -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)
    else -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 430f)
}

private fun formatSpeedLabel(speed: Float): String {
    val tenths = (speed * 100f).roundToInt()
    val whole = tenths / 100
    val frac = (tenths % 100) / 10
    val hundredths = tenths % 10
    return when {
        hundredths != 0 -> "$whole.${(tenths % 100).toString().padStart(2, '0')}×"
        frac != 0 -> "$whole.$frac×"
        else -> "$whole×"
    }
}

private fun nextSpeedInCycle(current: Float): Float {
    val idx = SpeedCycle.indexOfFirst { it > current + 0.05f }
    return if (idx >= 0) SpeedCycle[idx] else SpeedCycle.first()
}

private fun PlaybackStatus.isIslandBuffering(): Boolean = when (val s = state) {
    is PlaybackState.Prepared -> s.buffering
    is PlaybackState.Uninitialized -> s.isInitializing
    PlaybackState.Idle -> playWhenReady
    is PlaybackState.Error -> false
}
