package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.model.StreamRowModel
import dev.keel.foundation.designsystem.motion.popIn
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * Previous broadcasts (`stream_list` section): a card with one row per broadcast,
 * separated by a divider that starts after the thumbnail. Each row: thumbnail with play, title, the platforms'
 * marks with the day and duration, and the arrow; the whole row is tappable. They come in with [popIn].
 */
@Composable
fun KeelStreamList(items: List<StreamRowModel>, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(colors.surface.color),
    ) {
        items.forEachIndexed { i, item ->
            StreamRow(item, onAction, Modifier.popIn(i))
            if (i < items.lastIndex) {
                HorizontalDivider(Modifier.padding(start = Spacing.m + ThumbWidth + Spacing.s + 4.dp), color = colors.border.color)
            }
        }
    }
}

@Composable
private fun StreamRow(item: StreamRowModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = item.action != null, role = Role.Button) {
                item.action?.let(onAction)
            }
            .padding(horizontal = Spacing.m, vertical = Spacing.s + 4.dp)
            .alpha(if (item.muted) 0.55f else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s + 4.dp),
    ) {
        Box(
            Modifier.width(ThumbWidth).height(40.dp).clip(RoundedCornerShape(KeelTheme.shapes.small.dp)).background(colors.surfaceSecondary.color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KeelIcons.Play, contentDescription = null, tint = colors.textSecondary.color, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title, style = KeelTheme.typography.labelLarge, color = colors.textPrimary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item.platforms.forEach { KeelPlatformMark(it) }
                listOfNotNull(item.meta, item.duration).joinToString(" · ").ifBlank { null }?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        if (item.action != null) Icon(IconToken.ChevronRight.imageVector, contentDescription = null, tint = colors.textSecondary.color)
    }
}

private val ThumbWidth = 72.dp

/**
 * Previous broadcasts side by side (`stream_list` with `layout: carousel`): cards that scroll. On top, the thumbnail with
 * play in the center and the duration in the corner; below, the title and the day with the platforms. The whole card
 * is tappable. They come in with [popIn]. A project that wants its own thumbnail dresses the section with a
 * `SectionStyle`.
 */
@Composable
fun KeelStreamCarousel(
    items: List<StreamRowModel>,
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    LazyRow(modifier.fillMaxWidth(), contentPadding = contentPadding, horizontalArrangement = Arrangement.spacedBy(Spacing.s + 4.dp)) {
        itemsIndexed(items, key = { i, item -> item.action ?: "$i" }) { i, item -> StreamCard(item, onAction, Modifier.popIn(i)) }
    }
}

@Composable
private fun StreamCard(item: StreamRowModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    Column(
        modifier
            .width(StreamCardWidth)
            .clip(shape)
            .background(colors.surface.color)
            .border(1.dp, colors.border.color, shape)
            .lockedBy(item.action)
            .clickable(enabled = item.action != null, role = Role.Button) { item.action?.let(onAction) }
            .alpha(if (item.muted) 0.55f else 1f),
    ) {
        Box(Modifier.fillMaxWidth().height(120.dp).background(colors.surfaceSecondary.color), contentAlignment = Alignment.Center) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(colors.surface.color), contentAlignment = Alignment.Center) {
                Icon(KeelIcons.Play, contentDescription = null, tint = colors.textPrimary.color, modifier = Modifier.size(20.dp))
            }
            item.duration?.let {
                Text(
                    it,
                    style = KeelTheme.typography.labelSmall,
                    color = colors.textPrimary.color,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surface.color)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Column(Modifier.padding(horizontal = Spacing.m - 2.dp, vertical = Spacing.s + 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.title, style = KeelTheme.typography.labelLarge, color = colors.textPrimary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item.platforms.forEach { KeelPlatformMark(it) }
                item.meta?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}

private val StreamCardWidth = 220.dp
