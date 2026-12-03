package io.ymusic.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Atmospheric background colors sampled from album artwork and clamped for readable contrast. */
@Immutable
internal data class ArtworkAtmosphere(
    val primary: Color,
    val secondary: Color,
)

/**
 * Extracts a harmonious atmospheric palette from [artUrl] (using the cached bitmap from
 * [LocalImageLoader] when available) and smoothly animates transitions on track changes.
 */
@Composable
internal fun rememberArtworkAtmosphere(
    artUrl: String?,
    fallbackAccent: Color = DesignColors.Accent,
    isDark: Boolean = DesignColors.isDark,
    amoled: Boolean = DesignColors.Surface == Color.Black,
): ArtworkAtmosphere {
    val loader = LocalImageLoader.current
    val surface = DesignColors.Surface
    val defaultColors = defaultAtmosphere(surface, fallbackAccent, isDark, amoled)

    val extracted by produceState(initialValue = null as ArtworkAtmosphere?, artUrl, loader, isDark, amoled, surface) {
        value = if (artUrl == null || loader == null) {
            null
        } else {
            val bitmap = loader.loadOrNull(artImageRequest(artUrl, ART_SAMPLE_SIZE, ART_SAMPLE_SIZE))
            if (bitmap == null) {
                null
            } else {
                withContext(Dispatchers.Default) {
                    sampleArtworkAtmosphere(bitmap, surface, fallbackAccent, isDark, amoled)
                }
            }
        }
    }

    val target = extracted ?: defaultColors
    val spec = DesignMotion.colorSpec(durationMs = 600)
    val primary by animateColorAsState(targetValue = target.primary, animationSpec = spec, label = "artPrimary")
    val secondary by animateColorAsState(targetValue = target.secondary, animationSpec = spec, label = "artSecondary")
    return ArtworkAtmosphere(primary, secondary)
}

private fun defaultAtmosphere(surface: Color, accent: Color, isDark: Boolean, amoled: Boolean): ArtworkAtmosphere =
    if (isDark) {
        val tintWeight = if (amoled) 0.18f else 0.24f
        ArtworkAtmosphere(
            primary = lerp(surface, accent, tintWeight),
            secondary = lerp(surface, accent, tintWeight * 0.45f),
        )
    } else {
        ArtworkAtmosphere(
            primary = lerp(surface, accent, 0.14f),
            secondary = lerp(surface, accent, 0.06f),
        )
    }

private fun sampleArtworkAtmosphere(
    bitmap: ImageBitmap,
    surface: Color,
    fallbackAccent: Color,
    isDark: Boolean,
    amoled: Boolean,
): ArtworkAtmosphere? {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 4 || h < 4) return null

    // Sample a 12x12 inner grid (10% margin to skip letterbox/border artifacts) using a 1px buffer.
    val pixel = IntArray(1)
    var bestColor = Color.Unspecified
    var bestScore = -1f
    var secondColor = Color.Unspecified
    var secondScore = -1f
    var rSum = 0f
    var gSum = 0f
    var bSum = 0f
    var avgCount = 0

    for (gy in 0 until GRID_STEPS) {
        val y = ((h * (0.12f + 0.76f * gy / (GRID_STEPS - 1))).toInt()).coerceIn(0, h - 1)
        for (gx in 0 until GRID_STEPS) {
            val x = ((w * (0.12f + 0.76f * gx / (GRID_STEPS - 1))).toInt()).coerceIn(0, w - 1)
            runCatching { bitmap.readPixels(pixel, startX = x, startY = y, width = 1, height = 1, stride = 1) }
                .onFailure { return null }
            val argb = pixel[0]
            val a = (argb ushr 24) and 0xFF
            if (a < 180) continue
            val r = ((argb ushr 16) and 0xFF) / 255f
            val g = ((argb ushr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            rSum += r
            gSum += g
            bSum += b
            avgCount++

            val (hue, sat, light) = rgbToHsl(r, g, b)
            if (light < 0.07f || light > 0.92f) continue
            val lumaWeight = 1f - abs(light - 0.48f) * 1.4f
            val score = sat * 0.72f + lumaWeight.coerceAtLeast(0f) * 0.28f
            val candidate = hslToColor(hue, sat, light)
            if (score > bestScore) {
                if (bestColor != Color.Unspecified && hueDistance(bestColor, candidate) > 26f) {
                    secondScore = bestScore
                    secondColor = bestColor
                }
                bestScore = score
                bestColor = candidate
            } else if (score > secondScore && bestColor != Color.Unspecified && hueDistance(bestColor, candidate) > 26f) {
                secondScore = score
                secondColor = candidate
            }
        }
    }

    if (avgCount == 0) return null
    val fallbackTone = if (bestColor == Color.Unspecified) {
        Color(rSum / avgCount, gSum / avgCount, bSum / avgCount)
    } else {
        bestColor
    }
    val secondarySource = if (secondColor == Color.Unspecified) {
        lerp(fallbackTone, fallbackAccent, 0.35f)
    } else {
        secondColor
    }

    return ArtworkAtmosphere(
        primary = toneForBackdrop(fallbackTone, surface, isDark, amoled, strength = 1f),
        secondary = toneForBackdrop(secondarySource, surface, isDark, amoled, strength = 0.58f),
    )
}

private fun toneForBackdrop(raw: Color, surface: Color, isDark: Boolean, amoled: Boolean, strength: Float): Color {
    val (h, s, _) = rgbToHsl(raw.red, raw.green, raw.blue)
    val clampedSat = s.coerceIn(0.18f, if (isDark) 0.58f else 0.36f)
    val targetLight = when {
        amoled -> 0.11f * strength + 0.03f
        isDark -> 0.16f * strength + 0.07f
        else -> 0.93f - 0.07f * strength
    }
    val toned = hslToColor(h, clampedSat, targetLight)
    return lerp(surface, toned, (0.85f * strength).coerceIn(0.25f, 0.88f))
}

private fun hueDistance(a: Color, b: Color): Float {
    val ha = rgbToHsl(a.red, a.green, a.blue)[0]
    val hb = rgbToHsl(b.red, b.green, b.blue)[0]
    val d = abs(ha - hb)
    return min(d, 360f - d)
}

private fun rgbToHsl(r: Float, g: Float, b: Float): FloatArray {
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val l = (maxC + minC) / 2f
    val d = maxC - minC
    if (d < 1e-4f) return floatArrayOf(0f, 0f, l)
    val s = if (l > 0.5f) d / (2f - maxC - minC) else d / (maxC + minC)
    val h = when (maxC) {
        r -> ((g - b) / d + (if (g < b) 6f else 0f)) * 60f
        g -> ((b - r) / d + 2f) * 60f
        else -> ((r - g) / d + 4f) * 60f
    }
    return floatArrayOf(h.mod(360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

private fun hslToColor(h: Float, s: Float, l: Float): Color {
    if (s < 1e-4f) return Color(l, l, l)
    val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
    val p = 2f * l - q
    fun channel(t: Float): Float {
        val x = t.mod(1f)
        return when {
            x < 1f / 6f -> p + (q - p) * 6f * x
            x < 0.5f -> q
            x < 2f / 3f -> p + (q - p) * (2f / 3f - x) * 6f
            else -> p
        }.coerceIn(0f, 1f)
    }
    val hn = h / 360f
    return Color(channel(hn + 1f / 3f), channel(hn), channel(hn - 1f / 3f))
}

private const val ART_SAMPLE_SIZE = 64
private const val GRID_STEPS = 12
