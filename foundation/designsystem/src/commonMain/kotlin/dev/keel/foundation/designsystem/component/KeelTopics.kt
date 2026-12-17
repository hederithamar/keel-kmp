package dev.keel.foundation.designsystem.component

import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.pressScale
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.AccordionItemModel
import dev.keel.foundation.designsystem.model.ChipGroupModel
import dev.keel.foundation.designsystem.model.HighlightModel
import dev.keel.foundation.designsystem.model.LinkChipModel
import dev.keel.foundation.designsystem.model.NextLinkModel
import dev.keel.foundation.designsystem.model.NumberedItemModel
import dev.keel.foundation.designsystem.model.TopicCardModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/*
 * Pieces for presenting institutional content in layers: the idea first (a question, a number,
 * a phrase) and the detail one tap away.
 */

/** Card that answers a question: eyebrow, title or big number, chips or rows, and a link. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeelTopicCard(model: TopicCardModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    Column(
        modifier = modifier.pressScale(press)
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(colors.surface.color)
            .lockedBy(model.action).clickable(interactionSource = press, indication = LocalIndication.current, enabled = model.action != null) { model.action?.let(onAction) }
            .padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s + 2.dp),
    ) {
        model.eyebrow?.let { Text(it.uppercase(), style = KeelTheme.text.eyebrow, color = colors.textAccent.color) }
        model.stat?.let { stat ->
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text(stat.value, style = KeelTheme.typography.displaySmall, color = colors.actionPrimary.color)
                Text(
                    stat.label,
                    style = KeelTheme.typography.bodyMedium,
                    color = colors.textSecondary.color,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        model.title?.let { Text(it, style = KeelTheme.text.sectionTitle, color = colors.textPrimary.color) }
        if (model.chips.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                model.chips.forEach { chip -> SmallChip(chip, onAction) }
            }
        }
        if (model.rows.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                model.rows.forEach { row ->
                    Row {
                        Text(row.label, style = KeelTheme.typography.labelLarge, color = colors.textPrimary.color, modifier = Modifier.weight(1f))
                        row.value?.let { Text(it, style = KeelTheme.typography.bodyMedium, color = colors.textSecondary.color) }
                    }
                }
            }
        }
        model.linkLabel?.let {
            Text("$it ›", style = KeelTheme.typography.labelLarge, color = colors.actionPrimary.color)
        }
    }
}

@Composable
private fun SmallChip(chip: LinkChipModel, onAction: (String) -> Unit) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    Text(
        chip.label,
        style = KeelTheme.typography.labelMedium,
        color = colors.textPrimary.color,
        modifier = Modifier.pressScale(press)
            .clip(RoundedCornerShape(percent = 50))
            .background(colors.surfaceSecondary.color)
            .lockedBy(chip.action).clickable(interactionSource = press, indication = LocalIndication.current, enabled = chip.action != null) { chip.action?.let(onAction) }
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

/** Numbered item: number in the accent color, title, phrase and fact. */
@Composable
fun KeelNumberedCard(model: NumberedItemModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val press = remember { MutableInteractionSource() }
    Row(
        modifier = modifier.pressScale(press)
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(colors.surface.color)
            .lockedBy(model.action).clickable(interactionSource = press, indication = LocalIndication.current, enabled = model.action != null) { model.action?.let(onAction) }
            .padding(Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(
            model.number,
            style = KeelTheme.typography.headlineSmall,
            color = colors.accent.color,
            modifier = Modifier.width(32.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs), modifier = Modifier.weight(1f)) {
            model.title?.let { Text(it, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color) }
            model.text?.let {
                Text(
                    it,
                    style = KeelTheme.text.reading.copy(fontSize = KeelTheme.typography.bodyLarge.fontSize, lineHeight = KeelTheme.typography.bodyLarge.lineHeight),
                    color = if (model.title != null) colors.textSecondary.color else colors.textPrimary.color,
                )
            }
            model.meta?.let { Text(it, style = KeelTheme.typography.labelSmall, color = colors.textSecondary.color) }
        }
    }
}

/** Collapsible group: the title always visible, the blocks when opened. It remembers whether it was open. */
@Composable
fun KeelAccordion(model: AccordionItemModel, key: String, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    var expanded by rememberSaveable(key) { mutableStateOf(model.expanded) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.large.dp))
            .background(colors.surface.color)
            .animateContentSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics { stateDescription = if (expanded) Texts.Design.expanded else Texts.Design.collapsed }
                .padding(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(model.title, style = KeelTheme.text.sectionTitle.copy(fontSize = KeelTheme.typography.titleMedium.fontSize), color = colors.textPrimary.color)
                model.subtitle?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color) }
            }
            Icon(
                if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.textSecondary.color,
            )
        }
        if (expanded) {
            Column(Modifier.padding(bottom = Spacing.m)) {
                model.blocks.forEach { KeelRichBlock(it, inset = Spacing.m) }
            }
        }
    }
}

/** Large chips grouped with their label: an index by topic. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeelChipGroup(model: ChipGroupModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(model.title.uppercase(), style = KeelTheme.text.eyebrow, color = colors.textAccent.color)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            model.chips.forEach { chip ->
                val press = remember { MutableInteractionSource() }
                Text(
                    chip.label,
                    style = KeelTheme.typography.labelLarge,
                    color = colors.textPrimary.color,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.pressScale(press)
                        .clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
                        .background(colors.surface.color)
                        .lockedBy(chip.action).clickable(interactionSource = press, indication = LocalIndication.current, enabled = chip.action != null) { chip.action?.let(onAction) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

/** Brand block with the essentials ("In brief"). */
@Composable
fun KeelHighlight(model: HighlightModel, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.extraLarge.dp))
            .background(colors.brand.color)
            .padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        model.eyebrow?.let { Text(it.uppercase(), style = KeelTheme.text.eyebrow, color = colors.brandAccent.color) }
        Text(model.text, style = KeelTheme.text.reading, color = colors.onBrand.color)
        model.meta?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.onBrand.color.copy(alpha = 0.8f)) }
    }
}

/** "Next: 2. God" at the end of a reading. */
@Composable
fun KeelNextLink(model: NextLinkModel, onAction: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    if (model.layout == "closing") {
        // the closing of the cover, "Looking for something else?" and "See all", centered on the gray surface.
        Column(
            modifier.fillMaxWidth().clip(shape).background(colors.surfaceSecondary.color)
                .clickable { onAction(model.action) }.padding(Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(model.title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color)
            Text(model.label, style = KeelTheme.typography.labelLarge, color = colors.textAccent.color)
        }
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, colors.border.color, shape)
            .clickable { onAction(model.action) }
            .padding(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(model.label, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color)
            Text(model.title, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color)
        }
        Icon(
            dev.keel.foundation.designsystem.model.IconToken.ChevronRight.imageVector,
            contentDescription = null,
            tint = colors.actionPrimary.color,
            modifier = Modifier.size(24.dp),
        )
    }
}
