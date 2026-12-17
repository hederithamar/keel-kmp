package dev.keel.foundation.designsystem.component

import dev.keel.foundation.designsystem.motion.MotionDurations
import dev.keel.foundation.designsystem.motion.pressScale
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import dev.keel.foundation.designsystem.motion.rememberGlide
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.ChipModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.ComponentTokens

/**
 * DS selectable chip (filters, categories). [compact] makes it shorter (32dp) and with 12sp text, to
 * fit many in few rows (the hub's groups). With `icon`, the line icon goes on the left.
 *
 * States:
 * - Without [onClick] it is **read-only**: `surfaceSecondary` background, no border and it cannot be tapped.
 * - With [enabled] false it is **disabled**: same drawing, `textSecondary` text at 50 %.
 */
@Composable
fun KeelChip(
    model: ChipModel,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = KeelTheme.colors
    val tokens = ComponentTokens.chip(model.selected, colors)
    val readOnly = onClick == null && !model.selected
    val motion = KeelTheme.motion
    // When selected, the color changes over a short instant (not abruptly).
    val container by animateColorAsState(if (readOnly) colors.surfaceSecondary.color else tokens.container.color, motion.tween(MotionDurations.SHORT))
    val content by animateColorAsState(
        if (!enabled && !model.selected) colors.textSecondary.color.copy(alpha = 0.5f) else tokens.content.color,
        motion.tween(MotionDurations.SHORT),
    )
    val border = if (readOnly) null else tokens.border?.let { BorderStroke(1.dp, it.color) }
    val shape = RoundedCornerShape(percent = 50)
    val body: @Composable () -> Unit = { ChipContent(model, compact) }
    if (onClick != null) {
        val press = remember { MutableInteractionSource() }
        Surface(onClick = onClick, enabled = enabled, interactionSource = press, modifier = modifier.pressScale(press), shape = shape, color = container, contentColor = content, border = border, content = body)
    } else {
        Surface(modifier = modifier, shape = shape, color = container, contentColor = content, border = border, content = body)
    }
}

@Composable
private fun ChipContent(model: ChipModel, compact: Boolean) {
    val icon = KeelIcons.named(model.icon)
    Row(
        modifier = Modifier.padding(
            start = if (compact) Spacing.s else if (icon != null) Spacing.s + 2.dp else Spacing.m,
            end = if (compact) Spacing.s + 2.dp else Spacing.m,
            top = if (compact) 6.dp else Spacing.s,
            bottom = if (compact) 6.dp else Spacing.s,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                // On the selected chip the icon takes the brand accent; on the others, the action color.
                tint = if (model.selected) KeelTheme.colors.brandAccent.color else KeelTheme.colors.actionPrimary.color,
                modifier = Modifier.size(if (compact) 16.dp else 18.dp),
            )
        }
        Text(
            text = if (icon == null) model.leading?.let { "$it  ${model.label}" } ?: model.label else model.label,
            style = if (compact) KeelTheme.typography.labelMedium else KeelTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

/**
 * Options in equal segments (44 high, radius 10) that share the width: to pick one among a few
 * (a scale, yes/no). The chosen one has a `surfaceSecondary` background, a 2 border in `actionPrimary` and bold text.
 */
@Composable
fun KeelSegments(options: List<String>, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { i, option ->
            val on = selected == i
            Box(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(shape)
                    .background(if (on) colors.surfaceSecondary.color else colors.surface.color)
                    .border(BorderStroke(if (on) 2.dp else 1.dp, if (on) colors.actionPrimary.color else colors.border.color), shape)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    style = KeelTheme.typography.labelLarge.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal),
                    color = colors.textPrimary.color,
                )
            }
        }
    }
}

/**
 * Selector for a few views of the same thing (e.g. "Upcoming · Past"): a gray rail with equal-width options and the
 * chosen one on a white pill that slides to it ([rememberGlide]). Unlike [KeelSegments]
 * (separate buttons with a border, for answering a scale), this one changes what is shown below.
 *
 * With [eyebrows], each option carries its small label on top and the option is what was chosen at that step ("BRAND
 * Acme · MODEL 3 · SIZE —"). Each option carries `testTag("[tag].i")` if [tag] is given.
 */
@Composable
fun KeelSegmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    eyebrows: List<String>? = null,
    tag: String? = null,
) {
    val colors = KeelTheme.colors
    val pill = colors.surface.color
    val small = KeelTheme.shapes.small.dp
    val position = rememberGlide(selected.toFloat())
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KeelTheme.shapes.medium.dp))
            .background(colors.surfaceSecondary.color)
            .padding(4.dp)
            .drawBehind {
                if (selected !in options.indices) return@drawBehind
                val width = size.width / options.size
                drawRoundRect(pill, topLeft = Offset(width * position, 0f), size = Size(width, size.height), cornerRadius = CornerRadius(small.toPx()))
            }
            .selectableGroup(),
    ) {
        options.forEachIndexed { i, option ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(small))
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) })
                    .then(if (tag != null) Modifier.testTag("$tag.$i") else Modifier)
                    .padding(vertical = Spacing.s),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    eyebrows?.getOrNull(i)?.let {
                        Text(it, style = KeelTheme.text.eyebrow, color = if (on) colors.textAccent.color else colors.textSecondary.color, maxLines = 1)
                    }
                    Text(
                        option,
                        style = if (on || eyebrows != null) KeelTheme.typography.labelLarge else KeelTheme.typography.labelMedium,
                        color = if (on) colors.textPrimary.color else colors.textSecondary.color,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
