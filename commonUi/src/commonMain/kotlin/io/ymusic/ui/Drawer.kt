package io.ymusic.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.ymusic.ui.resources.Res
import io.ymusic.ui.resources.app_name
import io.ymusic.ui.resources.badge_premium
import io.ymusic.ui.resources.update_check
import io.ymusic.ui.resources.ymusic_logo_square
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The premium badge's green chip (mockup values; dark counterparts keep the same relationships). */
private val BrandGreenInk: Color @Composable get() = if (DesignColors.isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
private val BrandGreenBg: Color @Composable get() = if (DesignColors.isDark) Color(0xFF11301C) else Color(0xFFEAFAF0)
private val BrandGreenBorder: Color @Composable get() = if (DesignColors.isDark) Color(0xFF1D4A2C) else Color(0xFFCDEED9)

/** The logo, clipped to its disc here: clipped layer by layer, the rim's antialiasing compounds into a hard step. */
@Composable
internal fun AppLogo(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painterResource(Res.drawable.ymusic_logo_square),
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape),
    )
}

/** The sections the app's navigation lists, on both the drawer and the rail. */
internal fun listedSections(
    showCatalogue: Boolean,
    guest: Boolean,
    showDonate: Boolean,
    showTelegram: Boolean = false,
): List<AppSection> =
    AppSection.entries
        .filter { it != AppSection.Catalogue || showCatalogue }
        .filter { it != AppSection.PlayAgain || !guest }
        .filter { it != AppSection.Donate || showDonate }
        .filter { it != AppSection.Telegram || showTelegram }

/** The navigation drawer (design/final/drawer.html): brand header + nav sections. */
@Composable
fun AppDrawer(
    section: AppSection,
    appVersion: String?,
    onSelect: (AppSection) -> Unit,
    showCatalogue: Boolean = false,
    guest: Boolean = false,
    /** The updater: "Check for update" is highlighted while it has an update waiting. */
    updates: AppUpdates? = null,
    /** "Check for update", or null where the app cannot update itself (iOS). */
    onCheckUpdate: (() -> Unit)? = null,
    /** Shows the PREMIUM badge. */
    premium: Boolean = false,
    /** Lists Donate (only where a donation screen exists). */
    showDonate: Boolean = false,
    showTelegram: Boolean = false,
    websiteUrl: String? = null,
    /** Whether the drawer is open: each opening lands keyboard focus on the current section's item. */
    open: Boolean = false,
    /** The window inset the drawer's parent pads at its start: the sheet reaches under it, or a closed drawer leaves only the parent, not the window. */
    startInset: Dp = 0.dp,
) {
    ModalDrawerSheet(
        modifier = Modifier.offset(x = -startInset).width(DrawerSheetWidth + startInset),
        drawerContainerColor = DesignColors.SurfaceDim,
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        windowInsets = WindowInsets(0),
    ) {
        Column(Modifier.fillMaxHeight().padding(start = startInset)) {
            val updateStatus = updates?.status?.collectAsStateWithLifecycle()?.value
            val updateWaiting = updateStatus is AppUpdateStatus.Offered
            DrawerHeader(appVersion, premium, onCheckUpdate, updateWaiting, websiteUrl)
            HorizontalDivider(color = DesignColors.Divider)
            val listed = listedSections(showCatalogue, guest, showDonate, showTelegram)
            // Keyed on open: Material3's drawer keeps its content composed while closed.
            val activeItemFocus = remember { FocusRequester() }
            LaunchedEffect(open) {
                if (open && section in listed) activeItemFocus.requestFocus()
            }
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).listKeyboardNavigation().padding(vertical = 10.dp)) {
                listed
                    .groupBy { it.group }
                    .entries
                    .forEachIndexed { index, (_, sections) ->
                        if (index > 0) {
                            HorizontalDivider(color = DesignColors.Divider, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                        }
                        sections.forEach { s ->
                            val active = s == section
                            DrawerItem(s, active = active, focusRequester = if (active) activeItemFocus else null) { onSelect(s) }
                        }
                    }
            }
        }
    }
}

@Composable
private fun DrawerHeader(appVersion: String?, premium: Boolean, onCheckUpdate: (() -> Unit)?, updateWaiting: Boolean, websiteUrl: String?) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(ambientTopGlow(DesignColors.Accent, DesignColors.SurfaceDim, DesignColors.isDark))
            .padding(start = 20.dp, end = 18.dp, top = 20.dp, bottom = 14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            BrandMark(size = 52.dp, shape = CircleShape, glow = true)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.app_name),
                        style = DesignType.Headline.copy(color = DesignColors.InkStrong),
                    )
                    if (premium) {
                        PremiumBadge()
                    }
                }
                appVersion?.let {
                    TonalBadge(
                        text = it,
                        containerColor = DesignColors.FieldPill,
                        contentColor = DesignColors.InkSecondary,
                    )
                }
            }
        }
        DrawerLinks(onCheckUpdate, updateWaiting, websiteUrl)
    }
}

@Composable
internal fun PremiumBadge() {
    Text(
        stringResource(Res.string.badge_premium),
        style = TextStyle(
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.54.sp,
            color = BrandGreenInk,
        ),
        modifier = Modifier
            .background(BrandGreenBg, RoundedCornerShape(5.dp))
            .border(1.dp, BrandGreenBorder, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
internal fun DrawerLinks(onCheckUpdate: (() -> Unit)?, updateWaiting: Boolean, websiteUrl: String?) {
    val uriHandler = LocalUriHandler.current
    val host = websiteUrl?.substringAfter("://")?.substringBefore('/')?.takeIf { it.isNotBlank() }
    if (onCheckUpdate == null && host == null) return
    Column(Modifier.padding(top = DesignSpacing.Space8)) {
        if (onCheckUpdate != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeaderLink(stringResource(Res.string.update_check), highlighted = updateWaiting, onClick = onCheckUpdate)
                if (updateWaiting) {
                    Box(Modifier.size(DesignSpacing.Space8).background(DesignColors.Accent, CircleShape))
                }
            }
        }
        if (websiteUrl != null && host != null) {
            HeaderLink(host) { uriHandler.openUri(websiteUrl) }
        }
    }
}

@Composable
private fun HeaderLink(text: String, highlighted: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        style = TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlighted) DesignColors.Accent else DesignColors.InkSecondary,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(DesignSpacing.Space4))
            .clickable(onClick = onClick)
            .padding(DesignSpacing.Space4),
    )
}

@Composable
internal fun DrawerItem(
    section: AppSection,
    active: Boolean,
    focusRequester: FocusRequester? = null,
    iconStart: Dp = DrawerIconStart,
    onClick: () -> Unit,
) = DrawerRow(section.icon, stringResource(section.label), active, focusRequester, iconStart, onClick)

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    active: Boolean,
    focusRequester: FocusRequester?,
    iconStart: Dp,
    onClick: () -> Unit,
) {
    val c = DesignColors
    val focusMod = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
    val inset = (iconStart - 8.dp).coerceAtLeast(8.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = inset, vertical = 2.dp)
            .then(focusMod)
            .clip(DesignShapes.Md)
            .background(if (active) c.Accent.copy(alpha = if (c.isDark) 0.18f else 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { selected = active },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (active) {
                Box(Modifier.width(3.5.dp).height(20.dp).clip(DesignShapes.Pill).background(c.Accent))
            }
            Icon(
                icon,
                null,
                Modifier.size(DrawerIconSize),
                tint = if (active) c.Accent else c.InkMuted,
            )
            Text(
                label,
                style = DesignType.RowTitle.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) c.InkStrong else c.Ink,
                ),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val DrawerSheetWidth = 300.dp
internal val DrawerIconSize = DesignSpacing.Space24
private val DrawerIconStart = 20.dp
