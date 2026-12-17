package dev.keel.foundation.designsystem.component

import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.pressScale
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.model.NoticeStripModel
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/*
 * Notice pieces: a notice's strip and notices in a list.
 */

/**
 * A notice you have not opened yet, as a strip: accent on the left (gold; red if urgent), icon, who publishes it and
 * the title. Once opened it stops showing. With `dismissAction` (and [onDismiss]) it carries an "X" instead of the arrow:
 * that is how it is also used for hints that can be closed ("Are you near Center?").
 */
@Composable
fun KeelNoticeStrip(model: NoticeStripModel, onClick: () -> Unit, modifier: Modifier = Modifier, onDismiss: (() -> Unit)? = null) {
    val colors = KeelTheme.colors
    // White card with a border, the dot (red if urgent, gold if
    // not), who publishes it, the title and the text action on the right.
    val dot = if (model.urgent) colors.error.color else colors.brandAccent.color
    val press = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    Row(
        modifier = modifier.pressScale(press).fillMaxWidth()
            .clip(shape).background(colors.surface.color).border(1.dp, colors.border.color, shape)
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = model.action != null, onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s + 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m - 4.dp),
    ) {
        val icon = model.subtitle?.let { KeelIcons.named(model.icon) ?: KeelIcons.Gift }
        if (icon != null) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(colors.surfaceSecondary.color), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.brandAccent.color, modifier = Modifier.size(16.dp))
            }
        } else {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(dot))
        }
        Column(Modifier.weight(1f)) {
            if (model.eyebrow.isNotBlank()) {
                Text(model.eyebrow.uppercase(), style = KeelTheme.text.eyebrow, color = if (model.urgent) colors.error.color else colors.textAccent.color, maxLines = 1)
            }
            Text(model.title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color, maxLines = 2, overflow = TextOverflow.Ellipsis)
            model.subtitle?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        if (model.subtitle != null && model.action != null) {
            Text(Texts.Design.view, style = KeelTheme.typography.labelLarge, color = colors.textAccent.color, maxLines = 1)
        }
        if (model.dismissAction != null && onDismiss != null) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, contentDescription = Texts.Common.close, tint = colors.textSecondary.color, modifier = Modifier.size(18.dp))
            }
        } else if (model.action != null && model.subtitle == null) {
            Text(Texts.Design.viewChevron, style = KeelTheme.typography.labelLarge, color = colors.textAccent.color, maxLines = 1)
        }
    }
}

/**
 * Notices in a list inside a card: icon (megaphone, or calendar if it is an event), title and
 * who publishes it. Unread ones carry a gold accent on the left and "New" in gold; urgent ones, in red.
 */
@Composable
fun KeelNoticeList(items: List<NoticeStripModel>, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(KeelTheme.shapes.large.dp)).background(colors.surface.color)) {
        items.forEachIndexed { i, n ->
            if (i > 0) Box(Modifier.padding(start = Spacing.m + 36.dp + Spacing.m).fillMaxWidth().height(1.dp).background(colors.border.color))
            val accent = when {
                n.urgent -> colors.error.color
                n.unread -> colors.accent.color
                else -> Color.Transparent
            }
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min).lockedBy(n.action).clickable(enabled = n.action != null) { n.action?.let(onAction) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(3.dp).fillMaxHeight().background(accent))
                Row(
                    Modifier.weight(1f).padding(start = Spacing.m - 3.dp, end = Spacing.m, top = Spacing.s + 2.dp, bottom = Spacing.s + 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val highlight = n.urgent || n.unread
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
                            .background(if (highlight) accent.copy(alpha = 0.18f) else colors.surfaceSecondary.color),
                        contentAlignment = Alignment.Center,
                    ) {
                        val icon = KeelIcons.named(n.icon) ?: KeelIcons.Megaphone
                        Icon(icon, contentDescription = null, tint = if (n.urgent) colors.error.color else if (n.unread) colors.textAccent.color else colors.actionPrimary.color, modifier = Modifier.size(20.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(n.title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            n.eyebrow,
                            style = KeelTheme.typography.bodySmall,
                            color = if (n.urgent) colors.error.color else if (n.unread) colors.textAccent.color else colors.textSecondary.color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(IconToken.ChevronRight.imageVector, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
