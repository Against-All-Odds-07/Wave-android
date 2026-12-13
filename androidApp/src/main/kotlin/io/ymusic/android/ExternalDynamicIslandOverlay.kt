package io.ymusic.android

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.ymusic.settings.AppSettings
import io.ymusic.settings.flow
import io.ymusic.ui.AppGraph
import io.ymusic.ui.DisplayCutoutAnchor
import io.ymusic.ui.DynamicIslandExternalHost
import io.ymusic.ui.IslandLayoutMetrics
import io.ymusic.ui.LocalImageLoader
import io.ymusic.ui.YMusicTheme
import io.ymusic.ui.buildAndroidCutoutAnchor
import io.ymusic.ui.computeIslandLayoutMetrics
import io.ymusic.ui.designPaletteFor
import kmpcommon.log.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Hosts the shared [DynamicIslandExternalHost] composable inside a `TYPE_APPLICATION_OVERLAY`
 * window owned by [PlaybackService]. Uses `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` / `SHORT_EDGES`
 * so the compact pill sits concentrically around centered punch-hole cameras at rest while Pulse,
 * Expanded, and Details states drop cleanly below the system status bar.
 */
internal class ExternalDynamicIslandOverlay(
    private val service: Service,
    private val app: YMusicApplication,
    private val graph: AppGraph,
    private val scope: CoroutineScope,
    private val log: Logger?,
) {
    private val windowManager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val serviceDismissed = MutableStateFlow(false)
    private val minimizedTrackKey = MutableStateFlow<String?>(null)
    private val collapseSignal = mutableIntStateOf(0)

    private var rootView: OverlayTouchRoot? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var shrinkJob: Job? = null
    private var watchJob: Job? = null
    private var currentTrackKey: String? = null

    @Volatile
    private var isExpanded = false

    @Volatile
    private var expandedTopRelPx = 0

    @Volatile
    private var expandedBottomRelPx = 0

    fun start() {
        if (watchJob != null) return
        val visibilityInputs = combine(
            app.appInForeground,
            graph.pip.inPip,
            graph.settings.flow(AppSettings.dynamicIsland),
            graph.settings.flow(AppSettings.dynamicIslandOutsideApp),
        ) { inForeground, inPip, islandEnabled, outsideEnabled ->
            OverlayConfigState(inForeground, inPip, islandEnabled, outsideEnabled)
        }
        watchJob = scope.launch {
            combine(
                visibilityInputs,
                graph.player.queue,
                minimizedTrackKey,
                serviceDismissed,
            ) { cfg, queue, minimizedKey, dismissed ->
                if (cfg.inForeground) {
                    minimizedTrackKey.value = null
                }
                val item = queue.currentItem
                val key = item?.let { "${it.videoId ?: it.displayTitle}:${queue.currentIndex}" }
                currentTrackKey = key
                !cfg.inForeground &&
                    !cfg.inPip &&
                    cfg.islandEnabled &&
                    cfg.outsideEnabled &&
                    key != null &&
                    !dismissed &&
                    minimizedKey != key &&
                    Settings.canDrawOverlays(service)
            }.collectLatest { shouldShow ->
                if (shouldShow) attachIfNeeded() else detach()
            }
        }
    }

    fun setServiceDismissed(dismissed: Boolean) {
        serviceDismissed.value = dismissed
        if (dismissed) minimizedTrackKey.value = null
    }

    fun release() {
        watchJob?.cancel()
        watchJob = null
        detach()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachIfNeeded() {
        if (rootView != null) return
        if (!Settings.canDrawOverlays(service)) return

        val (anchor, screenWidthDp, screenHeightDp) = computeCutoutGeometry()
        val initialMetrics = computeIslandLayoutMetrics(anchor, screenWidthDp, screenHeightDp)
        expandedTopRelPx = dpToPx((initialMetrics.belowBarTop - initialMetrics.compactTop).coerceAtLeast(0.dp).value)
        expandedBottomRelPx = expandedTopRelPx + dpToPx(initialMetrics.expandedHeight.value)

        val owner = OverlayLifecycleOwner().also {
            it.performCreate()
            lifecycleOwner = it
        }
        val container = OverlayTouchRoot(service).apply {
            shouldCollapseOnTouch = { ev ->
                isExpanded && (
                    ev.action == MotionEvent.ACTION_OUTSIDE ||
                        (
                            ev.action == MotionEvent.ACTION_DOWN &&
                                (ev.y < expandedTopRelPx - dpToPx(4f) || ev.y > expandedBottomRelPx + dpToPx(6f))
                            )
                    )
            }
            onOutsideTap = { collapseSignal.intValue++ }
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
        }
        val composeView = ComposeView(service).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val themePref by graph.settings.flow(AppSettings.theme).collectAsStateWithLifecycle()
                val accentPref by graph.settings.flow(AppSettings.themeAccent).collectAsStateWithLifecycle()
                val darkSys = isSystemInDarkTheme()
                val palette = designPaletteFor(themePref, darkSys, accentPref)
                YMusicTheme(palette) {
                    CompositionLocalProvider(LocalImageLoader provides graph.imageLoader) {
                        DynamicIslandExternalHost(
                            graph = graph,
                            coordinator = graph.playback,
                            anchor = anchor,
                            screenWidth = screenWidthDp,
                            screenHeight = screenHeightDp,
                            collapseSignal = collapseSignal.intValue,
                            onOpenPlayer = ::openPlayerInApp,
                            onOpenVideoDetails = { yt -> openVideoDetailsInApp(yt.videoId) },
                            onMinimize = { minimizedTrackKey.value = currentTrackKey },
                            onStageChanged = ::handleStageChanged,
                        )
                    }
                }
            }
        }
        container.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val initialCompactW = dpToPx(maxOf(initialMetrics.compactWidth.value, 84f) + 12f)
        val initialCompactH = if (initialMetrics.showGrabber) {
            dpToPx((initialMetrics.grabberTop - initialMetrics.compactTop + 26.dp).coerceAtLeast(initialMetrics.compactHeight + 28.dp).value)
        } else {
            dpToPx(initialMetrics.compactHeight.value + 16f)
        }
        val lp = WindowManager.LayoutParams(
            initialCompactW,
            initialCompactH,
            windowType,
            BASE_WINDOW_FLAGS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dpToPx(initialMetrics.compactOffsetX.value)
            y = dpToPx(initialMetrics.compactTop.value)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                fitInsetsTypes = 0
                fitInsetsSides = 0
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val added = runCatching {
            windowManager.addView(container, lp)
            true
        }.onFailure { err ->
            log?.log(Logger.Level.WARN, "failed to add external Dynamic Island overlay", err)
            owner.performDestroy()
            lifecycleOwner = null
        }.getOrDefault(false)
        if (!added) return

        rootView = container
        layoutParams = lp
        owner.performStartResume()
    }

    private fun detach() {
        shrinkJob?.cancel()
        shrinkJob = null
        isExpanded = false
        val container = rootView ?: return
        rootView = null
        layoutParams = null
        val owner = lifecycleOwner
        lifecycleOwner = null
        owner?.performPauseStop()
        runCatching { windowManager.removeViewImmediate(container) }
        container.setViewTreeLifecycleOwner(null)
        container.setViewTreeViewModelStoreOwner(null)
        container.setViewTreeSavedStateRegistryOwner(null)
        owner?.performDestroy()
    }

    private fun handleStageChanged(stageIndex: Int, metrics: IslandLayoutMetrics) {
        val view = rootView ?: return
        val lp = layoutParams ?: return
        val expanded = stageIndex >= 2
        val isCompact = stageIndex == 0
        isExpanded = expanded
        expandedTopRelPx = dpToPx((metrics.belowBarTop - metrics.compactTop).coerceAtLeast(0.dp).value)
        expandedBottomRelPx = expandedTopRelPx + dpToPx(metrics.expandedHeight.value)

        val maxScreenWidth = service.resources.displayMetrics.widthPixels
        val dropOffset = (metrics.belowBarTop - metrics.compactTop).coerceAtLeast(0.dp)
        val targetX = if (isCompact) dpToPx(metrics.compactOffsetX.value) else 0
        val targetW: Int
        val targetH: Int
        when (stageIndex) {
            0 -> {
                targetW = dpToPx(maxOf(metrics.compactWidth.value, 84f) + 12f)
                targetH = if (metrics.showGrabber) {
                    dpToPx((metrics.grabberTop - metrics.compactTop + 26.dp).coerceAtLeast(metrics.compactHeight + 28.dp).value)
                } else {
                    dpToPx(metrics.compactHeight.value + 16f)
                }
            }
            1 -> {
                targetW = dpToPx(metrics.pulseWidth.value + 24f).coerceAtMost(maxScreenWidth)
                targetH = dpToPx((dropOffset + metrics.pulseHeight).value + 24f)
            }
            else -> {
                targetW = dpToPx(metrics.expandedWidth.value + 28f).coerceAtMost(maxScreenWidth)
                targetH = dpToPx((dropOffset + metrics.expandedHeight).value + 28f)
            }
        }
        val targetFlags = BASE_WINDOW_FLAGS or if (expanded) WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH else 0
        val growing = targetW > lp.width || targetH > lp.height || expanded

        if (growing) {
            shrinkJob?.cancel()
            shrinkJob = null
            if (lp.x != targetX || lp.width != targetW || lp.height != targetH || lp.flags != targetFlags) {
                lp.x = targetX
                lp.width = targetW
                lp.height = targetH
                lp.flags = targetFlags
                runCatching { windowManager.updateViewLayout(view, lp) }
            }
        } else {
            shrinkJob?.cancel()
            shrinkJob = scope.launch {
                delay(380L)
                val v = rootView ?: return@launch
                val currentLp = layoutParams ?: return@launch
                if (!isExpanded &&
                    (currentLp.x != targetX || currentLp.width != targetW || currentLp.height != targetH || currentLp.flags != targetFlags)
                ) {
                    currentLp.x = targetX
                    currentLp.width = targetW
                    currentLp.height = targetH
                    currentLp.flags = targetFlags
                    runCatching { windowManager.updateViewLayout(v, currentLp) }
                }
            }
        }
    }

    @SuppressLint("InternalInsetResource", "DiscouragedApi")
    private fun computeCutoutGeometry(): Triple<DisplayCutoutAnchor, Dp, Dp> {
        val res = service.resources
        val dm = res.displayMetrics
        val resId = res.getIdentifier("status_bar_height", "dimen", "android")
        val resStatusBarPx = if (resId > 0) res.getDimensionPixelSize(resId) else dpToPx(24f)
        var statusPx = resStatusBarPx
        var cutoutTopPx = 0
        var widthPx = dm.widthPixels
        var heightPx = dm.heightPixels
        var lastRect: android.graphics.Rect? = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            widthPx = metrics.bounds.width().takeIf { it > 0 } ?: widthPx
            heightPx = metrics.bounds.height().takeIf { it > 0 } ?: heightPx
            val insets = metrics.windowInsets
            statusPx = maxOf(
                statusPx,
                insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top,
            )
            val cutout = insets.displayCutout
            cutoutTopPx = cutout?.safeInsetTop ?: 0
            lastRect = cutout?.boundingRects?.firstOrNull { rect ->
                !rect.isEmpty &&
                    rect.top <= (statusPx + 16).coerceAtLeast(24) &&
                    rect.bottom <= (heightPx / 4).coerceAtLeast(1) &&
                    rect.width() < widthPx * 0.85f
            }
            cutoutTopPx = maxOf(cutoutTopPx, lastRect?.bottom ?: 0)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val cutoutResId = res.getIdentifier("display_cutout_height", "dimen", "android")
            if (cutoutResId > 0) {
                cutoutTopPx = res.getDimensionPixelSize(cutoutResId)
            }
        }

        val density = dm.density.coerceAtLeast(1f)
        val screenW = (widthPx / density).dp
        val screenH = (heightPx / density).dp
        val anchor = buildAndroidCutoutAnchor(
            statusBarHeight = (statusPx / density).dp,
            safeTopCutout = (cutoutTopPx / density).dp,
            cutoutLeft = lastRect?.let { (it.left / density).dp },
            cutoutTop = lastRect?.let { (it.top / density).dp },
            cutoutRight = lastRect?.let { (it.right / density).dp },
            cutoutBottom = lastRect?.let { (it.bottom / density).dp },
            screenWidth = screenW,
        )
        return Triple(anchor, screenW, screenH)
    }

    private fun openPlayerInApp() {
        val intent = Intent(service, MainActivity::class.java)
            .setAction(MainActivity.ACTION_OPEN_NOW_PLAYING)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        runCatching { service.startActivity(intent) }
    }

    private fun openVideoDetailsInApp(videoId: String) {
        val intent = Intent(service, MainActivity::class.java)
            .setAction(MainActivity.ACTION_OPEN_VIDEO_DETAILS)
            .putExtra(MainActivity.EXTRA_VIDEO_ID, videoId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        runCatching { service.startActivity(intent) }
    }

    private fun dpToPx(dp: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp,
        service.resources.displayMetrics,
    ).roundToInt()

    private class OverlayTouchRoot(context: Context) : FrameLayout(context) {
        var shouldCollapseOnTouch: ((MotionEvent) -> Boolean)? = null
        var onOutsideTap: (() -> Unit)? = null

        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            if (shouldCollapseOnTouch?.invoke(ev) == true) {
                onOutsideTap?.invoke()
            }
            return super.dispatchTouchEvent(ev)
        }
    }

    private class OverlayLifecycleOwner :
        LifecycleOwner,
        ViewModelStoreOwner,
        SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val store = ViewModelStore()
        private val savedStateController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val viewModelStore: ViewModelStore get() = store
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

        fun performCreate() {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }

        fun performStartResume() {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun performPauseStop() {
            if (registry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            }
            if (registry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
        }

        fun performDestroy() {
            performPauseStop()
            if (registry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
            store.clear()
        }
    }

    private data class OverlayConfigState(
        val inForeground: Boolean,
        val inPip: Boolean,
        val islandEnabled: Boolean,
        val outsideEnabled: Boolean,
    )

    private companion object {
        const val BASE_WINDOW_FLAGS =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
    }
}
