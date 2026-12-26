package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.keelSharedBounds
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.semantics.Role
import dev.keel.foundation.designsystem.model.IconToken
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.ShortcutCardModel
import dev.keel.foundation.designsystem.model.ShortcutLeadModel
import dev.keel.foundation.designsystem.model.ShortcutRecentModel
import dev.keel.foundation.designsystem.motion.popIn
import dev.keel.foundation.designsystem.motion.pressScale
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * Shortcuts to what is used often, two by two (`shortcut_cards` section; e.g. the catalog and the orders). Each
 * card: the destination's icon on the left with its name and a piece of data; below, separated, the clock
 * of "go back to" with the label in the destination's color and the title of what you last opened. Tapping that row opens the
 * last item; the rest of the card, the destination. With nothing open, the row shows the hint and the card does not change
 * height. They come in with [popIn] and react to touch ([pressScale]).
 */
@Composable
fun KeelShortcutCards(items: List<ShortcutCardModel>, onAction: (String) -> Unit, modifier: Modifier = Modifier, lead: ShortcutLeadModel? = null) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        lead?.let { LeadCard(it, onAction, Modifier.popIn(0)) }
        items.chunked(COLUMNS).forEachIndexed { rowIndex, row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                row.forEachIndexed { columnIndex, item ->
                    ShortcutCard(item, onAction, Modifier.weight(1f).fillMaxHeight().popIn(rowIndex * COLUMNS + columnIndex))
                }
                repeat(COLUMNS - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ShortcutCard(item: ShortcutCardModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    val press = remember { MutableInteractionSource() }
    val lock = rememberSectionLock(item.action)
    Column(
        modifier
            // Grows into the screen it opens and shrinks back to its place on return.
            .keelSharedBounds(item.action)
            .pressScale(press)
            .clip(shape)
            .background(colors.surface.color)
            .border(1.dp, colors.border.color, shape)
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = item.action != null) {
                item.action?.let(onAction)
            },
    ) {
        Row(Modifier.padding(Spacing.s + 2.dp), verticalAlignment = Alignment.CenterVertically) {
            KeelAppIcon(item.icon, Modifier.unavailable(lock), size = IconSize)
            Column(Modifier.weight(1f).padding(start = Spacing.s).unavailable(lock)) {
                Text(item.title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                item.subtitle?.let {
                    Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (lock != null) KeelLockBadge(Modifier.padding(start = Spacing.xs))
        }
        Box(Modifier.weight(1f))
        HorizontalDivider(color = colors.border.color)
        val recent = item.recent
        if (recent != null) {
            RecentRow(recent, item.icon, onAction)
        } else {
            Text(
                item.hint.orEmpty(),
                style = KeelTheme.typography.bodySmall,
                color = colors.textSecondary.color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = Spacing.s + 2.dp, vertical = Spacing.s),
            )
        }
    }
}

/**
 * The first one, full width (today's). Brand background with light text, so it stands out from the
 * shortcuts below; it comes in with [popIn] and shrinks when tapped. With a date, a [KeelDateBlock] on the left and the arrow
 * on the right; without one, the destination's icon. With `kind = "create"` (nothing exists yet), a [KeelActionCard] to
 * create it.
 */
@Composable
private fun LeadCard(lead: ShortcutLeadModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    if (lead.kind == LEAD_CREATE) {
        KeelActionCard(lead.title, lead.subtitle, onClick = { lead.action?.let(onAction) }, modifier = modifier.keelSharedBounds(lead.action).lockedBy(lead.action))
        return
    }
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    val press = remember { MutableInteractionSource() }
    val weekday = lead.weekday
    val day = lead.day
    val dated = weekday != null && day != null
    Column(
        modifier
            .fillMaxWidth()
            .keelSharedBounds(lead.action).lockedBy(lead.action)
            .pressScale(press)
            .clip(shape)
            .background(colors.brand.color)
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = lead.action != null) {
                lead.action?.let(onAction)
            }
            .padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (weekday != null && day != null) {
                KeelDateBlock(weekday, day, Modifier.padding(end = 12.dp), onBrand = true)
            }
            Column(Modifier.weight(1f)) {
                Text(lead.eyebrow.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color, maxLines = 1)
                Text(lead.title, style = KeelTheme.typography.titleMedium, color = colors.onBrand.color, maxLines = 2, overflow = TextOverflow.Ellipsis)
                lead.subtitle?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.onBrand.color.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            // With a date, the arrow; without one, the destination's icon.
            val trailing = if (dated) IconToken.ChevronRight.imageVector else KeelIcons.named(lead.icon ?: "list") ?: KeelIcons.History
            Icon(trailing, contentDescription = null, tint = colors.onBrand.color, modifier = Modifier.padding(start = Spacing.s).size(22.dp))
        }
    }
}

/** "Go back to": the clock, the label in the destination's color and the title. Its own tap (opens the last item). */
@Composable
private fun RecentRow(recent: ShortcutRecentModel, icon: String?, onAction: (String) -> Unit) {
    val colors = KeelTheme.colors
    val badge = destinationBadgeColors(icon)
    Row(
        Modifier.fillMaxWidth().clickable { onAction(recent.action) }.padding(horizontal = Spacing.s + 2.dp, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(KeelIcons.History, contentDescription = Texts.Design.returnTo, tint = colors.textSecondary.color, modifier = Modifier.size(16.dp))
        Text(
            recent.badge,
            style = KeelTheme.typography.labelMedium,
            color = badge.text,
            maxLines = 1,
            modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(6.dp)).background(badge.background).padding(horizontal = 6.dp, vertical = 1.dp),
        )
        Text(
            recent.text,
            style = KeelTheme.typography.bodySmall,
            color = colors.textPrimary.color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

private const val COLUMNS = 2
private const val LEAD_CREATE = "create"
private val IconSize = 36.dp
