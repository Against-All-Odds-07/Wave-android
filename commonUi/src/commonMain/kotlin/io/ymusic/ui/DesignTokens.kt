package io.ymusic.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Centralized corner radii for cards, media artwork, bars, sheets, and pills. */
object DesignShapes {
    val Xs = RoundedCornerShape(6.dp)
    val Sm = RoundedCornerShape(10.dp)
    val Md = RoundedCornerShape(14.dp)
    val Lg = RoundedCornerShape(18.dp)
    val Xl = RoundedCornerShape(24.dp)
    val SheetTop = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val Pill = RoundedCornerShape(percent = 50)
}

/** Semantic status tones aligned with the active light/dark polarity. */
object DesignStatusColors {
    val SuccessDark = Color(0xFF3DD68C)
    val SuccessLight = Color(0xFF0E9F6E)
    val WarningDark = Color(0xFFF5B742)
    val WarningLight = Color(0xFFB5720F)
    val DangerDark = Color(0xFFFF6B7B)
    val DangerLight = Color(0xFFE11D48)
    val LiveRed = Color(0xFFE53935)
}

/** Centralized typography roles shared across screens and wired into MaterialTheme. */
object DesignType {
    const val TabularFigures = "tnum"

    val Display = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    )

    val Headline = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    )

    val SectionTitle = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
    )

    val CardTitle = TextStyle(
        fontSize = 14.5.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    )

    val RowTitle = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 20.sp,
    )

    val Body = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
    )

    val Subtitle = TextStyle(
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 17.sp,
        letterSpacing = 0.1.sp,
    )

    val PillLabel = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    )

    val Micro = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 14.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = TabularFigures,
    )

    val Eyebrow = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp,
    )

    val MaterialTypography = Typography(
        displaySmall = Display,
        headlineSmall = Headline,
        titleLarge = Headline,
        titleMedium = SectionTitle,
        titleSmall = CardTitle,
        bodyLarge = RowTitle.copy(fontWeight = FontWeight.Medium),
        bodyMedium = Body,
        bodySmall = Subtitle,
        labelLarge = PillLabel,
        labelMedium = Micro,
        labelSmall = Micro,
    )
}

/** Provides whether the host OS prefers reduced motion. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Spring and tween helpers that automatically collapse to [snap] when reduced motion is enabled. */
object DesignMotion {
    val reduced: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalReducedMotion.current

    @Composable
    fun <T> snappySpring(): AnimationSpec<T> =
        if (reduced) snap()
        else spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)

    @Composable
    fun <T> gentleSpring(): AnimationSpec<T> =
        if (reduced) snap()
        else spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)

    @Composable
    fun <T> bouncySpring(): AnimationSpec<T> =
        if (reduced) snap()
        else spring(dampingRatio = 0.72f, stiffness = 420f)

    @Composable
    fun <T> fadeSpec(durationMs: Int = 220): AnimationSpec<T> =
        if (reduced) snap()
        else tween(durationMillis = durationMs, easing = FastOutSlowInEasing)

    @Composable
    fun colorSpec(durationMs: Int = 520): AnimationSpec<Color> =
        if (reduced) snap()
        else tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
}
