package io.ymusic.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.ymusic_logo_square
import org.jetbrains.compose.resources.painterResource

/**
 * Subtle tactile press-scale micro-interaction without consuming pointer events, so scrolling
 * lists and semantics remain unaffected. Respects [LocalReducedMotion].
 */
internal fun Modifier.pressScale(enabled: Boolean = true, pressedScale: Float = 0.972f): Modifier =
    if (!enabled) this
    else composed {
        val reduced = LocalReducedMotion.current
        if (reduced) return@composed this
        var pressed by remember { mutableStateOf(false) }
        val scale by animateFloatAsState(
            targetValue = if (pressed) pressedScale else 1f,
            animationSpec = DesignMotion.snappySpring(),
            label = "pressScale",
        )
        this
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    }

/** Unified shimmer brush for loading skeletons, collapsing to a steady fill under reduced motion. */
@Composable
internal fun rememberShimmerBrush(): Brush {
    val c = DesignColors
    if (LocalReducedMotion.current) {
        return Brush.linearGradient(listOf(c.PlaceholderDim, c.PlaceholderDim))
    }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerShift",
    )
    val base = c.PlaceholderDim
    val peak = if (c.isDark) c.Placeholder.copy(alpha = 0.9f) else c.SurfaceElevated.copy(alpha = 0.85f)
    return Brush.linearGradient(
        colors = listOf(base, peak, base),
        start = Offset(shift * 600f - 220f, 0f),
        end = Offset(shift * 600f + 220f, 180f),
    )
}

@Composable
internal fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = DesignShapes.Md,
    brush: Brush = rememberShimmerBrush(),
) {
    Box(modifier.clip(shape).background(brush))
}

/** Realistic skeleton feed shown during cold network loads instead of a bare spinner. */
@Composable
internal fun FeedLoadingSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier.fillMaxWidth().padding(horizontal = DesignSpacing.Space16, vertical = DesignSpacing.Space16),
        verticalArrangement = Arrangement.spacedBy(DesignSpacing.Space24),
    ) {
        ShimmerBox(Modifier.width(148.dp).height(20.dp), DesignShapes.Xs, brush)
        ShimmerBox(Modifier.fillMaxWidth().aspectRatio(16f / 9f), DesignShapes.Lg, brush)
        Column(verticalArrangement = Arrangement.spacedBy(DesignSpacing.Space16)) {
            repeat(4) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DesignSpacing.Space16),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ShimmerBox(Modifier.size(width = 112.dp, height = 64.dp), DesignShapes.Sm, brush)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShimmerBox(Modifier.fillMaxWidth(0.88f).height(14.dp), DesignShapes.Xs, brush)
                        ShimmerBox(Modifier.fillMaxWidth(0.54f).height(12.dp), DesignShapes.Xs, brush)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = DesignShapes.Lg,
    containerColor: Color = DesignColors.SurfaceElevated,
    borderColor: Color = DesignColors.OutlineSoft.copy(alpha = if (DesignColors.isDark) 0.45f else 0.55f),
    pressable: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val base = modifier
        .background(containerColor, shape)
        .border(BorderStroke(0.5.dp, borderColor), shape)
        .let {
            if (onClick != null) {
                it.clip(shape)
                    .then(if (pressable) Modifier.pressScale() else Modifier)
                    .clickable(onClick = onClick)
            } else {
                it
            }
        }
    Box(base, content = content)
}

/** Width-only responsive container: skips re-subcomposing children when only [maxHeight] changes. */
@Composable
internal fun WidthBox(
    modifier: Modifier = Modifier,
    content: @Composable (maxWidth: Dp) -> Unit,
) {
    val currentContent by rememberUpdatedState(content)
    SubcomposeLayout(modifier) { constraints ->
        val widthDp = constraints.maxWidth.toDp()
        val measurables = subcompose(Unit) {
            WidthScopeContent(widthDp, currentContent)
        }
        val placeables = measurables.map { it.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEach { it.placeRelative(0, 0) }
        }
    }
}

@Composable
private fun WidthScopeContent(maxWidth: Dp, content: @Composable (Dp) -> Unit) {
    content(maxWidth)
}

/** Reusable centered empty or error state with tonal emblem, hierarchy, and optional pill CTA. */
@Composable
internal fun StatePlaceholder(
    icon: ImageVector,
    title: String,
    message: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val c = DesignColors
    val badgeTint = if (isError) {
        if (c.isDark) DesignStatusColors.DangerDark else DesignStatusColors.DangerLight
    } else {
        c.Accent
    }
    Column(
        modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .padding(horizontal = DesignSpacing.Space32, vertical = DesignSpacing.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DesignSpacing.Space8),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(badgeTint.copy(alpha = 0.14f))
                .border(1.dp, badgeTint.copy(alpha = 0.24f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(28.dp), tint = badgeTint)
        }
        Spacer(Modifier.height(DesignSpacing.Space4))
        Text(
            title,
            style = DesignType.SectionTitle,
            color = c.InkStrong,
            textAlign = TextAlign.Center,
        )
        if (!message.isNullOrBlank()) {
            Text(
                message,
                style = DesignType.Body,
                color = c.InkSecondary,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(DesignSpacing.Space8))
            Button(
                onClick = onAction,
                shape = DesignShapes.Pill,
                colors = ButtonDefaults.buttonColors(containerColor = c.Accent, contentColor = c.OnAccent),
            ) {
                Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                Spacer(Modifier.width(DesignSpacing.Space8))
                Text(actionLabel, style = DesignType.PillLabel)
            }
        }
    }
}

/** Branded sonic pulse logo emblem with optional subtle ambient ring (used in drawer header and splash). */
@Composable
internal fun BrandMark(
    size: Dp = 44.dp,
    shape: Shape = DesignShapes.Md,
    glow: Boolean = false,
) {
    val accent = DesignColors.Accent
    Box(
        Modifier
            .size(size)
            .then(
                if (glow) {
                    Modifier.background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.34f), Color.Transparent),
                        ),
                        CircleShape,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(Res.drawable.ymusic_logo_square),
            contentDescription = null,
            modifier = Modifier.size(size).clip(shape),
        )
    }
}

/** Compact pill badge with optional icon and tabular numerals. */
@Composable
internal fun TonalBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = DesignShapes.Pill,
        color = containerColor,
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, Modifier.size(12.dp), tint = contentColor)
            }
            Text(text, style = DesignType.Micro, color = contentColor, maxLines = 1)
        }
    }
}

/** Helper to draw a subtle radial ambient accent wash on top of a screen container. */
internal fun ambientTopGlow(accent: Color, surface: Color, isDark: Boolean): Brush {
    val alpha = if (isDark) 0.14f else 0.08f
    return Brush.verticalGradient(
        0.0f to lerpColorSafe(surface, accent, alpha),
        0.45f to surface,
        1.0f to surface,
    )
}

private fun lerpColorSafe(start: Color, stop: Color, fraction: Float): Color =
    Color(
        red = start.red + (stop.red - start.red) * fraction,
        green = start.green + (stop.green - start.green) * fraction,
        blue = start.blue + (stop.blue - start.blue) * fraction,
        alpha = start.alpha + (stop.alpha - start.alpha) * fraction,
    )

internal fun Modifier.pillClick(onClick: () -> Unit): Modifier =
    this.clip(DesignShapes.Pill).clickable(role = Role.Button, onClick = onClick)
