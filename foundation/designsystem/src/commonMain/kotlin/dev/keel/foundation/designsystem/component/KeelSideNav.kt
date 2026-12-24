package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.AppIdentity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.HubNavItemModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/** Width of the side bar: icons only (landscape tablet) or with names (desktop). */
object KeelSideNavWidth {
    val Rail: Dp = 96.dp
    val Extended: Dp = 248.dp
}

/**
 * The side bar for large screens: the brand on top, the hub's destinations
 * ([items]: Home and the other segments) with the gold pill on the selected one and your avatar at the bottom. With
 * [extended] (desktop) it is 248 wide and each destination carries its name beside it; otherwise, 96 with the name below the icon.
 * It replaces the segments and the avatar of the top bar ([dev.keel.foundation.designsystem.layout.LocalSideNav]).
 */
@Composable
fun KeelSideNav(
    items: List<HubNavItemModel>,
    selectedId: String?,
    userName: String,
    onSelect: (HubNavItemModel) -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    extended: Boolean = false,
    profileSelected: Boolean = false,
    profileNews: Boolean = false,
) {
    val colors = KeelTheme.colors
    Row(modifier.fillMaxHeight()) {
        Column(
            Modifier
                .width(if (extended) KeelSideNavWidth.Extended else KeelSideNavWidth.Rail)
                .fillMaxHeight()
                .background(colors.surface.color)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = Spacing.l, horizontal = if (extended) Spacing.m else 0.dp)
                .testTag("nav.side"),
            horizontalAlignment = if (extended) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            SideNavBrand(extended)
            Spacer(Modifier.height(Spacing.xl))
            Column(
                Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(if (extended) Spacing.xs else Spacing.m),
                horizontalAlignment = if (extended) Alignment.Start else Alignment.CenterHorizontally,
            ) {
                items.forEach { item ->
                    SideNavItem(item, selected = item.id == selectedId, extended = extended, onClick = { onSelect(item) })
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                HubAvatar(userName, onProfileClick, selected = profileSelected, overMedia = 0f, news = profileNews)
                if (extended) Text(
                    userName.ifBlank { Texts.Common.yourProfile },
                    style = KeelTheme.typography.labelLarge,
                    color = colors.textPrimary.color,
                    maxLines = 1,
                    modifier = Modifier.padding(start = Spacing.xs),
                )
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(colors.border.color))
    }
}

/** The brand: the app icon and, in the extended bar, its name. */
@Composable
private fun SideNavBrand(extended: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(KeelMark.appIcon, contentDescription = AppIdentity.NAME, tint = androidx.compose.ui.graphics.Color.Unspecified, modifier = Modifier.size(44.dp))
        if (extended) Text(
            AppIdentity.NAME,
            style = KeelTheme.typography.titleLarge,
            color = KeelTheme.colors.textPrimary.color,
            modifier = Modifier.padding(start = Spacing.s),
        )
    }
}

/** A destination: the icon in its pill (gold if selected) and its name below or, extended, beside it. */
@Composable
private fun SideNavItem(item: HubNavItemModel, selected: Boolean, extended: Boolean, onClick: () -> Unit) {
    val colors = KeelTheme.colors
    val ink = if (selected) colors.textPrimary.color else colors.textSecondary.color
    val pill = if (selected) colors.brandAccent.color.copy(alpha = 0.85f) else androidx.compose.ui.graphics.Color.Transparent
    val icon = KeelIcons.named(item.icon)
    val lock = rememberSectionLock(item.action)
    val label = @Composable { modifier: Modifier ->
        Text(
            item.title,
            style = KeelTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = ink,
            maxLines = 1,
            modifier = modifier.unavailable(lock),
        )
    }
    val base = Modifier
        .clip(RoundedCornerShape(16.dp))
        .selectable(selected = selected, role = Role.Tab, onClick = onClick)
        .testTag("nav.${item.id}")
    if (extended) {
        Row(
            base.fillMaxWidth().background(pill).padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let { Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp).unavailable(lock)) }
            label(Modifier.padding(start = Spacing.m))
            if (lock != null) KeelLockBadge(Modifier.padding(start = Spacing.s), size = NavLock)
        }
    } else {
        Column(base.width(80.dp).padding(vertical = Spacing.xs), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(width = 56.dp, height = 32.dp).clip(RoundedCornerShape(16.dp)).background(pill), contentAlignment = Alignment.Center) {
                icon?.let { Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp).unavailable(lock)) }
                if (lock != null) KeelLockBadge(Modifier.align(Alignment.TopEnd), size = NavLock)
            }
            label(Modifier.padding(top = Spacing.xs))
        }
    }
}
