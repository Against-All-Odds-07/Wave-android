package io.ymusic.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.section_discover
import io.ymusic.ui.resources.section_library
import io.ymusic.ui.resources.section_yt_music
import io.ymusic.ui.resources.settings_section_downloads
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private data class BottomNavDestination(
    val section: AppSection,
    val label: StringResource,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val PrimaryDestinations = listOf(
    BottomNavDestination(
        section = AppSection.Discover,
        label = Res.string.section_discover,
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
    ),
    BottomNavDestination(
        section = AppSection.YtMusic,
        label = Res.string.section_yt_music,
        selectedIcon = Icons.Filled.PlayCircleFilled,
        unselectedIcon = Icons.Outlined.PlayCircleOutline,
    ),
    BottomNavDestination(
        section = AppSection.Library,
        label = Res.string.section_library,
        selectedIcon = Icons.Filled.LibraryMusic,
        unselectedIcon = Icons.Outlined.LibraryMusic,
    ),
    BottomNavDestination(
        section = AppSection.Downloads,
        label = Res.string.settings_section_downloads,
        selectedIcon = Icons.Filled.Download,
        unselectedIcon = Icons.Outlined.Download,
    ),
)

/**
 * Compact, refined bottom navigation bar for phones: uses [Role.Button] instead of [Role.Tab] so it
 * never collides semantically with Discover's in-screen tabs, and highlights the active destination
 * with a softly tinted pill halo.
 */
@Composable
internal fun MobileBottomNavBar(
    currentSection: AppSection,
    onSelect: (AppSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = DesignColors
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(12.dp, DesignShapes.Xl)
                .clip(DesignShapes.Xl)
                .background(c.SurfaceElevated)
                .border(BorderStroke(0.75.dp, c.OutlineSoft.copy(alpha = 0.7f)), DesignShapes.Xl)
                .height(DesignSpacing.BottomNavBarHeight - 4.dp)
                .padding(horizontal = DesignSpacing.Space8),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PrimaryDestinations.forEach { dest ->
                BottomNavItem(
                    destination = dest,
                    selected = currentSection == dest.section,
                    onClick = { onSelect(dest.section) },
                )
            }
        }
    }
}

@Composable
private fun RowScope.BottomNavItem(
    destination: BottomNavDestination,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = DesignColors
    val pillWidth by animateDpAsState(
        targetValue = if (selected) 54.dp else 30.dp,
        animationSpec = DesignMotion.snappySpring(),
        label = "navPillWidth",
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) c.Accent else Color.Transparent,
        animationSpec = DesignMotion.fadeSpec(180),
        label = "navPillColor",
    )
    val labelTint by animateColorAsState(
        targetValue = if (selected) c.Accent else c.InkSecondary,
        animationSpec = DesignMotion.fadeSpec(180),
        label = "navTint",
    )
    Column(
        Modifier
            .weight(1f)
            .pressScale(pressedScale = 0.94f)
            .clip(DesignShapes.Md)
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier
                .width(pillWidth)
                .height(28.dp)
                .clip(DesignShapes.Pill)
                .background(pillColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = if (selected) c.OnAccent else c.InkMuted,
            )
        }
        Text(
            stringResource(destination.label),
            style = DesignType.Micro.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = labelTint,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
