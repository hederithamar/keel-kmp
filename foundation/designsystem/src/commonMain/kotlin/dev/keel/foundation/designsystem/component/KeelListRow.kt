package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/** How the icon box of a [KeelListRow] is painted. */
enum class ListRowIconStyle {
    /** Background in the icon's color at 10 % (profile). */
    Tinted,

    /** `surface` background (rows over the screen background, as in Search). */
    Surface,

    /** Box filled with the icon's color and the icon in light (the Profile groups). */
    Filled,
}

/**
 * Design system list row: optional icon in its 36 box, title and subtitle, and at the end an arrow
 * ([showChevron]) or whatever [trailing] passes (e.g. [KeelListRowValue]). No background of its own: the container decides
 * (a `surface` group, a card or the screen background). Minimum height 60.
 *
 * [tint] colors the icon and its box (`actionPrimary` by default); [titleColor] allows the title of a destructive
 * action. [maxLines] applies to title and subtitle.
 */
@Composable
fun KeelListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconStyle: ListRowIconStyle = ListRowIconStyle.Tinted,
    tint: Color? = null,
    titleColor: Color? = null,
    maxLines: Int = Int.MAX_VALUE,
    showChevron: Boolean = false,
    minHeight: Dp = 60.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.m, vertical = 12.dp),
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = KeelTheme.colors
    val accent = tint ?: colors.actionPrimary.color
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = minHeight)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (icon != null) Spacing.m else Spacing.s),
    ) {
        if (icon != null) {
            val box = when (iconStyle) {
                ListRowIconStyle.Tinted -> accent.copy(alpha = 0.10f)
                ListRowIconStyle.Surface -> colors.surface.color
                ListRowIconStyle.Filled -> accent
            }
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(box), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = if (iconStyle == ListRowIconStyle.Filled) colors.onBrand.color else accent, modifier = Modifier.size(20.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = KeelTheme.typography.titleSmall,
                color = titleColor ?: colors.textPrimary.color,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing?.invoke(this)
        if (showChevron) {
            Icon(IconToken.ChevronRight.imageVector, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(20.dp))
        }
    }
}

/** The value on the right of a [KeelListRow]: two short lines aligned to the end (e.g. "Center" / "Zone 1"). */
@Composable
fun KeelListRowValue(
    top: String,
    modifier: Modifier = Modifier,
    bottom: String? = null,
    topColor: Color = KeelTheme.colors.textSecondary.color,
    bottomColor: Color = KeelTheme.colors.textSecondary.color,
) {
    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(top, style = KeelTheme.typography.labelSmall, color = topColor)
        bottom?.let { Text(it, style = KeelTheme.typography.labelSmall, color = bottomColor) }
    }
}
